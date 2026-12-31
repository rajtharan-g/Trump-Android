package com.r2vstudios.trump.ui.screens.lobby

import com.r2vstudios.trump.domain.model.QuickMode
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.data.local.activePlayerHandle
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.firebase.FriendsRepository
import com.r2vstudios.trump.data.firebase.friendError
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.data.firebase.FirebaseAnalyticsEvents
import com.r2vstudios.trump.data.firebase.RemoteConfigManager
import com.r2vstudios.trump.domain.model.GuestNameGenerator
import com.r2vstudios.trump.domain.model.OnlineRoom
import com.r2vstudios.trump.domain.model.RoomStatus
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.OnlineMatchRepository
import com.r2vstudios.trump.notifications.NotificationCategory
import com.r2vstudios.trump.notifications.InviteStatus
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.notifications.NotificationInboxStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random

class OnlineLobbyViewModel(
    private val authRepository: AuthRepository,
    private val onlineMatchRepository: OnlineMatchRepository,
    val appPreferences: StateFlow<AppPreferences>,
    private val remoteConfig: RemoteConfigManager,
    private val appContext: Context? = null
) : ViewModel() {

    val isOnlineAvailable: Boolean
        get() = onlineMatchRepository.isOnlineBackendAvailable

    val hasRealtimeDatabaseConfigured: Boolean
        get() = onlineMatchRepository.hasRealtimeDatabaseConfigured

    private val _currentRoom = MutableStateFlow<OnlineRoom?>(null)
    val currentRoom: StateFlow<OnlineRoom?> = _currentRoom.asStateFlow()

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearError() {
        _errorMessage.value = null
    }

    private val _startedRoomCode = MutableStateFlow<String?>(null)
    val startedRoomCode: StateFlow<String?> = _startedRoomCode.asStateFlow()

    private val _isMatchingPlayers = MutableStateFlow(false)
    val isMatchingPlayers: StateFlow<Boolean> = _isMatchingPlayers.asStateFlow()

    private var roomListenerJob: Job? = null
    private var countdownJob: Job? = null
    private var quickMatchJob: Job? = null
    private var startingRoomCode: String? = null

    init {
        viewModelScope.launch {
            authRepository.currentUser.collectLatest { user ->
                _currentUser.value = user?.copy(
                    avatarIcon = appPreferences.value.avatarIcon,
                    countryCode = appPreferences.value.countryCode
                        .takeIf { appPreferences.value.showCountryInOnline }
                        .orEmpty()
                )
            }
        }
    }

    fun startQuickMatch(totalRounds: Int = 3, mode: QuickMode = QuickMode.INDIVIDUAL) {
        if (_currentRoom.value != null || _isBusy.value) return
        quickMatchJob?.cancel()
        quickMatchJob = viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            FirebaseAnalyticsEvents.log(appContext, "matchmaking_started") { putInt("round_count", totalRounds) }
            val user = ensureUser() ?: run {
                _isBusy.value = false
                return@launch
            }
            onlineMatchRepository.findOrJoinQuickMatch(user, totalRounds, mode)
                .onSuccess { room ->
                    FirebaseAnalyticsEvents.log(appContext, "matchmaking_completed") {
                        putInt("round_count", totalRounds)
                        putBoolean("room_reused", room.seats.size > 1)
                    }
                    _currentRoom.value = room
                    observeRoom(room.roomCode)
                    if (room.isPublicMatchmaking) {
                        scheduleBotFillFallback(room)
                    }
                }
                .onFailure {
                    FirebaseAnalyticsEvents.log(appContext, "matchmaking_failed") { putInt("round_count", totalRounds) }
                    _errorMessage.value = errorText("quick_match", it)
                }
            _isBusy.value = false
        }
    }


    private val _inviteNotice = MutableStateFlow<String?>(null)
    val inviteNotice = _inviteNotice.asStateFlow()

    fun showInviteResult() {
        _inviteNotice.value = appContext?.getString(R.string.friends_invite_sent)
    }

    /** [inviteFriend] may hold several player ids separated by commas, for example after a match. */
    fun createPrivateRoom(totalRounds: Int = 3, inviteFriend: String = "", isRematch: Boolean = false) {
        if (_isBusy.value || _currentRoom.value != null) return
        _inviteNotice.value = null
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val user = ensureUser() ?: run {
                _isBusy.value = false
                return@launch
            }
            onlineMatchRepository.createRoom(user, totalRounds = totalRounds)
                .onSuccess { room ->
                    FirebaseAnalyticsEvents.log(appContext, "private_room_created") { putInt("round_count", totalRounds) }
                    observeRoom(room.roomCode)
                    var sent = 0
                    var failure: Throwable? = null
                    inviteFriend.split(",").filter { it.isNotBlank() }.forEach { friend ->
                        try {
                            FriendsRepository(user.uid).invite(friend, room.roomCode)
                            sent++
                        } catch (error: kotlinx.coroutines.CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            failure = error
                        }
                    }
                    if (sent > 0) showInviteResult()
                    failure?.let { error ->
                        // After a match, some players may not be friends. The room code still works for them.
                        if (isRematch) {
                            _inviteNotice.value = appContext?.getString(R.string.online_lobby_rematch_share)
                        } else {
                            _errorMessage.value = appContext?.getString(error.friendError())
                        }
                    }
                }
                .onFailure {
                    FirebaseAnalyticsEvents.log(appContext, "online_action_failed") { putString("action", "create_room") }
                    _errorMessage.value = errorText("create_room", it)
                }
            _isBusy.value = false
        }
    }


    fun joinRoom(roomCode: String, inviteHost: String = "") {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            val user = ensureUser() ?: run {
                _isBusy.value = false
                return@launch
            }
            onlineMatchRepository.joinRoom(roomCode, user, inviteHost)
                .onSuccess { room ->
                    FirebaseAnalyticsEvents.log(appContext, "private_room_joined") { putString("entry_method", "code") }
                    observeRoom(room.roomCode)
                    answerInvite(room.roomCode, InviteStatus.JOINED)
                    if (inviteHost.isNotBlank()) {
                        dismissInviteAsync(user.uid, inviteHost, room.roomCode)
                    }
                }
                .onFailure {
                    if (inviteHost.isNotBlank() && isTerminalInviteFailure(it)) {
                        answerInvite(roomCode, InviteStatus.MISSED)
                        dismissInviteAsync(user.uid, inviteHost, roomCode)
                    }
                    FirebaseAnalyticsEvents.log(appContext, "online_action_failed") { putString("action", "join_room") }
                    _errorMessage.value = errorText("join_room", it)
                }
            _isBusy.value = false
        }
    }


    private fun answerInvite(roomCode: String, status: InviteStatus) {
        appContext?.let { NotificationInboxStore.get(it).answerInvite(roomCode, status) }
    }

    private fun dismissInviteAsync(uid: String, inviteHost: String, roomCode: String) {
        viewModelScope.launch {
            try {
                FriendsRepository(uid).dismissInvite(inviteHost, roomCode)
            } catch (error: kotlinx.coroutines.CancellationException) {
                throw error
            } catch (error: Exception) {
                appContext?.let { AppErrorHandler.reportUnexpected(it, "dismiss_invite", error) }
            }
        }
    }

    private fun isTerminalInviteFailure(error: Throwable): Boolean =
        error is IllegalStateException || error is IllegalArgumentException

    fun toggleReady(ready: Boolean) {
        val room = _currentRoom.value ?: return
        val uid = _currentUser.value?.uid ?: return
        viewModelScope.launch {
            onlineMatchRepository.toggleReady(room.roomCode, uid, ready)
                .onFailure { _errorMessage.value = errorText("set_ready", it) }
        }
    }

    fun startMatchWithBotFill(teamMode: Boolean = false, partnerId: String? = null) {
        val room = _currentRoom.value ?: return
        if (startingRoomCode == room.roomCode) return
        startingRoomCode = room.roomCode
        countdownJob?.cancel()
        _isMatchingPlayers.value = false
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            onlineMatchRepository.fillEmptySeatsWithBotsAndStart(room.roomCode, if (room.isPublicMatchmaking) room.quickMode.teams else teamMode, partnerId)
                .onFailure {
                    _errorMessage.value = errorText("start_room", it)
                    startingRoomCode = null
                }
            _isBusy.value = false
        }
    }


    fun leaveRoom() {
        val room = _currentRoom.value ?: return
        val uid = _currentUser.value?.uid ?: return
        countdownJob?.cancel()
        roomListenerJob?.cancel()
        _isMatchingPlayers.value = false
        _isBusy.value = false
        _currentRoom.value = null
        _startedRoomCode.value = null
        startingRoomCode = null
        viewModelScope.launch {
            onlineMatchRepository.leaveRoom(room.roomCode, uid)
        }
    }

    fun closeRoom() {
        val room = _currentRoom.value ?: return
        val uid = _currentUser.value?.uid ?: return
        countdownJob?.cancel()
        roomListenerJob?.cancel()
        _isMatchingPlayers.value = false
        _isBusy.value = false
        _currentRoom.value = null
        _startedRoomCode.value = null
        startingRoomCode = null
        viewModelScope.launch {
            onlineMatchRepository.closeRoom(room.roomCode, uid)
        }
    }

    fun cancelQuickMatchOrLeave() {
        quickMatchJob?.cancel()
        quickMatchJob = null
        countdownJob?.cancel()
        _isMatchingPlayers.value = false
        if (_currentRoom.value != null) {
            leaveRoom()
        } else {
            roomListenerJob?.cancel()
            _isBusy.value = false
        }
    }


    fun clearStartedNavigationFlag() {
        _startedRoomCode.value = null
    }

    private fun scheduleBotFillFallback(initialRoom: OnlineRoom) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            _isMatchingPlayers.value = true
            val uid = _currentUser.value?.uid
            val shouldStartBotFill = uid == initialRoom.hostId &&
                initialRoom.seats.size == 1 &&
                withTimeoutOrNull(2_000L) { onlineMatchRepository.hasOtherOnlinePlayers(initialRoom.hostId) } == false
            val latestRoom = _currentRoom.value
            val canStartBotFill = shouldStartBotFill &&
                latestRoom?.roomCode == initialRoom.roomCode && latestRoom.seats.size == 1
            val waitRange = remoteConfig.quickMatchWaitRangeMs
            val waitMillis = if (canStartBotFill) 0L else Random.nextLong(waitRange.first, waitRange.last + 1L)
            var elapsed = 0L
            while (elapsed < waitMillis) {
                val latest = _currentRoom.value ?: initialRoom
                if (latest.status != RoomStatus.WAITING) {
                    _isMatchingPlayers.value = false
                    return@launch
                }
                if (latest.seats.size >= 4) {
                    _isMatchingPlayers.value = false
                    if (latest.hostId == _currentUser.value?.uid) {
                        startMatchWithBotFill()
                    }
                    return@launch
                }
                val step = minOf(250L, waitMillis - elapsed)
                delay(step)
                elapsed += step
            }
            _isMatchingPlayers.value = false
            val latest = _currentRoom.value
            if (latest != null && latest.status == RoomStatus.WAITING && latest.hostId == _currentUser.value?.uid) {
                startMatchWithBotFill()
            }
        }
    }

    private fun errorText(operation: String, error: Throwable): String =
        appContext?.let { AppErrorHandler.message(it, operation, error) }
            ?: "Something went wrong. Please try again."

    private suspend fun ensureUser(): UserProfile? {
        val prefs = appPreferences.value
        val base = _currentUser.value ?: authRepository.currentUser.firstOrNull()
            ?: authRepository.signInAsGuest(GuestNameGenerator.next()).getOrElse {
                _errorMessage.value = errorText("sign_in_for_online", it)
                return null
            }
        val profile = base.copy(
            displayName = prefs.activePlayerHandle(base),
            avatarIcon = prefs.avatarIcon,
            countryCode = prefs.countryCode.takeIf { prefs.showCountryInOnline }.orEmpty()
        )
        _currentUser.value = profile
        return profile
    }

    private fun observeRoom(roomCode: String) {
        roomListenerJob?.cancel()
        roomListenerJob = viewModelScope.launch {
            onlineMatchRepository.observeRoom(roomCode)
                .catch { _errorMessage.value = errorText("observe_room", it) }
                .collectLatest { room ->
                val previous = _currentRoom.value
                _currentRoom.value = room
                if (room?.status == RoomStatus.IN_GAME) {
                    countdownJob?.cancel()
                    _isMatchingPlayers.value = false
                    val initialState = withTimeoutOrNull(remoteConfig.onlineMatchStartTimeoutMs) {
                        onlineMatchRepository.observeMatchState(room.roomCode)
                            .catch { _errorMessage.value = errorText("load_match", it) }
                            .firstOrNull { it != null }
                    }
                    if (initialState != null && _currentRoom.value?.status == RoomStatus.IN_GAME) {
                        _startedRoomCode.value = room.roomCode
                    } else if (initialState == null && _errorMessage.value == null) {
                        _errorMessage.value = "The match is taking too long to start. Please try again."
                    }
                    val transitionedFromWait = previous == null || previous.status == RoomStatus.WAITING
                    if (transitionedFromWait && !NotificationHelper.isAppInForeground && appContext != null) {
                        NotificationHelper.showLocalNotification(
                            context = appContext,
                            notificationId = NotificationHelper.NOTIF_ID_LOBBY_READY,
                            title = "Table Ready · Match Starting",
                            body = "All players are seated in Room ${room.roomCode} — tap to join your hand.",
                            roomCode = room.roomCode,
                            category = NotificationCategory.TABLE_INVITE,
                            recordInInbox = false
                        )
                    }
                } else if (room != null &&
                    room.isPublicMatchmaking &&
                    (room.seats.size >= 4 || previous?.hostId != room.hostId && countdownJob?.isActive != true) &&
                    room.hostId == _currentUser.value?.uid
                ) {
                    startMatchWithBotFill()
                }
            }
        }
    }

    override fun onCleared() {
        quickMatchJob?.cancel()
        countdownJob?.cancel()
        roomListenerJob?.cancel()
        super.onCleared()
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val onlineMatchRepository: OnlineMatchRepository,
        private val appPreferences: StateFlow<AppPreferences>,
        private val remoteConfig: RemoteConfigManager,
        private val appContext: Context? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OnlineLobbyViewModel(authRepository, onlineMatchRepository, appPreferences, remoteConfig, appContext) as T
        }
    }

}
