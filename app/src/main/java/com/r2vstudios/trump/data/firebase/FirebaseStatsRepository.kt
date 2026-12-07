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
    private val storage: LocalStorage,
    private val localRepo: LocalStatsRepository
) : StatsRepository {

    private var cachedRemoteLeaderboard: List<LeaderboardEntry>? = null
    private var lastFetchEpochMs: Long = 0L

    override fun observeLocalStats(uid: String): Flow<PlayerStats> = channelFlow {
        val collectorJob = launch {
            localRepo.observeLocalStats(uid).collectLatest { send(it) }
        }
        if (FirebaseAvailability.isConfigured(context)) {
            val cloudUid = FirebaseAuth.getInstance().currentUser?.uid
            if (cloudUid != null && (cloudUid == uid || uid == "local_guest")) {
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
                            completedLessons = (doc.get("completedLessons") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet(),
                            unlockedAvatars = (doc.get("unlockedAvatars") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("🦁"),
                            unlockedCardBacks = (doc.get("unlockedCardBacks") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("CLASSIC"),
                            unlockedTableThemes = (doc.get("unlockedTableThemes") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: setOf("SATIN_OAK"),
                            exactBidQuestCompleted = doc.getBoolean("exactBidQuestCompleted") ?: false
                        )
                        val local = storage.getPlayerStats(uid)
                        if (local == null || remote.gamesPlayed > local.gamesPlayed) {
                            storage.savePlayerStats(if (local == null) remote else remote.copy(
                                experiencePoints = maxOf(remote.experiencePoints, local.experiencePoints),
                                completedLessons = remote.completedLessons + local.completedLessons,
                                unlockedAvatars = remote.unlockedAvatars + local.unlockedAvatars,
                                unlockedCardBacks = remote.unlockedCardBacks + local.unlockedCardBacks,
                                unlockedTableThemes = remote.unlockedTableThemes + local.unlockedTableThemes,
                                exactBidQuestCompleted = remote.exactBidQuestCompleted || local.exactBidQuestCompleted
                            ))
                            localRepo.notifyStatsUpdated()
                        }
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
            val cloudUid = FirebaseAuth.getInstance().currentUser?.uid
            val latest = storage.getPlayerStats(uid)
            if (cloudUid != null && latest != null) runCatching {
                FirebaseFirestore.getInstance().collection("leaderboard").document(cloudUid)
                    .set(mapOf(
                        "completedLessons" to latest.completedLessons.toList(),
                        "unlockedAvatars" to latest.unlockedAvatars.toList(),
                        "unlockedCardBacks" to latest.unlockedCardBacks.toList(),
                        "unlockedTableThemes" to latest.unlockedTableThemes.toList(),
                        "experiencePoints" to latest.experiencePoints,
                        "lastUpdatedEpochMs" to latest.lastUpdatedEpochMs
                    ), SetOptions.merge()).await()
            }
        }
        return newlyCompleted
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
        val firebaseUser = FirebaseAuth.getInstance().currentUser ?: return xpBreakdown

        runCatching {
            val latest = storage.getPlayerStats(uid) ?: return xpBreakdown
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
        val cloudUid = FirebaseAuth.getInstance().currentUser?.uid ?: return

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

    override suspend fun deleteUserData(uid: String) {
        localRepo.deleteUserData(uid)
        cachedRemoteLeaderboard = null
        if (!FirebaseAvailability.isConfigured(context)) return
        val cloudUid = FirebaseAuth.getInstance().currentUser?.uid ?: uid
        runCatching {
            val firestore = FirebaseFirestore.getInstance()
            firestore.collection("leaderboard").document(cloudUid).delete().await()
            firestore.collection("users").document(cloudUid).delete().await()
        }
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
                    isCurrentUser = uid == currentUid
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

    private companion object {
        const val CACHE_TTL_MS = 60_000L
    }
}
