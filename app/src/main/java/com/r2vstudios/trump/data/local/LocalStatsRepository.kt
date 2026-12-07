package com.r2vstudios.trump.data.local

import com.r2vstudios.trump.domain.model.LeaderboardEntry
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.XpCalculator
import com.r2vstudios.trump.domain.repository.StatsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

class LocalStatsRepository(
    private val storage: LocalStorage
) : StatsRepository {

    private val statsRefresh = MutableStateFlow(0)
    private val historyFlow = MutableStateFlow(storage.getMatchHistory())

    fun notifyStatsUpdated() {
        statsRefresh.value++
    }

    override fun observeLocalStats(uid: String): Flow<PlayerStats> {
        return statsRefresh.map {
            storage.getPlayerStats(uid) ?: PlayerStats(uid = uid, displayName = "Player 1")
        }
    }

    override fun observeMatchHistory(): Flow<List<MatchHistoryEntry>> = historyFlow

    override suspend fun recordCompletedMatch(
        uid: String,
        displayName: String,
        finalState: MatchState,
        localPlayerId: String
    ): MatchXpBreakdown {
        val sortedStandings = finalState.players
            .sortedByDescending { finalState.scores[it.id] ?: 0 }
        val rankPosition = (sortedStandings.indexOfFirst { it.id == localPlayerId } + 1).coerceAtLeast(1)
        val myScore = finalState.scores[localPlayerId] ?: 0
        val wonMatch = rankPosition == 1

        var exactHits = 0
        var zeroHits = 0
        finalState.roundHistory.forEach { summary ->
            val myResult = summary.results.firstOrNull { it.playerId == localPlayerId }
            if (myResult != null && myResult.isExactHit) {
                exactHits++
                if (myResult.bid == 0) zeroHits++
            }
        }

        val current = storage.getPlayerStats(uid) ?: PlayerStats(uid = uid, displayName = displayName)
        val todayEpochDay = LocalDate.now().toEpochDay()
        val xpBreakdown = XpCalculator.calculateForMatch(
            wonMatch = wonMatch,
            exactHits = exactHits,
            roundsPlayed = finalState.roundHistory.size,
            previousDailyStreak = current.currentDailyStreak,
            lastPlayedEpochDay = current.lastPlayedEpochDay,
            todayEpochDay = todayEpochDay
        )
        val newWinStreak = if (wonMatch) current.currentWinStreak + 1 else 0
        val updated = current.copy(
            displayName = displayName,
            gamesPlayed = current.gamesPlayed + 1,
            gamesWon = current.gamesWon + if (wonMatch) 1 else 0,
            roundsPlayed = current.roundsPlayed + finalState.roundHistory.size,
            exactBidsHit = current.exactBidsHit + exactHits,
            zeroBidsHit = current.zeroBidsHit + zeroHits,
            totalPoints = current.totalPoints + myScore,
            bestMatchScore = maxOf(current.bestMatchScore, myScore),
            experiencePoints = current.experiencePoints + xpBreakdown.totalXp,
            currentWinStreak = newWinStreak,
            bestWinStreak = maxOf(current.bestWinStreak, newWinStreak),
            currentDailyStreak = xpBreakdown.dailyStreakDays,
            bestDailyStreak = maxOf(current.bestDailyStreak, xpBreakdown.dailyStreakDays),
            lastPlayedEpochDay = todayEpochDay,
            lastUpdatedEpochMs = System.currentTimeMillis()
        )
        storage.savePlayerStats(updated)
        statsRefresh.value++

        val newEntry = MatchHistoryEntry(
            id = UUID.randomUUID().toString(),
            mode = finalState.config.mode,
            roundsPlayed = finalState.roundHistory.size,
            finalScore = myScore,
            rankPosition = rankPosition,
            exactBidsInMatch = exactHits,
            playedAtEpochMs = System.currentTimeMillis()
        )
        val updatedHistory = listOf(newEntry) + storage.getMatchHistory()
        storage.saveMatchHistory(updatedHistory)
        historyFlow.value = updatedHistory.take(50)
        return xpBreakdown
    }

    override suspend fun syncDisplayName(uid: String, displayName: String) {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) return
        val existing = storage.getPlayerStats(uid) ?: return
        if (existing.displayName == cleanName) return
        storage.savePlayerStats(
            existing.copy(
                displayName = cleanName,
                lastUpdatedEpochMs = System.currentTimeMillis()
            )
        )
        statsRefresh.value++
    }

    override suspend fun deleteUserData(uid: String) {
        storage.clearPlayerStats(uid)
        storage.clearMatchHistory()
        historyFlow.value = emptyList()
        statsRefresh.value++
    }

    override suspend fun getLeaderboard(currentUid: String?): List<LeaderboardEntry> {
        val localEntries = storage.getAllLocalStats().map { stats ->
            LeaderboardEntry(
                uid = stats.uid,
                displayName = stats.displayName,
                totalPoints = stats.totalPoints,
                gamesWon = stats.gamesWon,
                gamesPlayed = stats.gamesPlayed,
                bidAccuracyPercent = stats.bidAccuracyPercent,
                bestMatchScore = stats.bestMatchScore,
                roundsPlayed = stats.roundsPlayed,
                exactBidsHit = stats.exactBidsHit,
                experiencePoints = stats.experiencePoints,
                isCurrentUser = stats.uid == currentUid
            )
        }

        val botBenchmarks = defaultAiBotEntries()

        return (localEntries + botBenchmarks)
            .distinctBy { it.uid }
            .sortedByDescending { it.totalPoints }
    }

    companion object {
        fun defaultAiBotEntries(): List<LeaderboardEntry> = listOf(
            LeaderboardEntry("bot_nova", "Nova", 148, 12, 22, 68, 34, roundsPlayed = 66, exactBidsHit = 45, experiencePoints = 360, isBot = true),
            LeaderboardEntry("bot_vikram", "Vikram", 112, 8, 18, 61, 28, roundsPlayed = 54, exactBidsHit = 33, experiencePoints = 260, isBot = true),
            LeaderboardEntry("bot_aria", "Aria", 76, 5, 14, 55, 22, roundsPlayed = 42, exactBidsHit = 23, experiencePoints = 180, isBot = true),
            LeaderboardEntry("bot_kai", "Kai", 54, 4, 12, 50, 18, roundsPlayed = 36, exactBidsHit = 18, experiencePoints = 130, isBot = true)
        )
    }
}
