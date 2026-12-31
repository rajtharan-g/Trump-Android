package com.r2vstudios.trump.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.r2vstudios.trump.data.firebase.FirebaseAuthRepository
import com.r2vstudios.trump.data.firebase.FirebaseAvatarRepository
import com.r2vstudios.trump.data.firebase.FirebaseAvatarCatalogRepository
import com.r2vstudios.trump.data.firebase.FirebaseOnlineMatchRepository
import com.r2vstudios.trump.data.firebase.FirebaseStatsRepository
import com.r2vstudios.trump.data.firebase.FirebaseStoreCatalogRepository
import com.r2vstudios.trump.data.firebase.FirebaseBadgeCatalogRepository
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.data.firebase.RemoteConfigManager
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.data.local.AvatarSelection
import com.r2vstudios.trump.data.local.LocalAuthRepository
import com.r2vstudios.trump.data.local.LocalStatsRepository
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.data.local.activePlayerHandle
import com.r2vstudios.trump.data.local.TrumpDatabase
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.OnlineMatchRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.notifications.NotificationInboxStore
import com.r2vstudios.trump.ui.sound.CommentaryManager
import com.r2vstudios.trump.ui.sound.SoundEffectsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var sessionJob = SupervisorJob(applicationScope.coroutineContext[Job])
    val localStorage = LocalStorage(appContext)
    private val database = TrumpDatabase.get(appContext)
    private val localAuthRepository = LocalAuthRepository(localStorage)
    private val avatarCatalogRepository = FirebaseAvatarCatalogRepository(appContext, localStorage)
    val avatarCatalog = avatarCatalogRepository.catalog
    private val localStatsRepository = LocalStatsRepository(localStorage, database, avatarCatalog)

    val authRepository: AuthRepository = FirebaseAuthRepository(appContext, localAuthRepository)
    val remoteConfigManager: RemoteConfigManager = RemoteConfigManager(appContext)
    private val avatarRepository = FirebaseAvatarRepository(appContext)
    val storeCatalogRepository = FirebaseStoreCatalogRepository(appContext, localStorage, avatarCatalogRepository)
    val badgeCatalogRepository = FirebaseBadgeCatalogRepository(appContext, localStorage)
    val statsRepository: StatsRepository = FirebaseStatsRepository(
        context = appContext,
        localStorage = localStorage,
        localRepo = localStatsRepository,
        remoteConfig = remoteConfigManager,
        storeCatalog = storeCatalogRepository,
        avatarCatalog = avatarCatalogRepository
    )

    val onlineMatchRepository: OnlineMatchRepository = FirebaseOnlineMatchRepository(appContext)
    val soundEffectsManager: SoundEffectsManager = SoundEffectsManager()
    val commentaryManager: CommentaryManager = CommentaryManager(appContext) { _isNetworkOnline.value }
    val notificationInbox: NotificationInboxStore = NotificationInboxStore.get(appContext).apply {
        seedInitialIfNeeded()
    }

    private var devicePreferences = localStorage.getAppPreferences()
    private var avatarUser: UserProfile? = null
    private var avatarSelection = localStorage.getAvatarSelection("local_guest") ?: AvatarSelection()
    private val _appPreferences = MutableStateFlow(avatarSelection.applyTo(devicePreferences))
    val appPreferences: StateFlow<AppPreferences> = _appPreferences.asStateFlow()

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _isNetworkOnline = MutableStateFlow(checkNetworkConnected())
    val isNetworkOnline: StateFlow<Boolean> = _isNetworkOnline.asStateFlow()

    init {
        applicationScope.launch { badgeCatalogRepository.refresh() }
        applicationScope.launch(Dispatchers.Main.immediate) {
            localStorage.migrateAppPreferencesToDataStore()
            localStorage.observeAppPreferences().collect {
                devicePreferences = it
                publishPreferences()
            }
        }
        observeSession()
        registerNetworkMonitor()
        publishPreferences()
    }

    private fun observeSession() {
        applicationScope.launch(sessionJob + Dispatchers.Main.immediate) {
            authRepository.currentUser.collectLatest { user ->
                val previous = avatarUser
                val guestUid = if (previous?.isGuest == false) null else previous?.uid ?: "local_guest"
                val guestSelection = guestUid?.let(localStorage::getAvatarSelection)
                avatarUser = user
                avatarSelection = user?.let { active ->
                    localStorage.getAvatarSelection(active.uid)
                        ?: localStorage.claimLegacyAvatarSelection(active.uid)
                        ?: guestSelection?.takeIf { guestUid != active.uid && !active.isGuest }
                            ?.also { selection -> localStorage.saveAvatarSelection(active.uid, selection) }
                } ?: localStorage.getAvatarSelection("local_guest") ?: AvatarSelection()
                publishPreferences()
                if (user == null || user.isGuest) return@collectLatest
                var migrationPending = localStorage.getAvatarSelection(user.uid) != null
                avatarRepository.observe(user.uid)
                    .catch { AppErrorHandler.reportUnexpected(appContext, "load_equipped_avatar", it) }
                    .collect { snapshot ->
                        val selection = snapshot.selection
                        if (selection != null) {
                            migrationPending = false
                            localStorage.saveAvatarSelection(user.uid, selection)
                            avatarSelection = selection
                            publishPreferences()
                        } else if (migrationPending && snapshot.confirmedMissing) {
                            val saved = localStorage.getAvatarSelection(user.uid)
                            if (saved != null) {
                                runCatching { avatarRepository.seedIfMissing(user.uid, saved) }
                                    .onFailure {
                                        if (it is kotlinx.coroutines.CancellationException) throw it
                                        AppErrorHandler.reportUnexpected(appContext, "sync_equipped_avatar", it)
                                    }
                            }
                        }
                    }
            }
        }
        applicationScope.launch(sessionJob) {
            combine(authRepository.currentUser, isNetworkOnline) { user, online ->
                user to online
            }.collectLatest { (user, online) ->
                if (!online) return@collectLatest
                avatarCatalogRepository.refresh()
                if (user != null) {
                    val displayName = _appPreferences.value.activePlayerHandle(user)
                    if (displayName != user.displayName) {
                        authRepository.updateDisplayName(displayName)
                            .onFailure { AppErrorHandler.reportUnexpected(appContext, "sync_player_name", it) }
                    }
                    runCatching { statsRepository.syncDisplayName(user.uid, displayName) }
                        .onFailure { AppErrorHandler.reportUnexpected(appContext, "sync_player_stats_name", it) }
                }
                if (user != null && !user.isGuest) {
                    statsRepository.syncAccountProgress(user.uid)
                    if ("google.com" in user.authProviderIds) {
                        statsRepository.grantAccountLinkReward(
                            user.uid,
                            _appPreferences.value.activePlayerHandle(user),
                            "✨"
                        )
                    }
                }
            }
        }
        applicationScope.launch(sessionJob + Dispatchers.Main.immediate) {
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
                            devicePreferences = merged.copy(
                                avatarIcon = devicePreferences.avatarIcon,
                                useCustomAvatar = devicePreferences.useCustomAvatar
                            )
                            publishPreferences()
                            localStorage.saveAppPreferences(devicePreferences)
                        }
                    }
                    .onFailure { AppErrorHandler.reportUnexpected(appContext, "load_store_appearance", it) }
            }
        }
    }

    suspend fun signOutAndReset() {
        try {
            sessionJob.cancelAndJoin()
            withTimeoutOrNull(2_000) { NotificationHelper.detachCurrentFcmToken(appContext) }
            // Clear Room before removing legacy data so a retry can safely repeat the reset.
            withContext(Dispatchers.IO) { database.clearAllTables() }
            localStorage.resetForSignOut()
            authRepository.signOut()
            devicePreferences = AppPreferences()
            avatarUser = null
            avatarSelection = AvatarSelection()
            publishPreferences()
            notificationInbox.resetForSignOut()
            NotificationHelper.cancelActiveMatchNotifications(appContext)
            NotificationHelper.cancelScheduledReminder(appContext)
        } finally {
            sessionJob = SupervisorJob(applicationScope.coroutineContext[Job])
            observeSession()
        }
    }

    private fun checkNetworkConnected(): Boolean {
        val cm = connectivityManager ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasValidatedInternet()
    }

    private fun NetworkCapabilities.hasValidatedInternet(): Boolean =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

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
                        capabilities.hasValidatedInternet()
                }
            })
        }
    }

    fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        if (!sessionJob.isActive) return
        val previous = _appPreferences.value
        val transformed = transform(previous)
        val updated = if (transformed.cardBackStyle != previous.cardBackStyle ||
            transformed.tableTheme != previous.tableTheme) {
            transformed.copy(storeAppearanceUpdatedAtMs = System.currentTimeMillis())
        } else transformed
        val chosenAvatar = AvatarSelection(updated.avatarIcon, updated.useCustomAvatar)
        val owner = avatarUser
        if (chosenAvatar != avatarSelection) {
            localStorage.saveAvatarSelection(owner?.uid ?: "local_guest", chosenAvatar)
            avatarSelection = chosenAvatar
            if (owner != null && !owner.isGuest) {
                avatarRepository.save(owner.uid, chosenAvatar)?.addOnFailureListener {
                    AppErrorHandler.reportUnexpected(appContext, "save_equipped_avatar", it)
                }
            }
        }
        devicePreferences = updated.copy(
            avatarIcon = devicePreferences.avatarIcon,
            useCustomAvatar = devicePreferences.useCustomAvatar
        )
        publishPreferences()
        val savedPreferences = devicePreferences
        applicationScope.launch(sessionJob) {
            localStorage.saveAppPreferences(savedPreferences)
            if (updated.friendInvitesEnabled != previous.friendInvitesEnabled ||
                updated.notificationsEnabled != previous.notificationsEnabled
            ) {
                NotificationHelper.syncCurrentFcmToken(appContext, authRepository.currentUser.firstOrNull()?.uid)
            }
            if (updated.playerHandle != previous.playerHandle) {
                val user = authRepository.currentUser.firstOrNull()
                if (user != null) {
                    val displayName = updated.activePlayerHandle(user)
                    authRepository.updateDisplayName(displayName)
                        .onFailure { AppErrorHandler.reportUnexpected(appContext, "sync_player_name", it) }
                    runCatching { statsRepository.syncDisplayName(user.uid, displayName) }
                        .onFailure { AppErrorHandler.reportUnexpected(appContext, "sync_player_stats_name", it) }
                }
            }
            if (updated.storeAppearanceUpdatedAtMs != previous.storeAppearanceUpdatedAtMs) {
                val user = authRepository.currentUser.firstOrNull()
                if (user != null) runCatching { storeCatalogRepository.saveEquippedAppearance(user.uid, updated) }
                    .onFailure { AppErrorHandler.reportUnexpected(appContext, "save_store_appearance", it) }
            }
        }
        if (!updated.notificationsEnabled) {
            NotificationHelper.cancelActiveMatchNotifications(appContext)
            NotificationHelper.cancelScheduledReminder(appContext)
        }
    }

    private fun publishPreferences() {
        val preferences = avatarSelection.applyTo(devicePreferences)
        _appPreferences.value = preferences
        soundEffectsManager.setMuted(!preferences.soundEnabled)
        soundEffectsManager.setBackgroundMusic(preferences.backgroundMusicTrack.takeIf { preferences.musicEnabled })
        commentaryManager.setEnabled(false) // Commentary feature kept off for now
    }

    fun refreshStoreCatalog(force: Boolean = false) {
        applicationScope.launch {
            avatarCatalogRepository.refresh()
            storeCatalogRepository.refresh(force)
        }
    }

    fun refreshBadgeCatalog(force: Boolean = false) {
        applicationScope.launch { badgeCatalogRepository.refresh(force) }
    }
}
