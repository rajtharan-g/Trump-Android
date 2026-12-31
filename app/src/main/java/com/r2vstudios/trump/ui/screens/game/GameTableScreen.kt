package com.r2vstudios.trump.ui.screens.game

import androidx.compose.foundation.layout.wrapContentHeight
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.CardIvory
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.engine.RuleEngine
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.PlayedCard
import com.r2vstudios.trump.domain.model.Player
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.domain.model.TableEmote
import com.r2vstudios.trump.domain.model.TableThemeOption
import com.r2vstudios.trump.ui.components.AnimojiAvatar
import com.r2vstudios.trump.ui.components.BidPickerOverlay
import com.r2vstudios.trump.ui.components.BotBadgeIcon
import com.r2vstudios.trump.ui.components.BrandedLoadingScreen
import com.r2vstudios.trump.ui.components.MatchResultAnimationOverlay
import com.r2vstudios.trump.ui.components.MatchResultTier
import com.r2vstudios.trump.ui.components.PlayerSeatBadge
import com.r2vstudios.trump.ui.components.SeatTeam
import com.r2vstudios.trump.ui.components.TeamScorecard
import com.r2vstudios.trump.ui.components.teamScorecard
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.RoundSummaryOverlay
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.SharedCardStack
import com.r2vstudios.trump.ui.components.TableSurfaceBackdrop
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.sound.buildCommentaryLine
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BronzeInlay
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.SuitRed
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
private fun GameTableStatus(message: String, onExitToMenu: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = message, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onExitToMenu) { Text(stringResource(R.string.game_table_back_to_menu)) }
    }
}

@Composable
fun GameTableScreen(
    viewModel: GameViewModel,
    preferences: AppPreferences = AppPreferences(),
    localPhotoUrl: String? = null,
    isNetworkOnline: Boolean = true,
    onSaveProgress: () -> Unit = {},
    onToggleAllAudio: () -> Unit = {},
    onToggleCommentary: () -> Unit = {},
    onCommentary: (String, Boolean) -> Unit = { _, _ -> },
    isOnlineTable: Boolean = false,
    onOpenRecentPlayers: (() -> Unit)? = null,
    onPlayAgain: (() -> Unit)? = null,
    onSaveAndExit: (() -> Unit)? = null,
    onExitToMenu: () -> Unit
) {
    val state by viewModel.matchState.collectAsStateWithLifecycle()
    val onlinePlayerId by viewModel.localOnlinePlayerId.collectAsStateWithLifecycle()
    val isOnlineHost by viewModel.isOnlineHost.collectAsStateWithLifecycle()
    val awayPlayerIds by viewModel.awayPlayerIds.collectAsStateWithLifecycle()
    val isRemovedForInactivity by viewModel.isRemovedForInactivity.collectAsStateWithLifecycle()
    val seatReclaimPendingTurns by viewModel.seatReclaimPendingTurns.collectAsStateWithLifecycle()
    val infoBanner by viewModel.infoBanner.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()
    val isAudioMuted = !preferences.soundEnabled && !preferences.musicEnabled
    val bidSecondsRemaining by viewModel.bidSecondsRemaining.collectAsStateWithLifecycle()
    val playSecondsRemaining by viewModel.playSecondsRemaining.collectAsStateWithLifecycle()
    val isGuidedPractice by viewModel.isGuidedPractice.collectAsStateWithLifecycle()
    val nextRoundSecondsRemaining by viewModel.nextRoundSecondsRemaining.collectAsStateWithLifecycle()
    val suggestedBid by viewModel.suggestedBid.collectAsStateWithLifecycle()
    val activeEmotes by viewModel.activeEmotes.collectAsStateWithLifecycle()
    val isPublicTable by viewModel.isPublicTable.collectAsStateWithLifecycle()
    val lastMatchXpBreakdown by viewModel.lastMatchXpBreakdown.collectAsStateWithLifecycle()
    val isGuestSavePromptDue by viewModel.showGuestSavePrompt.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state?.matchId, state?.currentRound, state?.trickNumber, state?.phase) {
        val activeState = state ?: return@LaunchedEffect
        if (!preferences.vibrateEnabled) return@LaunchedEffect
        when {
            activeState.phase == GamePhase.MATCH_OVER ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            activeState.phase == GamePhase.ROUND_SUMMARY ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            activeState.phase == GamePhase.TRICK_COMPLETE ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    var sortByRankOnly by remember { mutableStateOf(false) }
    var showScoreSheet by remember { mutableStateOf(false) }
    var showEmotePicker by remember { mutableStateOf(false) }
    var emoteSelectionCount by remember { mutableStateOf(0) }
    val emoteIconScale = remember { Animatable(1f) }
    LaunchedEffect(showEmotePicker, emoteSelectionCount) {
        emoteIconScale.snapTo(1f)
        if (showEmotePicker || emoteSelectionCount > 0) {
            emoteIconScale.animateTo(1.2f, tween(100))
            emoteIconScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    val currentState = state
    if (currentState == null) {
        when {
            !isNetworkOnline && isOnlineTable -> GameTableStatus(
                message = stringResource(R.string.game_table_you_re_offline_reconnect_to_load_the),
                onExitToMenu = onExitToMenu
            )
            errorBanner != null -> GameTableStatus(errorBanner.orEmpty(), onExitToMenu)
            else -> BrandedLoadingScreen(
                message = if (isOnlineTable) stringResource(R.string.game_table_loading_online_table) else stringResource(R.string.game_table_dealing_deck)
            )
        }
        return
    }

    if (currentState.config.mode == GameMode.ONLINE_MULTIPLAYER &&
        (onlinePlayerId.isNullOrBlank() || currentState.players.none { it.id == onlinePlayerId })
    ) {
        GameTableStatus(
            message = if (onlinePlayerId.isNullOrBlank()) stringResource(R.string.game_table_account_unavailable)
            else stringResource(R.string.game_table_seat_unavailable),
            onExitToMenu = onExitToMenu
        )
        return
    }

    var revealGuestSavePrompt by remember(currentState.matchId) { mutableStateOf(false) }
    LaunchedEffect(currentState.matchId, currentState.phase, isGuestSavePromptDue) {
        revealGuestSavePrompt = false
        if (currentState.phase == GamePhase.MATCH_OVER && isGuestSavePromptDue) {
            delay(2500L)
            revealGuestSavePrompt = true
        }
    }

    BackHandler(enabled = currentState.phase != GamePhase.MATCH_OVER && !showExitConfirmDialog) {
        showExitConfirmDialog = true
    }

    val bottomPlayerId = resolveBottomPlayerId(currentState, onlinePlayerId)
    val orderedSeats = orderPlayersRelativeToBottom(currentState.players, bottomPlayerId)
    val bottomPlayer = orderedSeats[0]
    val leftPlayer = orderedSeats[1]
    val topPlayer = orderedSeats[2]
    val rightPlayer = orderedSeats[3]

    var prevCommentaryState by remember(currentState.matchId) { mutableStateOf<MatchState?>(null) }
    LaunchedEffect(
        currentState.matchId,
        currentState.phase,
        currentState.trickNumber,
        currentState.lastTrickWinnerId
    ) {
        if (false && !isGuidedPractice) {
            buildCommentaryLine(prevCommentaryState, currentState, bottomPlayer.id)?.let { callout ->
                onCommentary(callout.text, callout.bypassCooldown)
            }
        }
        prevCommentaryState = currentState
    }

    val isPrivacyShieldActive = currentState.passDeviceRequiredForPlayerId != null
    val activePlayer = currentState.playerById(currentState.activePlayerId)
    val isBottomPlayersTurn = currentState.activePlayerId == bottomPlayer.id &&
        activePlayer?.isLocalHuman == true &&
        !isPrivacyShieldActive

    val rawHand = currentState.hands[bottomPlayer.id].orEmpty()
    val bottomHand = remember(rawHand, sortByRankOnly) {
        if (sortByRankOnly) {
            rawHand.sortedWith(compareBy({ -it.rank.value }, { it.suit.sortOrder }))
        } else {
            rawHand
        }
    }
    val legalPlays = if (currentState.phase == GamePhase.PLAYING && isBottomPlayersTurn) {
        RuleEngine.getLegalPlays(bottomHand, currentState.ledSuit).toSet()
    } else {
        emptySet()
    }

    val displayedTrick = if (currentState.phase == GamePhase.TRICK_COMPLETE) {
        currentState.lastCompletedTrick
    } else {
        currentState.currentTrick
    }
    val hasActiveTurn = !isPrivacyShieldActive &&
        (currentState.phase == GamePhase.BIDDING || currentState.phase == GamePhase.PLAYING)
    val activeTimerRemaining = when (currentState.phase) {
        GamePhase.BIDDING -> bidSecondsRemaining.takeUnless { isGuidedPractice }
        GamePhase.PLAYING -> playSecondsRemaining.takeUnless { isGuidedPractice }
        else -> null
    }
    val activeTimerTotal = when (currentState.phase) {
        GamePhase.BIDDING -> 15
        GamePhase.PLAYING -> 10
        else -> null
    }

    // With One-tap play off, the first tap lifts a card and the second plays it.
    val turnKey = "${currentState.matchId}:${currentState.currentRound}:${currentState.trickNumber}:" +
        "${currentState.currentTrick.size}:${currentState.phase}:${currentState.activePlayerId}"
    var liftedCard by remember(turnKey) { mutableStateOf<Card?>(null) }
    var blockedSuit by remember(turnKey) { mutableStateOf<Suit?>(null) }
    LaunchedEffect(blockedSuit) {
        if (blockedSuit != null) {
            delay(2_500L)
            blockedSuit = null
        }
    }
    val canPlayNow = currentState.phase == GamePhase.PLAYING && isBottomPlayersTurn
    val handHint = when {
        !canPlayNow -> null
        blockedSuit != null -> stringResource(R.string.game_table_must_follow, blockedSuit?.symbol.orEmpty())
        else -> liftedCard?.let { stringResource(R.string.game_table_tap_again, "${it.rank.shortLabel}${it.suit.symbol}") }
    }

    val tableTheme = TableThemeOption.fromKey(preferences.tableTheme)
    val shortTable = LocalConfiguration.current.screenHeightDp < 690

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed themed Table Backdrop
        TableSurfaceBackdrop(
            tableTheme = tableTheme,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = if (shortTable) 3.dp else 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            TopTableBar(
                state = currentState,
                tableTheme = tableTheme,
                isAudioMuted = isAudioMuted,
                isCommentaryEnabled = preferences.commentaryEnabled,
                onToggleAudio = onToggleAllAudio,
                onToggleCommentary = onToggleCommentary,
                onOpenScoreSheet = { showScoreSheet = true },
                onExit = {
                    if (currentState.phase == GamePhase.MATCH_OVER) {
                        onExitToMenu()
                    } else {
                        showExitConfirmDialog = true
                    }
                }
            )

            if (currentState.config.mode == GameMode.ONLINE_MULTIPLAYER && !isNetworkOnline) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DangerCoral.copy(alpha = 0.92f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.game_table_offline_temp_bot_holds_your_seat_while),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            infoBanner?.let { note ->
                val tc = TrumpTheme.colors
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.surface.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, tc.goldAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .clickable { viewModel.dismissInfoBanner() }
                ) {
                    Text(
                        text = note,
                        color = tc.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            errorBanner?.let { message ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DangerCoral.copy(alpha = 0.92f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = message,
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f).padding(vertical = 10.dp)
                        )
                        IconButton(onClick = viewModel::dismissError) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.common_close),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // The fullest hand still includes this trick’s card until the last player plays.
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val cards = currentState.hands.values.maxOfOrNull { it.size } ?: 0
                val topSeat: @Composable () -> Unit = {
                    Box(contentAlignment = Alignment.Center) {
                        PlayerSeatBadge(
                            player = topPlayer,
                            bid = currentState.bids[topPlayer.id],
                            tricksWon = currentState.tricksWon[topPlayer.id] ?: 0,
                            totalScore = currentState.scores[topPlayer.id] ?: 0,
                            isActiveTurn = hasActiveTurn && currentState.activePlayerId == topPlayer.id,
                            dimInactive = hasActiveTurn && !currentState.config.teamMode,
                            team = SeatTeam.OURS.takeIf { currentState.config.teamMode },
                            compactTeamStat = "Partner".takeIf { currentState.config.teamMode },
                            isTrickLeader = currentState.roundStarterId == topPlayer.id,
                            isBiddingPhase = currentState.phase == GamePhase.BIDDING,
                            timerSecondsRemaining = activeTimerRemaining,
                            timerTotalSeconds = activeTimerTotal,
                            animateFullCountdown = topPlayer.isBot,
                            isAway = topPlayer.id in awayPlayerIds,
                            showOnlineStatus = isOnlineTable
                        )
                        EmoteBubble(
                            emote = activeEmotes[topPlayer.id],
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .offset(x = if (currentState.config.teamMode) 8.dp else 92.dp)
                        )
                    }
                }
                if (currentState.config.teamMode) {
                    TeamTablePanel(
                        state = currentState,
                        viewerId = bottomPlayer.id,
                        partner = topPlayer,
                        cards = cards,
                        style = preferences.cardBackStyle,
                        emotes = activeEmotes,
                        viewerTurn = isBottomPlayersTurn,
                        seat = topSeat
                    )
                } else {
                    val myTurnLabel = when {
                        !isBottomPlayersTurn -> null
                        currentState.phase == GamePhase.BIDDING -> stringResource(R.string.team_your_bid)
                        currentState.phase == GamePhase.PLAYING -> stringResource(R.string.team_your_turn)
                        else -> null
                    }
                    if (myTurnLabel == null) {
                        SharedCardStack(cardCount = cards, style = preferences.cardBackStyle)
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                                SharedCardStack(cards / 2, style = preferences.cardBackStyle)
                            }
                            YourTurnPill(myTurnLabel, Modifier.padding(horizontal = 8.dp))
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                SharedCardStack(cards - cards / 2, style = preferences.cardBackStyle)
                            }
                        }
                    }
                    topSeat()
                }
            }

            // Middle Arena: West, 4-Card Center Trick Diamond, East
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val sideSeat: @Composable (Player) -> Unit = { player ->
                    // With large text the bid panel takes this room, so let the seat rise beside the top one.
                    Box(Modifier.wrapContentHeight(Alignment.Bottom, unbounded = true)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!currentState.config.teamMode) EmoteBubble(emote = activeEmotes[player.id])
                            PlayerSeatBadge(
                                player = player,
                                bid = currentState.bids[player.id],
                                tricksWon = currentState.tricksWon[player.id] ?: 0,
                                totalScore = currentState.scores[player.id] ?: 0,
                                isActiveTurn = hasActiveTurn && currentState.activePlayerId == player.id,
                                dimInactive = hasActiveTurn && !currentState.config.teamMode,
                                team = SeatTeam.THEIRS.takeIf { currentState.config.teamMode },
                                compactTeamStat = "Rival".takeIf { currentState.config.teamMode },
                                isTrickLeader = currentState.roundStarterId == player.id,
                                isBiddingPhase = currentState.phase == GamePhase.BIDDING,
                                timerSecondsRemaining = activeTimerRemaining,
                                timerTotalSeconds = activeTimerTotal,
                                animateFullCountdown = player.isBot,
                                isAway = player.id in awayPlayerIds,
                                showOnlineStatus = isOnlineTable
                            )
                        }
                        if (currentState.config.teamMode) {
                            EmoteBubble(activeEmotes[player.id], Modifier.align(Alignment.TopCenter))
                        }
                    }
                }
                sideSeat(leftPlayer)

                // Center Trick Diamond
                CenterTrickArena(
                    state = currentState,
                    displayedTrick = displayedTrick,
                    bottomId = bottomPlayer.id,
                    leftId = leftPlayer.id,
                    topId = topPlayer.id,
                    rightId = rightPlayer.id,
                    compact = shortTable,
                    modifier = Modifier.weight(1f)
                )

                sideSeat(rightPlayer)
            }

            // Tactile 0-13 Sliding Bar Bidding Overlay
            AnimatedVisibility(
                visible = currentState.phase == GamePhase.BIDDING &&
                    isBottomPlayersTurn && bottomPlayer.id !in currentState.bids,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = ExitTransition.None
            ) {
                val placedBidsText = currentState.players
                    .filter { currentState.bids.containsKey(it.id) }
                    .joinToString(" • ") { "${displayNameWithoutBotMarker(it.name)}: ${currentState.bids[it.id]}" }
                val bidsSummary = if (currentState.bids.isNotEmpty()) {
                    val totalBids = currentState.bids.values.sum()
                    "$placedBidsText  •  Total $totalBids/${currentState.cardsPerHand}"
                } else {
                    ""
                }
                val guidedBidReason = if (isGuidedPractice) {
                    val spadeCount = bottomHand.count { it.suit == Suit.SPADES }
                    val highCount = bottomHand.count { it.rank == Rank.ACE || it.rank == Rank.KING }
                    val pick = suggestedBid ?: 1
                    "You hold $spadeCount ♠ trump${if (spadeCount == 1) "" else "s"} & $highCount high card${if (highCount == 1) "" else "s"} — bid $pick tricks"
                } else {
                    null
                }
                Column {
                    BidPickerOverlay(
                        maxBid = currentState.cardsPerHand,
                        existingBidsSummary = bidsSummary,
                        teamTableTotal = currentState.bids.values.sum().takeIf { currentState.config.teamMode },
                        partnerBid = currentState.bids[topPlayer.id],
                        forbiddenBid = RuleEngine.forbiddenBid(currentState),
                        secondsRemaining = bidSecondsRemaining.takeUnless { isGuidedPractice },
                        suggestedBid = suggestedBid,
                        guidedReason = guidedBidReason,
                        onBidSelected = { bid ->
                            if (preferences.vibrateEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            viewModel.submitBid(bid)
                        }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Bottom Player Seat, Sort Pill & Curved Fanned Card Hand
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedVisibility(
                    visible = showEmotePicker && !isPrivacyShieldActive && !isGuidedPractice,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.9f),
                    exit = fadeOut(tween(120))
                ) {
                    QuickEmoteStrip(
                        teamMode = currentState.config.teamMode,
                        onEmoteSelected = { emoji, label ->
                            if (emoji == HIGH_FIVE && preferences.vibrateEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            viewModel.sendEmote(emoji, label)
                            emoteSelectionCount++
                            showEmotePicker = false
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerSeatBadge(
                            player = bottomPlayer,
                            bid = currentState.bids[bottomPlayer.id],
                            tricksWon = currentState.tricksWon[bottomPlayer.id] ?: 0,
                            totalScore = currentState.scores[bottomPlayer.id] ?: 0,
                            isActiveTurn = hasActiveTurn && currentState.activePlayerId == bottomPlayer.id,
                            dimInactive = hasActiveTurn && !currentState.config.teamMode,
                            team = SeatTeam.OURS.takeIf { currentState.config.teamMode },
                            compactTeamStat = "You".takeIf { currentState.config.teamMode },
                            isTrickLeader = currentState.roundStarterId == bottomPlayer.id,
                            isBiddingPhase = currentState.phase == GamePhase.BIDDING,
                            timerSecondsRemaining = activeTimerRemaining,
                            timerTotalSeconds = activeTimerTotal,
                            animateFullCountdown = bottomPlayer.isBot,
                            avatarOverride = preferences.avatarIcon,
                            photoUrlOverride = if (preferences.useCustomAvatar) null else localPhotoUrl,
                            countryCodeOverride = preferences.countryCode.takeIf {
                                !isOnlineTable || bottomPlayer.id == onlinePlayerId
                            },
                            isCurrentUser = currentState.config.mode != GameMode.ONLINE_MULTIPLAYER ||
                                bottomPlayer.id == onlinePlayerId,
                            isAway = bottomPlayer.id in awayPlayerIds || (isOnlineTable && !isNetworkOnline),
                            showOnlineStatus = isOnlineTable
                        )
                        EmoteBubble(emote = activeEmotes[bottomPlayer.id])
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tc = TrumpTheme.colors
                        if (!isPrivacyShieldActive && !isGuidedPractice) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (showEmotePicker) tc.softGoldTint else tc.surface,
                                border = BorderStroke(
                                    width = if (showEmotePicker) 1.5.dp else 1.dp,
                                    color = if (showEmotePicker) tc.brightGold else tc.goldAccent.copy(alpha = 0.72f)
                                ),
                                shadowElevation = 4.dp,
                                modifier = Modifier.minimumInteractiveComponentSize().clickable { showEmotePicker = !showEmotePicker }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEmotions,
                                        contentDescription = stringResource(R.string.game_table_quick_emote),
                                        tint = if (showEmotePicker) tc.brightGold else tc.goldAccent,
                                        modifier = Modifier.size(18.dp).scale(emoteIconScale.value)
                                    )
                                }
                            }
                        }

                        if (!isPrivacyShieldActive && bottomHand.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tc.surface,
                                border = BorderStroke(1.dp, tc.border),
                                shadowElevation = 3.dp,
                                modifier = Modifier.minimumInteractiveComponentSize().clickable { sortByRankOnly = !sortByRankOnly }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapVert,
                                        contentDescription = stringResource(R.string.game_table_sort_cards),
                                        tint = tc.goldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (sortByRankOnly) stringResource(R.string.game_table_sort_rank) else stringResource(R.string.game_table_sort_suit),
                                        color = tc.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    if (canPlayNow) {
                        // Reserve the line so the table does not jump when a hint appears.
                        Box(Modifier.heightIn(min = 28.dp), contentAlignment = Alignment.CenterEnd) {
                            handHint?.let { HandHint(it, isWarning = blockedSuit != null) }
                        }
                    }
                    }
                }

                if (!isPrivacyShieldActive) {
                    val isHumanBiddingNow = currentState.phase == GamePhase.BIDDING && isBottomPlayersTurn
                    if (isGuidedPractice && currentState.currentRound == 1 && !isHumanBiddingNow) {
                        GuidedPracticeCoachPill(
                            state = currentState,
                            bottomPlayer = bottomPlayer,
                            bottomHand = bottomHand,
                            isBottomPlayersTurn = isBottomPlayersTurn
                        )
                    }
                    val trickWinnerName = currentState.lastTrickWinnerId
                        ?.takeIf { currentState.phase == GamePhase.TRICK_COMPLETE }
                        ?.let { currentState.playerById(it)?.name }
                        ?.let(::displayNameWithoutBotMarker)
                    if (trickWinnerName != null) {
                        TrickWinnerBanner(trickWinnerName)
                    }
                    FannedPlayerHand(
                        cards = bottomHand,
                        legalPlays = legalPlays,
                        canPlayNow = canPlayNow,
                        liftedCard = liftedCard,
                        onBlockedCard = {
                            liftedCard = null
                            blockedSuit = currentState.ledSuit
                            if (preferences.vibrateEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        dealKey = "${currentState.matchId}_${currentState.currentRound}",
                        compact = shortTable,
                        onCardClick = { card ->
                            if (preferences.vibrateEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            blockedSuit = null
                            if (preferences.oneTapPlay || liftedCard == card) {
                                viewModel.playCard(card)
                            } else {
                                liftedCard = card
                            }
                        }
                    )
                } else {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }

        // Pass & Play Privacy Curtain (if ever used)
        currentState.passDeviceRequiredForPlayerId?.let { targetPlayerId ->
            val targetName = currentState.playerById(targetPlayerId)?.name
                    ?.let(::displayNameWithoutBotMarker) ?: "Next Player"
            PassDeviceOverlay(
                playerName = targetName,
                onReveal = { viewModel.revealPassDeviceHand() }
            )
        }

        // Live Score Sheet Modal
        AnimatedVisibility(
            visible = showScoreSheet,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220)),
            exit = fadeOut(tween(150))
        ) {
            LiveScoreSheetDialog(
                state = currentState,
                localPlayerId = bottomPlayer.id,
                onDismiss = { showScoreSheet = false }
            )
        }

        // Round Summary / Match Over Overlay
        val latestSummary = currentState.roundHistory.lastOrNull()
        val showRoundOrMatchSummary =
            (currentState.phase == GamePhase.ROUND_SUMMARY || currentState.phase == GamePhase.MATCH_OVER) &&
                latestSummary != null
        AnimatedVisibility(
            visible = showRoundOrMatchSummary,
            enter = fadeIn(tween(240)) + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut(tween(180))
        ) {
            if (latestSummary != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    val resultTier = if (currentState.phase == GamePhase.MATCH_OVER) {
                        if (currentState.config.teamMode) {
                            val rankedTeams = currentState.standings(bottomPlayer.id)
                            val teamRank = rankedTeams.indexOfFirst { it.id == bottomPlayer.id }
                            when {
                                currentState.teamsTied -> MatchResultTier.TOP_HALF
                                teamRank == 0 -> MatchResultTier.WINNER
                                teamRank > 0 -> MatchResultTier.LOWER_HALF
                                else -> null
                            }
                        } else {
                            val ranked = latestSummary.results.sortedByDescending { it.totalScoreAfter }
                            val rankIndex = ranked.indexOfFirst { it.playerId == bottomPlayer.id }
                            when {
                                rankIndex == 0 -> MatchResultTier.WINNER
                                rankIndex in 1 until (ranked.size / 2).coerceAtLeast(1) -> MatchResultTier.TOP_HALF
                                rankIndex >= 0 -> MatchResultTier.LOWER_HALF
                                else -> null
                            }
                        }
                    } else {
                        null
                    }
                    if (resultTier != null && resultTier != MatchResultTier.WINNER) {
                        MatchResultAnimationOverlay(tier = resultTier)
                    }
                    val exactHitsInMatch = currentState.roundHistory.sumOf { round ->
                        round.results.count { it.playerId == bottomPlayer.id && it.isExactHit }
                    }
                    RoundSummaryOverlay(
                        summary = if (currentState.config.teamMode) {
                            latestSummary.copy(results = currentState.standings(bottomPlayer.id).map { team ->
                                latestSummary.results.single { it.playerId == team.id }.copy(playerName = team.name)
                            })
                        } else latestSummary,
                        teamScores = if (currentState.config.teamMode) {
                            currentState.teamScorecard(bottomPlayer.id, latestSummary)
                        } else null,
                        currentRound = currentState.currentRound,
                        totalRounds = currentState.totalRounds,
                        isMatchOver = currentState.phase == GamePhase.MATCH_OVER,
                        localPlayerId = bottomPlayer.id,
                        botPlayerIds = currentState.players.filter { it.isBot }.map { it.id }.toSet(),
                        totalExactHitsInMatch = exactHitsInMatch,
                        xpBreakdown = lastMatchXpBreakdown,
                        showGuestSavePrompt = revealGuestSavePrompt,
                        onSaveProgress = {
                            viewModel.deferGuestSavePrompt()
                            onSaveProgress()
                        },
                        onDismissGuestSavePrompt = { viewModel.deferGuestSavePrompt() },
                        isGuidedPractice = isGuidedPractice,
                        isOnlineMatch = currentState.config.mode == GameMode.ONLINE_MULTIPLAYER,
                        nextRoundSecondsRemaining = nextRoundSecondsRemaining,
                        nextRoundCountdownSeconds = viewModel.nextRoundCountdownSeconds,
                        canAdvanceOnline = currentState.config.mode != GameMode.ONLINE_MULTIPLAYER || isOnlineHost,
                        onNextRound = { viewModel.startNextRound() },
                        onPlayAgain = onPlayAgain,
                        playAgainLabel = stringResource(
                            if (currentState.config.mode == GameMode.ONLINE_MULTIPLAYER && isPublicTable) R.string.scoreboard_new_table
                            else R.string.scoreboard_play_again
                        ),
                        onOpenRecentPlayers = onOpenRecentPlayers.takeIf {
                            currentState.players.any { !it.isBot && it.id != bottomPlayer.id }
                        },
                        onExitToMenu = {
                            if (currentState.phase == GamePhase.MATCH_OVER) {
                                onExitToMenu()
                            } else {
                                showExitConfirmDialog = true
                            }
                        }
                    )
                    if (resultTier == MatchResultTier.WINNER) {
                        var showWinnerConfetti by remember(currentState.matchId) { mutableStateOf(true) }
                        LaunchedEffect(currentState.matchId) {
                            delay(2400L)
                            showWinnerConfetti = false
                        }
                        AnimatedVisibility(
                            visible = showWinnerConfetti,
                            exit = fadeOut(tween(450)),
                            modifier = Modifier.matchParentSize()
                        ) {
                            MatchResultAnimationOverlay(tier = MatchResultTier.WINNER)
                        }
                    }
                }
            }
        }

        if (showExitConfirmDialog) {
            val tc = TrumpTheme.colors
            RoyalGameDialog(
                title = stringResource(R.string.game_table_leave_match),
                subtitle = stringResource(R.string.game_table_round_of, currentState.currentRound, currentState.totalRounds),
                onDismiss = { showExitConfirmDialog = false }
            ) {
                BackHandler(enabled = showExitConfirmDialog) {
                    showExitConfirmDialog = false
                }
                Text(
                    text = stringResource(
                        if (onSaveAndExit != null) R.string.game_table_save_or_leave
                        else R.string.game_table_leaving_ends_this_match_your_progress_in
                    ),
                    color = tc.textSecondary,
                    fontSize = 14.sp
                )
                TactileGameButton(
                    text = stringResource(R.string.game_table_keep_playing),
                    tone = TactileButtonTone.PRIMARY,
                    onClick = { showExitConfirmDialog = false },
                    modifier = Modifier.fillMaxWidth()
                )
                if (onSaveAndExit != null) {
                    TactileGameButton(
                        text = stringResource(R.string.game_table_save_exit),
                        tone = TactileButtonTone.SECONDARY,
                        onClick = {
                            showExitConfirmDialog = false
                            onSaveAndExit()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(
                    onClick = {
                        showExitConfirmDialog = false
                        onExitToMenu()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.game_table_leave_match_2), color = tc.danger, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (isRemovedForInactivity) {
            val tc = TrumpTheme.colors
            RoyalGameDialog(
                title = stringResource(R.string.game_table_removed_for_inactivity),
                eyebrow = stringResource(R.string.game_table_extended_absence),
                onDismiss = onExitToMenu,
                dismissible = false
            ) {
                Text(
                    text = stringResource(R.string.game_table_your_seat_was_covered_by_a_bot),
                    color = tc.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = tc.parchmentAccent,
                    border = BorderStroke(1.dp, Color(0xFFD4AF37))
                ) {
                    Text(
                        text = stringResource(R.string.game_table_match_forfeited_no_xp_earned),
                        color = tc.bronzeLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Button(
                    onClick = onExitToMenu,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.actionSurface,
                        contentColor = tc.onActionSurface
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(stringResource(R.string.game_table_return_home), fontWeight = FontWeight.Bold)
                }
            }
        }

        if (seatReclaimPendingTurns != null && !isRemovedForInactivity) {
            val coveredTurns = seatReclaimPendingTurns ?: 1
            val tc = TrumpTheme.colors
            RoyalGameDialog(
                title = stringResource(R.string.game_table_take_back_your_seat),
                eyebrow = stringResource(R.string.game_table_welcome_back),
                onDismiss = viewModel::dismissSeatReclaimPrompt,
                dismissible = false
            ) {
                Text(
                    text = pluralStringResource(R.plurals.game_table_bot_covered_turns, coveredTurns, coveredTurns),
                    color = tc.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                TactileGameButton(
                    text = stringResource(R.string.game_table_take_back_seat),
                    tone = TactileButtonTone.PRIMARY,
                    height = 46.dp,
                    onClick = viewModel::takeBackOnlineSeat,
                    modifier = Modifier.fillMaxWidth()
                )
                TactileGameButton(
                    text = stringResource(R.string.game_table_keep_watching),
                    tone = TactileButtonTone.SECONDARY,
                    height = 42.dp,
                    onClick = viewModel::dismissSeatReclaimPrompt,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TopTableBar(
    state: MatchState,
    tableTheme: TableThemeOption,
    isAudioMuted: Boolean,
    isCommentaryEnabled: Boolean,
    onToggleAudio: () -> Unit,
    onToggleCommentary: () -> Unit,
    onOpenScoreSheet: () -> Unit,
    onExit: () -> Unit
) {
    val tc = TrumpTheme.colors
    val subtleBackTint = if (tableTheme == TableThemeOption.SATIN_OAK) {
        Color(0xFF2B1E14).copy(alpha = 0.55f)
    } else {
        Color(0xFFFFF8EC).copy(alpha = 0.65f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        // Unobtrusive Back button (no heavy box) on top-left
        IconButton(
            onClick = onExit,
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.game_table_exit_match),
                tint = subtleBackTint,
                modifier = Modifier.size(20.dp)
            )
        }

        // True Screen-Centered HUD Status Pill with Clear Naming (Round / Hand / Trump / Lead)
        val totalBids = state.bids.values.sum()
        val showBidTotal = state.config.teamMode || state.bids.isNotEmpty()
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tc.surface,
            border = BorderStroke(1.dp, tc.border),
            shadowElevation = 3.dp,
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.totalRounds > 1) {
                        Text(
                            text = stringResource(R.string.game_table_round, state.currentRound, state.totalRounds),
                            color = tc.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text("•", color = tc.textSecondary, fontSize = 12.sp)
                    }
                    Text(
                        text = stringResource(R.string.game_table_trick, state.trickNumber, state.cardsPerHand),
                        color = tc.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.game_table_trump),
                        color = tc.antiqueGoldLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (showBidTotal) {
                        Text("•", color = tc.textSecondary, fontSize = 12.sp)
                        val bidTotalColor = when {
                            totalBids == state.cardsPerHand -> tc.success
                            totalBids > state.cardsPerHand -> tc.danger
                            else -> tc.antiqueGoldLabel
                        }
                        Text(
                            text = stringResource(R.string.game_table_bids, totalBids, state.cardsPerHand),
                            color = bidTotalColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    val led = state.ledSuit
                    if (led != null && (state.phase == GamePhase.PLAYING || state.phase == GamePhase.TRICK_COMPLETE)) {
                        Text("•", color = tc.textSecondary, fontSize = 12.sp)
                        Text(
                            text = stringResource(R.string.game_table_lead, led.symbol),
                            color = if (led.isRed) SuitRed else tc.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Matched Square Icon Buttons: Score & Sound Stacked Vertically on Right Edge
        Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End
        ) {
            Surface(
                shape = CircleShape,
                color = tc.ivoryControl,
                border = BorderStroke(1.5.dp, Color(0xFFD4AF37)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenScoreSheet)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Leaderboard,
                        contentDescription = stringResource(R.string.game_table_score_card),
                        tint = tc.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (false) {
                    Surface(
                        shape = CircleShape,
                        color = tc.ivoryControl,
                        border = BorderStroke(1.5.dp, Color(0xFFD4AF37)),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleCommentary)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isCommentaryEnabled) {
                                    Icons.Filled.RecordVoiceOver
                                } else {
                                    Icons.Filled.VoiceOverOff
                                },
                                contentDescription = if (isCommentaryEnabled) stringResource(R.string.game_table_mute_commentary) else stringResource(R.string.game_table_enable_commentary),
                                tint = if (isCommentaryEnabled) tc.goldAccent else tc.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = tc.ivoryControl,
                    border = BorderStroke(1.5.dp, Color(0xFFD4AF37)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onToggleAudio)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isAudioMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = if (isAudioMuted) stringResource(R.string.game_table_turn_audio_on) else stringResource(R.string.game_table_mute_all_audio),
                            tint = if (isAudioMuted) tc.textSecondary else tc.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterTrickArena(
    state: MatchState,
    displayedTrick: List<PlayedCard>,
    bottomId: String,
    leftId: String,
    topId: String,
    rightId: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cardByPlayer = displayedTrick.associate { it.playerId to it.card }
    val winnerId = if (state.phase == GamePhase.TRICK_COMPLETE) state.lastTrickWinnerId else null

    var sweepTowardWinner by remember(winnerId, displayedTrick) { mutableStateOf(false) }
    LaunchedEffect(winnerId) {
        if (winnerId != null) {
            delay(750L)
            sweepTowardWinner = true
        } else {
            sweepTowardWinner = false
        }
    }

    val sweepTargetX by animateDpAsState(
        targetValue = when {
            !sweepTowardWinner -> 0.dp
            winnerId == leftId -> (-80).dp
            winnerId == rightId -> 80.dp
            else -> 0.dp
        },
        animationSpec = tween(320),
        label = "sweepX"
    )
    val sweepTargetY by animateDpAsState(
        targetValue = when {
            !sweepTowardWinner -> 0.dp
            winnerId == topId -> (-85).dp
            winnerId == bottomId -> 85.dp
            else -> 0.dp
        },
        animationSpec = tween(320),
        label = "sweepY"
    )
    val sweepAlpha by animateFloatAsState(
        targetValue = if (sweepTowardWinner) 0f else 1f,
        animationSpec = tween(300),
        label = "sweepAlpha"
    )

    val trickThrowSpring = spring<androidx.compose.ui.unit.IntOffset>(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMediumLow
    )
    val reducedMotion = com.r2vstudios.trump.ui.theme.rememberReducedMotionEnabled()
    val idlePulse = if (reducedMotion) {
        1f
    } else {
        val idleTransition = rememberInfiniteTransition(label = "centerArenaPulse")
        idleTransition.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "idleScale"
        ).value
    }

    val arenaCardW = if (compact) 42.dp else 50.dp
    val arenaCardH = if (compact) 62.dp else 74.dp
    val horizontalCardOffset = if (compact) 28.dp else 34.dp
    val verticalCardOffset = if (compact) 36.dp else 44.dp

    Box(
        modifier = modifier
            .heightIn(min = if (compact) 150.dp else 178.dp, max = if (compact) 178.dp else 215.dp)
            .graphicsLayer {
                translationX = sweepTargetX.toPx()
                translationY = sweepTargetY.toPx()
                alpha = sweepAlpha
            }
            .padding(if (compact) 3.dp else 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
        ) {
        AnimatedVisibility(
            visible = cardByPlayer[topId] != null,
            enter = slideInVertically(
                initialOffsetY = { (-it * 2.2f).toInt() },
                animationSpec = trickThrowSpring
            ) + scaleIn(initialScale = 0.72f, animationSpec = tween(240)) + fadeIn(tween(150)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.Center).offset(y = -verticalCardOffset)
        ) {
            cardByPlayer[topId]?.let { card ->
                PlayingCardView(
                    card = card,
                    width = arenaCardW,
                    height = arenaCardH,
                    showCourtCardMedallion = false,
                    announce = true,
                    cornerRadius = 8.dp,
                    isWinnerGlow = winnerId == topId,
                    modifier = Modifier.graphicsLayer { rotationZ = -3f }
                )
            }
        }

        AnimatedVisibility(
            visible = cardByPlayer[leftId] != null,
            enter = slideInHorizontally(
                initialOffsetX = { (-it * 2.4f).toInt() },
                animationSpec = trickThrowSpring
            ) + scaleIn(initialScale = 0.72f, animationSpec = tween(240)) + fadeIn(tween(150)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.Center).offset(x = -horizontalCardOffset)
        ) {
            cardByPlayer[leftId]?.let { card ->
                PlayingCardView(
                    card = card,
                    width = arenaCardW,
                    height = arenaCardH,
                    showCourtCardMedallion = false,
                    announce = true,
                    cornerRadius = 8.dp,
                    isWinnerGlow = winnerId == leftId,
                    modifier = Modifier.graphicsLayer { rotationZ = -4.5f }
                )
            }
        }

        AnimatedVisibility(
            visible = cardByPlayer[rightId] != null,
            enter = slideInHorizontally(
                initialOffsetX = { (it * 2.4f).toInt() },
                animationSpec = trickThrowSpring
            ) + scaleIn(initialScale = 0.72f, animationSpec = tween(240)) + fadeIn(tween(150)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.Center).offset(x = horizontalCardOffset)
        ) {
            cardByPlayer[rightId]?.let { card ->
                PlayingCardView(
                    card = card,
                    width = arenaCardW,
                    height = arenaCardH,
                    showCourtCardMedallion = false,
                    announce = true,
                    cornerRadius = 8.dp,
                    isWinnerGlow = winnerId == rightId,
                    modifier = Modifier.graphicsLayer { rotationZ = 4.5f }
                )
            }
        }

        AnimatedVisibility(
            visible = cardByPlayer[bottomId] != null,
            enter = slideInVertically(
                initialOffsetY = { (it * 2.2f).toInt() },
                animationSpec = trickThrowSpring
            ) + scaleIn(initialScale = 0.72f, animationSpec = tween(240)) + fadeIn(tween(150)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.Center).offset(y = verticalCardOffset)
        ) {
            cardByPlayer[bottomId]?.let { card ->
                PlayingCardView(
                    card = card,
                    width = arenaCardW,
                    height = arenaCardH,
                    showCourtCardMedallion = false,
                    announce = true,
                    cornerRadius = 8.dp,
                    isWinnerGlow = winnerId == bottomId,
                    modifier = Modifier.graphicsLayer { rotationZ = 2.5f }
                )
            }
        }
        }

        if (displayedTrick.isEmpty() && state.phase == GamePhase.PLAYING) {
            val tc = TrumpTheme.colors
            val isMyLead = state.activePlayerId == bottomId
            val starterName = state.playerById(state.activePlayerId)?.name
                ?.let(::displayNameWithoutBotMarker)
                .orEmpty()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.surface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .scale(idlePulse)
            ) {
                Text(
                    text = if (isMyLead) stringResource(R.string.game_table_your_lead)
                        else stringResource(R.string.game_table_waiting_for_player, starterName),
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun YourTurnPill(label: String, modifier: Modifier = Modifier) {
    val tc = TrumpTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = tc.brightGold,
        border = BorderStroke(1.dp, CardIvory.copy(alpha = 0.55f)),
        shadowElevation = 5.dp
    ) {
        Text(
            text = label,
            color = EspressoPrimary,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun HandHint(message: String, isWarning: Boolean) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, if (isWarning) tc.danger else tc.goldAccent),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        Text(
            text = message,
            color = if (isWarning) tc.danger else tc.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun TrickWinnerBanner(winnerName: String) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.goldAccent),
        shadowElevation = 2.dp
    ) {
        Text(
            text = stringResource(R.string.game_table_wins_the_trick, winnerName),
            color = tc.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun GuidedPracticeCoachPill(
    state: MatchState,
    bottomPlayer: Player,
    bottomHand: List<Card>,
    isBottomPlayersTurn: Boolean
) {
    val tipText = when (state.phase) {
        GamePhase.BIDDING -> stringResource(R.string.game_table_step_1_count_high_cards_trumps)
        GamePhase.PLAYING -> {
            if (!isBottomPlayersTurn) {
                stringResource(R.string.game_table_watch_the_led_suit_highest_card)
            } else {
                val led = state.ledSuit
                when {
                    led == null -> stringResource(R.string.game_table_you_lead_trick_any_suit_works, state.trickNumber)
                    bottomHand.any { it.suit == led } -> stringResource(R.string.game_table_follow, led.displayName, led.symbol)
                    bottomHand.any { it.suit == Suit.SPADES } -> stringResource(R.string.game_table_no_left_play_a_spade_trump, led.symbol)
                    else -> stringResource(R.string.game_table_no_or_left_play_a_low, led.symbol)
                }
            }
        }
        GamePhase.TRICK_COMPLETE -> {
            val winnerName = state.lastTrickWinnerId?.let { state.playerById(it)?.name }
                    ?.let(::displayNameWithoutBotMarker) ?: "Winner"
            val myBid = state.bids[bottomPlayer.id]
            val myWon = state.tricksWon[bottomPlayer.id] ?: 0
            stringResource(R.string.game_table_trick_won_by_leads_next_your, winnerName, myWon, myBid ?: 0)
        }
        else -> null
    } ?: return

    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tc.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
    ) {
        Text(
            text = "🎓 $tipText",
            color = tc.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun FannedPlayerHand(
    cards: List<Card>,
    legalPlays: Set<Card>,
    canPlayNow: Boolean,
    liftedCard: Card?,
    onBlockedCard: () -> Unit,
    dealKey: String,
    compact: Boolean = false,
    onCardClick: (Card) -> Unit
) {
    if (cards.isEmpty()) return

    var dealtVisible by remember(dealKey) { mutableStateOf(false) }
    LaunchedEffect(dealKey) {
        dealtVisible = true
    }

    val centerIndex = (cards.size - 1) / 2f
    val cardWidth = if (compact) 46.dp else 52.dp

    BoxWithConstraints(Modifier.fillMaxWidth()) {
    // Spread the cards over the full width so each one shows as much as possible.
    val step = if (cards.size < 2) cardWidth else {
        ((maxWidth - cardWidth) / (cards.size - 1)).coerceAtMost(cardWidth + 4.dp)
    }
    val spacing by animateDpAsState(step - cardWidth, tween(180), label = "handSpacing")
    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp)
    ) {
        cards.forEachIndexed { index, card ->
            key(card) {
                var cardEntered by remember(dealKey, card) { mutableStateOf(false) }
                LaunchedEffect(dealKey, dealtVisible) {
                    if (dealtVisible && !cardEntered) {
                        delay(index * 24L)
                        cardEntered = true
                    }
                }

                val isLegal = !canPlayNow || card in legalPlays
                val distFromCenter = index - centerIndex
                val targetRotation = (distFromCenter * 1.35f).coerceIn(-8f, 8f)
                val targetArchY = abs(distFromCenter) * abs(distFromCenter) * 0.45f

                val smoothRotation by animateFloatAsState(
                    targetValue = targetRotation,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
                    label = "fanRotation"
                )
                val smoothArchY by animateFloatAsState(
                    targetValue = if (cardEntered) targetArchY else targetArchY + 68f,
                    animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow),
                    label = "fanArchY"
                )
                val cardEnterAlpha by animateFloatAsState(
                    targetValue = if (cardEntered) 1f else 0f,
                    animationSpec = tween(durationMillis = 180),
                    label = "fanAlpha"
                )
                val cardEnterScale by animateFloatAsState(
                    targetValue = if (cardEntered) 1f else 0.78f,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
                    label = "fanScale"
                )

                val shake = remember { Animatable(0f) }
                val shakeScope = rememberCoroutineScope()
                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.graphicsLayer {
                        translationX = shake.value.dp.toPx()
                        rotationZ = smoothRotation
                        translationY = smoothArchY
                        alpha = cardEnterAlpha
                        scaleX = cardEnterScale
                        scaleY = cardEnterScale
                    }
                ) {
                    PlayingCardView(
                        card = card,
                        width = cardWidth,
                        height = if (compact) 70.dp else 80.dp,
                        showCourtCardMedallion = false,
                        cornerIndexInset = 5.dp,
                        bottomRightIndexInset = 5.dp,
                        cornerRadius = 8.dp,
                        isPlayable = isLegal,
                        isSelected = card == liftedCard,
                        announce = true,
                        onBlockedClick = if (canPlayNow && !isLegal) {
                            {
                                onBlockedCard()
                                shakeScope.launch {
                                    listOf(-5f, 5f, -3f, 3f, 0f).forEach { shake.animateTo(it, tween(45)) }
                                }
                            }
                        } else {
                            null
                        },
                        isWinnerGlow = false,
                        onClick = if (canPlayNow && isLegal) {
                            { onCardClick(card) }
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }
    }
}

private fun displayNameWithoutBotMarker(name: String): String =
    name.replace(Regex("\\s*\\(Bot\\)", RegexOption.IGNORE_CASE), "")
        .replace("🤖", "")
        .trim()
        .split(Regex("\\s+"))
        .firstOrNull()
        .orEmpty()

@Composable
private fun LiveScoreSheetDialog(
    state: MatchState,
    localPlayerId: String,
    onDismiss: () -> Unit
) {
    val tc = TrumpTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        val maxSheetHeight = (LocalConfiguration.current.screenHeightDp * 0.85f).dp
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .padding(20.dp)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(22.dp),
            color = tc.surface,
            border = BorderStroke(1.5.dp, tc.border),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.game_table_score_sheet_rounds, state.totalRounds),
                    color = tc.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                HorizontalDivider(color = tc.border.copy(alpha = 0.4f))

                if (state.config.teamMode) {
                    TeamScorecard(state.teamScorecard(localPlayerId))
                } else {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.scoreboard_player), color = tc.textSecondary, fontSize = 12.sp, modifier = Modifier.weight(1.6f))
                        Text(stringResource(R.string.scoreboard_bid), color = tc.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                        Text(stringResource(R.string.scoreboard_won), color = tc.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                        Text(stringResource(R.string.scoreboard_total), color = tc.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                    }

                    state.standings(localPlayerId).forEachIndexed { index, player ->
                        val isMe = player.id == localPlayerId
                        val bid = state.bids[player.id]?.toString() ?: "—"
                        val won = state.tricksWon[player.id] ?: 0
                        val total = state.scores[player.id] ?: 0
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMe) tc.softGoldTint else Color.Transparent,
                            border = if (isMe) BorderStroke(1.dp, tc.goldAccent) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1.6f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "${index + 1}. " + displayNameWithoutBotMarker(player.name) + if (isMe) " (You)" else "",
                                        color = tc.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = if (isMe) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (player.isBot) {
                                        BotBadgeIcon(badgeSize = 13.dp)
                                    }
                                }
                                Text(bid, color = tc.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                                Text("$won", color = tc.textPrimary, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                                Text(stringResource(R.string.player_seat_badge_pts, total), color = tc.antiqueGoldLabel, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = tc.primaryBtnTop, contentColor = tc.primaryBtnText),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.game_table_back_to_table), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PassDeviceOverlay(
    playerName: String,
    onReveal: () -> Unit
) {
    val tc = TrumpTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tc.bgBase),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            color = tc.surface,
            border = BorderStroke(1.5.dp, tc.border)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = tc.goldAccent,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = stringResource(R.string.game_table_pass_device_to, playerName),
                    color = tc.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onReveal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.primaryBtnTop,
                        contentColor = tc.primaryBtnText
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.game_table_reveal_hand), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun resolveBottomPlayerId(state: MatchState, onlinePlayerId: String?): String {
    return when (state.config.mode) {
        GameMode.SINGLE_PLAYER -> "p0"
        GameMode.PASS_AND_PLAY -> {
            val active = state.playerById(state.activePlayerId)
            if (active != null && active.isLocalHuman) active.id
            else state.players.firstOrNull { it.isLocalHuman }?.id ?: "p0"
        }
        GameMode.ONLINE_MULTIPLAYER -> {
            onlinePlayerId?.takeIf { id -> state.players.any { it.id == id } }
                ?: state.players.first().id
        }
    }
}

private val TABLE_EMOTES = listOf(
    "👏" to "Nice!",
    "😒" to "Bad move",
    "😬" to "Uh oh...",
    "🤦" to "My bad",
    "💀" to "RIP bid",
    "🔥" to "Bold",
    "♠" to "Trump!",
    "🫡" to "GG!"
)

private val MISHAP_EMOJIS = setOf("😒", "😬", "🤦", "💀", "😅")

@Composable
private fun EmoteBubble(
    emote: TableEmote?,
    modifier: Modifier = Modifier
) {
    if (emote == null) return

    val tc = TrumpTheme.colors
    val isMishap = emote.emoji in MISHAP_EMOJIS
    val flight = remember(emote.id) { Animatable(0f) }
    LaunchedEffect(flight) {
        flight.animateTo(1f, tween(2100))
    }
    val progress = flight.value
    val pop = when {
        progress < 0.14f -> 0.65f + 0.55f * (progress / 0.14f)
        progress < 0.28f -> 1.20f - 0.15f * ((progress - 0.14f) / 0.14f)
        else -> 1.05f
    }
    val shakeX = if (isMishap && progress < 0.55f) {
        kotlin.math.sin(progress * 38.0).toFloat() * 5.5f * (1f - progress / 0.55f)
    } else 0f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
        modifier = modifier.graphicsLayer {
            scaleX = pop
            scaleY = pop
            translationX = shakeX.dp.toPx()
            translationY = -22.dp.toPx() * progress
            alpha = ((1f - progress) / 0.30f).coerceIn(0f, 1f)
        }
    ) {
        AnimojiAvatar(
            icon = emote.emoji,
            replayKey = emote.id.hashCode(),
            showBackdrop = false,
            modifier = Modifier.size(26.dp)
        )
        if (emote.label.isNotBlank()) {
            Text(
                text = emote.label,
                color = if (isMishap) Color(0xFFFFB5A2) else tc.brightGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = androidx.compose.ui.graphics.Shadow(
                        color = Color.Black.copy(alpha = 0.75f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                )
            )
        }
    }
}

@Composable
private fun QuickEmoteStrip(
    teamMode: Boolean,
    onEmoteSelected: (String, String) -> Unit
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tc.surface,
        border = BorderStroke(1.2.dp, tc.goldAccent),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val choices = if (teamMode) {
                listOf(HIGH_FIVE to stringResource(R.string.team_high_five)) + TABLE_EMOTES
            } else TABLE_EMOTES
            choices.forEach { (emoji, label) ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onEmoteSelected(emoji, label) }
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AnimojiAvatar(
                        icon = emoji,
                        showBackdrop = false,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = label,
                        color = tc.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun orderPlayersRelativeToBottom(players: List<Player>, bottomId: String): List<Player> {
    val bottomIdx = players.indexOfFirst { it.id == bottomId }.coerceAtLeast(0)
    return List(4) { offset ->
        players[(bottomIdx + offset) % players.size]
    }
}
