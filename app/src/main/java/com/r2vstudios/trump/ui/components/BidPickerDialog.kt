package com.r2vstudios.trump.ui.components

import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.engine.RuleEngine
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class TeamBidPreview(val tableTotal: Int, val partnerBid: Int?, val selected: Int) {
    val projectedTotal = tableTotal + selected
    val target = partnerBid?.plus(selected)
    val exactPoints = target?.let { RuleEngine.calculateTeamScore(it, it) }
}

@Composable
fun BidPickerOverlay(
    maxBid: Int,
    existingBidsSummary: String,
    teamTableTotal: Int? = null,
    partnerBid: Int? = null,
    forbiddenBid: Int? = null,
    secondsRemaining: Int? = null,
    suggestedBid: Int? = null,
    guidedReason: String? = null,
    onBidSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val haptics = LocalHapticFeedback.current
    var selectedBid by remember(maxBid, suggestedBid, forbiddenBid) {
        val initial = (suggestedBid ?: 2).coerceIn(0, maxBid)
        val safeInitial = if (initial == forbiddenBid) {
            (initial + 1).takeIf { it <= maxBid } ?: (initial - 1).coerceAtLeast(0)
        } else {
            initial
        }
        mutableIntStateOf(safeInitial)
    }
    val isForbiddenSelected = forbiddenBid != null && selectedBid == forbiddenBid

    val riskAssessment = remember(selectedBid, suggestedBid, tc) {
        suggestedBid?.let { hint ->
            val delta = selectedBid - hint
            val distance = abs(delta)
            when {
                distance == 0 -> BidRiskAssessment(
                    level = 1,
                    label = "Low Risk · Matches Hint",
                    deltaBadge = "",
                    color = tc.success
                )
                distance == 1 -> BidRiskAssessment(
                    level = 2,
                    label = if (delta > 0) "Moderate Risk · Slight Stretch" else "Moderate Risk · Playing Safe",
                    deltaBadge = if (delta > 0) "+1 vs Hint" else "-1 vs Hint",
                    color = tc.goldAccent
                )
                distance == 2 -> BidRiskAssessment(
                    level = 3,
                    label = if (delta > 0) "High Risk · Bold Overbid" else "High Risk · Well Under Hint",
                    deltaBadge = if (delta > 0) "+2 vs Hint" else "-2 vs Hint",
                    color = Color(0xFFD97724)
                )
                else -> BidRiskAssessment(
                    level = 4,
                    label = if (delta > 0) "Extreme Risk · Heavy Overbid" else "Extreme Risk · Far Under Hint",
                    deltaBadge = if (delta > 0) "+$distance vs Hint" else "-$distance vs Hint",
                    color = tc.danger
                )
            }
        }
    }
    val animatedRiskColor by animateColorAsState(
        targetValue = riskAssessment?.color ?: tc.brightGold,
        animationSpec = tween(durationMillis = 180),
        label = "bidRiskColor"
    )

    val isPracticeMode = !guidedReason.isNullOrBlank()
    val timerUrgency = secondsRemaining?.let {
        ((4f - it.toFloat()) / 4f).coerceIn(0f, 1f)
    } ?: 0f
    val timerColorTarget = lerp(tc.goldAccent, tc.danger, timerUrgency)
    val timerColor by animateColorAsState(
        targetValue = timerColorTarget,
        animationSpec = tween(durationMillis = 850),
        label = "bidTimerColor"
    )
    val preview = teamTableTotal?.let { TeamBidPreview(it, partnerBid, selectedBid) }
    val exactPayout = if (selectedBid == 0) "+2 pts" else "+${selectedBid * 2} pts"
    val missRuleText = if (selectedBid == 0) {
        stringResource(R.string.bid_picker_miss_2_pts_per_trick_won)
    } else {
        stringResource(R.string.bid_picker_miss_1_pt_per_trick_off)
    }

    val maxPickerHeight = (LocalConfiguration.current.screenHeightDp * 0.68f).dp
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = maxPickerHeight)
            .padding(horizontal = 12.dp),
        shape = RoundedCornerShape(22.dp),
        color = tc.surface,
        border = BorderStroke(1.5.dp, tc.border),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(if (isPracticeMode) 7.dp else 6.dp)
        ) {
            // Header: Title + Guided Reason (or Existing Bids) + Hint/Timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bid_picker_choose_your_bid),
                        color = tc.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (isPracticeMode) {
                        Text(
                            text = "🎓 $guidedReason",
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2
                        )
                    } else if (preview != null) {
                        Text(
                            text = stringResource(R.string.team_table_preview, preview.tableTotal, preview.projectedTotal, maxBid),
                            color = if (preview.projectedTotal > maxBid) tc.danger else tc.textPrimary,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    } else if (existingBidsSummary.isNotBlank()) {
                        Text(
                            text = existingBidsSummary,
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (suggestedBid != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tc.softGoldTint,
                            border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.65f)),
                            modifier = Modifier.clickable {
                                selectedBid = suggestedBid.coerceIn(0, maxBid)
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.bid_picker_hint_try, suggestedBid),
                                color = tc.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (secondsRemaining != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = lerp(tc.elevatedSurface, timerColor, timerUrgency),
                            border = BorderStroke(1.dp, lerp(tc.border, timerColor, timerUrgency))
                        ) {
                            Text(
                                text = "${secondsRemaining}s",
                                color = lerp(tc.textPrimary, Color.White, timerUrgency),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (secondsRemaining != null) {
                val timerProgressAnim = remember(maxBid) {
                    Animatable((secondsRemaining / 15f).coerceIn(0f, 1f))
                }
                LaunchedEffect(secondsRemaining) {
                    val currentBoundary = (secondsRemaining / 15f).coerceIn(0f, 1f)
                    val nextBoundary = ((secondsRemaining - 1).coerceAtLeast(0) / 15f).coerceIn(0f, 1f)
                    if (kotlin.math.abs(timerProgressAnim.value - currentBoundary) > 0.10f || secondsRemaining >= 15) {
                        timerProgressAnim.snapTo(currentBoundary)
                    }
                    if (secondsRemaining > 0) {
                        timerProgressAnim.animateTo(
                            targetValue = nextBoundary,
                            animationSpec = tween(durationMillis = 1_000, easing = LinearEasing)
                        )
                    } else {
                        timerProgressAnim.snapTo(0f)
                    }
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                ) {
                    val trackHeight = size.height
                    drawRoundRect(
                        color = tc.bgWarmEnd,
                        size = size,
                        cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                    )
                    val fillWidth = size.width * timerProgressAnim.value.coerceIn(0f, 1f)
                    if (fillWidth > 0f) {
                        if (fillWidth <= trackHeight) {
                            // Keep the final sliver continuous without turning it into a round dot.
                            drawRect(
                                color = timerColor,
                                size = Size(fillWidth, trackHeight)
                            )
                        } else {
                            drawRoundRect(
                                color = timerColor,
                                size = Size(fillWidth, trackHeight),
                                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                            )
                        }
                    }
                }
            }

            // Custom Tactile Slider Bar with (-) and (+) fine controls
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BidStepperGap)
                ) {
                    BidStepperChip(
                        icon = Icons.Filled.Remove,
                        description = stringResource(R.string.bid_picker_lower),
                        enabled = selectedBid > 0,
                        onClick = { if (selectedBid > 0) selectedBid-- }
                    )

                    TactileBidSliderTrack(
                        value = selectedBid,
                        maxBid = maxBid,
                        suggestedBid = suggestedBid,
                        riskColor = animatedRiskColor,
                        onValueChange = { selectedBid = it },
                        modifier = Modifier.weight(1f)
                    )

                    BidStepperChip(
                        icon = Icons.Filled.Add,
                        description = stringResource(R.string.bid_picker_raise),
                        enabled = selectedBid < maxBid,
                        onClick = { if (selectedBid < maxBid) selectedBid++ }
                    )
                }

                if (!isPracticeMode) {
                    // Centre each label under its own mark on the track.
                    val marks = listOf(0, maxBid / 2, maxBid).distinct()
                    Layout(
                        content = {
                            marks.forEach { mark ->
                                Text(
                                    text = "$mark",
                                    color = tc.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}
                    ) { measurables, constraints ->
                        val labels = measurables.map { it.measure(Constraints()) }
                        val inset = (BidStepperSize + BidStepperGap + BidThumbSize / 2).toPx()
                        val usable = constraints.maxWidth - inset * 2
                        layout(constraints.maxWidth, labels.maxOf { it.height }) {
                            labels.forEachIndexed { index, label ->
                                val x = inset + usable * marks[index] / maxBid.coerceAtLeast(1)
                                label.place((x - label.width / 2f).roundToInt(), 0)
                            }
                        }
                    }
                }
            }

            if (riskAssessment != null) {
                BidRiskIndicatorStrip(
                    assessment = riskAssessment,
                    animatedColor = animatedRiskColor
                )
            }

            // Footer: Simplified Confirm CTA in practice, detailed Payout + Confirm in regular play
            if (isPracticeMode) {
                TactileGameButton(
                    text = stringResource(R.string.bid_picker_confirm_bid_if_exact, selectedBid, exactPayout),
                    tone = TactileButtonTone.PRIMARY,
                    height = 46.dp,
                    onClick = { onBidSelected(selectedBid) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tc.elevatedSurface,
                        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = when {
                                    isForbiddenSelected -> stringResource(R.string.bid_picker_can_t_bid_total, forbiddenBid, maxBid)
                                    preview == null -> stringResource(R.string.bid_picker_exact, selectedBid, exactPayout)
                                    preview.target == null -> stringResource(R.string.team_bid_pending)
                                    preview.target > maxBid -> stringResource(R.string.team_unreachable, preview.target)
                                    else -> stringResource(R.string.team_exact_preview, preview.target, preview.exactPoints ?: 0)
                                },
                                color = when {
                                    isForbiddenSelected -> tc.danger
                                    preview == null -> tc.success
                                    preview.target == null -> tc.textPrimary
                                    preview.target > maxBid -> tc.danger
                                    else -> tc.selectionBadge
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 15.sp
                            )
                            Text(
                                text = if (isForbiddenSelected) {
                                    stringResource(R.string.bid_picker_last_bidder_cannot_make_total, maxBid)
                                } else if (preview != null) {
                                    stringResource(R.string.team_miss_rule)
                                } else {
                                    missRuleText
                                },
                                color = tc.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    TactileGameButton(
                        text = if (isForbiddenSelected) "Blocked" else stringResource(R.string.bid_picker_confirm_bid, selectedBid),
                        tone = TactileButtonTone.PRIMARY,
                        enabled = !isForbiddenSelected,
                        height = 48.dp,
                        onClick = { onBidSelected(selectedBid) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

private val BidStepperSize = 48.dp
private val BidStepperGap = 8.dp
private val BidThumbSize = 32.dp

private data class BidRiskAssessment(
    val level: Int,
    val label: String,
    val deltaBadge: String,
    val color: Color
)

@Composable
private fun BidRiskIndicatorStrip(
    assessment: BidRiskAssessment,
    animatedColor: Color
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = animatedColor.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, animatedColor.copy(alpha = 0.40f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // 4-step segmented risk gauge (Low -> Moderate -> High -> Extreme)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (bar in 1..4) {
                        val filled = bar <= assessment.level
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (filled) animatedColor else tc.border.copy(alpha = 0.35f)
                                )
                        )
                    }
                }
                Text(
                    text = assessment.label,
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (assessment.deltaBadge.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = animatedColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = assessment.deltaBadge,
                        color = animatedColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TactileBidSliderTrack(
    value: Int,
    maxBid: Int,
    suggestedBid: Int?,
    riskColor: Color,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    val density = LocalDensity.current
    val thumbSize = BidThumbSize
    val thumbRadiusPx = with(density) { (thumbSize / 2).toPx() }
    var trackWidthPx by remember { mutableIntStateOf(0) }
    val latestOnChange by rememberUpdatedState(onValueChange)
    val sliderDescription = stringResource(R.string.bid_picker_slider)

    val safeMax = maxBid.coerceAtLeast(1)
    val animatedFraction by animateFloatAsState(
        targetValue = (value.toFloat() / safeMax.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "bidSliderThumb"
    )
    val hintFraction = suggestedBid?.let { (it.toFloat() / safeMax.toFloat()).coerceIn(0f, 1f) }

    fun resolveBid(xPx: Float): Int {
        val usable = (trackWidthPx - thumbRadiusPx * 2f).coerceAtLeast(1f)
        val frac = ((xPx - thumbRadiusPx) / usable).coerceIn(0f, 1f)
        return (frac * safeMax).roundToInt().coerceIn(0, maxBid)
    }

    val trackBgColor = tc.bgWarmEnd
    val trackGoldColor = tc.goldAccent
    val trackGoldBrightColor = tc.brightGold
    // The suggested-bid marker should read as a light gold/ivory pin, not a black notch.
    val notchAiColor = tc.surface
    val notchActiveColor = tc.surface.copy(alpha = 0.65f)
    val notchIdleColor = tc.border.copy(alpha = 0.5f)
    val thumbBorderColor = if (suggestedBid != null) riskColor else tc.brightGold

    Box(
        modifier = modifier
            .height(44.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = sliderDescription
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), 0f..safeMax.toFloat(), safeMax - 1)
                setProgress { target ->
                    val bid = target.roundToInt().coerceIn(0, maxBid)
                    if (bid == value) false else { latestOnChange(bid); true }
                }
            }
            .onSizeChanged { trackWidthPx = it.width }
            .pointerInput(maxBid) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    latestOnChange(resolveBid(down.position.x))
                    drag(down.id) { change ->
                        change.consume()
                        latestOnChange(resolveBid(change.position.x))
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            val usable = (size.width - thumbRadiusPx * 2f).coerceAtLeast(1f)
            val centerY = size.height / 2f
            val barHeight = 9.dp.toPx()
            val barTop = centerY - barHeight / 2f

            // Background Track
            drawRoundRect(
                color = trackBgColor,
                topLeft = Offset(thumbRadiusPx, barTop),
                size = Size(usable, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
            )

            // Active Filled Brass Track (up to hint or current thumb)
            val goldFillFraction = if (hintFraction != null) {
                minOf(animatedFraction, hintFraction)
            } else {
                animatedFraction
            }
            val fillWidth = usable * goldFillFraction
            if (fillWidth > 1f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(trackGoldColor, trackGoldBrightColor)),
                    topLeft = Offset(thumbRadiusPx, barTop),
                    size = Size(fillWidth, barHeight),
                    cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                )
            }

            // Hint-Distance Risk Span between Hint and Selected Thumb
            if (hintFraction != null && abs(animatedFraction - hintFraction) > 0.005f) {
                val startFrac = minOf(animatedFraction, hintFraction)
                val endFrac = maxOf(animatedFraction, hintFraction)
                val spanStartPx = thumbRadiusPx + usable * startFrac
                val spanWidthPx = (usable * (endFrac - startFrac)).coerceAtLeast(1f)
                val spanColors = if (animatedFraction >= hintFraction) {
                    listOf(trackGoldBrightColor, riskColor)
                } else {
                    listOf(riskColor, trackGoldBrightColor)
                }
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = spanColors,
                        startX = spanStartPx,
                        endX = spanStartPx + spanWidthPx
                    ),
                    topLeft = Offset(spanStartPx, barTop),
                    size = Size(spanWidthPx, barHeight),
                    cornerRadius = CornerRadius(barHeight / 2f, barHeight / 2f)
                )
            }

            // Subtle Notch Ticks + Highlighted AI Hint Pin
            for (step in 0..maxBid) {
                val frac = step.toFloat() / safeMax.toFloat()
                val x = thumbRadiusPx + usable * frac
                val isAiNotch = suggestedBid != null && step == suggestedBid
                if (isAiNotch) {
                    drawCircle(
                        color = trackGoldBrightColor.copy(alpha = 0.7f),
                        radius = 6.dp.toPx(),
                        center = Offset(x, centerY),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                drawCircle(
                    color = when {
                        isAiNotch -> notchAiColor
                        frac <= animatedFraction -> notchActiveColor
                        else -> notchIdleColor
                    },
                    radius = if (isAiNotch) 3.2.dp.toPx() else 1.5.dp.toPx(),
                    center = Offset(x, centerY)
                )
            }
        }

        // Ivory Poker-Chip Thumb with Risk-Tinted Ring displaying selected Bid
        val usable = (trackWidthPx - thumbRadiusPx * 2f).coerceAtLeast(0f)
        val thumbOffsetX = (usable * animatedFraction).roundToInt()

        Surface(
            shape = CircleShape,
            color = tc.surface,
            border = BorderStroke(2.2.dp, thumbBorderColor),
            shadowElevation = 4.dp,
            modifier = Modifier
                .offset { IntOffset(thumbOffsetX, 0) }
                .size(thumbSize)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = value.toString(),
                    color = tc.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
private fun BidStepperChip(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val tc = TrumpTheme.colors
    Box(
        modifier = Modifier
            .size(BidStepperSize)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = if (enabled) tc.elevatedSurface else tc.bgWarmEnd.copy(alpha = 0.55f),
            border = BorderStroke(1.2.dp, if (enabled) tc.border else tc.border.copy(alpha = 0.35f)),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = description,
                    tint = if (enabled) tc.textPrimary else tc.textSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
