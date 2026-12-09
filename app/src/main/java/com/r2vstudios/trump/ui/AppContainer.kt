package com.r2vstudios.trump.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.r2vstudios.trump.data.firebase.FirebaseAuthRepository
import com.r2vstudios.trump.data.firebase.FirebaseOnlineMatchRepository
import com.r2vstudios.trump.data.firebase.FirebaseStatsRepository
import com.r2vstudios.trump.data.firebase.RemoteConfigManager
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.data.local.LocalAuthRepository
import com.r2vstudios.trump.data.local.LocalStatsRepository
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.data.local.TrumpDatabase
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.OnlineMatchRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.notifications.NotificationInboxStore
import com.r2vstudios.trump.ui.sound.SoundEffectsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val localStorage = LocalStorage(appContext)
    private val database = TrumpDatabase.get(appContext)
    private val localAuthRepository = LocalAuthRepository(localStorage)
    private val localStatsRepository = LocalStatsRepository(localStorage, database)

    val authRepository: AuthRepository = FirebaseAuthRepository(appContext, localAuthRepository)
    val remoteConfigManager: RemoteConfigManager = RemoteConfigManager(appContext)
    val statsRepository: StatsRepository = FirebaseStatsRepository(appContext, localStatsRepository, remoteConfigManager)
    val onlineMatchRepository: OnlineMatchRepository = FirebaseOnlineMatchRepository(appContext)
    val soundEffectsManager: SoundEffectsManager = SoundEffectsManager()
    val notificationInbox: NotificationInboxStore = NotificationInboxStore.get(appContext).apply {
        seedInitialIfNeeded()
    }

    private val _appPreferences = MutableStateFlow(localStorage.getAppPreferences())
    val appPreferences: StateFlow<AppPreferences> = _appPreferences.asStateFlow()

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isNetworkOnline = MutableStateFlow(checkNetworkConnected())
    val isNetworkOnline: StateFlow<Boolean> = _isNetworkOnline.asStateFlow()

    init {
        applicationScope.launch {
            localStorage.migrateAppPreferencesToDataStore()
            localStorage.observeAppPreferences().collect { _appPreferences.value = it }
        }
        soundEffectsManager.setMuted(!_appPreferences.value.soundEnabled)
        soundEffectsManager.setMusicEnabled(_appPreferences.value.musicEnabled)
        registerNetworkMonitor()
    }

    private fun checkNetworkConnected(): Boolean {
        val cm = connectivityManager ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun registerNetworkMonitor() {
        val cm = connectivityManager ?: return
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isNetworkOnline.value = checkNetworkConnected()
                }

                override fun onLost(network: Network) {
                    _isNetworkOnline.value = checkNetworkConnected()
                }

                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    _isNetworkOnline.value =
                        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            })
        }
    }

    fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        val updated = transform(_appPreferences.value)
        _appPreferences.value = updated
        applicationScope.launch { localStorage.saveAppPreferences(updated) }
        soundEffectsManager.setMuted(!updated.soundEnabled)
        soundEffectsManager.setMusicEnabled(updated.musicEnabled)
        if (!updated.notificationsEnabled) {
            NotificationHelper.cancelActiveMatchNotifications(appContext)
            NotificationHelper.cancelScheduledReminder(appContext)
        }
    }
}
