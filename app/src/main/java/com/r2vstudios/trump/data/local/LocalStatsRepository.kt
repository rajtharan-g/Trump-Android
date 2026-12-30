package com.r2vstudios.trump.data.local

import com.r2vstudios.trump.domain.model.MATCH_HISTORY_LIMIT
import com.r2vstudios.trump.domain.model.BadgeReward
import com.r2vstudios.trump.domain.model.TrickSchoolLesson
import com.r2vstudios.trump.domain.model.mergeBadgeUnlockTimes
import com.r2vstudios.trump.domain.model.CoinCalculator
import com.r2vstudios.trump.domain.model.DailyQuestConfig
import com.r2vstudios.trump.domain.model.DailyQuestGoal
import com.r2vstudios.trump.domain.model.CoinShopCatalog
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.LeaderboardEntry
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.roundPointAwardId
import com.r2vstudios.trump.domain.model.XpCalculator
import com.r2vstudios.trump.domain.repository.StatsRepository
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.r2vstudios.trump.domain.model.mergeAvatarXp
import com.r2vstudios.trump.domain.model.withEarnedAvatarUnlocks
import com.r2vstudios.trump.domain.model.AvatarCatalog
import com.r2vstudios.trump.domain.model.ProfileCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.time.LocalDate

class LocalStatsRepository(
    private val storage: LocalStorage,
    private val database: TrumpDatabase,
    private val avatarCatalog: StateFlow<AvatarCatalog> = MutableStateFlow(ProfileCatalog.defaultAvatars)
) : StatsRepository {

    private val dao = database.dao()
    private val migrationMutex = Mutex()

    suspend fun getPlayerStats(uid: String): PlayerStats? {
        ensureLegacyDataMigrated()
        return getPlayerStatsFromRoom(uid)
    }

    suspend fun savePlayerStats(stats: PlayerStats) {
        ensureLegacyDataMigrated()
        val updated = stats.withEarnedAvatarUnlocks(avatarCatalog.value)
        dao.savePlayerStats(PlayerStatsEntity(updated.uid, storage.json.encodeToString(updated)))
        storage.savePlayerStats(updated)
    }

    suspend fun mergePlayerStats(
        remote: PlayerStats,
        merge: (local: PlayerStats, remote: PlayerStats) -> PlayerStats
    ): PlayerStats {
        ensureLegacyDataMigrated()
        return database.withTransaction {
            val local = getPlayerStatsFromRoom(remote.uid)
            val result = (local?.let { merge(it, remote) } ?: remote).withEarnedAvatarUnlocks(avatarCatalog.value)
            dao.savePlayerStats(PlayerStatsEntity(result.uid, storage.json.encodeToString(result)))
            storage.savePlayerStats(result)
            result
        }
    }

    override fun observeLocalStats(uid: String): Flow<PlayerStats> {
        return flow {
            ensureLegacyDataMigrated()
            emitAll(dao.observePlayerStats(uid).combine(avatarCatalog) { entity, catalog ->
                entity?.payload?.let {
                    runCatching { storage.json.decodeFromString<PlayerStats>(it).withEarnedAvatarUnlocks(catalog) }.getOrNull()
                } ?: PlayerStats(uid = uid, displayName = "Player 1")
            })
        }
    }

    override fun observeMatchHistory(): Flow<List<MatchHistoryEntry>> = flow {
        ensureLegacyDataMigrated()
        emitAll(dao.observeMatchHistory().map { entity -> decodeMatchHistory(entity) })
    }

    suspend fun mergeMatchHistory(entries: List<MatchHistoryEntry>) {
        ensureLegacyDataMigrated()
        database.withTransaction {
            val current = readMatchHistory()
            saveMatchHistory((current + entries).distinctBy { it.ownerUid to it.id }
                .sortedByDescending { it.playedAtEpochMs }.take(MATCH_HISTORY_LIMIT))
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
        decodeMatchHistory(dao.getMatchHistory())

    private fun decodeMatchHistory(entity: MatchHistoryEntity?): List<MatchHistoryEntry> {
        val payload = entity?.payload ?: return emptyList()
        return runCatching { storage.json.decodeFromString<List<MatchHistoryEntry>>(payload) }
            .getOrDefault(emptyList())
    }

    private suspend fun saveMatchHistory(entries: List<MatchHistoryEntry>) {
        dao.saveMatchHistory(MatchHistoryEntity(payload = storage.json.encodeToString(entries)))
        storage.saveMatchHistory(entries)
    }

    override suspend fun recordCompletedMatch(
        uid: String,
        displayName: String,
        finalState: MatchState,
        localPlayerId: String
    ): MatchXpBreakdown = recordCompletedMatch(
        uid = uid,
        displayName = displayName,
        finalState = finalState,
        localPlayerId = localPlayerId,
        dailyQuest = null
    )

    override suspend fun recordRoundPoints(
        uid: String,
        displayName: String,
        matchId: String,
        roundNumber: Int,
        points: Int
    ) {
        if (uid.isBlank() || matchId.isBlank() || roundNumber < 1) return
        ensureLegacyDataMigrated()
        val awardId = roundPointAwardId(matchId, roundNumber)
        database.withTransaction {
            val current = getPlayerStatsFromRoom(uid) ?: PlayerStats(uid = uid, displayName = displayName)
            if (awardId in current.roundPointAwards) return@withTransaction
            val updated = current.copy(
                displayName = displayName.ifBlank { current.displayName },
                totalPoints = current.totalPoints + points,
                roundPointAwards = current.roundPointAwards + (awardId to points),
                lastUpdatedEpochMs = System.currentTimeMillis()
            )
            dao.savePlayerStats(PlayerStatsEntity(uid, storage.json.encodeToString(updated)))
            storage.savePlayerStats(updated)
        }
    }

    suspend fun recordCompletedMatch(
        uid: String,
        displayName: String,
        finalState: MatchState,
        localPlayerId: String,
        dailyQuest: DailyQuestConfig?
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

        val sortedStandings = finalState.standings(localPlayerId)
        val rankPosition = if (finalState.config.teamMode && finalState.scores.values.distinct().size == 1) 1
            else sortedStandings.indexOfFirst { it.id == localPlayerId } + 1
        val myScore = finalState.scores[localPlayerId] ?: 0
        val wonMatch = rankPosition == 1 && (!finalState.config.teamMode ||
            sortedStandings.drop(1).all { (finalState.scores[it.id] ?: 0) < myScore })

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
        val questMessage = exactResult?.let { if (finalState.config.teamMode) "Exact team bid! Your team won ${it.bid}." else "Exact bid! You called ${it.bid} and won ${it.tricksWon}." }
        val pendingRoundPointAwards = finalState.roundHistory.mapNotNull { round ->
            val playerResult = round.results.firstOrNull { it.playerId == localPlayerId } ?: return@mapNotNull null
            val awardId = roundPointAwardId(finalState.matchId, round.roundNumber)
            if (awardId in current.roundPointAwards) null else awardId to playerResult.roundDelta
        }.toMap()
        val uncreditedMatchPoints = pendingRoundPointAwards.values.sum()
        val completionCoins = CoinCalculator.MATCH_COMPLETION
        val winCoins = if (wonMatch) CoinCalculator.MATCH_WIN_BONUS else 0
        val exactBidCoins = CoinCalculator.exactBidReward(exactHits)
        val dailyQuestCoins = dailyQuest
            ?.takeIf {
                it.goal == DailyQuestGoal.EXACT_BID &&
                    exactHits > 0 && current.dailyCoinQuestEpochDay != todayEpochDay
            }
            ?.rewardCoins
            ?: 0
        val coinTransactions = current.coinTransactions.toMutableMap().apply {
            put("match_${finalState.matchId}_completion", completionCoins)
            if (winCoins > 0) put("match_${finalState.matchId}_win", winCoins)
            if (exactBidCoins > 0) put("match_${finalState.matchId}_exact", exactBidCoins)
            if (dailyQuestCoins > 0) put("daily_quest_${dailyQuest?.id}_$todayEpochDay", dailyQuestCoins)
        }
        val newWinStreak = if (wonMatch) current.currentWinStreak + 1 else 0
        val newGamesWon = current.gamesWon + if (wonMatch) 1 else 0
        val xpAwards = buildMap {
            put("match_${finalState.matchId}", xpBreakdown.totalXp - xpBreakdown.dailyStreakXp)
            if (xpBreakdown.dailyStreakXp > 0) put("daily_streak_$todayEpochDay", xpBreakdown.dailyStreakXp)
            if (questXp > 0) put("exact_bid_quest", questXp)
        }
        val badgeUnlockedAt = System.currentTimeMillis()
        val updatedBeforeBadges = current.copy(
            displayName = displayName,
            gamesPlayed = current.gamesPlayed + 1,
            gamesWon = newGamesWon,
            roundsPlayed = current.roundsPlayed + finalState.roundHistory.size,
            exactBidsHit = current.exactBidsHit + exactHits,
            zeroBidsHit = current.zeroBidsHit + zeroHits,
            totalPoints = current.totalPoints + uncreditedMatchPoints,
            roundPointAwards = current.roundPointAwards + pendingRoundPointAwards,
            bestMatchScore = maxOf(current.bestMatchScore, myScore),
            experiencePoints = current.experiencePoints + xpBreakdown.totalXp + questXp,
            avatarXpAwards = current.avatarXpAwards + xpAwards,
            coinTransactions = coinTransactions,
            dailyCoinQuestEpochDay = if (dailyQuestCoins > 0) todayEpochDay else current.dailyCoinQuestEpochDay,
            exactBidQuestCompleted = current.exactBidQuestCompleted || questXp > 0,
            unlockedCardBacks = current.unlockedCardBacks + if (current.gamesPlayed == 0) setOf("RUBY") else emptySet(),
            unlockedTableThemes = current.unlockedTableThemes + if (current.gamesPlayed == 0) setOf("ESPRESSO_LOUNGE") else emptySet(),
            currentWinStreak = newWinStreak,
            bestWinStreak = maxOf(current.bestWinStreak, newWinStreak),
            currentDailyStreak = xpBreakdown.dailyStreakDays,
            bestDailyStreak = maxOf(current.bestDailyStreak, xpBreakdown.dailyStreakDays),
            lastPlayedEpochDay = todayEpochDay,
            lastUpdatedEpochMs = badgeUnlockedAt
        ).withEarnedAvatarUnlocks(avatarCatalog.value)
        val newlyEarnedBadges = storage.getFetchedBadges().orEmpty().filter { badge ->
            !badge.isEarned(current) && badge.isEarned(updatedBeforeBadges)
        }
        val updated = updatedBeforeBadges.copy(
            badgeUnlockEpochMs = current.badgeUnlockEpochMs +
                newlyEarnedBadges.associate { it.id to badgeUnlockedAt }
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
        saveMatchHistory((listOf(newEntry) + readMatchHistory()).take(MATCH_HISTORY_LIMIT))

        val unlockedBadges = newlyEarnedBadges.map { BadgeReward(it.symbol, it.label, it.artworkKey) }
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
        val lesson = TrickSchoolLesson.fromId(lessonId) ?: return false
        ensureLegacyDataMigrated()
        return database.withTransaction {
            val current = getPlayerStatsFromRoom(uid) ?: PlayerStats(uid = uid, displayName = displayName)
            if (lessonId in current.completedLessons) return@withTransaction false
            val completedLessons = current.completedLessons + lesson.id
            val unlockedCardBacks = current.unlockedCardBacks + lesson.cardBackKey
            val graduationReward = if (TrickSchoolLesson.areAllCompleted(completedLessons)) {
                setOf(TrickSchoolLesson.GRADUATION_CARD_BACK_KEY)
            } else {
                emptySet()
            }
            val updated = current.copy(
                displayName = displayName,
                experiencePoints = current.experiencePoints + 10,
                avatarXpAwards = current.avatarXpAwards + ("lesson_$lessonId" to 10),
                coinTransactions = current.coinTransactions + ("lesson_$lessonId" to CoinCalculator.LESSON_COMPLETION),
                completedLessons = completedLessons,
                unlockedCardBacks = unlockedCardBacks + graduationReward,
                unlockedTableThemes = current.unlockedTableThemes + lesson.tableTheme.name,
                lastUpdatedEpochMs = System.currentTimeMillis()
            ).withEarnedAvatarUnlocks(avatarCatalog.value)
            dao.savePlayerStats(PlayerStatsEntity(uid, storage.json.encodeToString(updated)))
            storage.savePlayerStats(updated)
            true
        }
    }

    override suspend fun purchaseCosmetic(uid: String, displayName: String, item: CoinShopItem): Boolean {
        ensureLegacyDataMigrated()
        val updated = database.withTransaction {
            val current = getPlayerStatsFromRoom(uid) ?: PlayerStats(uid = uid, displayName = displayName)
            CoinShopCatalog.purchase(item, current, displayName, System.currentTimeMillis())?.also { stats ->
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
            val roundPointAwards = account.roundPointAwards + guest.roundPointAwards
            val legacyPoints =
                (account.totalPoints - account.roundPointAwards.values.sum()) +
                    (guest.totalPoints - guest.roundPointAwards.values.sum())
            val result = account.mergeAvatarXp(guest, linkGuest = true).copy(
                uid = accountUid,
                displayName = displayName.ifBlank { account.displayName.ifBlank { guest.displayName } },
                gamesPlayed = account.gamesPlayed + guest.gamesPlayed,
                gamesWon = account.gamesWon + guest.gamesWon,
                roundsPlayed = account.roundsPlayed + guest.roundsPlayed,
                exactBidsHit = account.exactBidsHit + guest.exactBidsHit,
                zeroBidsHit = account.zeroBidsHit + guest.zeroBidsHit,
                totalPoints = legacyPoints + roundPointAwards.values.sum(),
                roundPointAwards = roundPointAwards,
                bestMatchScore = maxOf(account.bestMatchScore, guest.bestMatchScore),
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
                exactBidQuestCompleted = account.exactBidQuestCompleted || guest.exactBidQuestCompleted,
                badgeUnlockEpochMs = mergeBadgeUnlockTimes(account.badgeUnlockEpochMs, guest.badgeUnlockEpochMs)
            ).withEarnedAvatarUnlocks(avatarCatalog.value)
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

    override suspend fun getLeaderboard(
        currentUid: String?,
        forceRefresh: Boolean
    ): List<LeaderboardEntry>? = null

    private suspend fun getPlayerStatsFromRoom(uid: String): PlayerStats? =
        dao.getPlayerStats(uid)?.payload?.let { runCatching { storage.json.decodeFromString<PlayerStats>(it).withEarnedAvatarUnlocks(avatarCatalog.value) }.getOrNull() }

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
