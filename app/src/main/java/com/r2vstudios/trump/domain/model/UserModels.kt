package com.r2vstudios.trump.domain.model

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
enum class AppAppearanceMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System");

    companion object {
        fun fromKey(key: String?): AppAppearanceMode =
            entries.firstOrNull { it.name == key } ?: LIGHT
    }
}

@Serializable
enum class TableThemeOption(val displayName: String) {
    SATIN_OAK("Satin Oak"),
    ROYAL_EMERALD("Royal Felt"),
    ESPRESSO_LOUNGE("Dark Walnut"),
    MIDNIGHT_VELVET("Midnight Velvet"),
    BURGUNDY_PARLOUR("Burgundy Parlour");

    companion object {
        fun fromKey(key: String?): TableThemeOption =
            entries.firstOrNull { it.name == key } ?: ROYAL_EMERALD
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

data class AvatarUnlockMilestone(
    val icon: String,
    val name: String,
    val requirement: String
)

object ProfileCatalog {
    val STARTER_AVATARS = listOf("🦁", "♠", "😎")

    val AVATAR_UNLOCK_MILESTONES = listOf(
        AvatarUnlockMilestone("🦊", "Fox", "Play 1 match or finish Trick School Lesson 1 (Follow Suit)"),
        AvatarUnlockMilestone("🐸", "Frog", "Finish Trick School Lesson 2 (Use Trump)"),
        AvatarUnlockMilestone("🦅", "Eagle", "Finish Trick School Lesson 3 (Make Bid)"),
        AvatarUnlockMilestone("🐍", "Cobra", "Complete all 3 Trick School lessons"),
        AvatarUnlockMilestone("🔥", "Flame", "Reach a 3-win streak"),
        AvatarUnlockMilestone("👑", "Crown", "Win 5 matches"),
        AvatarUnlockMilestone("✨", "Club Star", "Save your progress with Google")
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
        "IMPERIAL" to "Imperial Grandmaster"
    )

    fun cardBackLabelFor(style: String): String =
        CARD_BACK_STYLES.firstOrNull { it.first == style }?.second ?: "Classic"

    fun availableAvatarsFor(unlockedAvatars: Set<String>, currentAvatar: String = ""): List<String> {
        val earnableAvatars = AVATAR_UNLOCK_MILESTONES.map { it.icon }.toSet()
        return (STARTER_AVATARS + unlockedAvatars.filter { it in earnableAvatars } +
            listOfNotNull(currentAvatar.takeIf { it in STARTER_AVATARS || it in earnableAvatars }))
            .distinct()
    }

    fun nextUnlockFor(unlockedAvatars: Set<String>): AvatarUnlockMilestone? {
        val unlocked = STARTER_AVATARS.toSet() + unlockedAvatars
        return AVATAR_UNLOCK_MILESTONES.firstOrNull { it.icon !in unlocked }
    }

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
    val unlockedCardBacks: Set<String> = setOf("CLASSIC", "EMERALD", "GOLD", "ONYX"),
    val unlockedTableThemes: Set<String> = setOf("SATIN_OAK", "ROYAL_EMERALD"),
    val exactBidQuestCompleted: Boolean = false
) {
    val coins: Int
        get() = coinTransactions.values.sum().coerceAtLeast(0)

    val winRatePercent: Int
        get() = if (gamesPlayed == 0) 0 else ((gamesWon * 100.0) / gamesPlayed).toInt()

    val bidAccuracyPercent: Int
        get() = if (roundsPlayed == 0) 0 else ((exactBidsHit * 100.0) / roundsPlayed).toInt()
}

data class BadgeReward(
    val symbol: String,
    val label: String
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
    const val DAILY_EXACT_BID_QUEST = 10
    const val LESSON_COMPLETION = 10

    fun exactBidReward(exactHits: Int): Int =
        exactHits.coerceAtLeast(0).coerceAtMost(MAX_EXACT_BID_BONUS) * EXACT_BID
}

enum class CoinCosmeticKind { CARD_BACK, TABLE_THEME }

data class CoinShopItem(
    val id: String,
    val key: String,
    val name: String,
    val description: String,
    val price: Int,
    val kind: CoinCosmeticKind
)

object CoinShopCatalog {
    val items = listOf(
        CoinShopItem("card_back:CRIMSON", "CRIMSON", "Crimson Royal", "Deep crimson with a gold spade and filigree.", 40, CoinCosmeticKind.CARD_BACK),
        CoinShopItem("card_back:SAPPHIRE", "SAPPHIRE", "Midnight Sapphire", "Royal navy with gold star filigree.", 55, CoinCosmeticKind.CARD_BACK),
        CoinShopItem("table_theme:ESPRESSO_LOUNGE", "ESPRESSO_LOUNGE", "Espresso Mahogany", "Dark walnut with a brass edge.", 50, CoinCosmeticKind.TABLE_THEME),
        CoinShopItem("table_theme:MIDNIGHT_VELVET", "MIDNIGHT_VELVET", "Midnight Velvet Table", "Deep navy felt framed in gold.", 85, CoinCosmeticKind.TABLE_THEME),
        CoinShopItem("table_theme:BURGUNDY_PARLOUR", "BURGUNDY_PARLOUR", "Burgundy Parlour Table", "Rich red velvet with gold corner trim.", 110, CoinCosmeticKind.TABLE_THEME),
        CoinShopItem("card_back:IMPERIAL", "IMPERIAL", "Imperial Master", "Royal blue and crimson with gold filigree.", 120, CoinCosmeticKind.CARD_BACK),
        CoinShopItem("card_back:EMERALD", "EMERALD", "Emerald Deck", "Forest green and gold filigree.", 0, CoinCosmeticKind.CARD_BACK),
        CoinShopItem("card_back:GOLD", "GOLD", "Gold Deck", "Brushed brass and ivory.", 0, CoinCosmeticKind.CARD_BACK),
        CoinShopItem("card_back:ONYX", "ONYX", "Onyx Deck", "Charcoal black with gold detailing.", 0, CoinCosmeticKind.CARD_BACK),
        CoinShopItem("table_theme:ROYAL_EMERALD", "ROYAL_EMERALD", "Royal Felt Table", "Classic club emerald.", 0, CoinCosmeticKind.TABLE_THEME)
    )

    fun isOwned(item: CoinShopItem, stats: PlayerStats): Boolean = when (item.kind) {
        CoinCosmeticKind.CARD_BACK -> item.price == 0 || item.key in stats.unlockedCardBacks
        CoinCosmeticKind.TABLE_THEME -> item.price == 0 || item.key in stats.unlockedTableThemes
    }
}

object XpCalculator {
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
