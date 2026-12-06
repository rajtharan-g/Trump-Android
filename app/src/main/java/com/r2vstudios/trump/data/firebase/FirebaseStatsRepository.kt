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
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

class FirebaseStatsRepository(
    private val context: Context,
    private val storage: LocalStorage,
    private val localRepo: LocalStatsRepository
) : StatsRepository {

    private var cachedRemoteLeaderboard: List<LeaderboardEntry>? = null
    private var lastFetchEpochMs: Long = 0L

    override fun observeLocalStats(uid: String): Flow<PlayerStats> =
        localRepo.observeLocalStats(uid)

    override fun observeMatchHistory(): Flow<List<MatchHistoryEntry>> =
        localRepo.observeMatchHistory()

    override suspend fun recordCompletedMatch(
        uid: String,
        displayName: String,
        finalState: MatchState,
        localPlayerId: String
    ) {
        localRepo.recordCompletedMatch(uid, displayName, finalState, localPlayerId)
        cachedRemoteLeaderboard = null

        if (!FirebaseAvailability.isConfigured(context)) return
        val firebaseUser = FirebaseAuth.getInstance().currentUser ?: return

        runCatching {
            val latest = storage.getPlayerStats(uid) ?: return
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
                "lastUpdatedEpochMs" to latest.lastUpdatedEpochMs
            )
            FirebaseFirestore.getInstance()
                .collection("leaderboard")
                .document(cloudUid)
                .set(docData, SetOptions.merge())
                .await()
        }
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
