package com.r2vstudios.trump.data.firebase

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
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
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirebaseStatsRepository(
    private val context: Context,
    private val localRepo: LocalStatsRepository
) : StatsRepository {

    private var cachedRemoteLeaderboard: List<LeaderboardEntry>? = null
    private var lastFetchEpochMs: Long = 0L

    override fun observeLocalStats(uid: String): Flow<PlayerStats> = channelFlow {
        val collectorJob = launch {
            localRepo.observeLocalStats(uid).collectLatest { send(it) }
        }
        if (FirebaseAvailability.isConfigured(context)) {
            val cloudUid = FirebaseAuth.getInstance().currentUser
                ?.takeIf { !it.isAnonymous }
                ?.uid
            if (cloudUid != null && cloudUid == uid) {
                runCatching {
                    val doc = FirebaseFirestore.getInstance()
                        .collection("leaderboard")
                        .document(cloudUid)
                        .get()
                        .await()
                    if (doc.exists()) {
                        val remote = PlayerStats(
                            uid = uid,
                            displayName = doc.getString("displayName") ?: "Player",
                            gamesPlayed = (doc.getLong("gamesPlayed") ?: 0L).toInt(),
                            gamesWon = (doc.getLong("gamesWon") ?: 0L).toInt(),
                            roundsPlayed = (doc.getLong("roundsPlayed") ?: 0L).toInt(),
                            exactBidsHit = (doc.getLong("exactBidsHit") ?: 0L).toInt(),
                            zeroBidsHit = (doc.getLong("zeroBidsHit") ?: 0L).toInt(),
                            totalPoints = (doc.getLong("totalPoints") ?: 0L).toInt(),
                            bestMatchScore = (doc.getLong("bestMatchScore") ?: 0L).toInt(),
                            experiencePoints = (doc.getLong("experiencePoints") ?: 0L).toInt(),
                            currentWinStreak = (doc.getLong("currentWinStreak") ?: 0L).toInt(),
                            bestWinStreak = (doc.getLong("bestWinStreak") ?: 0L).toInt(),
                            currentDailyStreak = (doc.getLong("currentDailyStreak") ?: 0L).toInt(),
                            bestDailyStreak = (doc.getLong("bestDailyStreak") ?: 0L).toInt(),
                            lastPlayedEpochDay = doc.getLong("lastPlayedEpochDay") ?: -1L,
                            lastUpdatedEpochMs = doc.getLong("lastUpdatedEpochMs") ?: 0L,
                            coinTransactions = doc.toCoinTransactions(),
                            dailyCoinQuestEpochDay = doc.getLong("dailyCoinQuestEpochDay") ?: -1L,
                            completedLessons = (doc.get("completedLessons") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet(),
                            unlockedAvatars = (doc.get("unlockedAvatars") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("🦁"),
                            unlockedCardBacks = (doc.get("unlockedCardBacks") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("CLASSIC", "EMERALD", "GOLD", "ONYX"),
                            unlockedTableThemes = (doc.get("unlockedTableThemes") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("SATIN_OAK", "ROYAL_EMERALD"),
                            exactBidQuestCompleted = doc.getBoolean("exactBidQuestCompleted") ?: false
                        )
                        val local = localRepo.getPlayerStats(uid)
                        val merged = local?.let {
                            mergeMirroredStats(it, remote, uid, it.displayName)
                        } ?: remote
                        localRepo.savePlayerStats(merged)
                    }
                }
            }
        }
        collectorJob.join()
    }

    override fun observeMatchHistory(): Flow<List<MatchHistoryEntry>> =
        localRepo.observeMatchHistory()

    override suspend fun completeTrickSchoolLesson(uid: String, displayName: String, lessonId: String): Boolean {
        val newlyCompleted = localRepo.completeTrickSchoolLesson(uid, displayName, lessonId)
        if (newlyCompleted && FirebaseAvailability.isConfigured(context)) {
            val cloudUid = FirebaseAuth.getInstance().currentUser
                ?.takeIf { !it.isAnonymous }
                ?.uid
            val latest = localRepo.getPlayerStats(uid)
            if (cloudUid != null && latest != null) runCatching {
                FirebaseFirestore.getInstance().collection("leaderboard").document(cloudUid)
                    .set(mapOf(
                        "completedLessons" to latest.completedLessons.toList(),
                        "unlockedAvatars" to latest.unlockedAvatars.toList(),
                        "unlockedCardBacks" to latest.unlockedCardBacks.toList(),
                        "unlockedTableThemes" to latest.unlockedTableThemes.toList(),
                        "experiencePoints" to latest.experiencePoints,
                        "countryCode" to leaderboardCountryCode(),
                        "coinTransactions" to latest.coinTransactions,
                        "dailyCoinQuestEpochDay" to latest.dailyCoinQuestEpochDay,
                        "lastUpdatedEpochMs" to latest.lastUpdatedEpochMs
                    ), SetOptions.merge()).await()
            }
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
            ?.takeIf { !it.isAnonymous }
            ?: return xpBreakdown

        runCatching {
            val latest = localRepo.getPlayerStats(uid) ?: return xpBreakdown
            val cloudUid = firebaseUser.uid
            val docData = mapOf(
                "uid" to cloudUid,
                "displayName" to latest.displayName,
                "gamesPlayed" to latest.gamesPlayed,
                "gamesWon" to latest.gamesWon,
                "roundsPlayed" to latest.roundsPlayed,
                "exactBidsHit" to latest.exactBidsHit,
                "zeroBidsHit" to latest.zeroBidsHit,
                "totalPoints" to latest.totalPoints,
                "bestMatchScore" to latest.bestMatchScore,
                "bidAccuracyPercent" to latest.bidAccuracyPercent,
                "experiencePoints" to latest.experiencePoints,
                "countryCode" to leaderboardCountryCode(),
                "coinTransactions" to latest.coinTransactions,
                "dailyCoinQuestEpochDay" to latest.dailyCoinQuestEpochDay,
                "currentWinStreak" to latest.currentWinStreak,
                "bestWinStreak" to latest.bestWinStreak,
                "currentDailyStreak" to latest.currentDailyStreak,
                "bestDailyStreak" to latest.bestDailyStreak,
                "lastPlayedEpochDay" to latest.lastPlayedEpochDay,
                "lastUpdatedEpochMs" to latest.lastUpdatedEpochMs,
                "completedLessons" to latest.completedLessons.toList(),
                "unlockedAvatars" to latest.unlockedAvatars.toList(),
                "unlockedCardBacks" to latest.unlockedCardBacks.toList(),
                "unlockedTableThemes" to latest.unlockedTableThemes.toList(),
                "exactBidQuestCompleted" to latest.exactBidQuestCompleted
            )
            FirebaseFirestore.getInstance()
                .collection("leaderboard")
                .document(cloudUid)
                .set(docData, SetOptions.merge())
                .await()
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
            ?.takeIf { !it.isAnonymous }
            ?.uid ?: return

        runCatching {
            val docRef = FirebaseFirestore.getInstance()
                .collection("leaderboard")
                .document(cloudUid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "lastUpdatedEpochMs" to System.currentTimeMillis()
                    )
                ).await()
            }
            cachedRemoteLeaderboard = null
        }
    }

    override suspend fun mergeGuestProgress(guestUid: String, accountUid: String, displayName: String) {
        if (guestUid == accountUid) return
        val accountUser = FirebaseAuth.getInstance().currentUser
            ?.takeIf { !it.isAnonymous && it.uid == accountUid }
        val remote = if (accountUser != null && FirebaseAvailability.isConfigured(context)) {
            runCatching {
                FirebaseFirestore.getInstance().collection("leaderboard").document(accountUid)
                    .get().await().toPlayerStats(accountUid)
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
        syncAccountProgress(accountUid)
        cachedRemoteLeaderboard = null
    }

    override suspend fun syncAccountProgress(uid: String) {
        if (!FirebaseAvailability.isConfigured(context)) return
        val user = FirebaseAuth.getInstance().currentUser
            ?.takeIf { !it.isAnonymous && it.uid == uid } ?: return
        val latest = localRepo.getPlayerStats(uid) ?: return
        runCatching {
            val document = FirebaseFirestore.getInstance().collection("leaderboard").document(user.uid)
            val remote = document.get().await().toPlayerStats(uid)
            val merged = remote?.let { mergeMirroredStats(latest, it, uid, user.displayName.orEmpty()) } ?: latest
            localRepo.savePlayerStats(merged)
            document.set(merged.toCloudMap(user.uid), SetOptions.merge()).await()
        }
        cachedRemoteLeaderboard = null
    }

    override suspend fun grantAccountLinkReward(uid: String, displayName: String, avatar: String): Boolean {
        val user = FirebaseAuth.getInstance().currentUser
            ?.takeIf { !it.isAnonymous && it.uid == uid } ?: return false
        val granted = localRepo.grantAccountLinkReward(uid, displayName.ifBlank { user.displayName.orEmpty() }, avatar)
        if (granted) syncAccountProgress(uid)
        cachedRemoteLeaderboard = null
        return granted
    }

    override suspend fun deleteUserData(uid: String) {
        if (FirebaseAvailability.isConfigured(context) && !uid.startsWith("local_")) {
            val firestore = FirebaseFirestore.getInstance()
            firestore.batch().apply {
                delete(firestore.collection("leaderboard").document(uid))
                delete(firestore.collection("users").document(uid))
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
        val cached = cachedRemoteLeaderboard
        if (cached != null && now - lastFetchEpochMs < CACHE_TTL_MS) {
            return (cached.map { it.copy(isCurrentUser = it.uid == currentUid) } + LocalStatsRepository.defaultAiBotEntries())
                .distinctBy { it.uid }
                .sortedByDescending { it.totalPoints }
        }

        val remoteResult = runCatching {
            val snapshot = FirebaseFirestore.getInstance()
                .collection("leaderboard")
                .orderBy("totalPoints", Query.Direction.DESCENDING)
                .limit(100)
                .get()
                .await()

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
        }.getOrNull()

        return if (!remoteResult.isNullOrEmpty()) {
            cachedRemoteLeaderboard = remoteResult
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

    private fun PlayerStats.toCloudMap(uid: String): Map<String, Any> = mapOf(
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
        const val CACHE_TTL_MS = 60_000L
    }
}
