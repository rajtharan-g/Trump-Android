package com.r2vstudios.trump.data.firebase

import android.content.Context
import android.os.SystemClock
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.r2vstudios.trump.data.local.LocalStatsRepository
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.domain.model.MATCH_HISTORY_LIMIT
import com.r2vstudios.trump.domain.model.LeaderboardEntry
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.domain.model.CoinShopCatalog
import com.r2vstudios.trump.domain.model.DailyQuestLoadState
import com.r2vstudios.trump.domain.model.mergeAvatarXp
import com.r2vstudios.trump.domain.model.withEarnedAvatarUnlocks
import com.r2vstudios.trump.domain.model.mergeBadgeUnlockTimes
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirebaseStatsRepository(
    private val context: Context,
    private val localStorage: LocalStorage,
    private val localRepo: LocalStatsRepository,
    private val remoteConfig: RemoteConfigManager,
    private val storeCatalog: FirebaseStoreCatalogRepository,
    private val avatarCatalog: FirebaseAvatarCatalogRepository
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
        val cloudUser = if (FirebaseAvailability.isConfigured(context)) {
            FirebaseAuth.getInstance().currentUser?.takeIf { it.isAccountBacked() && it.uid == uid }
        } else null
        if (cloudUser != null) {
            val firestore = FirebaseFirestore.getInstance()
            val progressRef = firestore.collection("users").document(uid)
                .collection("progress").document("state")
            runCatching {
                callbackFlow {
                    val listener = progressRef.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                        if (error != null) close(error)
                        if (snapshot != null && !snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                            trySend(snapshot)
                        }
                    }
                    awaitClose { listener.remove() }
                }.collect { progress ->
                    val doc = if (progress.exists()) progress else firestore
                        .collection("leaderboard").document(uid).get().await()
                    val remote = doc.toPlayerStats(uid)
                    val merged = if (remote != null) {
                        localRepo.mergePlayerStats(remote) { local, cloud ->
                            mergeMirroredStats(local, cloud, uid, local.displayName)
                        }
                    } else localRepo.getPlayerStats(uid)
                    if (merged != null && (!progress.exists() || remote == null ||
                            merged.lastUpdatedEpochMs > remote.lastUpdatedEpochMs ||
                            merged.experiencePoints > remote.experiencePoints ||
                            merged.avatarXpAwards != remote.avatarXpAwards ||
                            !remote.unlockedAvatars.containsAll(merged.unlockedAvatars))) {
                        runCatching { writeCloudStats(firestore, uid, merged) }
                            .onFailure {
                                if (it is CancellationException) throw it
                                AppErrorHandler.reportUnexpected(context, "sync_player_progress", it)
                            }
                    }
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                AppErrorHandler.reportUnexpected(context, "load_player_progress", error)
                _notices.tryEmit("Showing saved progress. Cloud sync is unavailable right now.")
            }
        }
        collectorJob.join()
    }

    override fun observeMatchHistory(): Flow<List<MatchHistoryEntry>> = channelFlow {
        val accountUid = FirebaseAuth.getInstance().currentUser?.uid
            ?: localStorage.getCurrentProfile()?.uid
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
                if (error is CancellationException) throw error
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

    override suspend fun purchaseCosmetic(uid: String, displayName: String, item: CoinShopItem): Boolean {
        if (!FirebaseAvailability.isConfigured(context)) return false
        val account = FirebaseAuth.getInstance().currentUser
        if (uid != (account?.uid ?: "local_guest")) return false
        val currentItem = runCatching { storeCatalog.currentItemForPurchase(item) }
            .onFailure {
                if (it is CancellationException) throw it
                AppErrorHandler.reportUnexpected(context, "verify_store_item", it)
            }
            .getOrNull() ?: return false
        if (FirebaseAuth.getInstance().currentUser?.uid != account?.uid) return false
        if (account == null || !account.isAccountBacked()) {
            return localRepo.purchaseCosmetic(uid, displayName, currentItem)
        }

        return runCatching {
            val firestore = FirebaseFirestore.getInstance()
            val progress = firestore.collection("users").document(uid).collection("progress").document("state")
            val leaderboard = firestore.collection("leaderboard").document(uid)
            val offer = firestore.collection("storeItems").document(currentItem.id)
            val local = localRepo.getPlayerStats(uid) ?: PlayerStats(uid, displayName)
            val purchased = firestore.runTransaction { transaction ->
                val listing = transaction.get(offer)
                if (listing.getBoolean("enabled") != true || listing.getLong("schemaVersion") != 1L ||
                    listing.getLong("price") != currentItem.price.toLong() ||
                    listing.getString("key") != currentItem.key ||
                    listing.getString("kind") != currentItem.kind.name) return@runTransaction null
                val savedProgress = transaction.get(progress)
                val cloud = if (savedProgress.exists()) savedProgress.toPlayerStats(uid) else {
                    transaction.get(leaderboard).toPlayerStats(uid)
                }
                val latest = (cloud?.let { mergeMirroredStats(local, it, uid, displayName) } ?: local)
                    .withEarnedAvatarUnlocks(avatarCatalog.catalog.value)
                val updated = CoinShopCatalog.purchase(currentItem, latest, displayName, System.currentTimeMillis())
                    ?: return@runTransaction null
                transaction.set(progress, updated.toCloudMap(uid), SetOptions.merge())
                transaction.set(leaderboard, updated.toLeaderboardMap(uid))
                updated
            }.await() ?: return false
            localRepo.mergePlayerStats(purchased) { device, cloud ->
                mergeMirroredStats(device, cloud, uid, device.displayName)
            }
            true
        }.onFailure {
            if (it is CancellationException) throw it
            AppErrorHandler.reportUnexpected(context, "purchase_cosmetic", it)
        }.getOrDefault(false)
    }

    override suspend fun recordCompletedMatch(
        uid: String,
        displayName: String,
        finalState: MatchState,
        localPlayerId: String
    ): MatchXpBreakdown {
        val dailyQuest = (remoteConfig.dailyQuestState.value as? DailyQuestLoadState.Available)?.quest
        val xpBreakdown = localRepo.recordCompletedMatch(
            uid = uid,
            displayName = displayName,
            finalState = finalState,
            localPlayerId = localPlayerId,
            dailyQuest = dailyQuest
        )
        lastFetchEpochMs = 0L

        if (!FirebaseAvailability.isConfigured(context)) return xpBreakdown
        val firebaseUser = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() && it.uid == uid }
            ?: return xpBreakdown

        if (finalState.config.mode == com.r2vstudios.trump.domain.model.GameMode.ONLINE_MULTIPLAYER) {
            runCatching { FriendsRepository(uid).recordRecent(finalState) }.onFailure { error ->
                if (error is CancellationException) throw error
                AppErrorHandler.reportUnexpected(context, "record_recent_players", error)
            }
        }
        runCatching {
            val latest = localRepo.getPlayerStats(uid) ?: return xpBreakdown
            val cloudUid = firebaseUser.uid
            writeCloudStats(FirebaseFirestore.getInstance(), cloudUid, latest)
        }.onFailure { error ->
            if (error is CancellationException) throw error
            AppErrorHandler.reportUnexpected(context, "save_player_progress", error)
            _notices.tryEmit("Match saved on this device. Cloud stats will sync when available.")
        }
        runCatching {
            localStorage.getMatchHistory()
                .firstOrNull { it.ownerUid == firebaseUser.uid && it.id == finalState.matchId }
                ?.let { uploadMatchHistory(firebaseUser.uid, it) }
        }.onFailure { error ->
            if (error is CancellationException) throw error
            AppErrorHandler.reportUnexpected(context, "save_match_history", error)
            _notices.tryEmit("Match history saved on this device. Cloud sync is pending.")
        }
        return xpBreakdown
    }

    override suspend fun recordRoundPoints(
        uid: String,
        displayName: String,
        matchId: String,
        roundNumber: Int,
        points: Int
    ) {
        localRepo.recordRoundPoints(uid, displayName, matchId, roundNumber, points)
        lastFetchEpochMs = 0L
        if (!FirebaseAvailability.isConfigured(context)) return
        val account = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() && it.uid == uid }
            ?: return
        runCatching {
            val latest = localRepo.getPlayerStats(uid) ?: return
            writeCloudStats(FirebaseFirestore.getInstance(), account.uid, latest)
        }.onFailure { error ->
            if (error is CancellationException) throw error
            AppErrorHandler.reportUnexpected(context, "save_round_points", error)
            _notices.tryEmit("Round points saved on this device. Cloud sync will retry when available.")
        }
    }

    override suspend fun syncDisplayName(uid: String, displayName: String) {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) return

        localRepo.syncDisplayName(uid, cleanName)
        lastFetchEpochMs = 0L

        if (!FirebaseAvailability.isConfigured(context)) return
        val cloudUid = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() && it.uid == uid }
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
            lastFetchEpochMs = 0L
        }.onFailure { error ->
            if (error is CancellationException) throw error
            AppErrorHandler.reportUnexpected(context, "sync_display_name", error)
            _notices.tryEmit("Name saved on this device. Cloud sync is pending.")
        }
    }

    override suspend fun syncCountry(uid: String) {
        if (!FirebaseAvailability.isConfigured(context)) return
        FirebaseAuth.getInstance().currentUser?.takeIf { it.isAccountBacked() && it.uid == uid } ?: return
        runCatching {
            val entry = FirebaseFirestore.getInstance().collection("leaderboard").document(uid)
            val saved = entry.get().await()
            val country = leaderboardCountryCode()
            // Players without an entry get one, with the country, after their first match.
            if (saved.exists() && saved.getString("countryCode").orEmpty() != country) {
                entry.update("countryCode", country).await()
            }
        }.onFailure { error ->
            if (error is CancellationException) throw error
            AppErrorHandler.reportUnexpected(context, "sync_country", error)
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
                if (error is CancellationException) throw error
                AppErrorHandler.reportUnexpected(context, "load_account_progress_for_link", error)
                _notices.tryEmit("Account progress could not be loaded. Saved progress will sync when available.")
            }.getOrNull()
        } else null
        if (remote != null) {
            localRepo.mergePlayerStats(remote) { local, cloud ->
                mergeMirroredStats(local, cloud, accountUid, displayName)
            }
        }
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
                if (error is CancellationException) throw error
                AppErrorHandler.reportUnexpected(context, "link_guest_history", error)
                _notices.tryEmit("Guest history is on this device. Cloud sync is pending.")
            }
        }
        syncAccountProgress(accountUid)
        lastFetchEpochMs = 0L
    }

    override suspend fun syncAccountProgress(uid: String) {
        if (!FirebaseAvailability.isConfigured(context)) return
        val user = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() && it.uid == uid } ?: return
        runCatching {
            val firestore = FirebaseFirestore.getInstance()
            val document = firestore.collection("users").document(user.uid)
                .collection("progress").document("state")
            val progress = document.get().await()
            val remote = progress.toPlayerStats(uid) ?: if (!progress.exists()) {
                firestore.collection("leaderboard").document(user.uid).get().await().toPlayerStats(uid)
            } else null
            val merged = if (remote != null) {
                localRepo.mergePlayerStats(remote) { local, cloud ->
                    mergeMirroredStats(local, cloud, uid, user.displayName.orEmpty())
                }
            } else {
                localRepo.getPlayerStats(uid) ?: return
            }
            writeCloudStats(firestore, user.uid, merged)
        }.onFailure { error ->
            if (error is CancellationException) throw error
            AppErrorHandler.reportUnexpected(context, "sync_account_progress", error)
            _notices.tryEmit("Progress is saved on this device. Cloud sync is pending.")
        }
        lastFetchEpochMs = 0L
    }

    override suspend fun grantAccountLinkReward(uid: String, displayName: String, avatar: String): Boolean {
        val user = FirebaseAuth.getInstance().currentUser
            ?.takeIf { it.isAccountBacked() && it.uid == uid } ?: return false
        if (user.providerData.none { it.providerId == "google.com" }) return false
        var granted = false
        avatarCatalog.catalog.value.avatars.filter { it.googleReward }.forEach { definition ->
            if (localRepo.grantAccountLinkReward(uid, displayName.ifBlank { user.displayName.orEmpty() }, definition.icon)) {
                granted = true
            }
        }
        if (granted) syncAccountProgress(uid)
        lastFetchEpochMs = 0L
        return granted
    }

    override suspend fun deleteUserData(uid: String) {
        if (FirebaseAvailability.isConfigured(context) && !uid.startsWith("local_")) {
            if (FirebaseAuth.getInstance().currentUser?.isAccountBacked() == true) {
                FriendsRepository(uid).deleteAccount()
            }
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
        localStorage.clearAvatarSelection(uid)
        lastFetchEpochMs = 0L
        cachedRemoteLeaderboard = null
    }

    override fun observeLeaderboard(currentUid: String?): Flow<List<LeaderboardEntry>?> {
        if (!FirebaseAvailability.isConfigured(context) || FirebaseAuth.getInstance().currentUser == null) {
            return flow { emit(null) }
        }

        val queryLimit = remoteConfig.leaderboardQueryLimit
        val query = FirebaseFirestore.getInstance()
            .collection("leaderboard")
            .orderBy("totalPoints", Query.Direction.DESCENDING)
            .limit(queryLimit.toLong())

        return callbackFlow<List<LeaderboardEntry>?> {
            cachedRemoteLeaderboard
                ?.takeIf { cachedLeaderboardQueryLimit == queryLimit }
                ?.let { trySend(it.map { entry -> entry.copy(isCurrentUser = entry.uid == currentUid) }) }

            val registration = query.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    AppErrorHandler.reportUnexpected(context, "observe_leaderboard", error)
                    val saved = cachedRemoteLeaderboard
                        ?.map { entry -> entry.copy(isCurrentUser = entry.uid == currentUid) }
                    trySend(saved)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener

                val entries = snapshot.toLeaderboardEntries()
                if (!snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                    cachedRemoteLeaderboard = entries
                    lastFetchEpochMs = SystemClock.elapsedRealtime()
                    cachedLeaderboardQueryLimit = queryLimit
                }
                trySend(entries.map { it.copy(isCurrentUser = it.uid == currentUid) })
            }
            awaitClose { registration.remove() }
        }
    }

    override suspend fun getLeaderboard(
        currentUid: String?,
        forceRefresh: Boolean
    ): List<LeaderboardEntry>? {
        if (!FirebaseAvailability.isConfigured(context) || FirebaseAuth.getInstance().currentUser == null) {
            return null
        }

        val now = SystemClock.elapsedRealtime()
        val queryLimit = remoteConfig.leaderboardQueryLimit
        val cached = cachedRemoteLeaderboard?.takeIf { cachedLeaderboardQueryLimit == queryLimit }
        if (!forceRefresh && cached != null && lastFetchEpochMs != 0L &&
            now - lastFetchEpochMs < remoteConfig.leaderboardCacheMs
        ) {
            FirebaseAnalyticsEvents.log(context, "leaderboard_cache_hit") {
                putInt("returned_count", cached.size)
            }
            return cached.map { it.copy(isCurrentUser = it.uid == currentUid) }
        }

        val query = FirebaseFirestore.getInstance()
            .collection("leaderboard")
            .orderBy("totalPoints", Query.Direction.DESCENDING)
            .limit(queryLimit.toLong())
        val snapshot = try {
            query.get(Source.SERVER).await()
        } catch (error: FirebaseFirestoreException) {
            AppErrorHandler.reportUnexpected(context, "load_leaderboard", error)
            FirebaseAnalyticsEvents.log(context, "leaderboard_query_failed") {
                putLong("query_duration_ms", SystemClock.elapsedRealtime() - now)
                putString("error_type", error.code.name)
            }

            val saved = if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                error.code == FirebaseFirestoreException.Code.UNAUTHENTICATED
            ) {
                cachedRemoteLeaderboard = null
                lastFetchEpochMs = 0L
                null
            } else {
                cached?.takeIf { it.isNotEmpty() } ?: try {
                    query.get(Source.CACHE).await().toLeaderboardEntries().takeIf { it.isNotEmpty() }
                } catch (_: FirebaseFirestoreException) {
                    null
                }
            }
            if (saved != null) {
                _notices.tryEmit("Showing saved rankings. Tap Refresh to retry.")
            }
            return saved?.map { it.copy(isCurrentUser = it.uid == currentUid) }
        }

        val entries = snapshot.toLeaderboardEntries()
        cachedRemoteLeaderboard = entries
        lastFetchEpochMs = SystemClock.elapsedRealtime()
        cachedLeaderboardQueryLimit = queryLimit
        FirebaseAnalyticsEvents.log(context, "leaderboard_query_loaded") {
            putLong("query_duration_ms", lastFetchEpochMs - now)
            putInt("returned_count", entries.size)
            putBoolean("limit_reached", entries.size == queryLimit)
            putBoolean("from_cache", false)
        }
        return entries.map { it.copy(isCurrentUser = it.uid == currentUid) }
    }

    private fun QuerySnapshot.toLeaderboardEntries(): List<LeaderboardEntry> =
        documents.filterNot { it.metadata.hasPendingWrites() }.map { doc ->
            val uid = doc.get("uid") as? String ?: doc.id
            val name = doc.get("displayName") as? String ?: "Player"
            LeaderboardEntry(
                uid = uid,
                displayName = name,
                totalPoints = (doc.get("totalPoints") as? Number)?.toInt() ?: 0,
                gamesWon = (doc.get("gamesWon") as? Number)?.toInt() ?: 0,
                gamesPlayed = (doc.get("gamesPlayed") as? Number)?.toInt() ?: 0,
                bidAccuracyPercent = (doc.get("bidAccuracyPercent") as? Number)?.toInt() ?: 0,
                bestMatchScore = (doc.get("bestMatchScore") as? Number)?.toInt() ?: 0,
                roundsPlayed = (doc.get("roundsPlayed") as? Number)?.toInt() ?: 0,
                exactBidsHit = (doc.get("exactBidsHit") as? Number)?.toInt() ?: 0,
                experiencePoints = (doc.get("experiencePoints") as? Number)?.toInt() ?: 0,
                countryCode = (doc.get("countryCode") as? String).orEmpty()
            )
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
            roundPointAwards = (get("roundPointAwards") as? Map<*, *>)
                ?.mapNotNull { (key, value) ->
                    if (key is String && value is Number) key to value.toInt() else null
                }
                ?.toMap()
                .orEmpty(),
            bestMatchScore = (getLong("bestMatchScore") ?: 0L).toInt(),
            experiencePoints = (getLong("experiencePoints") ?: 0L).toInt(),
            avatarXpAwards = (get("avatarXpAwards") as? Map<*, *>)?.mapNotNull { (key, value) ->
                val xp = (value as? Number)?.toInt()
                if (key is String && xp != null && xp > 0) key to xp else null
            }?.toMap().orEmpty(),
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
            // Existing documents without ownership fields used the original starter collection.
            unlockedCardBacks = (get("unlockedCardBacks") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("CLASSIC", "EMERALD", "GOLD", "ONYX"),
            unlockedTableThemes = (get("unlockedTableThemes") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("SATIN_OAK", "ROYAL_EMERALD"),
            exactBidQuestCompleted = getBoolean("exactBidQuestCompleted") ?: false,
            badgeUnlockEpochMs = (get("badgeUnlockEpochMs") as? Map<*, *>)
                ?.mapNotNull { (key, value) ->
                    if (key is String && value is Number) key to value.toLong() else null
                }
                ?.toMap()
                .orEmpty()
        )
    }

    private suspend fun writeCloudStats(
        firestore: FirebaseFirestore,
        uid: String,
        stats: PlayerStats
    ) {
        val progress = firestore.collection("users").document(uid).collection("progress").document("state")
        val leaderboard = firestore.collection("leaderboard").document(uid)
        val synced = firestore.runTransaction { transaction ->
            val current = transaction.get(progress).toPlayerStats(uid)
            val merged = (current?.let { mergeMirroredStats(stats, it, uid, stats.displayName) } ?: stats)
                .withEarnedAvatarUnlocks(avatarCatalog.catalog.value)
            if (merged != current) {
                transaction.set(progress, merged.toCloudMap(uid), SetOptions.merge())
                transaction.set(leaderboard, merged.toLeaderboardMap(uid))
            }
            merged
        }.await()
        localRepo.mergePlayerStats(synced) { local, cloud ->
            mergeMirroredStats(local, cloud, uid, local.displayName)
        }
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
        "roundPointAwards" to roundPointAwards,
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
        "avatarXpAwards" to avatarXpAwards,
        "unlockedCardBacks" to unlockedCardBacks.toList(),
        "unlockedTableThemes" to unlockedTableThemes.toList(),
        "exactBidQuestCompleted" to exactBidQuestCompleted,
        "badgeUnlockEpochMs" to badgeUnlockEpochMs
    )

    private fun leaderboardCountryCode(): String {
        val preferences = localStorage.getAppPreferences()
        return preferences.countryCode.takeIf { preferences.showCountryInOnline }.orEmpty()
    }

    private fun mergeMirroredStats(
        local: PlayerStats,
        remote: PlayerStats,
        uid: String,
        displayName: String
    ): PlayerStats {
        val recent = if (local.lastUpdatedEpochMs >= remote.lastUpdatedEpochMs) local else remote
        val roundPointAwards = local.roundPointAwards + remote.roundPointAwards
        val localLegacyPoints = local.totalPoints - local.roundPointAwards.values.sum()
        val remoteLegacyPoints = remote.totalPoints - remote.roundPointAwards.values.sum()
        return local.mergeAvatarXp(remote).copy(
            uid = uid,
            displayName = displayName.ifBlank { recent.displayName },
            gamesPlayed = maxOf(local.gamesPlayed, remote.gamesPlayed),
            gamesWon = maxOf(local.gamesWon, remote.gamesWon),
            roundsPlayed = maxOf(local.roundsPlayed, remote.roundsPlayed),
            exactBidsHit = maxOf(local.exactBidsHit, remote.exactBidsHit),
            zeroBidsHit = maxOf(local.zeroBidsHit, remote.zeroBidsHit),
            totalPoints = maxOf(localLegacyPoints, remoteLegacyPoints) + roundPointAwards.values.sum(),
            roundPointAwards = roundPointAwards,
            bestMatchScore = maxOf(local.bestMatchScore, remote.bestMatchScore),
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
            exactBidQuestCompleted = local.exactBidQuestCompleted || remote.exactBidQuestCompleted,
            badgeUnlockEpochMs = mergeBadgeUnlockTimes(local.badgeUnlockEpochMs, remote.badgeUnlockEpochMs)
        )
    }

    private companion object {
        const val LEGACY_PROGRESS_SCHEMA_VERSION = 0L
        const val PROGRESS_SCHEMA_VERSION = 1
        const val PROFILE_SCHEMA_VERSION = 1
    }

    private fun FirebaseUser.isAccountBacked(): Boolean =
        !isAnonymous || providerData.any { it.providerId.isNotBlank() && it.providerId != "firebase" }
}
