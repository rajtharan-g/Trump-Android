package com.rajtharangopal.trump

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.rajtharangopal.trump.data.firebase.FirebaseAvailability
import com.rajtharangopal.trump.notifications.NotificationHelper
import com.rajtharangopal.trump.ui.AppContainer

class TrumpApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        if (FirebaseAvailability.isConfigured(this)) {
            runCatching {
                FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = true
            }
        }
        runCatching { PlayGamesSdk.initialize(this) }
        container = AppContainer(this)
    }
}
