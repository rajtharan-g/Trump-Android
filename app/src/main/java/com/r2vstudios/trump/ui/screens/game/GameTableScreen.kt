package com.r2vstudios.trump.ui.screens.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TableChart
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.engine.RuleEngine
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.GamePhase
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.PlayedCard
import com.r2vstudios.trump.domain.model.Player
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.domain.model.TableEmote
import com.r2vstudios.trump.ui.components.BidPickerOverlay
import com.r2vstudios.trump.ui.components.BotBadgeIcon
import com.r2vstudios.trump.ui.components.BrandedLoadingScreen
import com.r2vstudios.trump.ui.components.GoldConfettiOverlay
import com.r2vstudios.trump.ui.components.OpponentCardStack
import com.r2vstudios.trump.ui.components.PlayerSeatBadge
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.RoundSummaryOverlay
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.BeigeBase
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BronzeInlay
import com.r2vstudios.trump.ui.theme.CreamBorder
import com.r2vstudios.trump.ui.theme.CreamElevated
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.EspressoSecondary
import com.r2vstudios.trump.ui.theme.ExactGreen
import com.r2vstudios.trump.ui.theme.OakDark
import com.r2vstudios.trump.ui.theme.OakLight
import com.r2vstudios.trump.ui.theme.OakMid
import com.r2vstudios.trump.ui.theme.SuitRed
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun GameTableScreen(
    viewModel: GameViewModel,
    preferences: AppPreferences = AppPreferences(),
    localPhotoUrl: String? = null,
    onExitToMenu: () -> Unit
) {
    val state by viewModel.matchState.collectAsState()
    val onlinePlayerId by viewModel.localOnlinePlayerId.collectAsState()
    val isOnlineHost by viewModel.isOnlineHost.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    val isMuted by viewModel.isMuted.collectAsState()
    val bidSecondsRemaining by viewModel.bidSecondsRemaining.collectAsState()
    val playSecondsRemaining by viewModel.playSecondsRemaining.collectAsState()
    val nextRoundSecondsRemaining by viewModel.nextRoundSecondsRemaining.collectAsState()
    val suggestedBid by viewModel.suggestedBid.collectAsState()
    val activeEmotes by viewModel.activeEmotes.collectAsState()
    val haptics = LocalHapticFeedback.current

    var sortByRankOnly by remember { mutableStateOf(false) }
    var showScoreSheet by remember { mutableStateOf(false) }
    var showEmotePicker by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    val currentState = state
    if (currentState == null) {
        BrandedLoadingScreen(message = "Dealing 52-card deck…")
        return
    }

    BackHandler(enabled = currentState.phase != GamePhase.MATCH_OVER) {
        showExitConfirmDialog = true
    }

    val bottomPlayerId = resolveBottomPlayerId(currentState, onlinePlayerId)
    val orderedSeats = orderPlayersRelativeToBottom(currentState.players, bottomPlayerId)
    val bottomPlayer = orderedSeats[0]
    val leftPlayer = orderedSeats[1]
    val topPlayer = orderedSeats[2]
    val rightPlayer = orderedSeats[3]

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

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed flat Satin-Oak Wood Table (no oval poker rim)
        SatinOakWoodBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            TopTableBar(
                state = currentState,
                isMuted = isMuted,
                onToggleMute = { viewModel.toggleSoundMute() },
                onOpenScoreSheet = { showScoreSheet = true },
                onExit = {
                    if (currentState.phase == GamePhase.MATCH_OVER) {
                        onExitToMenu()
                    } else {
                        showExitConfirmDialog = true
                    }
                }
            )

            errorBanner?.let { message ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DangerCoral.copy(alpha = 0.92f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = message,
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // North seat + mini card-back stack
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OpponentCardStack(cardCount = currentState.hands[topPlayer.id]?.size ?: 0)
                Box(contentAlignment = Alignment.Center) {
                    PlayerSeatBadge(
                        player = topPlayer,
                        bid = currentState.bids[topPlayer.id],
                        tricksWon = currentState.tricksWon[topPlayer.id] ?: 0,
                        totalScore = currentState.scores[topPlayer.id] ?: 0,
                        isActiveTurn = currentState.activePlayerId == topPlayer.id &&
                            currentState.phase in listOf(GamePhase.BIDDING, GamePhase.PLAYING),
                        isTrickLeader = currentState.roundStarterId == topPlayer.id,
                        isBiddingPhase = currentState.phase == GamePhase.BIDDING
                    )
                    EmoteBubble(
                        emote = activeEmotes[topPlayer.id],
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = 76.dp)
                    )
                }
            }

            // Middle Arena: West, 4-Card Center Trick Diamond, East
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // West seat
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(0.25f)
                ) {
                    EmoteBubble(emote = activeEmotes[leftPlayer.id])
                    PlayerSeatBadge(
                        player = leftPlayer,
                        bid = currentState.bids[leftPlayer.id],
                        tricksWon = currentState.tricksWon[leftPlayer.id] ?: 0,
                        totalScore = currentState.scores[leftPlayer.id] ?: 0,
                        isActiveTurn = currentState.activePlayerId == leftPlayer.id &&
                            currentState.phase in listOf(GamePhase.BIDDING, GamePhase.PLAYING),
                        isTrickLeader = currentState.roundStarterId == leftPlayer.id,
                        isBiddingPhase = currentState.phase == GamePhase.BIDDING
                    )
                    Text(
                        text = "${currentState.hands[leftPlayer.id]?.size ?: 0} cards",
                        color = EspressoSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Center Trick Diamond
                CenterTrickArena(
                    state = currentState,
                    displayedTrick = displayedTrick,
                    bottomId = bottomPlayer.id,
                    leftId = leftPlayer.id,
                    topId = topPlayer.id,
                    rightId = rightPlayer.id,
                    modifier = Modifier.weight(0.50f)
                )

                // East seat
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(0.25f)
                ) {
                    EmoteBubble(emote = activeEmotes[rightPlayer.id])
                    PlayerSeatBadge(
                        player = rightPlayer,
                        bid = currentState.bids[rightPlayer.id],
                        tricksWon = currentState.tricksWon[rightPlayer.id] ?: 0,
                        totalScore = currentState.scores[rightPlayer.id] ?: 0,
                        isActiveTurn = currentState.activePlayerId == rightPlayer.id &&
                            currentState.phase in listOf(GamePhase.BIDDING, GamePhase.PLAYING),
                        isTrickLeader = currentState.roundStarterId == rightPlayer.id,
                        isBiddingPhase = currentState.phase == GamePhase.BIDDING
                    )
                    Text(
                        text = "${currentState.hands[rightPlayer.id]?.size ?: 0} cards",
                        color = EspressoSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Tactile 0-13 Sliding Bar Bidding Overlay
            AnimatedVisibility(
                visible = currentState.phase == GamePhase.BIDDING && isBottomPlayersTurn,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = fadeOut()
            ) {
                val placedBidsText = currentState.players
                    .filter { currentState.bids.containsKey(it.id) }
                    .joinToString(" • ") { "${it.name}: ${currentState.bids[it.id]}" }
                val bidsSummary = if (currentState.bids.isNotEmpty()) {
                    val totalBids = currentState.bids.values.sum()
                    "$placedBidsText  •  Total $totalBids/${currentState.cardsPerHand}"
                } else {
                    ""
                }
                Column {
                    BidPickerOverlay(
                        playerName = bottomPlayer.name,
                        maxBid = currentState.cardsPerHand,
                        existingBidsSummary = bidsSummary,
                        secondsRemaining = bidSecondsRemaining,
                        suggestedBid = suggestedBid,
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
                TurnPromptBanner(
                    state = currentState,
                    bottomPlayer = bottomPlayer,
                    isBottomPlayersTurn = isBottomPlayersTurn,
                    bidSecondsRemaining = bidSecondsRemaining,
                    playSecondsRemaining = playSecondsRemaining
                )

                AnimatedVisibility(
                    visible = showEmotePicker && !isPrivacyShieldActive,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.9f),
                    exit = fadeOut(tween(120))
                ) {
                    QuickEmoteStrip(
                        onEmoteSelected = { emoji, label ->
                            viewModel.sendEmote(emoji, label)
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
                            isActiveTurn = currentState.activePlayerId == bottomPlayer.id &&
                                currentState.phase in listOf(GamePhase.BIDDING, GamePhase.PLAYING),
                            isTrickLeader = currentState.roundStarterId == bottomPlayer.id,
                            isBiddingPhase = currentState.phase == GamePhase.BIDDING,
                            avatarOverride = preferences.avatarIcon,
                            photoUrlOverride = localPhotoUrl
                        )
                        EmoteBubble(emote = activeEmotes[bottomPlayer.id])
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isPrivacyShieldActive) {
                            Surface(
                                shape = CircleShape,
                                color = if (showEmotePicker) EspressoBtnTop else CreamSurface,
                                border = BorderStroke(1.dp, if (showEmotePicker) BrassGold else CreamBorder),
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable { showEmotePicker = !showEmotePicker }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEmotions,
                                        contentDescription = "Quick Emote",
                                        tint = if (showEmotePicker) EspressoBtnText else BrassGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (!isPrivacyShieldActive && bottomHand.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CreamSurface,
                                border = BorderStroke(1.dp, CreamBorder),
                                shadowElevation = 3.dp,
                                modifier = Modifier.clickable { sortByRankOnly = !sortByRankOnly }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SwapVert,
                                        contentDescription = "Sort cards",
                                        tint = BrassGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (sortByRankOnly) "Sort: Rank" else "Sort: Suit",
                                        color = EspressoPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (!isPrivacyShieldActive) {
                    FannedPlayerHand(
                        cards = bottomHand,
                        legalPlays = legalPlays,
                        canPlayNow = currentState.phase == GamePhase.PLAYING && isBottomPlayersTurn,
                        dealKey = "${currentState.matchId}_${currentState.currentRound}",
                        onCardClick = { card ->
                            if (preferences.vibrateEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            viewModel.playCard(card)
                        }
                    )
                } else {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }

        // Pass & Play Privacy Curtain (if ever used)
        currentState.passDeviceRequiredForPlayerId?.let { targetPlayerId ->
            val targetName = currentState.playerById(targetPlayerId)?.name ?: "Next Player"
            PassDeviceOverlay(
                playerName = targetName,
                onReveal = { viewModel.revealPassDeviceHand() }
            )
        }

        // Live Score Sheet Modal
        if (showScoreSheet) {
            LiveScoreSheetDialog(
                state = currentState,
                localPlayerId = bottomPlayer.id,
                onDismiss = { showScoreSheet = false }
            )
        }

        // Round Summary / Match Over Overlay
        if (currentState.phase == GamePhase.ROUND_SUMMARY || currentState.phase == GamePhase.MATCH_OVER) {
            val latestSummary = currentState.roundHistory.lastOrNull()
            if (latestSummary != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(EspressoPrimary.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (currentState.phase == GamePhase.MATCH_OVER) {
                        GoldConfettiOverlay(modifier = Modifier.fillMaxSize())
                    }
                    val exactHitsInMatch = currentState.roundHistory.sumOf { round ->
                        round.results.count { it.playerId == bottomPlayer.id && it.isExactHit }
                    }
                    RoundSummaryOverlay(
                        summary = latestSummary,
                        currentRound = currentState.currentRound,
                        totalRounds = currentState.totalRounds,
                        isMatchOver = currentState.phase == GamePhase.MATCH_OVER,
                        localPlayerId = bottomPlayer.id,
                        botPlayerIds = currentState.players.filter { it.isBot }.map { it.id }.toSet(),
                        totalExactHitsInMatch = exactHitsInMatch,
                        nextRoundSecondsRemaining = nextRoundSecondsRemaining,
                        canAdvanceOnline = currentState.config.mode != GameMode.ONLINE_MULTIPLAYER || isOnlineHost,
                        onNextRound = { viewModel.startNextRound() },
                        onPlayAgain = { viewModel.playAgain() },
                        onExitToMenu = onExitToMenu
                    )
                }
            }
        }

        if (showExitConfirmDialog) {
            RoyalGameDialog(
                title = "Leave Match?",
                subtitle = "Round ${currentState.currentRound} of ${currentState.totalRounds}",
                onDismiss = { showExitConfirmDialog = false }
            ) {
                Text(
                    text = "Are you sure you want to leave the current table? Your match progress will end.",
                    color = EspressoSecondary,
                    fontSize = 14.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactileGameButton(
                        text = "Keep Playing",
                        tone = TactileButtonTone.SECONDARY,
                        height = 46.dp,
                        onClick = { showExitConfirmDialog = false },
                        modifier = Modifier.weight(1f)
                    )
                    TactileGameButton(
                        text = "Leave",
                        tone = TactileButtonTone.DANGER,
                        height = 46.dp,
                        onClick = {
                            showExitConfirmDialog = false
                            onExitToMenu()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SatinOakWoodBackdrop(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Flat Satin-Oak Wood Base Gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(OakLight, OakMid, OakDark)
                )
            )

            // Subtle satin-oak wood grain streaks
            val grainCount = 26
            val step = h / grainCount
            for (i in 0 until grainCount) {
                val y = i * step + (i % 3) * 4f
                val alpha = if (i % 2 == 0) 0.06f else 0.035f
                drawLine(
                    color = BronzeInlay.copy(alpha = alpha),
                    start = Offset(0f, y),
                    end = Offset(w, y + ((i % 5) - 2) * 5f),
                    strokeWidth = (1.5f + (i % 3)).dp.toPx()
                )
            }

            // Soft overhead warm lighting vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f),
                        Color.Transparent,
                        EspressoPrimary.copy(alpha = 0.14f)
                    ),
                    center = Offset(w / 2f, h * 0.44f),
                    radius = maxOf(w, h) * 0.72f
                )
            )

            // Thin bronze inlaid border
            val inset = 10.dp.toPx()
            drawRoundRect(
                color = BronzeInlay.copy(alpha = 0.48f),
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2, h - inset * 2),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }

        // Subtle inlaid brass Spade watermark in table center
        Text(
            text = "♠",
            color = BronzeInlay.copy(alpha = 0.08f),
            fontSize = 96.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun TopTableBar(
    state: MatchState,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onOpenScoreSheet: () -> Unit,
    onExit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CreamSurface,
            border = BorderStroke(1.dp, CreamBorder),
            shadowElevation = 2.dp
        ) {
            IconButton(onClick = onExit, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Exit match",
                    tint = EspressoPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        val totalBids = state.bids.values.sum()
        val hasBids = state.bids.isNotEmpty()
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CreamSurface,
            border = BorderStroke(1.dp, CreamBorder),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.totalRounds > 1) {
                    Text(
                        text = "R${state.currentRound}/${state.totalRounds}",
                        color = EspressoPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text("•", color = EspressoSecondary, fontSize = 11.sp)
                }
                Text(
                    text = "${state.trickNumber}/${state.cardsPerHand}",
                    color = EspressoSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                if (hasBids) {
                    Text("•", color = EspressoSecondary, fontSize = 11.sp)
                    val bidTotalColor = when {
                        totalBids == state.cardsPerHand -> ExactGreen
                        totalBids > state.cardsPerHand -> DangerCoral
                        else -> BrassGold
                    }
                    Text(
                        text = "Bids $totalBids/${state.cardsPerHand}",
                        color = bidTotalColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text("•", color = EspressoSecondary, fontSize = 11.sp)
                Text(
                    text = state.ledSuit?.let { "Led ${it.symbol}" } ?: "♠ Trump",
                    color = if (state.ledSuit?.isRed == true) SuitRed else BrassGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CreamSurface,
                border = BorderStroke(1.dp, CreamBorder),
                shadowElevation = 2.dp
            ) {
                IconButton(onClick = onOpenScoreSheet, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Filled.TableChart,
                        contentDescription = "Score sheet",
                        tint = EspressoPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CreamSurface,
                border = BorderStroke(1.dp, CreamBorder),
                shadowElevation = 2.dp
            ) {
                IconButton(onClick = onToggleMute, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = if (isMuted) {
                            Icons.AutoMirrored.Filled.VolumeOff
                        } else {
                            Icons.AutoMirrored.Filled.VolumeUp
                        },
                        contentDescription = if (isMuted) "Unmute sound" else "Mute sound",
                        tint = if (isMuted) EspressoSecondary else BrassGold,
                        modifier = Modifier.size(18.dp)
                    )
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

    Box(
        modifier = modifier
            .height(215.dp)
            .offset(x = sweepTargetX, y = sweepTargetY)
            .alpha(sweepAlpha)
            .padding(6.dp)
    ) {
        AnimatedVisibility(
            visible = cardByPlayer[topId] != null,
            enter = slideInVertically(
                initialOffsetY = { (-it * 2.2f).toInt() },
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            ) + scaleIn(initialScale = 0.78f, animationSpec = tween(220)) + fadeIn(tween(150)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            cardByPlayer[topId]?.let { card ->
                PlayingCardView(
                    card = card,
                    width = 50.dp,
                    height = 72.dp,
                    isWinnerGlow = winnerId == topId
                )
            }
        }

        AnimatedVisibility(
            visible = cardByPlayer[leftId] != null,
            enter = slideInHorizontally(
                initialOffsetX = { (-it * 2.4f).toInt() },
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            ) + scaleIn(initialScale = 0.78f, animationSpec = tween(220)) + fadeIn(tween(150)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            cardByPlayer[leftId]?.let { card ->
                PlayingCardView(
                    card = card,
                    width = 50.dp,
                    height = 72.dp,
                    isWinnerGlow = winnerId == leftId
                )
            }
        }

        AnimatedVisibility(
            visible = cardByPlayer[rightId] != null,
            enter = slideInHorizontally(
                initialOffsetX = { (it * 2.4f).toInt() },
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            ) + scaleIn(initialScale = 0.78f, animationSpec = tween(220)) + fadeIn(tween(150)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            cardByPlayer[rightId]?.let { card ->
                PlayingCardView(
                    card = card,
                    width = 50.dp,
                    height = 72.dp,
                    isWinnerGlow = winnerId == rightId
                )
            }
        }

        AnimatedVisibility(
            visible = cardByPlayer[bottomId] != null,
            enter = slideInVertically(
                initialOffsetY = { (it * 2.2f).toInt() },
                animationSpec = tween(260, easing = FastOutSlowInEasing)
            ) + scaleIn(initialScale = 0.78f, animationSpec = tween(220)) + fadeIn(tween(150)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            cardByPlayer[bottomId]?.let { card ->
                PlayingCardView(
                    card = card,
                    width = 50.dp,
                    height = 72.dp,
                    isWinnerGlow = winnerId == bottomId
                )
            }
        }

        if (displayedTrick.isEmpty()) {
            val starterName = state.playerById(state.activePlayerId)?.name ?: ""
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CreamSurface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, CreamBorder.copy(alpha = 0.7f)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = if (state.phase == GamePhase.BIDDING) {
                        val firstCaller = state.playerById(state.roundStarterId)?.name ?: ""
                        "Calling\n$firstCaller starts"
                    } else {
                        "Waiting for\n$starterName"
                    },
                    color = EspressoPrimary,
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
private fun TurnPromptBanner(
    state: MatchState,
    bottomPlayer: Player,
    isBottomPlayersTurn: Boolean,
    bidSecondsRemaining: Int?,
    playSecondsRemaining: Int?
) {
    val activePlaySec = playSecondsRemaining?.let { " • ${it}s" } ?: ""
    val isUrgent = (playSecondsRemaining != null && playSecondsRemaining <= 3) ||
        (bidSecondsRemaining != null && bidSecondsRemaining <= 5)

    val message = when (state.phase) {
        GamePhase.TRICK_COMPLETE -> {
            val winnerName = state.lastTrickWinnerId?.let { state.playerById(it)?.name } ?: "Winner"
            "★ $winnerName wins the hand! ★"
        }
        GamePhase.BIDDING -> {
            if (isBottomPlayersTurn) {
                "Slide to choose your bid"
            } else {
                val activeName = state.playerById(state.activePlayerId)?.name ?: "Player"
                val secSuffix = bidSecondsRemaining?.let { " (${it}s)" } ?: ""
                "$activeName is calling…$secSuffix"
            }
        }
        GamePhase.PLAYING -> {
            if (isBottomPlayersTurn) {
                val led = state.ledSuit
                if (led == null) {
                    "Your lead — tap a card$activePlaySec"
                } else {
                    val hasLedSuit = state.hands[bottomPlayer.id].orEmpty().any { it.suit == led }
                    if (hasLedSuit) {
                        "Follow ${led.symbol} ${led.displayName}$activePlaySec"
                    } else if (led != Suit.SPADES) {
                        "No ${led.symbol} — play ♠ Trump or discard$activePlaySec"
                    } else {
                        "No ♠ — discard any card$activePlaySec"
                    }
                }
            } else {
                val activeName = state.playerById(state.activePlayerId)?.name ?: "Player"
                val secSuffix = playSecondsRemaining?.let { " (${it}s)" } ?: ""
                "$activeName's turn…$secSuffix"
            }
        }
        else -> ""
    }

    AnimatedContent(
        targetState = message,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
        label = "turnPrompt"
    ) { text ->
        if (text.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    isUrgent && isBottomPlayersTurn -> DangerCoral.copy(alpha = 0.14f)
                    isBottomPlayersTurn || state.phase == GamePhase.TRICK_COMPLETE -> CreamSurface
                    else -> CreamElevated.copy(alpha = 0.88f)
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        isUrgent && isBottomPlayersTurn -> DangerCoral
                        isBottomPlayersTurn || state.phase == GamePhase.TRICK_COMPLETE -> BrassGold
                        else -> CreamBorder
                    }
                ),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = text,
                    color = if (isUrgent && isBottomPlayersTurn) DangerCoral else EspressoPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun FannedPlayerHand(
    cards: List<Card>,
    legalPlays: Set<Card>,
    canPlayNow: Boolean,
    dealKey: String,
    onCardClick: (Card) -> Unit
) {
    if (cards.isEmpty()) return

    var dealtVisible by remember(dealKey) { mutableStateOf(false) }
    LaunchedEffect(dealKey) {
        dealtVisible = true
    }

    val overlap = when {
        cards.size >= 12 -> (-25).dp
        cards.size >= 9 -> (-20).dp
        cards.size >= 6 -> (-12).dp
        else -> 4.dp
    }
    val centerIndex = (cards.size - 1) / 2f

    AnimatedVisibility(
        visible = dealtVisible,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(tween(260))
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(overlap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp)
        ) {
            cards.forEachIndexed { index, card ->
                val isLegal = !canPlayNow || card in legalPlays
                val distFromCenter = index - centerIndex
                val rotationAngle = (distFromCenter * 1.35f).coerceIn(-8f, 8f)
                val archOffsetY = (abs(distFromCenter) * abs(distFromCenter) * 0.45f)

                PlayingCardView(
                    card = card,
                    width = 52.dp,
                    height = 80.dp,
                    isPlayable = isLegal,
                    isWinnerGlow = canPlayNow && card == Card.ACE_OF_SPADES && isLegal,
                    onClick = if (canPlayNow && isLegal) {
                        { onCardClick(card) }
                    } else {
                        null
                    },
                    modifier = Modifier.graphicsLayer {
                        rotationZ = rotationAngle
                        translationY = archOffsetY
                    }
                )
            }
        }
    }
}

@Composable
private fun LiveScoreSheetDialog(
    state: MatchState,
    localPlayerId: String,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EspressoPrimary.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(22.dp),
            color = CreamSurface,
            border = BorderStroke(1.5.dp, CreamBorder),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Score Sheet (${state.totalRounds} Rounds)",
                    color = EspressoPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                HorizontalDivider(color = CreamBorder.copy(alpha = 0.4f))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("Player", color = EspressoSecondary, fontSize = 12.sp, modifier = Modifier.weight(1.6f))
                    Text("Bid", color = EspressoSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                    Text("Won", color = EspressoSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                    Text("Total", color = EspressoSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                }

                state.players.sortedByDescending { state.scores[it.id] ?: 0 }.forEachIndexed { index, player ->
                    val isMe = player.id == localPlayerId
                    val bid = state.bids[player.id]?.toString() ?: "—"
                    val won = state.tricksWon[player.id] ?: 0
                    val total = state.scores[player.id] ?: 0
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMe) com.r2vstudios.trump.ui.theme.BrassGoldSoft else Color.Transparent,
                        border = if (isMe) BorderStroke(1.dp, BrassGold) else null,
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
                                    text = "${index + 1}. ${player.name}" + if (isMe) " (You)" else "",
                                    color = EspressoPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isMe) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (player.isBot) {
                                    BotBadgeIcon(badgeSize = 13.dp)
                                }
                            }
                            Text(bid, color = EspressoSecondary, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                            Text("$won", color = EspressoPrimary, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                            Text("$total pts", color = BrassGold, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EspressoBtnTop, contentColor = EspressoBtnText),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Back to Table", fontWeight = FontWeight.Bold)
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BeigeBase),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            color = CreamSurface,
            border = BorderStroke(1.5.dp, CreamBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = BrassGold,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Pass Device to $playerName",
                    color = EspressoPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onReveal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EspressoBtnTop,
                        contentColor = EspressoBtnText
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reveal Hand", fontWeight = FontWeight.Bold)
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
    "👏" to "Nice",
    "🔥" to "Bold",
    "😅" to "Oops",
    "♠" to "Trump",
    "😮" to "Whoa",
    "👑" to "GG"
)

@Composable
private fun EmoteBubble(
    emote: TableEmote?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = emote != null,
        enter = scaleIn(initialScale = 0.75f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(140)),
        exit = fadeOut(tween(180)),
        modifier = modifier
    ) {
        if (emote != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EspressoBtnTop,
                border = BorderStroke(1.2.dp, BrassGold),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(text = emote.emoji, fontSize = 13.sp)
                    if (emote.label.isNotBlank()) {
                        Text(
                            text = emote.label,
                            color = EspressoBtnText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickEmoteStrip(
    onEmoteSelected: (String, String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CreamSurface,
        border = BorderStroke(1.2.dp, BrassGold),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TABLE_EMOTES.forEach { (emoji, label) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreamElevated,
                    border = BorderStroke(1.dp, CreamBorder.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable { onEmoteSelected(emoji, label) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = emoji, fontSize = 15.sp)
                        Text(
                            text = label,
                            color = EspressoSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
