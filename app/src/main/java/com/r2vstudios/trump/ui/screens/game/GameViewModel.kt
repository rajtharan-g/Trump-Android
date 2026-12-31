package com.r2vstudios.trump.ui.screens.game

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.data.firebase.RemoteConfigManager
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.data.local.activePlayerHandle
import com.r2vstudios.trump.domain.engine.BotAi
import com.r2vstudios.trump.domain.engine.RuleEngine
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchConfig
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.MatchXpBreakdown
import com.r2vstudios.trump.domain.model.TableEmote
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.OnlineMatchRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import com.r2vstudios.trump.notifications.NotificationCategory
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.ui.sound.SoundEffectsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val ONLINE_REJOIN_CHECK_MS = 10_000L

class GameViewModel(
    private val authRepository: AuthRepository,
    private val statsRepository: StatsRepository,
    private val onlineMatchRepository: OnlineMatchRepository,
    private val soundEffects: SoundEffectsManager,
    private val localStorage: LocalStorage,
    private val remoteConfig: RemoteConfigManager,
    private val isNetworkOnline: StateFlow<Boolean>
) : ViewModel() {

    private val _matchState = MutableStateFlow<MatchState?>(null)
    val matchState: StateFlow<MatchState?> = _matchState.asStateFlow()

    private val _localOnlinePlayerId = MutableStateFlow<String?>(null)
    val localOnlinePlayerId: StateFlow<String?> = _localOnlinePlayerId.asStateFlow()

    private val _isOnlineHost = MutableStateFlow(false)
    val isOnlineHost: StateFlow<Boolean> = _isOnlineHost.asStateFlow()

    private val _awayPlayerIds = MutableStateFlow<Set<String>>(emptySet())
    val awayPlayerIds: StateFlow<Set<String>> = _awayPlayerIds.asStateFlow()

    private val _isRemovedForInactivity = MutableStateFlow(false)
    val isRemovedForInactivity: StateFlow<Boolean> = _isRemovedForInactivity.asStateFlow()

    private val _seatReclaimPendingTurns = MutableStateFlow<Int?>(null)
    val seatReclaimPendingTurns: StateFlow<Int?> = _seatReclaimPendingTurns.asStateFlow()

    private val _infoBanner = MutableStateFlow<String?>(null)
    val infoBanner: StateFlow<String?> = _infoBanner.asStateFlow()

    private val _pendingLocalMatch = MutableStateFlow(
        localStorage.getPendingLocalMatch()?.takeIf { it.phase != GamePhase.MATCH_OVER }
    )
    val pendingLocalMatch: StateFlow<MatchState?> = _pendingLocalMatch.asStateFlow()

    /** An online match this player was in when the app closed, if their seat is still there. */
    private val _pendingOnlineMatch = MutableStateFlow<MatchState?>(null)
    val pendingOnlineMatch: StateFlow<MatchState?> = _pendingOnlineMatch.asStateFlow()

    private val _isPublicTable = MutableStateFlow(false)
    val isPublicTable: StateFlow<Boolean> = _isPublicTable.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _bidSecondsRemaining = MutableStateFlow<Int?>(null)
    val bidSecondsRemaining: StateFlow<Int?> = _bidSecondsRemaining.asStateFlow()

    private val _playSecondsRemaining = MutableStateFlow<Int?>(null)
    val playSecondsRemaining: StateFlow<Int?> = _playSecondsRemaining.asStateFlow()

    private val _isGuidedPractice = MutableStateFlow(false)
    val isGuidedPractice: StateFlow<Boolean> = _isGuidedPractice.asStateFlow()

    private val _nextRoundSecondsRemaining = MutableStateFlow<Int?>(null)
    val nextRoundSecondsRemaining: StateFlow<Int?> = _nextRoundSecondsRemaining.asStateFlow()
    val nextRoundCountdownSeconds: Int get() = NEXT_ROUND_COUNTDOWN_SECONDS

    private var isSoloPausedInBackground = false
    private var pendingOnlineMoveKey: String? = null
    @Volatile
    private var isAppInForeground = true

    fun onAppBackgrounded() {
        isAppInForeground = false
        if (updateAttachedRoomPresence(isAway = true)) return
        val state = _matchState.value ?: return
        // Offline / Solo / Pass & Play: suspend timers cleanly & save RAM-kill recovery snapshot
        isSoloPausedInBackground = true
        if (state.phase != GamePhase.MATCH_OVER) {
            localStorage.savePendingLocalMatch(state)
            _pendingLocalMatch.value = state
        }
        automationJob?.cancel()
        bidTimerJob?.cancel()
        playTimerJob?.cancel()
        nextRoundTimerJob?.cancel()
    }

    fun onAppForegrounded() {
        isAppInForeground = true
        val state = _matchState.value
        if (state == null) {
            updateAttachedRoomPresence(isAway = false)
            return
        }
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            val roomCode = state.config.onlineRoomCode
            val uid = _localOnlinePlayerId.value
            if (!roomCode.isNullOrBlank() && !uid.isNullOrBlank()) {
                handleOnlineReturn(state, roomCode, uid)
                scheduleHostHandoverIfNeeded()
                if (_isOnlineHost.value) {
                    scheduleOnlineHostAutomationIfNeeded(roomCode, state)
                }
            }
            return
        }
        if (!isSoloPausedInBackground) return
        isSoloPausedInBackground = false
        scheduleSoloAutomationAndTimers(state)
    }

    private fun onNetworkRestored() {
        val roomCode = attachedOnlineRoomCode ?: return
        val state = _matchState.value
        if (state == null || !isAppInForeground) {
            updateAttachedRoomPresence(isAway = !isAppInForeground)
        } else {
            _localOnlinePlayerId.value?.let { handleOnlineReturn(state, roomCode, it) }
        }
        if (state != null) {
            scheduleOnlineHumanTimersIfNeeded(roomCode, state)
            scheduleOnlineHostAutomationIfNeeded(
                roomCode, state, rescueDelayMs = if (_isOnlineHost.value) null else 4500L
            )
            scheduleInactiveSeatExpiry(roomCode, state)
            scheduleHostHandoverIfNeeded()
        }
    }

    private fun updateAttachedRoomPresence(isAway: Boolean): Boolean {
        val roomCode = attachedOnlineRoomCode ?: return false
        val uid = _localOnlinePlayerId.value ?: return true
        viewModelScope.launch {
            if (isNetworkOnline.value && attachedOnlineRoomCode == roomCode && isAway == !isAppInForeground) {
                onlineMatchRepository.setPlayerAwayStatus(roomCode, uid, isAway)
            }
        }
        return true
    }

    private fun handleOnlineReturn(state: MatchState, roomCode: String, uid: String) {
        if (!isNetworkOnline.value) return
        val me = state.playerById(uid)
        if (me?.isKickedForInactivity == true) {
            _isRemovedForInactivity.value = true
            _seatReclaimPendingTurns.value = null
            viewModelScope.launch {
                onlineMatchRepository.setPlayerAwayStatus(roomCode, uid, isAway = false)
            }
            return
        }
        val hasBotCoverage = me?.isAutoBot == true || (me?.consecutiveAutoTurns ?: 0) > 0
        if (hasBotCoverage) {
            val timedOut = state.phase == GamePhase.MATCH_OVER ||
                (me?.autoBotSinceMs ?: 0L) > 0L &&
                System.currentTimeMillis() - (me?.autoBotSinceMs ?: 0L) >= INACTIVITY_REMOVAL_TIMEOUT_MS
            if (timedOut) {
                _isRemovedForInactivity.value = true
                _seatReclaimPendingTurns.value = null
                viewModelScope.launch {
                    onlineMatchRepository.setPlayerAwayStatus(roomCode, uid, isAway = false)
                    onlineMatchRepository.expireInactiveSeats(roomCode)
                }
            } else {
                _seatReclaimPendingTurns.value = (me?.consecutiveAutoTurns ?: 1).coerceAtLeast(1)
                viewModelScope.launch {
                    onlineMatchRepository.setPlayerAwayStatus(roomCode, uid, isAway = false)
                }
            }
        } else {
            viewModelScope.launch {
                onlineMatchRepository.reclaimOnlineSeat(roomCode, uid)
            }
        }
    }

    fun dismissInfoBanner() {
        _infoBanner.value = null
    }

    fun dismissSeatReclaimPrompt() {
        _seatReclaimPendingTurns.value = null
    }

    fun takeBackOnlineSeat() {
        val state = _matchState.value ?: return
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER && !isNetworkOnline.value) return
        val roomCode = state.config.onlineRoomCode ?: return
        val uid = _localOnlinePlayerId.value ?: return
        val player = state.playerById(uid) ?: return
        val timedOut = player.isKickedForInactivity ||
            state.phase == GamePhase.MATCH_OVER ||
            (player.autoBotSinceMs > 0L &&
                System.currentTimeMillis() - player.autoBotSinceMs >= INACTIVITY_REMOVAL_TIMEOUT_MS)
        if (timedOut) {
            _seatReclaimPendingTurns.value = null
            _isRemovedForInactivity.value = true
            viewModelScope.launch {
                onlineMatchRepository.setPlayerAwayStatus(roomCode, uid, isAway = false)
                onlineMatchRepository.expireInactiveSeats(roomCode)
            }
            return
        }

        viewModelScope.launch {
            val result = onlineMatchRepository.reclaimOnlineSeat(roomCode, uid)
            result.onSuccess {
                _seatReclaimPendingTurns.value = null
                showTransientInfo("Bot covered ${player.consecutiveAutoTurns} turn${if (player.consecutiveAutoTurns == 1) "" else "s"}. You're back in control.")
            }.onFailure { error ->
                if (_matchState.value?.playerById(uid)?.isKickedForInactivity == true) {
                    _seatReclaimPendingTurns.value = null
                    _isRemovedForInactivity.value = true
                } else {
                    showTransientInfo(error.message ?: "Couldn't reclaim your seat. Try again.")
                }
            }
        }
    }

    private fun showTransientInfo(message: String) {
        _infoBanner.value = message
        viewModelScope.launch {
            delay(3500L)
            if (_infoBanner.value == message) {
                _infoBanner.value = null
            }
        }
    }

    fun resumeSavedLocalMatch(): Boolean {
        val saved = localStorage.getPendingLocalMatch()
            ?.takeIf { it.phase != GamePhase.MATCH_OVER && it.config.mode != GameMode.ONLINE_MULTIPLAYER }
            ?: return false
        _isGuidedPractice.value = saved.config.isGuidedPractice
        startMatchJob?.cancel()
        resetOnlineSession()
        cancelAllTurnTimers()
        _errorBanner.value = null
        _infoBanner.value = null
        isSoloPausedInBackground = false
        publishSoloState(saved)
        emitSoundForTransition(null, saved)
        scheduleSoloAutomationAndTimers(saved)
        return true
    }

    /** Looks for an online match to rejoin after a restart. Keeps the saved code while offline. */
    suspend fun refreshPendingOnlineMatch() {
        val roomCode = localStorage.getActiveOnlineRoomCode()
        if (roomCode == null || attachedOnlineRoomCode != null || !isNetworkOnline.value) {
            _pendingOnlineMatch.value = null
            return
        }
        val uid = withTimeoutOrNull(ONLINE_REJOIN_CHECK_MS) {
            authRepository.currentUser.filterNotNull().first().uid
        } ?: return
        val lookup = withTimeoutOrNull(ONLINE_REJOIN_CHECK_MS) {
            runCatching { onlineMatchRepository.observeMatchState(roomCode).first() }
        } ?: return
        val error = lookup.exceptionOrNull()
        if (error is kotlinx.coroutines.CancellationException) throw error
        if (attachedOnlineRoomCode != null) return
        val match = lookup.getOrNull()
        val me = match?.playerById(uid)
        val canRejoin = match != null && match.phase != GamePhase.MATCH_OVER &&
            me != null && !me.isBot && !me.isKickedForInactivity
        _pendingOnlineMatch.value = match.takeIf { canRejoin }
        if (!canRejoin) localStorage.saveActiveOnlineRoomCode(null)
    }

    fun leavePendingOnlineMatch() {
        val roomCode = _pendingOnlineMatch.value?.config?.onlineRoomCode ?: localStorage.getActiveOnlineRoomCode()
        _pendingOnlineMatch.value = null
        localStorage.saveActiveOnlineRoomCode(null)
        if (roomCode == null) return
        viewModelScope.launch {
            val uid = authRepository.currentUser.firstOrNull()?.uid ?: return@launch
            onlineMatchRepository.leaveRoom(roomCode, uid)
        }
    }

    fun saveLocalMatchAndExit() {
        startMatchJob?.cancel()
        cancelAllTurnTimers()
        // Every move is already saved by publishSoloState, so only the table needs clearing.
        _matchState.value = null
        _lastMatchXpBreakdown.value = null
        _infoBanner.value = null
        isSoloPausedInBackground = false
    }

    /** Starts a new local match with the same settings as the one that just ended. */
    fun replaySoloMatch() {
        val config = _matchState.value?.config ?: return
        if (config.mode == GameMode.ONLINE_MULTIPLAYER) return
        startSoloMatch(
            totalRounds = config.totalRounds,
            playerName = config.humanPlayerNames.firstOrNull().orEmpty(),
            botDifficulty = config.botDifficulty,
            guidedPractice = config.isGuidedPractice,
            teamMode = config.teamMode
        )
    }

    fun discardSavedLocalMatch() {
        localStorage.savePendingLocalMatch(null)
        _pendingLocalMatch.value = null
    }

    fun clearLocalMatchOnExit() {
        startMatchJob?.cancel()
        cancelAllTurnTimers()
        _matchState.value = null
        _lastMatchXpBreakdown.value = null
        _infoBanner.value = null
        discardSavedLocalMatch()
    }

    private val _suggestedBid = MutableStateFlow<Int?>(null)
    val suggestedBid: StateFlow<Int?> = _suggestedBid.asStateFlow()

    private val _suggestedPlayCard = MutableStateFlow<Card?>(null)
    val suggestedPlayCard: StateFlow<Card?> = _suggestedPlayCard.asStateFlow()

    private val _activeEmotes = MutableStateFlow<Map<String, TableEmote>>(emptyMap())
    val activeEmotes: StateFlow<Map<String, TableEmote>> = _activeEmotes.asStateFlow()

    private val _lastMatchXpBreakdown = MutableStateFlow<MatchXpBreakdown?>(null)
    val lastMatchXpBreakdown: StateFlow<MatchXpBreakdown?> = _lastMatchXpBreakdown.asStateFlow()

    private val _showGuestSavePrompt = MutableStateFlow(false)
    val showGuestSavePrompt: StateFlow<Boolean> = _showGuestSavePrompt.asStateFlow()
    private var guestSavePromptMatchCount = 0

    fun deferGuestSavePrompt() {
        localStorage.deferGuestSavePrompt(guestSavePromptMatchCount)
        _showGuestSavePrompt.value = false
    }

    private var startMatchJob: Job? = null
    private var automationJob: Job? = null
    private var bidTimerJob: Job? = null
    private var playTimerJob: Job? = null
    private var nextRoundTimerJob: Job? = null
    private var inactivityExpiryJob: Job? = null
    private var inactivityExpiryDeadlineMs: Long? = null
    private var onlineRoomObserverJob: Job? = null
    private var onlineHostId: String? = null
    private var hostHandoverJob: Job? = null
    private var attachedOnlineRoomCode: String? = null
    private var recordedMatchIds = mutableSetOf<String>()
    private val analyticsStartedMatchIds = mutableSetOf<String>()

    fun sendEmote(emoji: String, label: String = "") {
        val state = _matchState.value ?: return
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER && !isNetworkOnline.value) return
        val senderId = if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            _localOnlinePlayerId.value
        } else {
            state.players.firstOrNull { it.isLocalHuman }?.id
        } ?: return

        val now = System.currentTimeMillis()
        val emote = TableEmote(
            id = "${senderId}_$now",
            playerId = senderId,
            emoji = emoji,
            label = label,
            sentAtMs = now
        )
        showEmoteTemporarily(emote)

        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            val roomCode = state.config.onlineRoomCode ?: return
            viewModelScope.launch {
                onlineMatchRepository.sendTableEmote(roomCode, emote)
            }
        }
    }

    private fun showEmoteTemporarily(emote: TableEmote) {
        if (emote.playerId.isBlank() || emote.emoji.isBlank()) return
        val existing = _activeEmotes.value[emote.playerId]
        if (existing?.id == emote.id) return
        _activeEmotes.value = _activeEmotes.value + (emote.playerId to emote)
        viewModelScope.launch {
            delay(2400L)
            val current = _activeEmotes.value[emote.playerId]
            if (current?.id == emote.id) {
                _activeEmotes.value = _activeEmotes.value - emote.playerId
            }
        }
    }

    fun startSoloMatch(
        totalRounds: Int,
        playerName: String,
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM,
        guidedPractice: Boolean = false,
        teamMode: Boolean = false
    ) {
        startMatchJob?.cancel()
        resetOnlineSession()
        cancelAllTurnTimers()
        _infoBanner.value = null
        _errorBanner.value = null
        _lastMatchXpBreakdown.value = null
        _showGuestSavePrompt.value = false
        _matchState.value = null
        _isGuidedPractice.value = guidedPractice
        isSoloPausedInBackground = false

        startMatchJob = viewModelScope.launch {
            delay(650L)
            val config = MatchConfig.withBots(
                totalRounds, playerName, botDifficulty, guidedPractice, teamMode
            )
            val initial = RuleEngine.createNewMatch(config)
            publishSoloState(initial)
            GameplayFunnelAnalytics.log(localStorage.appContext, "match_started", initial)
            emitSoundForTransition(null, initial)
            scheduleSoloAutomationAndTimers(initial)
        }
    }

    fun attachToOnlineRoom(roomCode: String) {
        startMatchJob?.cancel()
        resetOnlineSession()
        cancelAllTurnTimers()
        attachedOnlineRoomCode = roomCode
        localStorage.saveActiveOnlineRoomCode(roomCode)
        _pendingOnlineMatch.value = null
        _isPublicTable.value = false
        _errorBanner.value = null
        _infoBanner.value = null
        _lastMatchXpBreakdown.value = null
        _showGuestSavePrompt.value = false
        _matchState.value = null
        _isGuidedPractice.value = false

        onlineRoomObserverJob = viewModelScope.launch {
            launch {
                delay(remoteConfig.onlineTableLoadTimeoutMs)
                if (_matchState.value == null && _errorBanner.value == null) {
                    _errorBanner.value = "The match is taking too long to load. Return to the menu and try again."
                }
            }
            val user = authRepository.currentUser.firstOrNull()
            val uid = user?.uid
            _localOnlinePlayerId.value = uid
            updateAttachedRoomPresence(isAway = !isAppInForeground)

            launch {
                onlineMatchRepository.observeHostId(roomCode)
                    .catch { _errorBanner.value = AppErrorHandler.message(localStorage.appContext, "observe_room", it) }
                    .collectLatest { hostId ->
                    val amHost = uid != null && hostId == uid
                    val becameHost = amHost && !_isOnlineHost.value
                    _isOnlineHost.value = amHost
                    onlineHostId = hostId
                    scheduleHostHandoverIfNeeded()
                    if (becameHost) {
                        _matchState.value?.let { current ->
                            scheduleOnlineHostAutomationIfNeeded(roomCode, current)
                        }
                    }
                }
            }

            launch {
                val room = runCatching { onlineMatchRepository.observeRoom(roomCode).firstOrNull { it != null } }
                _isPublicTable.value = room.getOrNull()?.isPublicMatchmaking == true
            }

            launch {
                onlineMatchRepository.observeAwayPlayerIds(roomCode).collectLatest { awaySet ->
                    _awayPlayerIds.value = awaySet
                    scheduleHostHandoverIfNeeded()
                }
            }

            launch {
                onlineMatchRepository.observeTableEmote(roomCode).collectLatest { emote ->
                    if (emote != null && System.currentTimeMillis() - emote.sentAtMs < 8_000L) {
                        showEmoteTemporarily(emote)
                    }
                }
            }

            onlineMatchRepository.observeMatchState(roomCode)
                .catch { _errorBanner.value = AppErrorHandler.message(localStorage.appContext, "observe_match", it) }
                .collectLatest { remoteState ->
                val previous = _matchState.value
                if (remoteState == null && previous != null) {
                    _errorBanner.value = "This match is no longer available. Return to the menu."
                }
                _matchState.value = remoteState
                if (remoteState != null) {
                    if (previous == null) {
                        scheduleHostHandoverIfNeeded()
                        val mine = uid?.let { remoteState.playerById(it) }
                        // Coming back after a restart: a bot may be covering this seat.
                        if (isAppInForeground && mine != null && remoteState.phase != GamePhase.MATCH_OVER &&
                            (mine.isAutoBot || mine.consecutiveAutoTurns > 0)
                        ) {
                            handleOnlineReturn(remoteState, roomCode, mine.id)
                        }
                    }
                    if (remoteState.phase == GamePhase.MATCH_OVER) localStorage.saveActiveOnlineRoomCode(null)
                    scheduleInactiveSeatExpiry(roomCode, remoteState)
                    if (_errorBanner.value?.startsWith("The match is taking too long to load") == true) {
                        _errorBanner.value = null
                    }
                    if (remoteState.config.mode == GameMode.ONLINE_MULTIPLAYER &&
                        remoteState.phase == GamePhase.BIDDING &&
                        remoteState.currentRound == 1 &&
                        remoteState.trickNumber == 1 &&
                        remoteState.bids.isEmpty() &&
                        analyticsStartedMatchIds.add(remoteState.matchId)
                    ) {
                        GameplayFunnelAnalytics.log(localStorage.appContext, "match_started", remoteState)
                    }
                    if (remoteState.phase == GamePhase.ROUND_SUMMARY &&
                        (previous?.phase != GamePhase.ROUND_SUMMARY || previous.currentRound != remoteState.currentRound)
                    ) {
                        GameplayFunnelAnalytics.log(localStorage.appContext, "round_completed", remoteState)
                    }
                    if (remoteState.phase != GamePhase.MATCH_OVER &&
                        remoteState.roundHistory.size > (previous?.roundHistory?.size ?: 0)
                    ) {
                        viewModelScope.launch { maybeRecordCompletedRounds(remoteState) }
                    }
                    if (remoteState.phase != GamePhase.MATCH_OVER) {
                        _lastMatchXpBreakdown.value = null
                        _showGuestSavePrompt.value = false
                    }
                    val me = uid?.let { remoteState.playerById(it) }
                    if (me?.isKickedForInactivity == true) {
                        _isRemovedForInactivity.value = true
                        _seatReclaimPendingTurns.value = null
                    }
                    emitSoundForTransition(previous, remoteState)
                    maybeNotifyOnlineTurn(previous, remoteState, roomCode, uid)
                    maybeRecordCompletedMatch(remoteState)
                    scheduleOnlineHumanTimersIfNeeded(roomCode, remoteState)
                    if (_isOnlineHost.value) {
                        scheduleOnlineHostAutomationIfNeeded(roomCode, remoteState)
                    } else {
                        // Rescue fallback: if Host went offline/background during a Bot turn or trick resolution,
                        // pick up cleanly after a short safety window so the table never freezes.
                        scheduleOnlineHostAutomationIfNeeded(roomCode, remoteState, rescueDelayMs = 4500L)
                    }
                } else {
                    cancelAllTurnTimers()
                    inactivityExpiryJob?.cancel()
                    inactivityExpiryDeadlineMs = null
                }
            }
        }
    }

    fun submitBid(bid: Int, isAutoBotTurn: Boolean = false) {
        val state = _matchState.value ?: return
        if (state.phase != GamePhase.BIDDING) return
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER && !isNetworkOnline.value) return
        val activePlayerId = state.activePlayerId

        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            val roomCode = state.config.onlineRoomCode ?: return
            val myUid = _localOnlinePlayerId.value ?: return
            if (activePlayerId != myUid) return
            val turnKey = state.onlineTurnKey()
            if (pendingOnlineMoveKey == turnKey) return
            pendingOnlineMoveKey = turnKey
            if (!isAutoBotTurn) {
                GameplayFunnelAnalytics.log(localStorage.appContext, "bid_submitted", state, bid)
                soundEffects.playBidTap()
            }
            bidTimerJob?.cancel()
            _bidSecondsRemaining.value = null
            viewModelScope.launch {
                try {
                    onlineMatchRepository.submitOnlineBid(roomCode, myUid, bid, isAutoBotTurn)
                        .onFailure {
                            if (!it.isStaleTurnRace()) {
                                _errorBanner.value = AppErrorHandler.message(localStorage.appContext, "online_move", it)
                            }
                        }
                } finally {
                    if (pendingOnlineMoveKey == turnKey) pendingOnlineMoveKey = null
                }
            }
        } else {
            val activePlayer = state.playerById(activePlayerId) ?: return
            if (!activePlayer.isLocalHuman) return
            if (!isAutoBotTurn) {
                GameplayFunnelAnalytics.log(localStorage.appContext, "bid_submitted", state, bid)
            }
            bidTimerJob?.cancel()
            _bidSecondsRemaining.value = null
            soundEffects.playBidTap()
            val updated = RuleEngine.submitBid(state, activePlayerId, bid)
            emitSoundForTransition(state, updated)
            publishSoloState(updated)
            scheduleSoloAutomationAndTimers(updated)
        }
    }

    fun playCard(card: Card, isAutoBotTurn: Boolean = false) {
        val state = _matchState.value ?: return
        if (state.phase != GamePhase.PLAYING) return
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER && !isNetworkOnline.value) return
        val activePlayerId = state.activePlayerId

        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            val roomCode = state.config.onlineRoomCode ?: return
            val myUid = _localOnlinePlayerId.value ?: return
            if (activePlayerId != myUid) return
            val turnKey = state.onlineTurnKey()
            if (pendingOnlineMoveKey == turnKey) return
            pendingOnlineMoveKey = turnKey
            playTimerJob?.cancel()
            _playSecondsRemaining.value = null
            viewModelScope.launch {
                try {
                    onlineMatchRepository.playOnlineCard(roomCode, myUid, card, isAutoBotTurn)
                        .onFailure {
                            if (!it.isStaleTurnRace()) {
                                _errorBanner.value = AppErrorHandler.message(localStorage.appContext, "online_move", it)
                            }
                        }
                } finally {
                    if (pendingOnlineMoveKey == turnKey) pendingOnlineMoveKey = null
                }
            }
        } else {
            val activePlayer = state.playerById(activePlayerId) ?: return
            if (!activePlayer.isLocalHuman) return
            playTimerJob?.cancel()
            _playSecondsRemaining.value = null
            val updated = RuleEngine.playCard(state, activePlayerId, card)
            emitSoundForTransition(state, updated)
            publishSoloState(updated)
            scheduleSoloAutomationAndTimers(updated)
        }
    }

    private fun MatchState.onlineTurnKey(): String =
        "$matchId:$currentRound:$trickNumber:${currentTrick.size}:$activePlayerId:$phase"

    private fun Throwable.isStaleTurnRace(): Boolean {
        if (this !is IllegalArgumentException) return false
        val msg = message.orEmpty()
        return msg.startsWith("Not currently in ") || msg.contains("'s turn to ")
    }

    fun revealPassDeviceHand() {
        val state = _matchState.value ?: return
        publishSoloState(RuleEngine.acknowledgePassDevice(state))
    }

    fun startNextRound() {
        val state = _matchState.value ?: return
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER && !isNetworkOnline.value) return
        if (state.phase != GamePhase.ROUND_SUMMARY) return
        nextRoundTimerJob?.cancel()
        _nextRoundSecondsRemaining.value = null

        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            val roomCode = state.config.onlineRoomCode ?: return
            if (!_isOnlineHost.value) return
            viewModelScope.launch {
                onlineMatchRepository.startNextOnlineRound(roomCode)
                    .onFailure { _errorBanner.value = AppErrorHandler.message(localStorage.appContext, "online_move", it) }
            }
        } else {
            val updated = RuleEngine.startNextRound(state)
            emitSoundForTransition(state, updated)
            publishSoloState(updated)
            scheduleSoloAutomationAndTimers(updated)
        }
    }

    private fun publishSoloState(state: MatchState) {
        val previous = _matchState.value
        _matchState.value = state
        if (state.phase != GamePhase.MATCH_OVER) _showGuestSavePrompt.value = false
        if (state.phase == GamePhase.ROUND_SUMMARY &&
            (previous?.phase != GamePhase.ROUND_SUMMARY || previous.currentRound != state.currentRound)
        ) {
            GameplayFunnelAnalytics.log(localStorage.appContext, "round_completed", state)
        }
        if (state.phase != GamePhase.MATCH_OVER &&
            state.roundHistory.size > (previous?.roundHistory?.size ?: 0)
        ) {
            viewModelScope.launch { maybeRecordCompletedRounds(state) }
        }
        if (state.config.mode != GameMode.ONLINE_MULTIPLAYER) {
            if (state.phase == GamePhase.MATCH_OVER) {
                localStorage.savePendingLocalMatch(null)
                _pendingLocalMatch.value = null
            } else {
                localStorage.savePendingLocalMatch(state)
                _pendingLocalMatch.value = state
            }
        }
    }

    suspend fun resetForSignOut() {
        val roomCode = attachedOnlineRoomCode
        val uid = _localOnlinePlayerId.value
        val sessionJobs = viewModelScope.coroutineContext[Job]?.children.orEmpty()
            .filter { it != networkObserverJob }.toList()
        sessionJobs.forEach { it.cancel() }
        resetOnlineSession()
        localStorage.saveActiveOnlineRoomCode(null)
        _pendingOnlineMatch.value = null
        clearLocalMatchOnExit()
        sessionJobs.joinAll()
        _errorBanner.value = null
        _isGuidedPractice.value = false
        _suggestedBid.value = null
        _suggestedPlayCard.value = null
        _activeEmotes.value = emptyMap()
        _showGuestSavePrompt.value = false
        guestSavePromptMatchCount = 0
        recordedMatchIds.clear()
        analyticsStartedMatchIds.clear()
        if (roomCode != null && uid != null) {
            withTimeoutOrNull(2_000) {
                onlineMatchRepository.leaveRoom(roomCode, uid)
            }
        }
    }

    fun dismissError() {
        _errorBanner.value = null
    }

    fun leaveCurrentOnlineGame() {
        val roomCode = attachedOnlineRoomCode
        val uid = _localOnlinePlayerId.value
        localStorage.saveActiveOnlineRoomCode(null)
        startMatchJob?.cancel()
        resetOnlineSession()
        cancelAllTurnTimers()
        _matchState.value = null
        _lastMatchXpBreakdown.value = null
        _infoBanner.value = null
        if (!roomCode.isNullOrBlank() && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                onlineMatchRepository.leaveRoom(roomCode, uid)
            }
        }
    }

    private fun resetOnlineSession() {
        onlineRoomObserverJob?.cancel()
        onlineRoomObserverJob = null
        hostHandoverJob?.cancel()
        hostHandoverJob = null
        onlineHostId = null
        attachedOnlineRoomCode = null
        inactivityExpiryJob?.cancel()
        inactivityExpiryDeadlineMs = null
        _isOnlineHost.value = false
        _localOnlinePlayerId.value = null
        _awayPlayerIds.value = emptySet()
        _isRemovedForInactivity.value = false
        _seatReclaimPendingTurns.value = null
    }

    private fun cancelAllTurnTimers() {
        automationJob?.cancel()
        bidTimerJob?.cancel()
        playTimerJob?.cancel()
        nextRoundTimerJob?.cancel()
        clearTimerStates()
    }

    private fun clearTimerStates() {
        _bidSecondsRemaining.value = null
        _playSecondsRemaining.value = null
        _nextRoundSecondsRemaining.value = null
        _suggestedBid.value = null
        _suggestedPlayCard.value = null
    }

    private fun scheduleSoloAutomationAndTimers(state: MatchState) {
        automationJob?.cancel()
        bidTimerJob?.cancel()
        playTimerJob?.cancel()
        nextRoundTimerJob?.cancel()

        if (!isAppInForeground && state.phase != GamePhase.MATCH_OVER) {
            isSoloPausedInBackground = true
            return
        }

        when (state.phase) {
            GamePhase.MATCH_OVER -> {
                clearTimerStates()
                viewModelScope.launch { maybeRecordCompletedMatch(state) }
                return
            }

            GamePhase.ROUND_SUMMARY -> {
                _bidSecondsRemaining.value = null
                _playSecondsRemaining.value = null
                _nextRoundSecondsRemaining.value = null
                _suggestedBid.value = null
                return
            }

            GamePhase.TRICK_COMPLETE -> {
                clearTimerStates()
                automationJob = viewModelScope.launch {
                    delay(1150L)
                    val current = _matchState.value ?: return@launch
                    if (current.phase == GamePhase.TRICK_COMPLETE) {
                        val next = RuleEngine.advanceAfterTrick(current)
                        automationJob = null
                        emitSoundForTransition(current, next)
                        publishSoloState(next)
                        scheduleSoloAutomationAndTimers(next)
                    }
                }
                return
            }

            GamePhase.BIDDING, GamePhase.PLAYING -> Unit
        }

        val activePlayer = state.playerById(state.activePlayerId) ?: return
        if (!activePlayer.isBot) {
            _nextRoundSecondsRemaining.value = null
            if (state.phase == GamePhase.BIDDING) {
                _playSecondsRemaining.value = null
                val aiPick = BotAi.chooseBid(state, activePlayer.id, BotDifficulty.HARD)
                _suggestedBid.value = aiPick
                // Local matches have no turn limit. Only online tables need one.
                _bidSecondsRemaining.value = null
            } else if (state.phase == GamePhase.PLAYING) {
                _bidSecondsRemaining.value = null
                _suggestedBid.value = null
                _playSecondsRemaining.value = null
                _suggestedPlayCard.value = if (_isGuidedPractice.value) {
                    BotAi.chooseCard(state, activePlayer.id, BotDifficulty.HARD)
                } else {
                    null
                }
            }
            return
        }

        clearTimerStates()
        automationJob = viewModelScope.launch {
            delay(botThinkingDelayMs(state.phase))
            val current = _matchState.value ?: return@launch
            if (current.phase != state.phase ||
                current.activePlayerId != activePlayer.id ||
                current.bids.size != state.bids.size ||
                current.currentTrick.size != state.currentTrick.size
            ) return@launch
            val next = when (current.phase) {
                GamePhase.BIDDING -> {
                    val bid = BotAi.chooseBid(current, activePlayer.id, current.difficultyFor(activePlayer))
                    RuleEngine.submitBid(current, activePlayer.id, bid)
                }
                GamePhase.PLAYING -> {
                    val card = BotAi.chooseCard(current, activePlayer.id, current.difficultyFor(activePlayer))
                    RuleEngine.playCard(current, activePlayer.id, card)
                }
                else -> current
            }
            automationJob = null
            emitSoundForTransition(current, next)
            publishSoloState(next)
            scheduleSoloAutomationAndTimers(next)
        }
    }

    private fun scheduleOnlineHumanTimersIfNeeded(roomCode: String, state: MatchState) {
        if (!isNetworkOnline.value) return
        bidTimerJob?.cancel()
        playTimerJob?.cancel()
        nextRoundTimerJob?.cancel()

        when (state.phase) {
            GamePhase.ROUND_SUMMARY -> {
                _bidSecondsRemaining.value = null
                _playSecondsRemaining.value = null
                _suggestedBid.value = null
                startNextRoundCountdown(state.currentRound, isOnlineMode = true, roomCode = roomCode)
                return
            }

            GamePhase.BIDDING -> {
                _playSecondsRemaining.value = null
                _nextRoundSecondsRemaining.value = null
                val activePlayer = state.playerById(state.activePlayerId)
                if (activePlayer == null || activePlayer.isBot) {
                    _bidSecondsRemaining.value = null
                    _suggestedBid.value = null
                    return
                }
                val aiPick = BotAi.chooseBid(state, activePlayer.id, BotDifficulty.HARD)
                val isMyTurn = activePlayer.id == _localOnlinePlayerId.value
                _suggestedBid.value = if (isMyTurn) aiPick else null
                val isPlayerAway = activePlayer.id in _awayPlayerIds.value
                val startSec = when {
                    !isMyTurn && activePlayer.isAutoBot -> TEMP_BOT_TAKEOVER_SECONDS
                    !isMyTurn && isPlayerAway -> AWAY_GRACE_SECONDS
                    else -> BID_TIMEOUT_SECONDS
                }
                startBidCountdown(
                    targetPlayerId = activePlayer.id,
                    aiPick = aiPick,
                    isMyTurn = isMyTurn,
                    roomCode = roomCode,
                    initialSeconds = startSec
                )
            }

            GamePhase.PLAYING -> {
                _bidSecondsRemaining.value = null
                _nextRoundSecondsRemaining.value = null
                _suggestedBid.value = null
                val activePlayer = state.playerById(state.activePlayerId)
                if (activePlayer == null || activePlayer.isBot) {
                    _playSecondsRemaining.value = null
                    return
                }
                val aiCard = BotAi.chooseCard(state, activePlayer.id, BotDifficulty.HARD)
                val isMyTurn = activePlayer.id == _localOnlinePlayerId.value
                val isPlayerAway = activePlayer.id in _awayPlayerIds.value
                val startSec = when {
                    !isMyTurn && activePlayer.isAutoBot -> TEMP_BOT_TAKEOVER_SECONDS
                    !isMyTurn && isPlayerAway -> AWAY_GRACE_SECONDS
                    else -> PLAY_TIMEOUT_SECONDS
                }
                startPlayCountdown(
                    targetPlayerId = activePlayer.id,
                    trickNumber = state.trickNumber,
                    trickCount = state.currentTrick.size,
                    aiCard = aiCard,
                    isMyTurn = isMyTurn,
                    roomCode = roomCode,
                    initialSeconds = startSec
                )
            }

            else -> clearTimerStates()
        }
    }

    private fun startBidCountdown(
        targetPlayerId: String,
        aiPick: Int,
        isMyTurn: Boolean,
        roomCode: String?,
        initialSeconds: Int = BID_TIMEOUT_SECONDS
    ) {
        bidTimerJob = viewModelScope.launch {
            for (sec in initialSeconds downTo 1) {
                val latest = _matchState.value ?: return@launch
                if (latest.phase != GamePhase.BIDDING || latest.activePlayerId != targetPlayerId) return@launch
                _bidSecondsRemaining.value = sec
                delay(1000L)
            }
            _bidSecondsRemaining.value = 0
            val latest = _matchState.value ?: return@launch
            if (latest.phase != GamePhase.BIDDING || latest.activePlayerId != targetPlayerId) return@launch

            if (isMyTurn) {
                submitBid(aiPick, isAutoBotTurn = roomCode != null)
            } else if (roomCode != null) {
                delay(coverTurnDelayMs(latest, targetPlayerId))
                val afterGrace = _matchState.value ?: return@launch
                if (afterGrace.phase == GamePhase.BIDDING && afterGrace.activePlayerId == targetPlayerId) {
                    onlineMatchRepository.submitOnlineBid(roomCode, targetPlayerId, aiPick, isAutoBotTurn = true)
                }
            }
        }
    }

    private fun startPlayCountdown(
        targetPlayerId: String,
        trickNumber: Int,
        trickCount: Int,
        aiCard: Card,
        isMyTurn: Boolean,
        roomCode: String?,
        initialSeconds: Int = PLAY_TIMEOUT_SECONDS
    ) {
        playTimerJob = viewModelScope.launch {
            for (sec in initialSeconds downTo 1) {
                val latest = _matchState.value ?: return@launch
                if (latest.phase != GamePhase.PLAYING ||
                    latest.activePlayerId != targetPlayerId ||
                    latest.trickNumber != trickNumber ||
                    latest.currentTrick.size != trickCount
                ) return@launch
                _playSecondsRemaining.value = sec
                delay(1000L)
            }
            _playSecondsRemaining.value = 0
            val latest = _matchState.value ?: return@launch
            if (latest.phase != GamePhase.PLAYING ||
                latest.activePlayerId != targetPlayerId ||
                latest.trickNumber != trickNumber ||
                latest.currentTrick.size != trickCount
            ) return@launch

            if (isMyTurn) {
                playCard(aiCard, isAutoBotTurn = roomCode != null)
            } else if (roomCode != null) {
                delay(coverTurnDelayMs(latest, targetPlayerId))
                val afterGrace = _matchState.value ?: return@launch
                if (afterGrace.phase == GamePhase.PLAYING &&
                    afterGrace.activePlayerId == targetPlayerId &&
                    afterGrace.trickNumber == trickNumber &&
                    afterGrace.currentTrick.size == trickCount
                ) {
                    onlineMatchRepository.playOnlineCard(roomCode, targetPlayerId, aiCard, isAutoBotTurn = true)
                }
            }
        }
    }

    private fun startNextRoundCountdown(
        roundNumber: Int,
        isOnlineMode: Boolean,
        roomCode: String?,
        initialSeconds: Int = NEXT_ROUND_COUNTDOWN_SECONDS
    ) {
        nextRoundTimerJob = viewModelScope.launch {
            for (sec in initialSeconds downTo 1) {
                val latest = _matchState.value ?: return@launch
                if (latest.phase != GamePhase.ROUND_SUMMARY || latest.currentRound != roundNumber) return@launch
                _nextRoundSecondsRemaining.value = sec
                delay(1000L)
            }
            _nextRoundSecondsRemaining.value = 0
            val latest = _matchState.value ?: return@launch
            if (latest.phase != GamePhase.ROUND_SUMMARY || latest.currentRound != roundNumber) return@launch

            if (!isOnlineMode) {
                startNextRound()
            } else if (roomCode != null) {
                if (!_isOnlineHost.value) {
                    delay(HOST_RESCUE_DELAY_MS)
                    val afterGrace = _matchState.value ?: return@launch
                    if (afterGrace.phase != GamePhase.ROUND_SUMMARY || afterGrace.currentRound != roundNumber) return@launch
                }
                onlineMatchRepository.startNextOnlineRound(roomCode)
            }
        }
    }

    // The host covers a missed turn first. Others wait longer in case the host is gone but not yet
    // marked away. The match transaction accepts only one move for a turn.
    private fun coverTurnDelayMs(state: MatchState, playerId: String): Long = when {
        !_isOnlineHost.value -> HOST_RESCUE_DELAY_MS
        state.playerById(playerId)?.isAutoBot == true -> 500L
        else -> 2500L
    }

    private fun isHostAway(): Boolean {
        val uid = _localOnlinePlayerId.value ?: return false
        val hostId = onlineHostId ?: return false
        val state = _matchState.value ?: return false
        val me = state.playerById(uid) ?: return false
        return hostId != uid && hostId in _awayPlayerIds.value &&
            state.phase != GamePhase.MATCH_OVER && !me.isBot && !me.isKickedForInactivity &&
            isAppInForeground && isNetworkOnline.value
    }

    private fun scheduleHostHandoverIfNeeded() {
        if (!isHostAway()) {
            hostHandoverJob?.cancel()
            hostHandoverJob = null
            return
        }
        if (hostHandoverJob?.isActive == true) return
        hostHandoverJob = viewModelScope.launch {
            while (isActive) {
                // A brief app switch should not move the host role.
                delay(AWAY_GRACE_SECONDS * 1000L)
                if (!isHostAway()) return@launch
                val roomCode = attachedOnlineRoomCode ?: return@launch
                val uid = _localOnlinePlayerId.value ?: return@launch
                val hostId = onlineHostId ?: return@launch
                if (onlineMatchRepository.claimHostIfAway(roomCode, uid, hostId).isSuccess) return@launch
            }
        }
    }

    private fun emitSoundForTransition(previous: MatchState?, next: MatchState) {
        if (previous == null || previous.matchId != next.matchId || previous.currentRound != next.currentRound) {
            if (next.phase == GamePhase.BIDDING && next.bids.isEmpty()) {
                soundEffects.playDealCards()
                return
            }
        }
        if (next.phase == GamePhase.TRICK_COMPLETE && previous?.phase != GamePhase.TRICK_COMPLETE) {
            soundEffects.playCardSnap()
            soundEffects.playTrickWin()
            return
        }
        if (next.phase == GamePhase.MATCH_OVER && previous?.phase != GamePhase.MATCH_OVER) {
            soundEffects.playMatchComplete()
            soundEffects.playCoinReward()
            return
        }
        val prevTrickCount = previous?.currentTrick?.size ?: 0
        if (next.currentTrick.size > prevTrickCount) {
            soundEffects.playCardSnap()
        } else if (next.bids.size > (previous?.bids?.size ?: 0)) {
            soundEffects.playBidTap()
        }
    }

    private fun botThinkingDelayMs(phase: GamePhase): Long {
        val range = if (phase == GamePhase.BIDDING) {
            remoteConfig.botBidDelayRangeMs
        } else {
            remoteConfig.botPlayDelayRangeMs
        }
        return range.random()
    }

    private fun scheduleOnlineHostAutomationIfNeeded(
        roomCode: String,
        state: MatchState,
        rescueDelayMs: Long? = null
    ) {
        if (!isNetworkOnline.value) return
        automationJob?.cancel()
        if (state.phase == GamePhase.TRICK_COMPLETE) {
            val expectedTrick = state.trickNumber
            val expectedRound = state.currentRound
            automationJob = viewModelScope.launch {
                delay(rescueDelayMs ?: 1150L)
                val current = _matchState.value ?: return@launch
                if (current.phase == GamePhase.TRICK_COMPLETE &&
                    current.currentRound == expectedRound &&
                    current.trickNumber == expectedTrick
                ) {
                    onlineMatchRepository.advanceOnlineTrick(roomCode)
                }
            }
            return
        }

        val activePlayer = state.playerById(state.activePlayerId) ?: return
        if (!activePlayer.isBot) return

        automationJob = viewModelScope.launch {
            delay(rescueDelayMs ?: botThinkingDelayMs(state.phase))
            repeat(3) { attempt ->
                val current = _matchState.value ?: return@launch
                if (current.phase != state.phase ||
                    current.currentRound != state.currentRound ||
                    current.activePlayerId != activePlayer.id ||
                    current.bids.size != state.bids.size ||
                    current.currentTrick.size != state.currentTrick.size
                ) return@launch

                val result = when (current.phase) {
                    GamePhase.BIDDING -> {
                        val bid = BotAi.chooseBid(current, activePlayer.id, current.difficultyFor(activePlayer))
                        onlineMatchRepository.submitOnlineBid(roomCode, activePlayer.id, bid)
                    }
                    GamePhase.PLAYING -> {
                        val card = BotAi.chooseCard(current, activePlayer.id, current.difficultyFor(activePlayer))
                        onlineMatchRepository.playOnlineCard(roomCode, activePlayer.id, card)
                    }
                    else -> Result.success(Unit)
                }
                if (result.isSuccess) return@launch
                if (attempt < 2) delay(1200L)
            }
        }
    }

    private fun scheduleInactiveSeatExpiry(roomCode: String, state: MatchState) {
        if (!isNetworkOnline.value) return
        val hasTemporaryTakeover = state.players.any { it.isAutoBot && !it.isKickedForInactivity }
        if (!hasTemporaryTakeover) {
            inactivityExpiryJob?.cancel()
            inactivityExpiryJob = null
            inactivityExpiryDeadlineMs = null
            return
        }

        if (state.phase != GamePhase.MATCH_OVER && state.players.any {
                it.isAutoBot && !it.isKickedForInactivity && it.autoBotSinceMs <= 0L
            }
        ) {
            inactivityExpiryJob?.cancel()
            inactivityExpiryDeadlineMs = null
            inactivityExpiryJob = viewModelScope.launch {
                onlineMatchRepository.expireInactiveSeats(roomCode)
            }
            return
        }

        val now = System.currentTimeMillis()
        val deadline = if (state.phase == GamePhase.MATCH_OVER) {
            now
        } else {
            state.players
                .filter { it.isAutoBot && !it.isKickedForInactivity }
                .map { player ->
                    val startedAt = player.autoBotSinceMs.takeIf { it > 0L } ?: now
                    startedAt + INACTIVITY_REMOVAL_TIMEOUT_MS
                }
                .minOrNull() ?: return
        }
        if (inactivityExpiryDeadlineMs == deadline && inactivityExpiryJob?.isActive == true) return

        inactivityExpiryJob?.cancel()
        inactivityExpiryDeadlineMs = deadline
        inactivityExpiryJob = viewModelScope.launch {
            val delayMs = (deadline - System.currentTimeMillis()).coerceAtLeast(0L)
            if (delayMs > 0L) delay(delayMs)
            onlineMatchRepository.expireInactiveSeats(roomCode)
            inactivityExpiryDeadlineMs = null
        }
    }

    private fun maybeNotifyOnlineTurn(
        previous: MatchState?,
        current: MatchState,
        roomCode: String,
        localUid: String?
    ) {
        if (isAppInForeground && NotificationHelper.isAppInForeground) return
        // Notify at most once per background visit so multi-trick turns never spam the player.
        if (NotificationHelper.notifiedTurnThisBackgroundSession) return
        val uid = localUid ?: return
        if (current.activePlayerId != uid) return
        if (current.phase != GamePhase.BIDDING && current.phase != GamePhase.PLAYING) return

        val turnChangedToMe = previous == null ||
            previous.activePlayerId != uid ||
            previous.phase != current.phase ||
            previous.trickNumber != current.trickNumber
        if (!turnChangedToMe) return

        val (title, body) = when (current.phase) {
            GamePhase.BIDDING -> "Your turn to bid" to "Call your tricks now in Room $roomCode."
            GamePhase.PLAYING -> "Your turn to play" to "Your table in Room $roomCode is waiting."
            else -> return
        }
        NotificationHelper.notifiedTurnThisBackgroundSession = true
        NotificationHelper.showLocalNotification(
            context = localStorage.appContext,
            notificationId = NotificationHelper.NOTIF_ID_ONLINE_TURN,
            title = title,
            body = body,
            category = NotificationCategory.TABLE_INVITE,
            recordInInbox = false
        )
    }

    private suspend fun maybeRecordCompletedMatch(state: MatchState) {
        if (state.phase != GamePhase.MATCH_OVER) return

        val user = authRepository.currentUser.firstOrNull()
        val uid = user?.uid ?: "local_guest"
        val displayName = localStorage.getAppPreferences().activePlayerHandle(user)
            .ifBlank { state.players.firstOrNull()?.name ?: "Player" }
        val localPlayerId = if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            _localOnlinePlayerId.value ?: return
        } else {
            "p0"
        }
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER && uid != localPlayerId) return
        if (!recordedMatchIds.add(state.matchId)) return
        GameplayFunnelAnalytics.log(localStorage.appContext, "match_completed", state)
        _showGuestSavePrompt.value = false
        _lastMatchXpBreakdown.value = statsRepository.recordCompletedMatch(
            uid = uid,
            displayName = displayName,
            finalState = state,
            localPlayerId = localPlayerId
        )
        guestSavePromptMatchCount = localStorage.getPlayerStats(uid)?.gamesPlayed ?: 0
        _showGuestSavePrompt.value =
            authRepository.isFirebaseConfigured &&
                user?.isGuest != false &&
                !state.config.isGuidedPractice &&
                localStorage.shouldShowGuestSavePrompt(guestSavePromptMatchCount)
    }

    private suspend fun maybeRecordCompletedRounds(state: MatchState) {
        if (state.roundHistory.isEmpty()) return
        val localPlayerId = if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            _localOnlinePlayerId.value ?: return
        } else {
            "p0"
        }
        val player = state.playerById(localPlayerId) ?: return
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER &&
            (player.isBot || player.isAutoBot || player.isKickedForInactivity)
        ) return

        val user = authRepository.currentUser.firstOrNull()
        val uid = user?.uid ?: "local_guest"
        val displayName = localStorage.getAppPreferences().activePlayerHandle(user)
            .ifBlank { player.name.ifBlank { "Player" } }
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER && uid != localPlayerId) return
        state.roundHistory.forEach { round ->
            val score = round.results.firstOrNull { it.playerId == localPlayerId }?.roundDelta ?: return@forEach
            statsRepository.recordRoundPoints(
                uid = uid,
                displayName = displayName,
                matchId = state.matchId,
                roundNumber = round.roundNumber,
                points = score
            )
        }
    }

    private val networkObserverJob = viewModelScope.launch {
        isNetworkOnline.collect { online ->
            if (attachedOnlineRoomCode != null) {
                if (online) {
                    onNetworkRestored()
                } else {
                    cancelAllTurnTimers()
                    inactivityExpiryJob?.cancel()
                    inactivityExpiryDeadlineMs = null
                }
            }
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val statsRepository: StatsRepository,
        private val onlineMatchRepository: OnlineMatchRepository,
        private val soundEffects: SoundEffectsManager,
        private val localStorage: LocalStorage,
        private val remoteConfig: RemoteConfigManager,
        private val isNetworkOnline: StateFlow<Boolean>
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(
                authRepository, statsRepository, onlineMatchRepository, soundEffects,
                localStorage, remoteConfig, isNetworkOnline
            ) as T
        }
    }

    private companion object {
        const val BID_TIMEOUT_SECONDS = 15
        const val PLAY_TIMEOUT_SECONDS = 10
        const val AWAY_GRACE_SECONDS = 4
        const val HOST_RESCUE_DELAY_MS = 6_000L
        const val TEMP_BOT_TAKEOVER_SECONDS = 2
        const val INACTIVITY_REMOVAL_TIMEOUT_MS = 5 * 60_000L
        const val NEXT_ROUND_COUNTDOWN_SECONDS = 6
    }
}
