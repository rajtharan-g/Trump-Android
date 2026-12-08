package com.r2vstudios.trump.ui.screens.game

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.r2vstudios.trump.data.firebase.FirebaseAvailability
import com.r2vstudios.trump.domain.model.MatchState

internal object GameplayFunnelAnalytics {
    fun log(context: Context, event: String, state: MatchState, bid: Int? = null) {
        if (!FirebaseAvailability.isConfigured(context)) return
        runCatching {
            val parameters = Bundle().apply {
                putString("game_mode", state.config.mode.name.lowercase())
                putInt("round_count", state.totalRounds)
                putInt("round_number", state.currentRound)
                putBoolean("guided_practice", state.config.isGuidedPractice)
                bid?.let { putInt("bid", it) }
            }
            FirebaseAnalytics.getInstance(context).logEvent(event, parameters)
        }
    }
}
