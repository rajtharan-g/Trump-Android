package com.r2vstudios.trump.data.local

import com.r2vstudios.trump.domain.model.BadgeReward
import com.r2vstudios.trump.domain.model.CoinCalculator
import com.r2vstudios.trump.domain.model.CoinShopCatalog
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.LeaderboardEntry
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.XpCalculator
import com.r2vstudios.trump.domain.repository.StatsRepository
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.time.LocalDate

class LocalStatsRepository(
    private val storage: LocalStorage,
    private val database: TrumpDatabase
) : StatsRepository {

    private val dao = database.dao()
    private val migrationMutex = Mutex()

    suspend fun getPlayerStats(uid: String): PlayerStats? {
        ensureLegacyDataMigrated()
        return dao.getPlayerStats(uid)?.payload?.let { runCatching { storage.json.decodeFromString<PlayerStats>(it) }.getOrNull() }
    }

    suspend fun savePlayerStats(stats: PlayerStats) {
        ensureLegacyDataMigrated()
        dao.savePlayerStats(PlayerStatsEntity(stats.uid, storage.json.encodeToString(stats)))
        storage.savePlayerStats(stats)
    }

    override fun observeLocalStats(uid: String): Flow<PlayerStats> {
        return flow {
            ensureLegacyDataMigrated()
            emitAll(dao.observePlayerStats(uid).map { entity ->
                entity?.payload?.let { runCatching { storage.json.decodeFromString<PlayerStats>(it) }.getOrNull() }
                    ?: PlayerStats(uid = uid, displayName = "Player 1")
            })
        }
    }

    override fun observeMatchHistory(): Flow<List<MatchHistoryEntry>> = flow {
        ensureLegacyDataMigrated()
        emitAll(dao.observeMatchHistory().map { entity ->
            entity?.payload?.let { runCatching { storage.json.decodeFromString<List<MatchHistoryEntry>>(it) }.getOrNull() }
                ?: emptyList()
        })
    }

    suspend fun mergeMatchHistory(entries: List<MatchHistoryEntry>) {
        ensureLegacyDataMigrated()
        database.withTransaction {
            val current = readMatchHistory()
            saveMatchHistory((current + entries).distinctBy { it.ownerUid to it.id }
                .sortedByDescending { it.playedAtEpochMs }.take(50))
        }
    }

    suspend fun claimGuestMatchHistory(guestUid: String, accountUid: String) {
        ensureLegacyDataMigrated()
        database.withTransaction {
            val entries = readMatchHistory()
            saveMatchHistory(entries.map { if (it.ownerUid == guestUid) it.copy(ownerUid = accountUid) else it })
        }
    }

    private suspend fun readMatchHistory(): List<MatchHistoryEntry> =
        dao.getMatchHistory()?.payload?.let {
            runCatching { storage.json.decodeFromString<List<MatchHistoryEntry>>(it) }.getOrDefault(emptyList())
        }.orEmpty()

    private suspend fun saveMatchHistory(entries: List<MatchHistoryEntry>) {
        dao.saveMatchHistory(MatchHistoryEntity(payload = storage.json.encodeToString(entries)))
        storage.saveMatchHistory(entries)
    }

    override suspend fun recordCompletedMatch(
        uid: String,
        displayName: String,
        finalState: MatchState,
        localPlayerId: String
    ): MatchXpBreakdown {
        // Enforce reward eligibility at the persistence boundary, even if an old or
        // stale caller passes an unfinished match or an online seat now controlled by a bot.
        if (finalState.phase != GamePhase.MATCH_OVER) {
            return MatchXpBreakdown(0, 0, 0, 0, 0, noRewardMessage = "Finish the match to earn rewards.")
        }
        val localPlayer = finalState.players.firstOrNull { it.id == localPlayerId }
            ?: return MatchXpBreakdown(0, 0, 0, 0, 0, noRewardMessage = "No rewards: your player seat was not in this match.")
        if (finalState.config.mode == GameMode.ONLINE_MULTIPLAYER &&
            (localPlayer.isBot || localPlayer.isKickedForInactivity)
        ) {
            return MatchXpBreakdown(0, 0, 0, 0, 0, noRewardMessage = "No rewards: a bot finished this seat after you left.")
        }

        val sortedStandings = finalState.players
            .sortedByDescending { finalState.scores[it.id] ?: 0 }
        val rankPosition = sortedStandings.indexOfFirst { it.id == localPlayerId } + 1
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

        ensureLegacyDataMigrated()
        val breakdownAndHistory = database.withTransaction {
        val current = getPlayerStatsFromRoom(uid) ?: PlayerStats(uid = uid, displayName = displayName)
        if ("match_${finalState.matchId}_completion" in current.coinTransactions) {
            return@withTransaction MatchXpBreakdown(0, 0, 0, 0, current.currentDailyStreak)
        }
        val todayEpochDay = LocalDate.now().toEpochDay()
        val xpBreakdown = XpCalculator.calculateForMatch(
            wonMatch = wonMatch,
            exactHits = exactHits,
            roundsPlayed = finalState.roundHistory.size,
            previousDailyStreak = current.currentDailyStreak,
            lastPlayedEpochDay = current.lastPlayedEpochDay,
            todayEpochDay = todayEpochDay
        )
        val exactResult = finalState.roundHistory.asSequence()
            .flatMap { it.results.asSequence() }
            .firstOrNull { it.playerId == localPlayerId && it.isExactHit }
        val questXp = if (!current.exactBidQuestCompleted && exactResult != null) 10 else 0
        val questMessage = exactResult?.let { "Exact bid! You called ${it.bid} and won ${it.tricksWon}." }
        val completionCoins = CoinCalculator.MATCH_COMPLETION
        val winCoins = if (wonMatch) CoinCalculator.MATCH_WIN_BONUS else 0
        val exactBidCoins = CoinCalculator.exactBidReward(exactHits)
        val dailyQuestCoins = if (
            exactHits > 0 && current.dailyCoinQuestEpochDay != todayEpochDay
        ) CoinCalculator.DAILY_EXACT_BID_QUEST else 0
        val coinTransactions = current.coinTransactions.toMutableMap().apply {
            put("match_${finalState.matchId}_completion", completionCoins)
            if (winCoins > 0) put("match_${finalState.matchId}_win", winCoins)
            if (exactBidCoins > 0) put("match_${finalState.matchId}_exact", exactBidCoins)
            if (dailyQuestCoins > 0) put("daily_exact_bid_$todayEpochDay", dailyQuestCoins)
        }
        val newWinStreak = if (wonMatch) current.currentWinStreak + 1 else 0
        val newGamesWon = current.gamesWon + if (wonMatch) 1 else 0
        val earnedMatchAvatars = buildSet {
            if (current.gamesPlayed == 0) add("🦊")
            if (newWinStreak >= 3) add("🔥")
            if (newGamesWon >= 5) add("👑")
        }
        val updated = current.copy(
            displayName = displayName,
            gamesPlayed = current.gamesPlayed + 1,
            gamesWon = newGamesWon,
            roundsPlayed = current.roundsPlayed + finalState.roundHistory.size,
            exactBidsHit = current.exactBidsHit + exactHits,
            zeroBidsHit = current.zeroBidsHit + zeroHits,
            totalPoints = current.totalPoints + myScore,
            bestMatchScore = maxOf(current.bestMatchScore, myScore),
            experiencePoints = current.experiencePoints + xpBreakdown.totalXp + questXp,
            coinTransactions = coinTransactions,
            dailyCoinQuestEpochDay = if (dailyQuestCoins > 0) todayEpochDay else current.dailyCoinQuestEpochDay,
            exactBidQuestCompleted = current.exactBidQuestCompleted || questXp > 0,
            unlockedAvatars = current.unlockedAvatars + earnedMatchAvatars,
            unlockedCardBacks = current.unlockedCardBacks + if (current.gamesPlayed == 0) setOf("RUBY") else emptySet(),
            unlockedTableThemes = current.unlockedTableThemes + if (current.gamesPlayed == 0) setOf("ESPRESSO_LOUNGE") else emptySet(),
            currentWinStreak = newWinStreak,
            bestWinStreak = maxOf(current.bestWinStreak, newWinStreak),
            currentDailyStreak = xpBreakdown.dailyStreakDays,
            bestDailyStreak = maxOf(current.bestDailyStreak, xpBreakdown.dailyStreakDays),
            lastPlayedEpochDay = todayEpochDay,
            lastUpdatedEpochMs = System.currentTimeMillis()
        )
        dao.savePlayerStats(PlayerStatsEntity(uid, storage.json.encodeToString(updated)))
        storage.savePlayerStats(updated)

        val newEntry = MatchHistoryEntry(
            id = finalState.matchId,
            mode = finalState.config.mode,
            roundsPlayed = finalState.roundHistory.size,
            finalScore = myScore,
            rankPosition = rankPosition,
            exactBidsInMatch = exactHits,
            playedAtEpochMs = System.currentTimeMillis(),
            ownerUid = uid
        )
        val history = dao.getMatchHistory()?.payload
            ?.let { runCatching { storage.json.decodeFromString<List<MatchHistoryEntry>>(it) }.getOrDefault(emptyList()) }
            .orEmpty()
        val updatedHistory = (listOf(newEntry) + history).take(50)
        dao.saveMatchHistory(MatchHistoryEntity(payload = storage.json.encodeToString(updatedHistory)))
        storage.saveMatchHistory(updatedHistory)

        val unlockedBadges = buildList {
            if (current.gamesPlayed == 0 && updated.gamesPlayed > 0) {
                add(BadgeReward("🎴", "First match"))
            }
            if (current.exactBidsHit == 0 && updated.exactBidsHit > 0) {
                add(BadgeReward("🎯", "Exact bid"))
            }
            if (current.bestWinStreak < 3 && updated.bestWinStreak >= 3) {
                add(BadgeReward("🔥", "3-win streak"))
            }
        }
        xpBreakdown.copy(
            unlockedBadges = unlockedBadges,
            questXp = questXp,
            questMessage = if (questXp > 0) questMessage else null,
            completionCoins = completionCoins,
            winCoins = winCoins,
            exactBidCoins = exactBidCoins,
            dailyQuestCoins = dailyQuestCoins
        )
        }
        return breakdownAndHistory
    }

    override suspend fun completeTrickSchoolLesson(uid: String, displayName: String, lessonId: String): Boolean {
        val rewards = when (lessonId) {
            "follow_suit" -> Triple("🦊", "RUBY", "ESPRESSO_LOUNGE")
            "use_trump" -> Triple("🐸", "EMERALD", "ROYAL_EMERALD")
            "make_bid" -> Triple("🦅", "GOLD", "ESPRESSO_LOUNGE")
            else -> return false
        }
        ensureLegacyDataMigrated()
        return database.withTransaction {
            val current = getPlayerStatsFromRoom(uid) ?: PlayerStats(uid = uid, displayName = displayName)
            if (lessonId in current.completedLessons) return@withTransaction false
            val allDone = current.completedLessons + lessonId == setOf("follow_suit", "use_trump", "make_bid")
            val updated = current.copy(
                displayName = displayName,
                experiencePoints = current.experiencePoints + 10,
                coinTransactions = current.coinTransactions + ("lesson_$lessonId" to CoinCalculator.LESSON_COMPLETION),
                completedLessons = current.completedLessons + lessonId,
                unlockedAvatars = current.unlockedAvatars + rewards.first + if (allDone) setOf("🐍") else emptySet(),
                unlockedCardBacks = current.unlockedCardBacks + rewards.second + if (allDone) setOf("ONYX") else emptySet(),
                unlockedTableThemes = current.unlockedTableThemes + rewards.third,
                lastUpdatedEpochMs = System.currentTimeMillis()
            )
            dao.savePlayerStats(PlayerStatsEntity(uid, storage.json.encodeToString(updated)))
            storage.savePlayerStats(updated)
            true
        }
    }

    override suspend fun purchaseCosmetic(uid: String, displayName: String, cosmeticId: String): Boolean {
        val item = CoinShopCatalog.items.firstOrNull { it.id == cosmeticId } ?: return false
        ensureLegacyDataMigrated()
        val updated = database.withTransaction {
            val current = getPlayerStatsFromRoom(uid) ?: PlayerStats(uid = uid, displayName = displayName)
            if (CoinShopCatalog.isOwned(item, current) || current.coins < item.price) return@withTransaction null
            current.copy(
                displayName = displayName.ifBlank { current.displayName },
                coinTransactions = current.coinTransactions + ("purchase_${item.id}" to -item.price),
                unlockedCardBacks = if (item.kind == com.r2vstudios.trump.domain.model.CoinCosmeticKind.CARD_BACK) {
                    current.unlockedCardBacks + item.key
                } else current.unlockedCardBacks,
                unlockedTableThemes = if (item.kind == com.r2vstudios.trump.domain.model.CoinCosmeticKind.TABLE_THEME) {
                    current.unlockedTableThemes + item.key
                } else current.unlockedTableThemes,
                lastUpdatedEpochMs = System.currentTimeMillis()
            ).also { stats ->
                dao.savePlayerStats(PlayerStatsEntity(uid, storage.json.encodeToString(stats)))
                storage.savePlayerStats(stats)
            }
        }
        return updated != null
    }

    override suspend fun syncDisplayName(uid: String, displayName: String) {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) return
        ensureLegacyDataMigrated()
        val existing = getPlayerStatsFromRoom(uid) ?: return
        if (existing.displayName == cleanName) return
        val updated = existing.copy(
                displayName = cleanName,
                lastUpdatedEpochMs = System.currentTimeMillis()
            )
        database.withTransaction {
            dao.savePlayerStats(PlayerStatsEntity(uid, storage.json.encodeToString(updated)))
            storage.savePlayerStats(updated)
        }
    }

    override suspend fun mergeGuestProgress(guestUid: String, accountUid: String, displayName: String) {
        if (guestUid == accountUid) return
        ensureLegacyDataMigrated()
        val merged = database.withTransaction {
            val guest = getPlayerStatsFromRoom(guestUid) ?: return@withTransaction null
            val account = getPlayerStatsFromRoom(accountUid) ?: PlayerStats(
                uid = accountUid,
                displayName = displayName.ifBlank { guest.displayName }
            )
            val guestIsNewer = guest.lastUpdatedEpochMs > account.lastUpdatedEpochMs
            val result = account.copy(
                uid = accountUid,
                displayName = displayName.ifBlank { account.displayName.ifBlank { guest.displayName } },
                gamesPlayed = account.gamesPlayed + guest.gamesPlayed,
                gamesWon = account.gamesWon + guest.gamesWon,
                roundsPlayed = account.roundsPlayed + guest.roundsPlayed,
                exactBidsHit = account.exactBidsHit + guest.exactBidsHit,
                zeroBidsHit = account.zeroBidsHit + guest.zeroBidsHit,
                totalPoints = account.totalPoints + guest.totalPoints,
                bestMatchScore = maxOf(account.bestMatchScore, guest.bestMatchScore),
                experiencePoints = account.experiencePoints + guest.experiencePoints,
                coinTransactions = account.coinTransactions + guest.coinTransactions,
                dailyCoinQuestEpochDay = maxOf(account.dailyCoinQuestEpochDay, guest.dailyCoinQuestEpochDay),
                currentWinStreak = if (guestIsNewer) guest.currentWinStreak else account.currentWinStreak,
                bestWinStreak = maxOf(account.bestWinStreak, guest.bestWinStreak),
                currentDailyStreak = if (guestIsNewer) guest.currentDailyStreak else account.currentDailyStreak,
                bestDailyStreak = maxOf(account.bestDailyStreak, guest.bestDailyStreak),
                lastPlayedEpochDay = maxOf(account.lastPlayedEpochDay, guest.lastPlayedEpochDay),
                lastUpdatedEpochMs = System.currentTimeMillis(),
                completedLessons = account.completedLessons + guest.completedLessons,
                unlockedAvatars = account.unlockedAvatars + guest.unlockedAvatars,
                unlockedCardBacks = account.unlockedCardBacks + guest.unlockedCardBacks,
                unlockedTableThemes = account.unlockedTableThemes + guest.unlockedTableThemes,
                exactBidQuestCompleted = account.exactBidQuestCompleted || guest.exactBidQuestCompleted
            )
            dao.savePlayerStats(PlayerStatsEntity(accountUid, storage.json.encodeToString(result)))
            dao.deletePlayerStats(guestUid)
            result
        }
        merged?.let {
            storage.clearPlayerStats(guestUid)
            storage.savePlayerStats(it)
        }
    }

    override suspend fun grantAccountLinkReward(uid: String, displayName: String, avatar: String): Boolean {
        ensureLegacyDataMigrated()
        val updated = database.withTransaction {
            val current = getPlayerStatsFromRoom(uid)
                ?: PlayerStats(uid = uid, displayName = displayName.ifBlank { "Player" })
            if (avatar in current.unlockedAvatars) return@withTransaction null
            current.copy(
                displayName = displayName.ifBlank { current.displayName },
                unlockedAvatars = current.unlockedAvatars + avatar,
                lastUpdatedEpochMs = System.currentTimeMillis()
            ).also { dao.savePlayerStats(PlayerStatsEntity(uid, storage.json.encodeToString(it))) }
        }
        updated?.let(storage::savePlayerStats)
        return updated != null
    }

    override suspend fun deleteUserData(uid: String) {
        ensureLegacyDataMigrated()
        database.withTransaction {
            dao.deletePlayerStats(uid)
            dao.deleteMatchHistory()
        }
        storage.clearPlayerStats(uid)
        storage.clearMatchHistory()
    }

    override suspend fun getLeaderboard(currentUid: String?): List<LeaderboardEntry> {
        ensureLegacyDataMigrated()
        val localEntries = dao.getAllPlayerStats().mapNotNull { entity ->
            runCatching { storage.json.decodeFromString<PlayerStats>(entity.payload) }.getOrNull()
        }.map { stats ->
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

    private suspend fun getPlayerStatsFromRoom(uid: String): PlayerStats? =
        dao.getPlayerStats(uid)?.payload?.let { runCatching { storage.json.decodeFromString<PlayerStats>(it) }.getOrNull() }

    private suspend fun ensureLegacyDataMigrated() {
        if (storage.hasMigratedStatsToRoom()) return
        migrationMutex.withLock {
            if (storage.hasMigratedStatsToRoom()) return
            database.withTransaction {
                val legacyStats = storage.getAllLocalStats()
                    .map { PlayerStatsEntity(it.uid, storage.json.encodeToString(it)) }
                dao.saveAllPlayerStats(legacyStats)
                val legacyHistory = storage.getMatchHistory()
                if (legacyHistory.isNotEmpty()) {
                    dao.saveMatchHistory(MatchHistoryEntity(payload = storage.json.encodeToString(legacyHistory)))
                }
            }
            storage.markStatsMigratedToRoom()
        }
    }
}
