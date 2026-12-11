package com.r2vstudios.trump.domain.model

enum class DailyQuestGoal {
    EXACT_BID
}

data class DailyQuestConfig(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val goal: DailyQuestGoal
)

sealed interface DailyQuestLoadState {
    data object Loading : DailyQuestLoadState
    data class Available(val quest: DailyQuestConfig) : DailyQuestLoadState
    data object Unavailable : DailyQuestLoadState
}
