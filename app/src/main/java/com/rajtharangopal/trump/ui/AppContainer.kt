package com.rajtharangopal.trump.ui

import android.content.Context
import com.rajtharangopal.trump.data.firebase.FirebaseAuthRepository
import com.rajtharangopal.trump.data.firebase.FirebaseOnlineMatchRepository
import com.rajtharangopal.trump.data.firebase.FirebaseStatsRepository
import com.rajtharangopal.trump.data.firebase.RemoteConfigManager
import com.rajtharangopal.trump.data.local.AppPreferences
import com.rajtharangopal.trump.data.local.LocalAuthRepository
import com.rajtharangopal.trump.data.local.LocalStatsRepository
import com.rajtharangopal.trump.data.local.LocalStorage
import com.rajtharangopal.trump.domain.repository.AuthRepository
import com.rajtharangopal.trump.domain.repository.OnlineMatchRepository
import com.rajtharangopal.trump.domain.repository.StatsRepository
import com.rajtharangopal.trump.ui.sound.SoundEffectsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val localStorage = LocalStorage(appContext)
    private val localAuthRepository = LocalAuthRepository(localStorage)
    private val localStatsRepository = LocalStatsRepository(localStorage)

    val authRepository: AuthRepository = FirebaseAuthRepository(appContext, localAuthRepository)
    val statsRepository: StatsRepository = FirebaseStatsRepository(appContext, localStorage, localStatsRepository)
    val onlineMatchRepository: OnlineMatchRepository = FirebaseOnlineMatchRepository(appContext)
    val remoteConfigManager: RemoteConfigManager = RemoteConfigManager(appContext)
    val soundEffectsManager: SoundEffectsManager = SoundEffectsManager()

    private val _appPreferences = MutableStateFlow(localStorage.getAppPreferences())
    val appPreferences: StateFlow<AppPreferences> = _appPreferences.asStateFlow()

    init {
        soundEffectsManager.setMuted(!_appPreferences.value.soundEnabled)
    }

    fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        val updated = transform(_appPreferences.value)
        _appPreferences.value = updated
        localStorage.saveAppPreferences(updated)
        soundEffectsManager.setMuted(!updated.soundEnabled)
    }
}
