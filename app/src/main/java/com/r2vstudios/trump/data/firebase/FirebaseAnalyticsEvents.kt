package com.r2vstudios.trump.data.firebase

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/** Small guarded entry point for app-specific analytics events. */
object FirebaseAnalyticsEvents {
    fun log(context: Context?, event: String, parameters: Bundle.() -> Unit = {}) {
        if (context == null || !FirebaseAvailability.isConfigured(context)) return
        runCatching {
            FirebaseAnalytics.getInstance(context.applicationContext).logEvent(event, Bundle().apply(parameters))
        }
    }
}
