package com.r2vstudios.trump.data.firebase

import android.content.Context
import android.os.SystemClock
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.r2vstudios.trump.data.local.LocalStatsRepository
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.domain.model.LeaderboardEntry
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirebaseStatsRepository(
    private val context: Context,
    private val localRepo: LocalStatsRepository,
    private val remoteConfig: RemoteConfigManager
) : StatsRepository {

    private val _notices = MutableSharedFlow<String>(extraBufferCapacity = 8)
    override val notices: Flow<String> = _notices.asSharedFlow()

    private var cachedRemoteLeaderboard: List<LeaderboardEntry>? = null
    private var lastFetchEpochMs: Long = 0L
    private var cachedLeaderboardQueryLimit: Int = 0

    override fun observeLocalStats(uid: String): Flow<PlayerStats> = channelFlow {
        val collectorJob = launch {
            localRepo.observeLocalStats(uid).collectLatest { send(it) }
        }
        if (FirebaseAvailability.isConfigured(context)) {
            val cloudUid = FirebaseAuth.getInstance().currentUser
                ?.takeIf { it.isAccountBacked() }
                ?.uid
            if (cloudUid != null && cloudUid == uid) {
                runCatching {
                    val firestore = FirebaseFirestore.getInstance()
                    val progress = firestore.collection("users").document(cloudUid)
                        .collection("progress").document("state").get().await()
                    val doc = if (progress.exists()) progress else firestore
                        .collection("leaderboard").document(cloudUid).get().await()
                    if (doc.exists()) {
                        val remote = doc.toPlayerStats(uid) ?: return@runCatching
                        val local = localRepo.getPlayerStats(uid)
                        val merged = local?.let {
                            mergeMirroredStats(it, remote, uid, it.displayName)
                        } ?: remote
                        localRepo.savePlayerStats(merged)
                        val storedProgressVersion = progress.getLong("schemaVersion")
                            ?: LEGACY_PROGRESS_SCHEMA_VERSION
                        if (!progress.exists() || storedProgressVersion < PROGRESS_SCHEMA_VERSION ||
                            (local?.lastUpdatedEpochMs ?: 0L) > remote.lastUpdatedEpochMs) {
                            writeCloudStats(firestore, cloudUid, merged)
                        }
                    } else {
                        localRepo.getPlayerStats(uid)?.let { writeCloudStats(firestore, cloudUid, it) }
                    }
                }.onFailure { error ->
                    AppErrorHandler.reportUnexpected(context, "load_player_progress", error)
                    _notices.tryEmit("Showing saved progress. Cloud sync is unavailable right now.")
                }
            }
        }
        collectorJob.join()
    }

    override fun observeMatchHistory(): Flow<List<MatchHistoryEntry>> = channelFlow {
        val accountUid = FirebaseAuth.getInstance().currentUser?.uid
            ?: LocalStorage(context).getCurrentProfile()?.uid
        val collectorJob = launch {
            localRepo.observeMatchHistory().collectLatest { entries ->
                send(entries.filter { it.ownerUid.isEmpty() || it.ownerUid == accountUid }
                    .take(remoteConfig.matchHistoryDisplayLimit))
            }
        }
        val cloudUid = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() }?.uid
        if (cloudUid != null) {
            runCatching {
                val historyRef = FirebaseFirestore.getInstance().collection("users")
                    .document(cloudUid).collection("matchHistory")
                val remote = historyRef.orderBy("playedAtEpochMs", Query.Direction.DESCENDING)
                    .limit(MATCH_HISTORY_LIMIT.toLong()).get().await()
                val remoteEntries = remote.documents.mapNotNull { doc -> doc.toMatchHistoryEntry(cloudUid) }
                val remoteIds = remoteEntries.map { it.id }.toSet()
                val localEntries = localRepo.observeMatchHistory().first()
                    .filter { it.ownerUid == cloudUid }
                localRepo.mergeMatchHistory(remoteEntries)
                localEntries.filterNot { it.id in remoteIds }.forEach { entry ->
                    historyRef.document(entry.id).set(entry.toCloudMap()).await()
                }
                if (localEntries.any { it.id !in remoteIds }) pruneCloudMatchHistory(historyRef)
            }.onFailure { error ->
                AppErrorHandler.reportUnexpected(context, "load_match_history", error)
                _notices.tryEmit("Showing saved match history. Cloud history is unavailable right now.")
            }
        }
        collectorJob.join()
    }

    override suspend fun completeTrickSchoolLesson(uid: String, displayName: String, lessonId: String): Boolean {
        val newlyCompleted = localRepo.completeTrickSchoolLesson(uid, displayName, lessonId)
        if (newlyCompleted && FirebaseAvailability.isConfigured(context)) {
            val cloudUid = FirebaseAuth.getInstance().currentUser
                ?.takeIf { it.isAccountBacked() }
                ?.uid
            if (cloudUid != null) syncAccountProgress(uid)
        }
        return newlyCompleted
    }

    override suspend fun purchaseCosmetic(uid: String, displayName: String, cosmeticId: String): Boolean {
        val purchased = localRepo.purchaseCosmetic(uid, displayName, cosmeticId)
        if (purchased) syncAccountProgress(uid)
        return purchased
    }

    override suspend fun recordCompletedMatch(
        uid: String,
        displayName: String,
        finalState: MatchState,
        localPlayerId: String
    ): MatchXpBreakdown {
        val xpBreakdown = localRepo.recordCompletedMatch(uid, displayName, finalState, localPlayerId)
        cachedRemoteLeaderboard = null

        if (!FirebaseAvailability.isConfigured(context)) return xpBreakdown
        val firebaseUser = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() }
            ?: return xpBreakdown

        runCatching {
            val latest = localRepo.getPlayerStats(uid) ?: return xpBreakdown
            val cloudUid = firebaseUser.uid
            writeCloudStats(FirebaseFirestore.getInstance(), cloudUid, latest)
        }.onFailure { error ->
            AppErrorHandler.reportUnexpected(context, "save_player_progress", error)
            _notices.tryEmit("Match saved on this device. Cloud stats will sync when available.")
        }
        runCatching {
            LocalStorage(context).getMatchHistory()
                .firstOrNull { it.ownerUid == firebaseUser.uid && it.id == finalState.matchId }
                ?.let { uploadMatchHistory(firebaseUser.uid, it) }
        }.onFailure { error ->
            AppErrorHandler.reportUnexpected(context, "save_match_history", error)
            _notices.tryEmit("Match history saved on this device. Cloud sync is pending.")
        }
        return xpBreakdown
    }

    override suspend fun syncDisplayName(uid: String, displayName: String) {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) return

        localRepo.syncDisplayName(uid, cleanName)
        cachedRemoteLeaderboard = cachedRemoteLeaderboard?.map { entry ->
            if (entry.uid == uid) entry.copy(displayName = cleanName) else entry
        }

        if (!FirebaseAvailability.isConfigured(context)) return
        val cloudUid = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() }
            ?.uid ?: return

        runCatching {
            val firestore = FirebaseFirestore.getInstance()
            firestore.collection("users").document(cloudUid).collection("profile").document("main").set(mapOf(
                "schemaVersion" to PROFILE_SCHEMA_VERSION,
                "uid" to cloudUid,
                "displayName" to cleanName,
                "updatedAtMs" to System.currentTimeMillis()
            ), SetOptions.merge()).await()
            syncAccountProgress(cloudUid)
            cachedRemoteLeaderboard = null
        }.onFailure { error ->
            AppErrorHandler.reportUnexpected(context, "sync_display_name", error)
            _notices.tryEmit("Name saved on this device. Cloud sync is pending.")
        }
    }

    override suspend fun mergeGuestProgress(guestUid: String, accountUid: String, displayName: String) {
        if (guestUid == accountUid) return
        val accountUser = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() && it.uid == accountUid }
        val remote = if (accountUser != null && FirebaseAvailability.isConfigured(context)) {
            runCatching {
                val firestore = FirebaseFirestore.getInstance()
                val progress = firestore.collection("users").document(accountUid)
                    .collection("progress").document("state").get().await()
                (if (progress.exists()) progress else firestore.collection("leaderboard")
                    .document(accountUid).get().await()).toPlayerStats(accountUid)
            }.onFailure { error ->
                AppErrorHandler.reportUnexpected(context, "load_account_progress_for_link", error)
                _notices.tryEmit("Account progress could not be loaded. Saved progress will sync when available.")
            }.getOrNull()
        } else null
        val local = localRepo.getPlayerStats(accountUid)
        val accountBase = when {
            local != null && remote != null -> mergeMirroredStats(local, remote, accountUid, displayName)
            local != null -> local.copy(uid = accountUid, displayName = displayName.ifBlank { local.displayName })
            remote != null -> remote.copy(uid = accountUid, displayName = displayName.ifBlank { remote.displayName })
            else -> null
        }
        if (accountBase != null) localRepo.savePlayerStats(accountBase)
        localRepo.mergeGuestProgress(guestUid, accountUid, displayName)
        localRepo.claimGuestMatchHistory(guestUid, accountUid)
        if (accountUser != null) {
            runCatching {
                val historyRef = FirebaseFirestore.getInstance().collection("users")
                    .document(accountUid).collection("matchHistory")
                localRepo.observeMatchHistory().first()
                    .filter { it.ownerUid == accountUid }
                    .forEach { historyRef.document(it.id).set(it.toCloudMap()).await() }
                pruneCloudMatchHistory(historyRef)
            }.onFailure { error ->
                AppErrorHandler.reportUnexpected(context, "link_guest_history", error)
                _notices.tryEmit("Guest history is on this device. Cloud sync is pending.")
            }
        }
        syncAccountProgress(accountUid)
        cachedRemoteLeaderboard = null
    }

    override suspend fun syncAccountProgress(uid: String) {
        if (!FirebaseAvailability.isConfigured(context)) return
        val user = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() && it.uid == uid } ?: return
        val latest = localRepo.getPlayerStats(uid) ?: return
        runCatching {
            val firestore = FirebaseFirestore.getInstance()
            val document = firestore.collection("users").document(user.uid)
                .collection("progress").document("state")
            val progress = document.get().await()
            val remote = progress.toPlayerStats(uid) ?: if (!progress.exists()) {
                firestore.collection("leaderboard").document(user.uid).get().await().toPlayerStats(uid)
            } else null
            val merged = remote?.let { mergeMirroredStats(latest, it, uid, user.displayName.orEmpty()) } ?: latest
            localRepo.savePlayerStats(merged)
            writeCloudStats(firestore, user.uid, merged)
        }.onFailure { error ->
            AppErrorHandler.reportUnexpected(context, "sync_account_progress", error)
            _notices.tryEmit("Progress is saved on this device. Cloud sync is pending.")
        }
        cachedRemoteLeaderboard = null
    }

    override suspend fun grantAccountLinkReward(uid: String, displayName: String, avatar: String): Boolean {
        val user = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() && it.uid == uid } ?: return false
        val granted = localRepo.grantAccountLinkReward(uid, displayName.ifBlank { user.displayName.orEmpty() }, avatar)
        if (granted) syncAccountProgress(uid)
        cachedRemoteLeaderboard = null
        return granted
    }

    override suspend fun deleteUserData(uid: String) {
        if (FirebaseAvailability.isConfigured(context) && !uid.startsWith("local_")) {
            val firestore = FirebaseFirestore.getInstance()
            val deviceDocs = firestore.collection("users").document(uid)
                .collection("devices").get().await().documents
            val historyDocs = firestore.collection("users").document(uid)
                .collection("matchHistory").get().await().documents
            firestore.batch().apply {
                delete(firestore.collection("leaderboard").document(uid))
                delete(firestore.collection("users").document(uid))
                delete(firestore.collection("users").document(uid).collection("progress").document("state"))
                delete(firestore.collection("users").document(uid).collection("profile").document("main"))
                deviceDocs.forEach { delete(it.reference) }
                historyDocs.forEach { delete(it.reference) }
            }.commit().await()
        }
        localRepo.deleteUserData(uid)
        cachedRemoteLeaderboard = null
    }

    override suspend fun getLeaderboard(currentUid: String?): List<LeaderboardEntry> {
        if (!FirebaseAvailability.isConfigured(context)) {
            return localRepo.getLeaderboard(currentUid)
        }

        val now = System.currentTimeMillis()
        val queryLimit = remoteConfig.leaderboardQueryLimit
        val cached = cachedRemoteLeaderboard
        if (cached != null && cachedLeaderboardQueryLimit == queryLimit &&
            now - lastFetchEpochMs < remoteConfig.leaderboardCacheMs) {
            FirebaseAnalyticsEvents.log(context, "leaderboard_cache_hit") {
                putInt("returned_count", cached.size)
            }
            return (cached.map { it.copy(isCurrentUser = it.uid == currentUid) } + LocalStatsRepository.defaultAiBotEntries())
                .distinctBy { it.uid }
                .sortedByDescending { it.totalPoints }
        }

        val queryStartedAtMs = SystemClock.elapsedRealtime()
        val remoteResult = runCatching {
            val snapshot = FirebaseFirestore.getInstance()
                .collection("leaderboard")
                .orderBy("totalPoints", Query.Direction.DESCENDING)
                .limit(queryLimit.toLong())
                .get()
                .await()

            FirebaseAnalyticsEvents.log(context, "leaderboard_query_loaded") {
                putLong("query_duration_ms", SystemClock.elapsedRealtime() - queryStartedAtMs)
                putInt("returned_count", snapshot.size())
                putBoolean("limit_reached", snapshot.size() == queryLimit)
                putBoolean("from_cache", snapshot.metadata.isFromCache)
            }

            snapshot.documents.mapNotNull { doc ->
                val uid = doc.getString("uid") ?: doc.id
                val name = doc.getString("displayName") ?: "Player"
                LeaderboardEntry(
                    uid = uid,
                    displayName = name,
                    totalPoints = (doc.getLong("totalPoints") ?: 0L).toInt(),
                    gamesWon = (doc.getLong("gamesWon") ?: 0L).toInt(),
                    gamesPlayed = (doc.getLong("gamesPlayed") ?: 0L).toInt(),
                    bidAccuracyPercent = (doc.getLong("bidAccuracyPercent") ?: 0L).toInt(),
                    bestMatchScore = (doc.getLong("bestMatchScore") ?: 0L).toInt(),
                    roundsPlayed = (doc.getLong("roundsPlayed") ?: 0L).toInt(),
                    exactBidsHit = (doc.getLong("exactBidsHit") ?: 0L).toInt(),
                    experiencePoints = (doc.getLong("experiencePoints") ?: 0L).toInt(),
                    isCurrentUser = uid == currentUid,
                    countryCode = doc.getString("countryCode").orEmpty()
                )
            }
        }.onFailure { error ->
            AppErrorHandler.reportUnexpected(context, "load_leaderboard", error)
            _notices.tryEmit("Leaderboard unavailable. Showing saved results; tap Refresh to retry.")
            FirebaseAnalyticsEvents.log(context, "leaderboard_query_failed") {
                putLong("query_duration_ms", SystemClock.elapsedRealtime() - queryStartedAtMs)
                putString("error_type", error.javaClass.simpleName.take(40))
            }
        }.getOrNull()

        return if (!remoteResult.isNullOrEmpty()) {
            cachedRemoteLeaderboard = remoteResult
            cachedLeaderboardQueryLimit = queryLimit
            lastFetchEpochMs = now
            (remoteResult + LocalStatsRepository.defaultAiBotEntries())
                .distinctBy { it.uid }
                .sortedByDescending { it.totalPoints }
        } else {
            localRepo.getLeaderboard(currentUid)
        }
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toCoinTransactions(): Map<String, Int> =
        (get("coinTransactions") as? Map<*, *>)
            ?.mapNotNull { (id, amount) ->
                if (id is String && amount is Number) id to amount.toInt() else null
            }
            ?.toMap()
            .orEmpty()

    private fun com.google.firebase.firestore.DocumentSnapshot.toPlayerStats(uid: String): PlayerStats? {
        if (!exists()) return null
        val schemaVersion = getLong("schemaVersion") ?: LEGACY_PROGRESS_SCHEMA_VERSION
        when (schemaVersion) {
            LEGACY_PROGRESS_SCHEMA_VERSION -> Unit // Old leaderboard documents have no schemaVersion; missing fields use v0 defaults below.
            PROGRESS_SCHEMA_VERSION.toLong() -> Unit
            else -> error("Unsupported player progress version: $schemaVersion")
        }
        return PlayerStats(
            uid = uid,
            displayName = getString("displayName") ?: "Player",
            gamesPlayed = (getLong("gamesPlayed") ?: 0L).toInt(),
            gamesWon = (getLong("gamesWon") ?: 0L).toInt(),
            roundsPlayed = (getLong("roundsPlayed") ?: 0L).toInt(),
            exactBidsHit = (getLong("exactBidsHit") ?: 0L).toInt(),
            zeroBidsHit = (getLong("zeroBidsHit") ?: 0L).toInt(),
            totalPoints = (getLong("totalPoints") ?: 0L).toInt(),
            bestMatchScore = (getLong("bestMatchScore") ?: 0L).toInt(),
            experiencePoints = (getLong("experiencePoints") ?: 0L).toInt(),
            currentWinStreak = (getLong("currentWinStreak") ?: 0L).toInt(),
            bestWinStreak = (getLong("bestWinStreak") ?: 0L).toInt(),
            currentDailyStreak = (getLong("currentDailyStreak") ?: 0L).toInt(),
            bestDailyStreak = (getLong("bestDailyStreak") ?: 0L).toInt(),
            lastPlayedEpochDay = getLong("lastPlayedEpochDay") ?: -1L,
            lastUpdatedEpochMs = getLong("lastUpdatedEpochMs") ?: 0L,
            coinTransactions = toCoinTransactions(),
            dailyCoinQuestEpochDay = getLong("dailyCoinQuestEpochDay") ?: -1L,
            completedLessons = (get("completedLessons") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet(),
            unlockedAvatars = (get("unlockedAvatars") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("🦁"),
            unlockedCardBacks = (get("unlockedCardBacks") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("CLASSIC", "EMERALD", "GOLD", "ONYX"),
            unlockedTableThemes = (get("unlockedTableThemes") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("SATIN_OAK", "ROYAL_EMERALD"),
            exactBidQuestCompleted = getBoolean("exactBidQuestCompleted") ?: false
        )
    }

    private suspend fun writeCloudStats(
        firestore: FirebaseFirestore,
        uid: String,
        stats: PlayerStats
    ) {
        firestore.collection("users").document(uid).collection("progress").document("state")
            .set(stats.toCloudMap(uid), SetOptions.merge()).await()
        firestore.collection("leaderboard").document(uid)
            .set(stats.toLeaderboardMap(uid)).await()
    }

    private suspend fun uploadMatchHistory(uid: String, entry: MatchHistoryEntry) {
        val historyRef = FirebaseFirestore.getInstance().collection("users")
            .document(uid).collection("matchHistory")
        historyRef.document(entry.id).set(entry.toCloudMap()).await()
        pruneCloudMatchHistory(historyRef)
    }

    private suspend fun pruneCloudMatchHistory(historyRef: com.google.firebase.firestore.CollectionReference) {
        while (true) {
            val recent = historyRef.orderBy("playedAtEpochMs", Query.Direction.DESCENDING)
                .limit((MATCH_HISTORY_LIMIT * 2).toLong()).get().await().documents
            if (recent.size <= MATCH_HISTORY_LIMIT) return
            recent.drop(MATCH_HISTORY_LIMIT).forEach { it.reference.delete().await() }
        }
    }

    private fun MatchHistoryEntry.toCloudMap(): Map<String, Any> = mapOf(
        "schemaVersion" to 1,
        "ownerUid" to ownerUid,
        "mode" to mode.name,
        "roundsPlayed" to roundsPlayed,
        "finalScore" to finalScore,
        "rankPosition" to rankPosition,
        "exactBidsInMatch" to exactBidsInMatch,
        "playedAtEpochMs" to playedAtEpochMs
    )

    private fun com.google.firebase.firestore.DocumentSnapshot.toMatchHistoryEntry(uid: String): MatchHistoryEntry? {
        return runCatching {
            if (getString("ownerUid") != uid || getLong("schemaVersion") != 1L) return@runCatching null
            MatchHistoryEntry(
                id = id,
                ownerUid = uid,
                mode = com.r2vstudios.trump.domain.model.GameMode.valueOf(getString("mode") ?: return@runCatching null),
                roundsPlayed = (getLong("roundsPlayed") ?: return@runCatching null).toInt(),
                finalScore = (getLong("finalScore") ?: return@runCatching null).toInt(),
                rankPosition = (getLong("rankPosition") ?: return@runCatching null).toInt(),
                exactBidsInMatch = (getLong("exactBidsInMatch") ?: return@runCatching null).toInt(),
                playedAtEpochMs = getLong("playedAtEpochMs") ?: return@runCatching null
            )
        }.getOrNull()
    }

    private fun PlayerStats.toLeaderboardMap(uid: String): Map<String, Any> = mapOf(
        "uid" to uid,
        "displayName" to displayName,
        "gamesPlayed" to gamesPlayed,
        "gamesWon" to gamesWon,
        "roundsPlayed" to roundsPlayed,
        "exactBidsHit" to exactBidsHit,
        "zeroBidsHit" to zeroBidsHit,
        "totalPoints" to totalPoints,
        "bestMatchScore" to bestMatchScore,
        "bidAccuracyPercent" to bidAccuracyPercent,
        "experiencePoints" to experiencePoints,
        "countryCode" to leaderboardCountryCode(),
        "lastUpdatedEpochMs" to lastUpdatedEpochMs
    )

    private fun PlayerStats.toCloudMap(uid: String): Map<String, Any> = mapOf(
        "schemaVersion" to PROGRESS_SCHEMA_VERSION,
        "uid" to uid,
        "displayName" to displayName,
        "gamesPlayed" to gamesPlayed,
        "gamesWon" to gamesWon,
        "roundsPlayed" to roundsPlayed,
        "exactBidsHit" to exactBidsHit,
        "zeroBidsHit" to zeroBidsHit,
        "totalPoints" to totalPoints,
        "bestMatchScore" to bestMatchScore,
        "bidAccuracyPercent" to bidAccuracyPercent,
        "experiencePoints" to experiencePoints,
        "countryCode" to leaderboardCountryCode(),
        "coinTransactions" to coinTransactions,
        "dailyCoinQuestEpochDay" to dailyCoinQuestEpochDay,
        "currentWinStreak" to currentWinStreak,
        "bestWinStreak" to bestWinStreak,
        "currentDailyStreak" to currentDailyStreak,
        "bestDailyStreak" to bestDailyStreak,
        "lastPlayedEpochDay" to lastPlayedEpochDay,
        "lastUpdatedEpochMs" to lastUpdatedEpochMs,
        "completedLessons" to completedLessons.toList(),
        "unlockedAvatars" to unlockedAvatars.toList(),
        "unlockedCardBacks" to unlockedCardBacks.toList(),
        "unlockedTableThemes" to unlockedTableThemes.toList(),
        "exactBidQuestCompleted" to exactBidQuestCompleted
    )

    private fun leaderboardCountryCode(): String {
        val preferences = LocalStorage(context).getAppPreferences()
        return preferences.countryCode.takeIf { preferences.showCountryInOnline }.orEmpty()
    }

    private fun mergeMirroredStats(
        local: PlayerStats,
        remote: PlayerStats,
        uid: String,
        displayName: String
    ): PlayerStats {
        val recent = if (local.lastUpdatedEpochMs >= remote.lastUpdatedEpochMs) local else remote
        return local.copy(
            uid = uid,
            displayName = displayName.ifBlank { recent.displayName },
            gamesPlayed = maxOf(local.gamesPlayed, remote.gamesPlayed),
            gamesWon = maxOf(local.gamesWon, remote.gamesWon),
            roundsPlayed = maxOf(local.roundsPlayed, remote.roundsPlayed),
            exactBidsHit = maxOf(local.exactBidsHit, remote.exactBidsHit),
            zeroBidsHit = maxOf(local.zeroBidsHit, remote.zeroBidsHit),
            totalPoints = maxOf(local.totalPoints, remote.totalPoints),
            bestMatchScore = maxOf(local.bestMatchScore, remote.bestMatchScore),
            experiencePoints = maxOf(local.experiencePoints, remote.experiencePoints),
            coinTransactions = local.coinTransactions + remote.coinTransactions,
            dailyCoinQuestEpochDay = maxOf(local.dailyCoinQuestEpochDay, remote.dailyCoinQuestEpochDay),
            currentWinStreak = recent.currentWinStreak,
            bestWinStreak = maxOf(local.bestWinStreak, remote.bestWinStreak),
            currentDailyStreak = recent.currentDailyStreak,
            bestDailyStreak = maxOf(local.bestDailyStreak, remote.bestDailyStreak),
            lastPlayedEpochDay = maxOf(local.lastPlayedEpochDay, remote.lastPlayedEpochDay),
            lastUpdatedEpochMs = maxOf(local.lastUpdatedEpochMs, remote.lastUpdatedEpochMs),
            completedLessons = local.completedLessons + remote.completedLessons,
            unlockedAvatars = local.unlockedAvatars + remote.unlockedAvatars,
            unlockedCardBacks = local.unlockedCardBacks + remote.unlockedCardBacks,
            unlockedTableThemes = local.unlockedTableThemes + remote.unlockedTableThemes,
            exactBidQuestCompleted = local.exactBidQuestCompleted || remote.exactBidQuestCompleted
        )
    }

    private companion object {
        const val MATCH_HISTORY_LIMIT = 50
        const val LEGACY_PROGRESS_SCHEMA_VERSION = 0L
        const val PROGRESS_SCHEMA_VERSION = 1
        const val PROFILE_SCHEMA_VERSION = 1
    }

    private fun FirebaseUser.isAccountBacked(): Boolean =
        !isAnonymous || providerData.any { it.providerId.isNotBlank() && it.providerId != "firebase" }
}
