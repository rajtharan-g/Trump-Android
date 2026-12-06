package com.r2vstudios.trump.ui

import android.content.Context
import com.r2vstudios.trump.data.firebase.FirebaseAuthRepository
import com.r2vstudios.trump.data.firebase.FirebaseOnlineMatchRepository
import com.r2vstudios.trump.data.firebase.FirebaseStatsRepository
import com.r2vstudios.trump.data.firebase.RemoteConfigManager
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.data.local.LocalAuthRepository
import com.r2vstudios.trump.data.local.LocalStatsRepository
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.OnlineMatchRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import com.r2vstudios.trump.ui.sound.SoundEffectsManager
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
