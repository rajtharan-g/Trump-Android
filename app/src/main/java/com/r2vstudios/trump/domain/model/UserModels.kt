package com.r2vstudios.trump.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val uid: String,
    val displayName: String,
    val email: String? = null,
    val isGuest: Boolean = true,
    val isCloudBacked: Boolean = false,
    val photoUrl: String? = null
)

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
    val lastUpdatedEpochMs: Long = 0L
) {
    val level: Int get() = experiencePoints / 100 + 1
    val levelProgressPercent: Int get() = experiencePoints % 100
    val winRatePercent: Int
        get() = if (gamesPlayed == 0) 0 else ((gamesWon * 100.0) / gamesPlayed).toInt()

    val bidAccuracyPercent: Int
        get() = if (roundsPlayed == 0) 0 else ((exactBidsHit * 100.0) / roundsPlayed).toInt()
}

@Serializable
data class MatchHistoryEntry(
    val id: String,
    val mode: GameMode,
    val roundsPlayed: Int,
    val finalScore: Int,
    val rankPosition: Int,
    val exactBidsInMatch: Int,
    val playedAtEpochMs: Long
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
    val isBot: Boolean = false
) {
    val level: Int get() = experiencePoints / 100 + 1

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
