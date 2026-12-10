package com.r2vstudios.trump.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.r2vstudios.trump.data.firebase.FirebaseAuthRepository
import com.r2vstudios.trump.data.firebase.FirebaseOnlineMatchRepository
import com.r2vstudios.trump.data.firebase.FirebaseStatsRepository
import com.r2vstudios.trump.data.firebase.FirebaseStoreCatalogRepository
import com.r2vstudios.trump.data.firebase.FirebaseBadgeCatalogRepository
import com.r2vstudios.trump.data.firebase.AppErrorHandler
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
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
    val storeCatalogRepository = FirebaseStoreCatalogRepository(appContext, localStorage)
    val badgeCatalogRepository = FirebaseBadgeCatalogRepository(appContext, localStorage)
    val statsRepository: StatsRepository = FirebaseStatsRepository(
        appContext, localStatsRepository, remoteConfigManager, storeCatalogRepository
    )

    suspend fun purchaseLocalCosmetic(uid: String, displayName: String, item: com.r2vstudios.trump.domain.model.CoinShopItem): Boolean =
        localStatsRepository.purchaseCosmetic(uid, displayName, item)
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
        applicationScope.launch { badgeCatalogRepository.refresh() }
        applicationScope.launch {
            localStorage.migrateAppPreferencesToDataStore()
            localStorage.observeAppPreferences().collect { _appPreferences.value = it }
        }
        applicationScope.launch {
            authRepository.currentUser.collectLatest { user ->
                if (user == null) return@collectLatest
                val beforeFetch = _appPreferences.value
                runCatching { storeCatalogRepository.fetchEquippedAppearance(user.uid) }
                    .onSuccess { cloud ->
                        val current = _appPreferences.value
                        if (cloud == null || current.storeAppearanceUpdatedAtMs > cloud.updatedAtMs ||
                            current.cardBackStyle != beforeFetch.cardBackStyle || current.tableTheme != beforeFetch.tableTheme) {
                            runCatching { storeCatalogRepository.saveEquippedAppearance(user.uid, current) }
                                .onFailure { AppErrorHandler.reportUnexpected(appContext, "sync_store_appearance", it) }
                        } else if (cloud.updatedAtMs > current.storeAppearanceUpdatedAtMs ||
                            cloud.cardBack != current.cardBackStyle || cloud.tableTheme != current.tableTheme) {
                            val merged = current.copy(
                                cardBackStyle = cloud.cardBack,
                                tableTheme = cloud.tableTheme,
                                storeAppearanceUpdatedAtMs = cloud.updatedAtMs
                            )
                            _appPreferences.value = merged
                            localStorage.saveAppPreferences(merged)
                        }
                    }
                    .onFailure { AppErrorHandler.reportUnexpected(appContext, "load_store_appearance", it) }
            }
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
        val previous = _appPreferences.value
        val transformed = transform(previous)
        val updated = if (transformed.cardBackStyle != previous.cardBackStyle ||
            transformed.tableTheme != previous.tableTheme) {
            transformed.copy(storeAppearanceUpdatedAtMs = System.currentTimeMillis())
        } else transformed
        _appPreferences.value = updated
        applicationScope.launch {
            localStorage.saveAppPreferences(updated)
            if (updated.storeAppearanceUpdatedAtMs != previous.storeAppearanceUpdatedAtMs) {
                val user = authRepository.currentUser.firstOrNull()
                if (user != null) runCatching { storeCatalogRepository.saveEquippedAppearance(user.uid, updated) }
                    .onFailure { AppErrorHandler.reportUnexpected(appContext, "save_store_appearance", it) }
            }
        }
        soundEffectsManager.setMuted(!updated.soundEnabled)
        soundEffectsManager.setMusicEnabled(updated.musicEnabled)
        if (!updated.notificationsEnabled) {
            NotificationHelper.cancelActiveMatchNotifications(appContext)
            NotificationHelper.cancelScheduledReminder(appContext)
        }
    }

    fun refreshStoreCatalog(force: Boolean = false) {
        applicationScope.launch { storeCatalogRepository.refresh(force) }
    }

    fun refreshBadgeCatalog(force: Boolean = false) {
        applicationScope.launch { badgeCatalogRepository.refresh(force) }
    }
}
