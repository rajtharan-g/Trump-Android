package com.r2vstudios.trump

import android.app.Application
import com.google.android.gms.games.PlayGamesSdk
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.r2vstudios.trump.data.firebase.FirebaseAvailability
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.ui.AppContainer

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
        if (BuildConfig.FLAVOR == "prod") {
            runCatching { PlayGamesSdk.initialize(this) }
        }
        container = AppContainer(this)
    }
}
