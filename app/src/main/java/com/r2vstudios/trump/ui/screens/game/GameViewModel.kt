package com.r2vstudios.trump.ui.screens.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.domain.engine.BotAi
import com.r2vstudios.trump.domain.engine.RuleEngine
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchConfig
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.TableEmote
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.OnlineMatchRepository
import com.r2vstudios.trump.domain.repository.StatsRepository
import com.r2vstudios.trump.ui.sound.SoundEffectsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class GameViewModel(
    private val authRepository: AuthRepository,
    private val statsRepository: StatsRepository,
    private val onlineMatchRepository: OnlineMatchRepository,
    private val soundEffects: SoundEffectsManager
) : ViewModel() {

    private val _matchState = MutableStateFlow<MatchState?>(null)
    val matchState: StateFlow<MatchState?> = _matchState.asStateFlow()

    private val _localOnlinePlayerId = MutableStateFlow<String?>(null)
    val localOnlinePlayerId: StateFlow<String?> = _localOnlinePlayerId.asStateFlow()

    private val _isOnlineHost = MutableStateFlow(false)
    val isOnlineHost: StateFlow<Boolean> = _isOnlineHost.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _bidSecondsRemaining = MutableStateFlow<Int?>(null)
    val bidSecondsRemaining: StateFlow<Int?> = _bidSecondsRemaining.asStateFlow()

    private val _playSecondsRemaining = MutableStateFlow<Int?>(null)
    val playSecondsRemaining: StateFlow<Int?> = _playSecondsRemaining.asStateFlow()

    private val _nextRoundSecondsRemaining = MutableStateFlow<Int?>(null)
    val nextRoundSecondsRemaining: StateFlow<Int?> = _nextRoundSecondsRemaining.asStateFlow()

    private val _suggestedBid = MutableStateFlow<Int?>(null)
    val suggestedBid: StateFlow<Int?> = _suggestedBid.asStateFlow()

    private val _activeEmotes = MutableStateFlow<Map<String, TableEmote>>(emptyMap())
    val activeEmotes: StateFlow<Map<String, TableEmote>> = _activeEmotes.asStateFlow()

    val isMuted: StateFlow<Boolean> = soundEffects.isMuted

    private var automationJob: Job? = null
    private var bidTimerJob: Job? = null
    private var playTimerJob: Job? = null
    private var nextRoundTimerJob: Job? = null
    private var onlineRoomObserverJob: Job? = null
    private var recordedMatchIds = mutableSetOf<String>()

    fun toggleSoundMute() {
        soundEffects.toggleMute()
    }

    fun sendEmote(emoji: String, label: String = "") {
        val state = _matchState.value ?: return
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
        botDifficulty: BotDifficulty = BotDifficulty.MEDIUM
    ) {
        onlineRoomObserverJob?.cancel()
        cancelAllTurnTimers()
        _isOnlineHost.value = false
        _localOnlinePlayerId.value = null
        _errorBanner.value = null
        _matchState.value = null

        viewModelScope.launch {
            delay(650L)
            val config = MatchConfig(
                mode = GameMode.SINGLE_PLAYER,
                totalRounds = totalRounds,
                botDifficulty = botDifficulty,
                humanPlayerNames = listOf(playerName.ifBlank { "You" })
            )
            val initial = RuleEngine.createNewMatch(config)
            _matchState.value = initial
            emitSoundForTransition(null, initial)
            scheduleSoloAutomationAndTimers(initial)
        }
    }

    fun attachToOnlineRoom(roomCode: String) {
        onlineRoomObserverJob?.cancel()
        cancelAllTurnTimers()
        _errorBanner.value = null
        _matchState.value = null

        onlineRoomObserverJob = viewModelScope.launch {
            val user = authRepository.currentUser.firstOrNull()
            _localOnlinePlayerId.value = user?.uid

            launch {
                onlineMatchRepository.observeRoom(roomCode).collectLatest { room ->
                    _isOnlineHost.value = room?.hostId == user?.uid
                }
            }

            launch {
                onlineMatchRepository.observeTableEmote(roomCode).collectLatest { emote ->
                    if (emote != null && System.currentTimeMillis() - emote.sentAtMs < 8_000L) {
                        showEmoteTemporarily(emote)
                    }
                }
            }

            onlineMatchRepository.observeMatchState(roomCode).collectLatest { remoteState ->
                val previous = _matchState.value
                _matchState.value = remoteState
                if (remoteState != null) {
                    emitSoundForTransition(previous, remoteState)
                    maybeRecordCompletedMatch(remoteState)
                    scheduleOnlineHumanTimersIfNeeded(roomCode, remoteState)
                    if (_isOnlineHost.value) {
                        scheduleOnlineHostAutomationIfNeeded(roomCode, remoteState)
                    }
                } else {
                    clearTimerStates()
                }
            }
        }
    }

    fun submitBid(bid: Int) {
        val state = _matchState.value ?: return
        val activePlayerId = state.activePlayerId
        bidTimerJob?.cancel()
        _bidSecondsRemaining.value = null
        _suggestedBid.value = null

        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            val roomCode = state.config.onlineRoomCode ?: return
            val myUid = _localOnlinePlayerId.value ?: return
            if (activePlayerId != myUid) return
            soundEffects.playBidTap()
            viewModelScope.launch {
                onlineMatchRepository.submitOnlineBid(roomCode, myUid, bid)
                    .onFailure { _errorBanner.value = it.message }
            }
        } else {
            val activePlayer = state.playerById(activePlayerId) ?: return
            if (!activePlayer.isLocalHuman) return
            soundEffects.playBidTap()
            val updated = RuleEngine.submitBid(state, activePlayerId, bid)
            emitSoundForTransition(state, updated)
            _matchState.value = updated
            scheduleSoloAutomationAndTimers(updated)
        }
    }

    fun playCard(card: Card) {
        val state = _matchState.value ?: return
        val activePlayerId = state.activePlayerId
        playTimerJob?.cancel()
        _playSecondsRemaining.value = null

        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            val roomCode = state.config.onlineRoomCode ?: return
            val myUid = _localOnlinePlayerId.value ?: return
            if (activePlayerId != myUid) return
            viewModelScope.launch {
                onlineMatchRepository.playOnlineCard(roomCode, myUid, card)
                    .onFailure { _errorBanner.value = it.message }
            }
        } else {
            val activePlayer = state.playerById(activePlayerId) ?: return
            if (!activePlayer.isLocalHuman) return
            val updated = RuleEngine.playCard(state, activePlayerId, card)
            emitSoundForTransition(state, updated)
            _matchState.value = updated
            scheduleSoloAutomationAndTimers(updated)
        }
    }

    fun revealPassDeviceHand() {
        val state = _matchState.value ?: return
        _matchState.value = RuleEngine.acknowledgePassDevice(state)
    }

    fun startNextRound() {
        val state = _matchState.value ?: return
        if (state.phase != GamePhase.ROUND_SUMMARY) return
        nextRoundTimerJob?.cancel()
        _nextRoundSecondsRemaining.value = null

        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            val roomCode = state.config.onlineRoomCode ?: return
            if (!_isOnlineHost.value) return
            viewModelScope.launch {
                onlineMatchRepository.startNextOnlineRound(roomCode)
                    .onFailure { _errorBanner.value = it.message }
            }
        } else {
            val updated = RuleEngine.startNextRound(state)
            emitSoundForTransition(state, updated)
            _matchState.value = updated
            scheduleSoloAutomationAndTimers(updated)
        }
    }

    fun playAgain() {
        val state = _matchState.value ?: return
        cancelAllTurnTimers()
        if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            val roomCode = state.config.onlineRoomCode ?: return
            if (!_isOnlineHost.value) return
            viewModelScope.launch {
                onlineMatchRepository.fillEmptySeatsWithBotsAndStart(roomCode)
                    .onFailure { _errorBanner.value = it.message }
            }
        } else {
            startSoloMatch(
                totalRounds = state.totalRounds,
                playerName = state.players.firstOrNull()?.name ?: "You",
                botDifficulty = state.config.botDifficulty
            )
        }
    }

    fun dismissError() {
        _errorBanner.value = null
    }

    fun leaveCurrentOnlineGame() {
        val roomCode = _matchState.value?.config?.onlineRoomCode
        val uid = _localOnlinePlayerId.value
        onlineRoomObserverJob?.cancel()
        cancelAllTurnTimers()
        _matchState.value = null
        if (!roomCode.isNullOrBlank() && !uid.isNullOrBlank()) {
            viewModelScope.launch {
                onlineMatchRepository.leaveRoom(roomCode, uid)
            }
        }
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
    }

    private fun scheduleSoloAutomationAndTimers(state: MatchState) {
        automationJob?.cancel()
        bidTimerJob?.cancel()
        playTimerJob?.cancel()
        nextRoundTimerJob?.cancel()

        when (state.phase) {
            GamePhase.MATCH_OVER -> {
                clearTimerStates()
                viewModelScope.launch { maybeRecordCompletedMatch(state) }
                return
            }

            GamePhase.ROUND_SUMMARY -> {
                _bidSecondsRemaining.value = null
                _playSecondsRemaining.value = null
                _suggestedBid.value = null
                startNextRoundCountdown(state.currentRound, isOnlineMode = false, roomCode = null)
                return
            }

            GamePhase.TRICK_COMPLETE -> {
                clearTimerStates()
                automationJob = viewModelScope.launch {
                    delay(1150L)
                    val current = _matchState.value ?: return@launch
                    if (current.phase == GamePhase.TRICK_COMPLETE) {
                        val next = RuleEngine.advanceAfterTrick(current)
                        emitSoundForTransition(current, next)
                        _matchState.value = next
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
                val aiPick = BotAi.chooseBid(
                    state.hands[activePlayer.id].orEmpty(),
                    BotDifficulty.HARD,
                    state.bids.values
                )
                _suggestedBid.value = aiPick
                startBidCountdown(
                    targetPlayerId = activePlayer.id,
                    aiPick = aiPick,
                    isMyTurn = true,
                    roomCode = null
                )
            } else if (state.phase == GamePhase.PLAYING) {
                _bidSecondsRemaining.value = null
                _suggestedBid.value = null
                val aiCard = BotAi.chooseCard(state, activePlayer.id, BotDifficulty.HARD)
                startPlayCountdown(
                    targetPlayerId = activePlayer.id,
                    trickNumber = state.trickNumber,
                    trickCount = state.currentTrick.size,
                    aiCard = aiCard,
                    isMyTurn = true,
                    roomCode = null
                )
            }
            return
        }

        clearTimerStates()
        automationJob = viewModelScope.launch {
            delay(650L)
            val current = _matchState.value ?: return@launch
            if (current.activePlayerId != activePlayer.id) return@launch
            val next = when (current.phase) {
                GamePhase.BIDDING -> {
                    val hand = current.hands[activePlayer.id].orEmpty()
                    val bid = BotAi.chooseBid(hand, activePlayer.botDifficulty, current.bids.values)
                    RuleEngine.submitBid(current, activePlayer.id, bid)
                }
                GamePhase.PLAYING -> {
                    val card = BotAi.chooseCard(current, activePlayer.id, activePlayer.botDifficulty)
                    RuleEngine.playCard(current, activePlayer.id, card)
                }
                else -> current
            }
            emitSoundForTransition(current, next)
            _matchState.value = next
            scheduleSoloAutomationAndTimers(next)
        }
    }

    private fun scheduleOnlineHumanTimersIfNeeded(roomCode: String, state: MatchState) {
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
                val aiPick = BotAi.chooseBid(
                    state.hands[activePlayer.id].orEmpty(),
                    BotDifficulty.HARD,
                    state.bids.values
                )
                val isMyTurn = activePlayer.id == _localOnlinePlayerId.value
                _suggestedBid.value = if (isMyTurn) aiPick else null
                startBidCountdown(
                    targetPlayerId = activePlayer.id,
                    aiPick = aiPick,
                    isMyTurn = isMyTurn,
                    roomCode = roomCode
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
                startPlayCountdown(
                    targetPlayerId = activePlayer.id,
                    trickNumber = state.trickNumber,
                    trickCount = state.currentTrick.size,
                    aiCard = aiCard,
                    isMyTurn = isMyTurn,
                    roomCode = roomCode
                )
            }

            else -> clearTimerStates()
        }
    }

    private fun startBidCountdown(
        targetPlayerId: String,
        aiPick: Int,
        isMyTurn: Boolean,
        roomCode: String?
    ) {
        bidTimerJob = viewModelScope.launch {
            for (sec in BID_TIMEOUT_SECONDS downTo 1) {
                val latest = _matchState.value ?: return@launch
                if (latest.phase != GamePhase.BIDDING || latest.activePlayerId != targetPlayerId) return@launch
                _bidSecondsRemaining.value = sec
                delay(1000L)
            }
            _bidSecondsRemaining.value = 0
            val latest = _matchState.value ?: return@launch
            if (latest.phase != GamePhase.BIDDING || latest.activePlayerId != targetPlayerId) return@launch

            if (isMyTurn) {
                submitBid(aiPick)
            } else if (roomCode != null && _isOnlineHost.value) {
                delay(3000L)
                val afterGrace = _matchState.value ?: return@launch
                if (afterGrace.phase == GamePhase.BIDDING && afterGrace.activePlayerId == targetPlayerId) {
                    onlineMatchRepository.submitOnlineBid(roomCode, targetPlayerId, aiPick)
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
        roomCode: String?
    ) {
        playTimerJob = viewModelScope.launch {
            for (sec in PLAY_TIMEOUT_SECONDS downTo 1) {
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
                playCard(aiCard)
            } else if (roomCode != null && _isOnlineHost.value) {
                delay(3000L)
                val afterGrace = _matchState.value ?: return@launch
                if (afterGrace.phase == GamePhase.PLAYING &&
                    afterGrace.activePlayerId == targetPlayerId &&
                    afterGrace.trickNumber == trickNumber &&
                    afterGrace.currentTrick.size == trickCount
                ) {
                    onlineMatchRepository.playOnlineCard(roomCode, targetPlayerId, aiCard)
                }
            }
        }
    }

    private fun startNextRoundCountdown(
        roundNumber: Int,
        isOnlineMode: Boolean,
        roomCode: String?
    ) {
        nextRoundTimerJob = viewModelScope.launch {
            for (sec in NEXT_ROUND_COUNTDOWN_SECONDS downTo 1) {
                val latest = _matchState.value ?: return@launch
                if (latest.phase != GamePhase.ROUND_SUMMARY || latest.currentRound != roundNumber) return@launch
                _nextRoundSecondsRemaining.value = sec
                delay(1000L)
            }
            _nextRoundSecondsRemaining.value = 0
            val latest = _matchState.value ?: return@launch
            if (latest.phase != GamePhase.ROUND_SUMMARY || latest.currentRound != roundNumber) return@launch

            if (!isOnlineMode || _isOnlineHost.value) {
                if (isOnlineMode && roomCode != null) {
                    onlineMatchRepository.startNextOnlineRound(roomCode)
                } else {
                    startNextRound()
                }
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
            return
        }
        val prevTrickCount = previous?.currentTrick?.size ?: 0
        if (next.currentTrick.size > prevTrickCount) {
            soundEffects.playCardSnap()
        } else if (next.bids.size > (previous?.bids?.size ?: 0)) {
            soundEffects.playBidTap()
        }
    }

    private fun scheduleOnlineHostAutomationIfNeeded(roomCode: String, state: MatchState) {
        automationJob?.cancel()
        if (state.phase == GamePhase.TRICK_COMPLETE) {
            automationJob = viewModelScope.launch {
                delay(1150L)
                onlineMatchRepository.advanceOnlineTrick(roomCode)
            }
            return
        }

        val activePlayer = state.playerById(state.activePlayerId) ?: return
        if (!activePlayer.isBot) return

        automationJob = viewModelScope.launch {
            delay(650L)
            when (state.phase) {
                GamePhase.BIDDING -> {
                    val hand = state.hands[activePlayer.id].orEmpty()
                    val bid = BotAi.chooseBid(hand, activePlayer.botDifficulty, state.bids.values)
                    onlineMatchRepository.submitOnlineBid(roomCode, activePlayer.id, bid)
                }
                GamePhase.PLAYING -> {
                    val card = BotAi.chooseCard(state, activePlayer.id, activePlayer.botDifficulty)
                    onlineMatchRepository.playOnlineCard(roomCode, activePlayer.id, card)
                }
                else -> Unit
            }
        }
    }

    private suspend fun maybeRecordCompletedMatch(state: MatchState) {
        if (state.phase != GamePhase.MATCH_OVER) return
        if (!recordedMatchIds.add(state.matchId)) return

        val user = authRepository.currentUser.firstOrNull()
        val uid = user?.uid ?: "local_guest"
        val displayName = user?.displayName ?: state.players.firstOrNull()?.name ?: "Player"
        val localPlayerId = if (state.config.mode == GameMode.ONLINE_MULTIPLAYER) {
            _localOnlinePlayerId.value ?: state.config.localPlayerId
        } else {
            "p0"
        }
        statsRepository.recordCompletedMatch(
            uid = uid,
            displayName = displayName,
            finalState = state,
            localPlayerId = localPlayerId
        )
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val statsRepository: StatsRepository,
        private val onlineMatchRepository: OnlineMatchRepository,
        private val soundEffects: SoundEffectsManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(authRepository, statsRepository, onlineMatchRepository, soundEffects) as T
        }
    }

    private companion object {
        const val BID_TIMEOUT_SECONDS = 15
        const val PLAY_TIMEOUT_SECONDS = 10
        const val NEXT_ROUND_COUNTDOWN_SECONDS = 6
    }
}
