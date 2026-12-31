package com.r2vstudios.trump.domain.model

internal enum class TrickSchoolLesson(
    val id: String,
    val cardBackKey: String,
    val tableTheme: TableThemeOption
) {
    FOLLOW_SUIT("follow_suit", "RUBY", TableThemeOption.ESPRESSO_LOUNGE),
    USE_TRUMP("use_trump", "EMERALD", TableThemeOption.ROYAL_EMERALD),
    MAKE_BID("make_bid", "GOLD", TableThemeOption.ESPRESSO_LOUNGE),
    TEAM_PLAY("team_play", "GOLD", TableThemeOption.MIDNIGHT_VELVET);

    companion object {
        const val GRADUATION_CARD_BACK_KEY = "ONYX"

        fun fromId(id: String): TrickSchoolLesson? = entries.firstOrNull { it.id == id }

        fun areAllCompleted(completedIds: Set<String>): Boolean =
            entries.all { it.id in completedIds }
    }
}
