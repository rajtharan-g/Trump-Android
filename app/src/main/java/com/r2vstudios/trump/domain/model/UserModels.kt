package com.r2vstudios.trump.domain.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
enum class AppAppearanceMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("Same as phone");

    companion object {
        val selectableModes = listOf(LIGHT, DARK, SYSTEM)

        fun fromKey(key: String?): AppAppearanceMode =
            entries.firstOrNull { it.name == key } ?: SYSTEM
    }
}

@Serializable
enum class TableThemeOption(val displayName: String) {
    SATIN_OAK("Satin Oak"),
    ROYAL_EMERALD("Royal Felt"),
    ESPRESSO_LOUNGE("Dark Walnut"),
    MIDNIGHT_VELVET("Midnight Velvet"),
    BURGUNDY_PARLOUR("Burgundy Parlour"),
    DEEP_TEAL("Deep Teal"),
    AMBER_WALNUT("Amber Walnut"),
    PLUM_VELVET("Plum Velvet"),
    SLATE_LOUNGE("Slate Lounge"),
    FOREST_RESERVE("Forest Reserve");

    companion object {
        fun fromKey(key: String?): TableThemeOption =
            entries.firstOrNull { it.name == key } ?: SATIN_OAK
    }
}

@Serializable
data class UserProfile(
    val uid: String,
    val displayName: String,
    val email: String? = null,
    val isGuest: Boolean = true,
    val isCloudBacked: Boolean = false,
    val photoUrl: String? = null,
    val authProviderIds: Set<String> = emptySet(),
    val authProviderLabels: Map<String, String> = emptyMap(),
    val avatarIcon: String = "♠",
    val countryCode: String = ""
)

data class CountryOption(
    val code: String,
    val name: String,
    val flag: String
)

@Serializable
data class AvatarUnlockMilestone(
    val icon: String,
    val name: String,
    val rarity: String,
    val starter: Boolean = false,
    val minimumLevel: Int? = null,
    val minimumWinStreak: Int? = null,
    val googleReward: Boolean = false
) {
    val requiredXp: Int?
        get() = minimumLevel?.let { (it - 1) * XpCalculator.XP_PER_LEVEL }

    val requirement: String
        get() = when {
            starter -> "Available from the start"
            minimumLevel != null -> "Reach Level $minimumLevel"
            minimumWinStreak != null -> "Win $minimumWinStreak matches in a row"
            googleReward -> "Save your progress with Google"
            else -> "Available in the club store"
        }
}

@Serializable
data class AvatarCatalog(val avatars: List<AvatarUnlockMilestone>) {
    fun availableAvatarsFor(owned: Set<String>): List<String> =
        (avatars.filter { it.starter || it.icon in owned }.map { it.icon } + owned).distinct()

    fun nextUnlockFor(owned: Set<String>): AvatarUnlockMilestone? =
        avatars.firstOrNull { !it.starter && it.icon !in owned }
}

object ProfileCatalog {
    val defaultAvatars = AvatarCatalog(
        listOf(
            AvatarUnlockMilestone("🦁", "Lion", "Starter", starter = true),
            AvatarUnlockMilestone("♠", "Spade", "Starter", starter = true),
            AvatarUnlockMilestone("😎", "Cool Face", "Starter", starter = true),
            AvatarUnlockMilestone("🐸", "Frog", "Common", minimumLevel = 2),
            AvatarUnlockMilestone("🦊", "Fox", "Uncommon", minimumLevel = 3),
            AvatarUnlockMilestone("🦅", "Eagle", "Rare", minimumLevel = 5),
            AvatarUnlockMilestone("🐍", "Cobra", "Epic", minimumLevel = 7),
            AvatarUnlockMilestone("🔥", "Flame", "Elite", minimumWinStreak = 5),
            AvatarUnlockMilestone("👑", "Crown", "Legendary", minimumLevel = 10),
            AvatarUnlockMilestone("✨", "Club Star", "Account reward", googleReward = true)
        )
    )

    val ANIMOJI_AVATARS = listOf(
        "♠", "👑", "🔥", "😂", "😍", "😎",
        "🤔", "🥳", "🥰", "🦁", "🐯", "🦊",
        "🐼", "🐸", "🐍", "🦅", "🐉", "🐺",
        "🦈", "🐙", "🐧", "🦝", "🐢", "🦉",
        "🦇", "🐝", "🦄", "🦎", "🦍", "🤖", "✨"
    )

    val CARD_BACK_STYLES = listOf(
        "CLASSIC" to "Classic",
        "RUBY" to "Ruby",
        "EMERALD" to "Emerald",
        "GOLD" to "Gold",
        "ONYX" to "Onyx",
        "CRIMSON" to "Crimson Royal",
        "SAPPHIRE" to "Midnight Sapphire",
        "IMPERIAL" to "Imperial Grandmaster",
        "COPPER_SPADE" to "Copper Spade",
        "IVORY_CLUB" to "Ivory Club",
        "JADE_LATTICE" to "Jade Lattice",
        "AMETHYST_CROWN" to "Amethyst Crown",
        "INDIGO_NOCTURNE" to "Indigo Nocturne",
        "PLATINUM_ACE" to "Platinum Ace"
    )

    fun cardBackLabelFor(style: String): String =
        CARD_BACK_STYLES.firstOrNull { it.first == style }?.second ?: "Classic"

    val COUNTRIES = listOf(
        CountryOption("", "No country", "🌍"),
        CountryOption("IN", "India", "🇮🇳"),
        CountryOption("US", "United States", "🇺🇸"),
        CountryOption("GB", "United Kingdom", "🇬🇧"),
        CountryOption("CA", "Canada", "🇨🇦"),
        CountryOption("AU", "Australia", "🇦🇺"),
        CountryOption("AE", "United Arab Emirates", "🇦🇪"),
        CountryOption("SG", "Singapore", "🇸🇬"),
        CountryOption("DE", "Germany", "🇩🇪"),
        CountryOption("FR", "France", "🇫🇷"),
        CountryOption("JP", "Japan", "🇯🇵"),
        CountryOption("KR", "South Korea", "🇰🇷"),
        CountryOption("BR", "Brazil", "🇧🇷"),
        CountryOption("ID", "Indonesia", "🇮🇩"),
        CountryOption("MY", "Malaysia", "🇲🇾"),
        CountryOption("PH", "Philippines", "🇵🇭"),
        CountryOption("PK", "Pakistan", "🇵🇰"),
        CountryOption("BD", "Bangladesh", "🇧🇩"),
        CountryOption("LK", "Sri Lanka", "🇱🇰"),
        CountryOption("NP", "Nepal", "🇳🇵"),
        CountryOption("SA", "Saudi Arabia", "🇸🇦"),
        CountryOption("ZA", "South Africa", "🇿🇦"),
        CountryOption("NG", "Nigeria", "🇳🇬"),
        CountryOption("ES", "Spain", "🇪🇸"),
        CountryOption("IT", "Italy", "🇮🇹"),
        CountryOption("NL", "Netherlands", "🇳🇱"),
        CountryOption("NZ", "New Zealand", "🇳🇿")
    )

    fun countryForCode(code: String?): CountryOption? {
        val clean = code?.trim()?.uppercase().orEmpty()
        if (clean.isEmpty()) return null
        return COUNTRIES.firstOrNull { it.code == clean }
    }

    fun flagForCode(code: String?): String = countryForCode(code)?.flag.orEmpty()
}

@Serializable
data class PlayerStats(
    val uid: String,
    val displayName: String,
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val roundsPlayed: Int = 0,
    val exactBidsHit: Int = 0,
    val zeroBidsHit: Int = 0,
    val totalPoints: Int = 0,
    val roundPointAwards: Map<String, Int> = emptyMap(),
    val bestMatchScore: Int = 0,
    val experiencePoints: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val currentDailyStreak: Int = 0,
    val bestDailyStreak: Int = 0,
    val lastPlayedEpochDay: Long = -1L,
    val lastUpdatedEpochMs: Long = 0L,
    val coinTransactions: Map<String, Int> = emptyMap(),
    val dailyCoinQuestEpochDay: Long = -1L,
    val completedLessons: Set<String> = emptySet(),
    val unlockedAvatars: Set<String> = setOf("🦁"),
    val unlockedCardBacks: Set<String> = setOf("CLASSIC", "EMERALD"),
    val unlockedTableThemes: Set<String> = setOf(TableThemeOption.SATIN_OAK.name),
    val exactBidQuestCompleted: Boolean = false,
    val badgeUnlockEpochMs: Map<String, Long> = emptyMap(),
    val avatarXpAwards: Map<String, Int> = emptyMap()
) {
    val coins: Int
        get() = coinTransactions.values.sum().coerceAtLeast(0)

    val winRatePercent: Int
        get() = if (gamesPlayed == 0) 0 else ((gamesWon * 100.0) / gamesPlayed).toInt()

    val bidAccuracyPercent: Int
        get() = if (roundsPlayed == 0) 0 else ((exactBidsHit * 100.0) / roundsPlayed).toInt()
}

fun roundPointAwardId(matchId: String, roundNumber: Int): String =
    "match_${matchId}_round_${roundNumber}"

fun PlayerStats.mergeAvatarXp(other: PlayerStats, linkGuest: Boolean = false): PlayerStats {
    val localBase = (experiencePoints.toLong() - avatarXpAwards.values.sumOf { it.toLong() }).coerceAtLeast(0)
    val remoteBase = (other.experiencePoints.toLong() - other.avatarXpAwards.values.sumOf { it.toLong() }).coerceAtLeast(0)
    val incoming = if (linkGuest && remoteBase > 0) {
        other.avatarXpAwards + ("guest_${other.uid}_legacy" to remoteBase.toInt())
    } else other.avatarXpAwards
    val awards = (avatarXpAwards.keys + incoming.keys).associateWith { key ->
        maxOf(avatarXpAwards[key] ?: 0, incoming[key] ?: 0)
    }
    val base = if (linkGuest) localBase else maxOf(localBase, remoteBase)
    return copy(
        experiencePoints = (base + awards.values.sumOf { it.toLong() }).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        avatarXpAwards = awards
    )
}

fun PlayerStats.withEarnedAvatarUnlocks(catalog: AvatarCatalog = ProfileCatalog.defaultAvatars): PlayerStats {
    val earned = catalog.avatars.filter { avatar ->
        avatar.requiredXp?.let { experiencePoints >= it } == true ||
            avatar.minimumWinStreak?.let { bestWinStreak >= it } == true
    }.map { it.icon }
    val unlocked = unlockedAvatars + earned
    return if (unlocked == unlockedAvatars) this else copy(unlockedAvatars = unlocked)
}

fun mergeBadgeUnlockTimes(vararg sources: Map<String, Long>): Map<String, Long> {
    val merged = mutableMapOf<String, Long>()
    sources.forEach { source ->
        source.forEach { (badgeId, timestamp) ->
            if (timestamp > 0L) {
                merged[badgeId] = minOf(merged[badgeId] ?: timestamp, timestamp)
            }
        }
    }
    return merged
}

data class BadgeReward(
    val symbol: String,
    val label: String,
    val artworkKey: String
)

data class MatchXpBreakdown(
    val completionXp: Int,
    val winXp: Int,
    val exactBidXp: Int,
    val dailyStreakXp: Int,
    val dailyStreakDays: Int,
    val unlockedBadges: List<BadgeReward> = emptyList(),
    val questXp: Int = 0,
    val questMessage: String? = null,
    val completionCoins: Int = 0,
    val winCoins: Int = 0,
    val exactBidCoins: Int = 0,
    val dailyQuestCoins: Int = 0,
    val noRewardMessage: String? = null
) {
    val totalXp: Int get() = completionXp + winXp + exactBidXp + dailyStreakXp + questXp
    val totalCoins: Int get() = completionCoins + winCoins + exactBidCoins + dailyQuestCoins
}

object CoinCalculator {
    const val MATCH_COMPLETION = 10
    const val MATCH_WIN_BONUS = 3
    const val EXACT_BID = 1
    const val MAX_EXACT_BID_BONUS = 4
    const val LESSON_COMPLETION = 10

    fun exactBidReward(exactHits: Int): Int =
        exactHits.coerceAtLeast(0).coerceAtMost(MAX_EXACT_BID_BONUS) * EXACT_BID
}

@Serializable
enum class CoinCosmeticKind { CARD_BACK, TABLE_THEME, AVATAR }

@Serializable
data class CoinShopItem(
    val id: String,
    val key: String,
    val name: String,
    val description: String,
    val price: Int,
    val kind: CoinCosmeticKind,
    val rarity: String = "CLUB_CLASSIC",
    val sortOrder: Int = 0
)

data class StoreCatalogState(
    val items: List<CoinShopItem> = emptyList(),
    val hasSnapshot: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

@Serializable
data class BadgeDefinition(
    val id: String,
    val label: String,
    val requirement: String,
    val actionLabel: String,
    val progressUnit: String,
    val earnedMessage: String,
    val metric: String,
    val goal: Int,
    val artworkKey: String,
    val symbol: String,
    val sortOrder: Int = 0,
    val rarity: String = "",
    val rewardType: String = "",
    val rewardAmount: Int = 0,
    val detailDescription: String = "",
    val tableTip: String = "",
    val rarityDescription: String = "",
    val earnedDetailDescription: String = ""
) {
    fun progress(stats: PlayerStats): Int = when (metric) {
        "gamesPlayed" -> stats.gamesPlayed
        "gamesWon" -> stats.gamesWon
        "exactBidsHit" -> stats.exactBidsHit
        "bestWinStreak" -> stats.bestWinStreak
        "roundsPlayed" -> stats.roundsPlayed
        else -> 0
    }.coerceAtLeast(0)

    fun isEarned(stats: PlayerStats): Boolean = progress(stats) >= goal
}

data class BadgeCatalogState(
    val badges: List<BadgeDefinition> = emptyList(),
    val hasSnapshot: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

object CoinShopCatalog {
    fun isOwned(item: CoinShopItem, stats: PlayerStats): Boolean = when (item.kind) {
        CoinCosmeticKind.CARD_BACK -> item.price == 0 || item.key in stats.unlockedCardBacks
        CoinCosmeticKind.TABLE_THEME -> item.price == 0 || item.key in stats.unlockedTableThemes
        CoinCosmeticKind.AVATAR -> item.price == 0 || item.key in stats.unlockedAvatars
    }

    fun purchase(item: CoinShopItem, stats: PlayerStats, displayName: String, nowMs: Long): PlayerStats? {
        val transactionId = "purchase_${item.id}"
        if (item.price < 0 || isOwned(item, stats) || transactionId in stats.coinTransactions ||
            stats.coins < item.price) return null
        val charged = stats.copy(
            displayName = displayName.ifBlank { stats.displayName },
            coinTransactions = stats.coinTransactions + (transactionId to -item.price),
            lastUpdatedEpochMs = maxOf(nowMs, stats.lastUpdatedEpochMs)
        )
        return when (item.kind) {
            CoinCosmeticKind.CARD_BACK -> charged.copy(unlockedCardBacks = charged.unlockedCardBacks + item.key)
            CoinCosmeticKind.TABLE_THEME -> charged.copy(unlockedTableThemes = charged.unlockedTableThemes + item.key)
            CoinCosmeticKind.AVATAR -> charged.copy(unlockedAvatars = charged.unlockedAvatars + item.key)
        }
    }
}

object XpCalculator {
    const val XP_PER_LEVEL = 100
    private const val COMPLETION_XP = 5
    private const val WIN_XP = 10
    private const val MAX_EXACT_BID_XP = 8
    private const val DAILY_STREAK_STEP_XP = 2
    private const val MAX_DAILY_STREAK_XP = 10

    fun calculateExactBidXp(exactHits: Int, roundsPlayed: Int): Int {
        if (exactHits <= 0 || roundsPlayed <= 0) return 0
        val ratio = (exactHits.toDouble() / roundsPlayed).coerceIn(0.0, 1.0)
        return (ratio * MAX_EXACT_BID_XP).roundToInt().coerceIn(1, MAX_EXACT_BID_XP)
    }

    fun calculateForMatch(
        wonMatch: Boolean,
        exactHits: Int,
        roundsPlayed: Int,
        previousDailyStreak: Int,
        lastPlayedEpochDay: Long,
        todayEpochDay: Long
    ): MatchXpBreakdown {
        val (newDailyStreak, dailyStreakXp) = when {
            lastPlayedEpochDay == todayEpochDay -> {
                previousDailyStreak.coerceAtLeast(1) to 0
            }
            lastPlayedEpochDay == todayEpochDay - 1L -> {
                val nextStreak = previousDailyStreak.coerceAtLeast(1) + 1
                nextStreak to (nextStreak * DAILY_STREAK_STEP_XP).coerceAtMost(MAX_DAILY_STREAK_XP)
            }
            else -> {
                1 to DAILY_STREAK_STEP_XP
            }
        }
        return MatchXpBreakdown(
            completionXp = COMPLETION_XP,
            winXp = if (wonMatch) WIN_XP else 0,
            exactBidXp = calculateExactBidXp(exactHits = exactHits, roundsPlayed = roundsPlayed),
            dailyStreakXp = dailyStreakXp,
            dailyStreakDays = newDailyStreak
        )
    }

    fun previewWithoutDaily(
        wonMatch: Boolean,
        exactHits: Int,
        roundsPlayed: Int
    ): MatchXpBreakdown = MatchXpBreakdown(
        completionXp = COMPLETION_XP,
        winXp = if (wonMatch) WIN_XP else 0,
        exactBidXp = calculateExactBidXp(exactHits = exactHits, roundsPlayed = roundsPlayed),
        dailyStreakXp = 0,
        dailyStreakDays = 0,
        completionCoins = CoinCalculator.MATCH_COMPLETION,
        winCoins = if (wonMatch) CoinCalculator.MATCH_WIN_BONUS else 0,
        exactBidCoins = CoinCalculator.exactBidReward(exactHits)
    )
}

internal const val MATCH_HISTORY_LIMIT = 50

@Serializable
data class MatchHistoryEntry(
    val id: String,
    val mode: GameMode,
    val roundsPlayed: Int,
    val finalScore: Int,
    val rankPosition: Int,
    val exactBidsInMatch: Int,
    val playedAtEpochMs: Long,
    val ownerUid: String = ""
)

@Serializable
data class LeaderboardEntry(
    val uid: String,
    val displayName: String,
    val totalPoints: Int,
    val gamesWon: Int,
    val gamesPlayed: Int,
    val bidAccuracyPercent: Int,
    val bestMatchScore: Int,
    val roundsPlayed: Int = 0,
    val exactBidsHit: Int = 0,
    val experiencePoints: Int = 0,
    val isCurrentUser: Boolean = false,
    val isBot: Boolean = false,
    val countryCode: String = ""
) {
    val winRatePercent: Int
        get() = if (gamesPlayed == 0) 0 else ((gamesWon * 100.0) / gamesPlayed).toInt()

    val effectiveAccuracyPercent: Int
        get() = if (roundsPlayed > 0) ((exactBidsHit * 100.0) / roundsPlayed).toInt() else bidAccuracyPercent

    val avgPointsPerGame: Double
        get() = if (gamesPlayed == 0) 0.0 else totalPoints.toDouble() / gamesPlayed

    /**
     * Bayesian-smoothed skill rating combining bid prediction accuracy, win efficiency,
     * and average match score so high-accuracy winners rank above low-efficiency grinding.
     */
    val skillRating: Int
        get() {
            val smoothedAccuracy = if (roundsPlayed > 0) {
                (exactBidsHit + 2.0) / (roundsPlayed + 4.0)
            } else {
                ((bidAccuracyPercent / 100.0) * 5.0 + 2.0) / 9.0
            }
            val smoothedWinRate = (gamesWon + 1.0) / (gamesPlayed + 2.0)
            val avgScoreBoost = (avgPointsPerGame.coerceIn(-20.0, 40.0) + 20.0) * 2.5
            return (smoothedAccuracy * 500.0 + smoothedWinRate * 350.0 + avgScoreBoost).toInt()
        }
}
