package com.r2vstudios.trump.ui.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.LinearOutSlowInEasing
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.Player
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.CardBackTop
import com.r2vstudios.trump.ui.theme.CardBackBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.TrumpTheme

private val TimerGold = Color(0xFFE9BA54)
private val TimerAmber = Color(0xFFD98A3A)
private val TimerCoral = Color(0xFFD4524B)

enum class SeatTeam(val symbol: String, val header: Color, val avatar: Color, val progress: Color) {
    OURS("◆", CardBackTop, CardBackBottom, Color(0xFF8CC8F8)),
    THEIRS("♣", Color(0xFF773447), Color(0xFF492032), Color(0xFFECA2B5))
}

@Composable
fun PlayerSeatBadge(
    player: Player,
    bid: Int?,
    tricksWon: Int,
    totalScore: Int,
    isActiveTurn: Boolean,
    isTrickLeader: Boolean,
    dimInactive: Boolean = false,
    isBiddingPhase: Boolean = false,
    timerSecondsRemaining: Int? = null,
    timerTotalSeconds: Int? = null,
    animateFullCountdown: Boolean = false,
    avatarOverride: String? = null,
    photoUrlOverride: String? = null,
    countryCodeOverride: String? = null,
    isCurrentUser: Boolean = false,
    isAway: Boolean = false,
    showOnlineStatus: Boolean = false,
    team: SeatTeam? = null,
    compactTeamStat: String? = null,
    /** Glow briefly when a won trick brings this player exactly to their bid. */
    celebrateExactBid: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val turnGlowAlpha = if (isActiveTurn) {
        val turnGlow = rememberInfiniteTransition(label = "activeTurnGlow")
        val alpha by turnGlow.animateFloat(
            initialValue = 0.66f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "activeTurnGlowAlpha"
        )
        alpha
    } else {
        0.66f
    }
    val timerProgressAnim = remember(isActiveTurn, isBiddingPhase) { Animatable(1f) }
    LaunchedEffect(timerProgressAnim, timerSecondsRemaining, timerTotalSeconds, animateFullCountdown) {
        when {
            !isActiveTurn -> Unit
            animateFullCountdown && timerTotalSeconds != null && timerTotalSeconds > 0 -> {
                timerProgressAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(timerTotalSeconds * 1000, easing = LinearEasing)
                )
            }
            timerSecondsRemaining != null && timerTotalSeconds != null && timerTotalSeconds > 0 -> {
                val remaining = timerSecondsRemaining.coerceIn(0, timerTotalSeconds)
                timerProgressAnim.snapTo(remaining.toFloat() / timerTotalSeconds)
                timerProgressAnim.animateTo(
                    targetValue = (remaining - 1).coerceAtLeast(0).toFloat() / timerTotalSeconds,
                    animationSpec = tween(1000, easing = LinearEasing)
                )
            }
            else -> Unit
        }
    }

    val seatAlpha by animateFloatAsState(
        targetValue = if (dimInactive && !isActiveTurn) 0.78f else 1f,
        animationSpec = tween(220),
        label = "seatAlpha"
    )
    val turnScale = remember { Animatable(1f) }
    LaunchedEffect(isActiveTurn, isCurrentUser, isBiddingPhase) {
        turnScale.snapTo(1f)
        if (isActiveTurn && isCurrentUser) {
            turnScale.animateTo(1.06f, tween(160))
            turnScale.animateTo(1f, tween(240))
        }
    }
    val wonPop = remember { Animatable(1f) }
    val exactGlow = remember { Animatable(1f) }
    var countedTricks by remember { mutableIntStateOf(tricksWon) }
    LaunchedEffect(tricksWon) {
        val wonOne = tricksWon > countedTricks
        countedTricks = tricksWon
        if (!wonOne) return@LaunchedEffect
        if (celebrateExactBid && tricksWon == bid) {
            launch {
                exactGlow.snapTo(0f)
                exactGlow.animateTo(1f, tween(900, easing = LinearOutSlowInEasing))
            }
        }
        wonPop.animateTo(1.4f, tween(120))
        wonPop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 500f))
    }
    val pipeTrackColor = if (tc.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        EspressoBtnTop.copy(alpha = 0.16f)
    }

    // Team identity stays fixed. The perimeter timer marks the active seat.
    val goldHeader = isActiveTurn && team == null
    val bidColor = when {
        team != null -> tc.textPrimary
        bid == null -> tc.textSecondary
        tricksWon == bid -> tc.success
        tricksWon > bid -> tc.danger
        else -> tc.antiqueGoldLabel
    }

    val avatarColors = listOf(
        Color(0xFF3D2818),
        Color(0xFF1E3A63),
        Color(0xFF6B3F24),
        Color(0xFF1E6A52)
    )
    val avatarColor = team?.avatar ?: avatarColors[player.seatIndex.coerceIn(0, avatarColors.lastIndex)]
    val avatarShape = RoundedCornerShape(9.dp)

    val isBotControlled = (player.isBot || player.isAutoBot) && !isCurrentUser
    val countryFlag = if (isBotControlled) {
        null
    } else {
        ProfileCatalog.countryForCode(countryCodeOverride ?: player.countryCode)?.flag
    }
    val cardFallbackSymbol = team?.symbol ?: listOf("♠", "♥", "♣", "◆")[player.seatIndex.coerceIn(0, 3)]
    val headerSymbol = countryFlag ?: cardFallbackSymbol
    val nameParts = player.name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val firstName = nameParts.firstOrNull() ?: player.name
    val seatStatus = if (showOnlineStatus) {
        stringResource(when {
            player.isAutoBot || player.isKickedForInactivity -> R.string.player_seat_status_bot_playing
            player.isBot -> R.string.player_seat_status_bot
            isAway -> R.string.player_seat_status_away
            else -> R.string.player_seat_status_online
        })
    } else {
        null
    }
    val seatStatusIcon = when {
        isAway && !player.isBot && !player.isAutoBot -> Icons.Filled.WifiOff
        player.isBot || player.isAutoBot || player.isKickedForInactivity -> Icons.Filled.SmartToy
        else -> Icons.Filled.Circle
    }
    val seatStatusColor = when {
        isAway && !player.isBot && !player.isAutoBot -> Color(0xFFF1B84B)
        player.isBot || player.isAutoBot || player.isKickedForInactivity -> BrassGoldBright
        else -> Color(0xFF70C99A)
    }
    val headerTitle = when {
        seatStatus != null -> firstName
        player.isAutoBot && !isCurrentUser -> firstName
        player.isBot && !isCurrentUser -> stringResource(R.string.player_seat_badge_bot, firstName)
        isAway && !player.isBot -> stringResource(R.string.player_seat_badge_away, firstName)
        else -> firstName
    }

    val turnDescription = when {
        !isActiveTurn -> null
        isBiddingPhase -> stringResource(R.string.player_seat_badge_bidding)
        else -> stringResource(R.string.player_seat_badge_active_turn)
    }

    // Unified Gold-Trimmed Player Pod with Fixed Height & Whole-Box Clockwise Timer Perimeter
    Box(
        modifier = modifier
            .width(108.dp)
            .heightIn(min = 84.dp)
            .height(IntrinsicSize.Min)
            .graphicsLayer {
                alpha = seatAlpha
                scaleX = turnScale.value
                scaleY = turnScale.value
            }
            .semantics {
                val descriptions = listOfNotNull(seatStatus, turnDescription)
                if (descriptions.isNotEmpty()) stateDescription = descriptions.joinToString(", ")
            }
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = when {
                team != null -> tc.elevatedSurface
                isActiveTurn -> tc.seatBadgeBg
                else -> tc.elevatedSurface.copy(alpha = 0.96f)
            },
            border = BorderStroke(
                width = 1.2.dp,
                color = when {
                    team != null -> if (isActiveTurn) team.progress.copy(alpha = 0.48f) else tc.border.copy(alpha = 0.85f)
                    isActiveTurn -> Color(0xFFD4AF37).copy(alpha = 0.45f * turnGlowAlpha)
                    else -> tc.border
                }
            ),
            shadowElevation = if (isActiveTurn) 10.dp else 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(1.5.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                // Top Identity Bar: Flag (or Globe for Bots) + Player Name
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 22.dp)
                        .background(
                            when {
                                team != null -> team.header
                                goldHeader -> lerp(BrassGold, Color(0xFFF3D17A), turnGlowAlpha)
                                else -> EspressoBtnTop.copy(alpha = 0.88f)
                            }
                        )
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = headerSymbol,
                        color = if (countryFlag != null) {
                            Color.Unspecified
                        } else {
                            team?.progress ?: if (goldHeader) EspressoBtnTop else BrassGoldBright
                        },
                        fontSize = 11.sp,
                        lineHeight = 12.sp
                    )
                    Text(
                        text = headerTitle,
                        modifier = if (seatStatus != null) Modifier.weight(1f) else Modifier,
                        color = if (goldHeader) EspressoBtnTop else EspressoBtnText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        lineHeight = 13.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (seatStatus != null) {
                        val emphasizeActiveBotIcon =
                            goldHeader && seatStatusIcon == Icons.Filled.SmartToy
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (emphasizeActiveBotIcon) tc.modalHeaderBg
                                    else seatStatusColor.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = seatStatusIcon,
                                contentDescription = seatStatus,
                                tint = if (emphasizeActiveBotIcon) tc.brightGold else seatStatusColor,
                                modifier = Modifier.size(if (seatStatusIcon == Icons.Filled.Circle) 6.dp else 10.dp)
                            )
                        }
                    }
                }

                // Body Row: Avatar beside Bid / Points Box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(avatarShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(avatarColor, avatarColor.copy(alpha = 0.82f))
                                )
                            )
                            .border(1.dp, tc.border, avatarShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBotControlled) {
                            RoyalBotAvatar(
                                size = 28.dp,
                                isThinking = isActiveTurn
                            )
                        } else {
                            val chosenAvatar = avatarOverride ?: player.avatarIcon.takeIf { it.isNotBlank() }
                            UserAvatarContent(
                                photoUrl = photoUrlOverride,
                                fallbackText = chosenAvatar ?: player.name.trim().take(1).uppercase().ifEmpty { "P" },
                                fallbackColor = Color(0xFFFFF8EC),
                                fallbackFontSize = if (chosenAvatar != null) 18.sp else 14.sp
                            )
                        }
                    }

                    // Side Info Panel: Bid / Won-Bid on top + Current Points below
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = tc.elevatedSurface,
                        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            val isCallingNow = isBiddingPhase && bid == null && isActiveTurn
                            val isWaitingBid = isBiddingPhase && bid == null && !isActiveTurn
                            Text(
                                text = if (isBiddingPhase) stringResource(R.string.player_seat_badge_bid) else stringResource(R.string.player_seat_badge_won_bid),
                                color = tc.textSecondary,
                                // Fixed size: this label has to fit the narrow seat at any text size.
                                fontSize = with(LocalDensity.current) { 11.dp.toSp() },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                lineHeight = 13.sp
                            )
                            Text(
                                text = when {
                                    isBiddingPhase && bid != null -> "$bid"
                                    isCallingNow -> stringResource(R.string.player_seat_badge_calling)
                                    isWaitingBid -> stringResource(R.string.player_seat_badge_wait)
                                    bid == null -> "—"
                                    else -> "$tricksWon/$bid"
                                },
                                color = when {
                                    isBiddingPhase && bid != null -> tc.antiqueGoldLabel
                                    isCallingNow -> tc.antiqueGoldLabel
                                    isWaitingBid -> tc.textSecondary
                                    else -> bidColor
                                },
                                fontSize = when {
                                    isCallingNow -> 11.sp
                                    isWaitingBid -> 11.sp
                                    else -> 13.sp
                                },
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                lineHeight = 14.sp,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = wonPop.value
                                    scaleY = wonPop.value
                                },
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                            HorizontalDivider(
                                color = tc.border.copy(alpha = 0.3f),
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(horizontal = 3.dp)
                            )
                            Text(
                                text = compactTeamStat ?: stringResource(R.string.player_seat_badge_pts, totalScore),
                                color = when {
                                    compactTeamStat != null -> if (tc.isDark) team?.progress ?: tc.textPrimary else team?.header ?: tc.textPrimary
                                    totalScore >= 0 -> tc.antiqueGoldLabel
                                    else -> tc.danger
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                lineHeight = 12.sp,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }
            }
        }

        if (exactGlow.value < 1f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val fade = 1f - exactGlow.value
                val spread = 12.dp.toPx() * exactGlow.value
                val corner = CornerRadius(14.dp.toPx() + spread)
                drawRoundRect(tc.brightGold.copy(alpha = 0.30f * fade), cornerRadius = CornerRadius(14.dp.toPx()))
                drawRoundRect(
                    color = tc.brightGold.copy(alpha = fade),
                    topLeft = Offset(-spread, -spread),
                    size = Size(size.width + spread * 2, size.height + spread * 2),
                    cornerRadius = corner,
                    style = Stroke(width = 4.dp.toPx())
                )
            }
        }

        // Clockwise Animated Timer Perimeter around the ENTIRE Player Pod
        if (isActiveTurn) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokePx = 3.4.dp.toPx()
                val glowStrokePx = 5.6.dp.toPx()
                val inset = glowStrokePx / 2f
                val left = inset
                val top = inset
                val right = size.width - inset
                val bottom = size.height - inset
                val r = 14.dp.toPx().coerceAtMost(minOf(right - left, bottom - top) / 2f)
                val midX = (left + right) / 2f

                val fullPath = Path().apply {
                    moveTo(midX, top)
                    lineTo(right - r, top)
                    arcTo(Rect(right - 2 * r, top, right, top + 2 * r), -90f, 90f, false)
                    lineTo(right, bottom - r)
                    arcTo(Rect(right - 2 * r, bottom - 2 * r, right, bottom), 0f, 90f, false)
                    lineTo(left + r, bottom)
                    arcTo(Rect(left, bottom - 2 * r, left + 2 * r, bottom), 90f, 90f, false)
                    lineTo(left, top + r)
                    arcTo(Rect(left, top, left + 2 * r, top + 2 * r), 180f, 90f, false)
                    lineTo(midX, top)
                }

                drawPath(
                    path = fullPath,
                    color = pipeTrackColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val progress = timerProgressAnim.value.coerceIn(0f, 1f)
                val steadyGold = when {
                    team == SeatTeam.OURS -> tc.brightGold
                    tc.isDark -> TimerGold
                    else -> tc.goldAccent
                }
                val warnAmber = TimerAmber
                val urgentRed = if (tc.isDark) tc.danger else TimerCoral
                val pipeColor = when {
                    progress >= 0.45f -> steadyGold
                    progress >= 0.18f -> lerp(warnAmber, steadyGold, ((progress - 0.18f) / 0.27f).coerceIn(0f, 1f))
                    else -> lerp(urgentRed, warnAmber, (progress / 0.18f).coerceIn(0f, 1f))
                }
                val measure = PathMeasure().apply { setPath(fullPath, false) }
                val totalLength = measure.length
                if (progress > 0f) {
                    val activePath = Path()
                    measure.getSegment(
                        startDistance = totalLength * (1f - progress),
                        stopDistance = totalLength,
                        destination = activePath,
                        startWithMoveTo = true
                    )
                    drawPath(
                        path = activePath,
                        color = pipeColor.copy(alpha = 0.24f * turnGlowAlpha),
                        style = Stroke(width = glowStrokePx, cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = activePath,
                        color = pipeColor.copy(alpha = 0.96f),
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
fun BotBadgeIcon(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 15.dp
) {
    Surface(
        shape = CircleShape,
        color = EspressoBtnTop,
        border = BorderStroke(0.9.dp, BrassGold),
        modifier = modifier.size(badgeSize)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(badgeSize * 0.76f)) {
                drawRoyalBotHead(eyePulse = 0.96f, isThinking = false)
            }
        }
    }
}
