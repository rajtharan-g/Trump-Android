package com.r2vstudios.trump.ui.screens.leaderboard

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.LeaderboardEntry
import com.r2vstudios.trump.ui.components.BotBadgeIcon
import com.r2vstudios.trump.ui.components.BrandedLoadingScreen
import com.r2vstudios.trump.ui.components.RoyalBotAvatar
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val LEADERBOARD_PAGE_SIZE = 7

private enum class LeaderboardSortMode(val label: String) {
    POINTS("Points"),
    WINS("Wins"),
    ACCURACY("Accuracy"),
    RATING("Rating")
}

private data class RankedLeaderboardItem(
    val rank: Int,
    val entry: LeaderboardEntry
)

@Composable
fun LeaderboardScreen(
    viewModel: LeaderboardViewModel,
    isFirebaseConfigured: Boolean,
    showBackButton: Boolean = true,
    applyNavigationBarPadding: Boolean = true,
    onBack: () -> Unit
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    var sortMode by remember { mutableStateOf(LeaderboardSortMode.POINTS) }
    var currentPage by remember { mutableIntStateOf(0) }
    var sheetVisible by remember { mutableStateOf(false) }

    val sortedEntries = remember(entries, sortMode) {
        val comparator = when (sortMode) {
            LeaderboardSortMode.POINTS -> compareByDescending<LeaderboardEntry> { it.totalPoints }
                .thenByDescending { it.gamesWon }
                .thenByDescending { it.effectiveAccuracyPercent }
            LeaderboardSortMode.WINS -> compareByDescending<LeaderboardEntry> { it.gamesWon }
                .thenByDescending { it.winRatePercent }
                .thenByDescending { it.totalPoints }
            LeaderboardSortMode.ACCURACY -> compareByDescending<LeaderboardEntry> { it.effectiveAccuracyPercent }
                .thenByDescending { it.exactBidsHit }
                .thenByDescending { it.totalPoints }
            LeaderboardSortMode.RATING -> compareByDescending<LeaderboardEntry> { it.skillRating }
                .thenByDescending { it.totalPoints }
        }
        entries.sortedWith(comparator).mapIndexed { index, entry ->
            RankedLeaderboardItem(rank = index + 1, entry = entry)
        }
    }

    val topThree = remember(sortedEntries) { sortedEntries.take(3) }
    val restEntries = remember(sortedEntries) { sortedEntries.drop(3) }
    val totalPages = remember(restEntries) {
        if (restEntries.isEmpty()) 1 else ((restEntries.size - 1) / LEADERBOARD_PAGE_SIZE) + 1
    }

    LaunchedEffect(sortedEntries.size, sortMode) {
        currentPage = 0
    }
    LaunchedEffect(isLoading, sortedEntries.isNotEmpty()) {
        if (!isLoading && sortedEntries.isNotEmpty()) {
            sheetVisible = true
        }
    }

    val safePage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val pageItems = remember(restEntries, safePage) {
        val from = safePage * LEADERBOARD_PAGE_SIZE
        val to = minOf(from + LEADERBOARD_PAGE_SIZE, restEntries.size)
        if (from < to) restEntries.subList(from, to) else emptyList()
    }

    val currentUserOutsideTop3 = remember(restEntries) {
        restEntries.firstOrNull { it.entry.isCurrentUser }
    }
    val currentUserPage = remember(restEntries, currentUserOutsideTop3) {
        val idx = restEntries.indexOfFirst { it.entry.isCurrentUser }
        if (idx >= 0) idx / LEADERBOARD_PAGE_SIZE else null
    }

    val refreshSpin = rememberInfiniteTransition(label = "lbRefresh")
    val refreshAngle by refreshSpin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "refreshRot"
    )

    val tc = TrumpTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
    ) {
        // Framed Top Navigation Bar matching Trick School
        Surface(
            color = tc.surface.copy(alpha = 0.96f),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 10.dp)
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = tc.textPrimary
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = "LEADERBOARD",
                            color = tc.textPrimary,
                            fontFamily = TrumpUiFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.8.sp,
                            textAlign = TextAlign.Center
                        )
                        if (sortedEntries.isNotEmpty()) {
                            Text(
                                text = if (isFirebaseConfigured) "${sortedEntries.size} Global Challengers" else "${sortedEntries.size} Ranked Players",
                                color = tc.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.refresh() },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh",
                            tint = tc.gold,
                            modifier = Modifier.graphicsLayer {
                                rotationZ = if (isLoading) refreshAngle else 0f
                            }
                        )
                    }
                }
                HorizontalDivider(color = tc.border.copy(alpha = 0.38f), thickness = 1.dp)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (applyNavigationBarPadding) {
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    } else {
                        Modifier
                    }
                )
        ) {
        Spacer(modifier = Modifier.height(6.dp))

        // Animated Sort Mode Switcher
        if (sortedEntries.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.surface,
                border = BorderStroke(1.dp, tc.border.copy(alpha = 0.65f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LeaderboardSortMode.entries.forEach { mode ->
                        val selected = sortMode == mode
                        val chipBg by animateColorAsState(
                            targetValue = if (selected) tc.ctaTop else Color.Transparent,
                            animationSpec = tween(220),
                            label = "sortBg_${mode.name}"
                        )
                        val chipText by animateColorAsState(
                            targetValue = if (selected) tc.ctaText else tc.textSecondary,
                            animationSpec = tween(220),
                            label = "sortText_${mode.name}"
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = chipBg,
                            border = if (selected) BorderStroke(1.dp, tc.gold) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { sortMode = mode }
                        ) {
                            Text(
                                text = mode.label,
                                color = chipText,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isLoading) {
            BrandedLoadingScreen(
                message = "Loading Rankings…",
                modifier = Modifier.weight(1f)
            )
        } else if (sortedEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = tc.surface,
                    border = BorderStroke(1.2.dp, tc.border),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RoyalSpadeCrest(size = 64.dp)
                        Text(
                            text = "No Rankings Yet",
                            color = tc.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Complete your first match against bots or online friends to claim a spot on the podium.",
                            color = tc.textSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.height(4.dp))

            // Animated Stepped Top-3 Champion Podium
            TopThreeSteppedPodium(
                topThree = topThree,
                sortMode = sortMode
            )

            // Animated Bottom Sheet for #4+ Rankings & Pagination
            AnimatedVisibility(
                visible = sheetVisible,
                enter = slideInVertically(
                    initialOffsetY = { it / 4 },
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(240)),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = tc.surface,
                    border = BorderStroke(1.2.dp, tc.border.copy(alpha = 0.6f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 14.dp, start = 14.dp, end = 14.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Pinned Quick-Jump Banner when User is on another page
                        if (currentUserOutsideTop3 != null && currentUserPage != null && currentUserPage != safePage) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = tc.goldSoft,
                                border = BorderStroke(1.2.dp, tc.gold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { currentPage = currentUserPage }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MyLocation,
                                            contentDescription = null,
                                            tint = tc.gold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "You are #${currentUserOutsideTop3.rank} (${primaryMetricLabel(currentUserOutsideTop3.entry, sortMode)})",
                                            color = tc.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text(
                                        text = "Jump Page ${currentUserPage + 1} →",
                                        color = tc.gold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        if (restEntries.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "More challengers will appear here as players join.",
                                    color = tc.textSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            AnimatedContent(
                                targetState = safePage to sortMode,
                                transitionSpec = {
                                    val forward = targetState.first >= initialState.first
                                    (slideInHorizontally(tween(220)) { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(200))) togetherWith
                                        (slideOutHorizontally(tween(180)) { w -> if (forward) -w / 4 else w / 4 } + fadeOut(tween(150)))
                                },
                                label = "lbPageTransition",
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) { _ ->
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    itemsIndexed(pageItems, key = { _, it -> it.entry.uid }) { idx, ranked ->
                                        AnimatedLeaderboardRow(
                                            indexInPage = idx,
                                            rank = ranked.rank,
                                            item = ranked.entry,
                                            sortMode = sortMode
                                        )
                                    }
                                }
                            }
                        }

                        if (restEntries.size > LEADERBOARD_PAGE_SIZE) {
                            PaginationBar(
                                currentPage = safePage,
                                totalPages = totalPages,
                                onPrev = { if (safePage > 0) currentPage = safePage - 1 },
                                onNext = { if (safePage < totalPages - 1) currentPage = safePage + 1 }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun TopThreeSteppedPodium(
    topThree: List<RankedLeaderboardItem>,
    sortMode: LeaderboardSortMode
) {
    val isShortScreen = LocalConfiguration.current.screenHeightDp < 680
    val sideAvatar = if (isShortScreen) 48.dp else 60.dp
    val centerAvatar = if (isShortScreen) 58.dp else 74.dp
    val sidePedestal = if (isShortScreen) 44.dp else 58.dp
    val centerPedestal = if (isShortScreen) 56.dp else 76.dp
    val first = topThree.getOrNull(0)
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
            if (second != null) {
                PodiumAvatarColumn(
                    ranked = second,
                    sortMode = sortMode,
                    avatarSize = sideAvatar,
                    ringColor = Color(0xFFD0D7E0),
                    medalPrimary = Color(0xFFE3E9F0),
                    medalSecondary = Color(0xFF8C96A3),
                    ribbonColor = Color(0xFF28558A),
                    pedestalHeight = sidePedestal,
                    pedestalColors = listOf(Color(0xFF94A0AE), Color(0xFF626C78)),
                    entranceDelayMs = 110L
                )
            }
        }
        Box(modifier = Modifier.weight(1.12f), contentAlignment = Alignment.BottomCenter) {
            if (first != null) {
                PodiumAvatarColumn(
                    ranked = first,
                    sortMode = sortMode,
                    avatarSize = centerAvatar,
                    ringColor = BrassGoldBright,
                    medalPrimary = Color(0xFFFFDF78),
                    medalSecondary = BrassGold,
                    ribbonColor = Color(0xFFC62828),
                    pedestalHeight = centerPedestal,
                    pedestalColors = listOf(BrassGoldBright, BrassGold),
                    showCrown = true,
                    entranceDelayMs = 20L
                )
            }
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
            if (third != null) {
                PodiumAvatarColumn(
                    ranked = third,
                    sortMode = sortMode,
                    avatarSize = sideAvatar,
                    ringColor = Color(0xFFD99559),
                    medalPrimary = Color(0xFFE5A46C),
                    medalSecondary = Color(0xFF9C5E2D),
                    ribbonColor = Color(0xFF1E7E53),
                    pedestalHeight = sidePedestal,
                    pedestalColors = listOf(Color(0xFFC07F47), Color(0xFF8A5226)),
                    entranceDelayMs = 190L
                )
            }
        }
    }
}

@Composable
private fun PodiumAvatarColumn(
    ranked: RankedLeaderboardItem,
    sortMode: LeaderboardSortMode,
    avatarSize: Dp,
    ringColor: Color,
    medalPrimary: Color,
    medalSecondary: Color,
    ribbonColor: Color,
    pedestalHeight: Dp,
    pedestalColors: List<Color>,
    showCrown: Boolean = false,
    entranceDelayMs: Long = 0L
) {
    val tc = TrumpTheme.colors
    val item = ranked.entry

    var animateTargetReady by remember(ranked.entry.uid, sortMode) { mutableStateOf(false) }
    val avatarScaleAnim = remember(ranked.entry.uid, sortMode) { Animatable(0.76f) }
    val alphaAnim = remember(ranked.entry.uid, sortMode) { Animatable(0f) }
    val pedestalRiseAnim = remember(ranked.entry.uid, sortMode) { Animatable(0.15f) }

    LaunchedEffect(ranked.entry.uid, sortMode) {
        animateTargetReady = false
        delay(entranceDelayMs)
        animateTargetReady = true
        launch { alphaAnim.animateTo(1f, tween(280, easing = FastOutSlowInEasing)) }
        launch {
            avatarScaleAnim.animateTo(
                1f,
                spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            pedestalRiseAnim.animateTo(
                1f,
                spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    val rawMetric = primaryMetricNumber(item, sortMode)
    val animatedMetric by animateIntAsState(
        targetValue = if (animateTargetReady) rawMetric else 0,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "podiumCountUp_${ranked.rank}"
    )

    val championLoop = rememberInfiniteTransition(label = "podiumLoop_${ranked.rank}")
    val crownFloatY by championLoop.animateFloat(
        initialValue = -3f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crownFloat"
    )
    val haloAlpha by championLoop.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "haloAlpha"
    )
    val gleamShift by championLoop.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "podiumGleam"
    )
    val sparklePhase by championLoop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "champSparkle"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alphaAnim.value),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showCrown) {
            CrownIcon(
                color = tc.goldBright,
                modifier = Modifier
                    .size(width = 32.dp, height = 21.dp)
                    .graphicsLayer { translationY = crownFloatY }
                    .offset(y = 3.dp)
            )
        }

        // Circular Avatar + Golden Halo (#1) + Overlapping Ribbon Medal
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(avatarScaleAnim.value)
                .padding(bottom = 12.dp)
        ) {
            if (showCrown) {
                Box(
                    modifier = Modifier
                        .size(avatarSize + 20.dp)
                        .alpha(haloAlpha)
                        .background(
                            Brush.radialGradient(
                                listOf(tc.goldBright, Color.Transparent)
                            ),
                            CircleShape
                        )
                )
                // Rising ambient stardust sparkles around #1 champion
                Canvas(modifier = Modifier.size(avatarSize + 24.dp)) {
                    val offsets = listOf(0.18f to 0.25f, 0.85f to 0.22f, 0.14f to 0.72f, 0.88f to 0.68f)
                    offsets.forEachIndexed { idx, (xf, yf) ->
                        val localPhase = (sparklePhase + idx * 0.25f) % 1f
                        val alpha = kotlin.math.sin(localPhase * kotlin.math.PI).toFloat().coerceIn(0f, 1f) * 0.75f
                        val yShift = (0.5f - localPhase) * 14.dp.toPx()
                        drawCircle(
                            color = BrassGoldBright.copy(alpha = alpha),
                            radius = 2.2.dp.toPx(),
                            center = Offset(size.width * xf, size.height * yf + yShift)
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = if (item.isCurrentUser || item.isBot) EspressoBtnTop else tc.surface,
                border = BorderStroke(2.6.dp, if (item.isCurrentUser) tc.goldBright else ringColor),
                shadowElevation = if (showCrown) 8.dp else 4.dp,
                modifier = Modifier.size(avatarSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (item.isBot) {
                        RoyalBotAvatar(size = avatarSize * 0.68f)
                    } else {
                        Text(
                            text = avatarInitials(item.displayName),
                            color = if (item.isCurrentUser) BrassGoldBright else tc.textPrimary,
                            fontSize = if (showCrown) 24.sp else 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Custom Ribbon Medal Badge docked below avatar
            RibbonMedalBadge(
                rank = ranked.rank,
                medalPrimary = medalPrimary,
                medalSecondary = medalSecondary,
                ribbonColor = ribbonColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 12.dp)
            )
        }

        // Player Name + Bot indicator
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            Text(
                text = if (item.isCurrentUser) "You" else item.displayName,
                color = if (item.isCurrentUser) tc.gold else tc.textPrimary,
                fontSize = if (showCrown) 13.sp else 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (item.isBot) {
                BotBadgeIcon(badgeSize = 13.dp)
            }
        }

        // Rising Stepped Metallic Podium Pedestal (consistent spacious height for #2 and #3)
        Surface(
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
            color = pedestalColors.last(),
            border = BorderStroke(1.2.dp, ringColor.copy(alpha = 0.85f)),
            shadowElevation = if (showCrown) 6.dp else 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height((pedestalHeight.value * pedestalRiseAnim.value).dp)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(pedestalColors)),
                contentAlignment = Alignment.Center
            ) {
                if (showCrown) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val start = Offset(size.width * (gleamShift - 0.35f), 0f)
                        val end = Offset(size.width * gleamShift, size.height)
                        drawRect(
                            brush = Brush.linearGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                start = start,
                                end = end
                            )
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "#${ranked.rank}",
                        color = if (showCrown) EspressoBtnBottom else Color.White,
                        fontFamily = TrumpUiFontFamily,
                        fontSize = if (showCrown) 20.sp else 17.sp,
                        lineHeight = if (showCrown) 22.sp else 19.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp,
                        maxLines = 1
                    )
                    Text(
                        text = formatMetricNumber(animatedMetric, sortMode),
                        color = if (showCrown) EspressoBtnBottom.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.95f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RibbonMedalBadge(
    rank: Int,
    medalPrimary: Color,
    medalSecondary: Color,
    ribbonColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(width = 26.dp, height = 28.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // V-shaped medal ribbon drape
            val leftRibbon = Path().apply {
                moveTo(w * 0.24f, 0f)
                lineTo(w * 0.44f, 0f)
                lineTo(w * 0.50f, h * 0.42f)
                lineTo(w * 0.34f, h * 0.42f)
                close()
            }
            val rightRibbon = Path().apply {
                moveTo(w * 0.56f, 0f)
                lineTo(w * 0.76f, 0f)
                lineTo(w * 0.66f, h * 0.42f)
                lineTo(w * 0.50f, h * 0.42f)
                close()
            }
            drawPath(leftRibbon, color = ribbonColor)
            drawPath(rightRibbon, color = ribbonColor.copy(alpha = 0.85f))

            // Metallic circular medal coin
            val coinRadius = w * 0.38f
            val coinCenter = Offset(w * 0.5f, h - coinRadius - 1.dp.toPx())
            drawCircle(
                brush = Brush.verticalGradient(listOf(medalPrimary, medalSecondary)),
                radius = coinRadius,
                center = coinCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = coinRadius * 0.78f,
                center = coinCenter,
                style = Stroke(width = 1.dp.toPx())
            )
        }
        Box(
            modifier = Modifier
                .size(20.dp)
                .padding(bottom = 1.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$rank",
                color = EspressoBtnBottom,
                fontFamily = TrumpUiFontFamily,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun CrownIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.08f, h * 0.92f)
            lineTo(w * 0.0f, h * 0.25f)
            lineTo(w * 0.30f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.05f)
            lineTo(w * 0.70f, h * 0.56f)
            lineTo(w * 1.0f, h * 0.25f)
            lineTo(w * 0.92f, h * 0.92f)
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
private fun AnimatedLeaderboardRow(
    indexInPage: Int,
    rank: Int,
    item: LeaderboardEntry,
    sortMode: LeaderboardSortMode
) {
    val alphaAnim = remember(item.uid, sortMode, rank) { Animatable(0f) }
    val slideY = remember(item.uid, sortMode, rank) { Animatable(14f) }
    LaunchedEffect(item.uid, sortMode, rank) {
        delay((indexInPage * 32L).coerceAtMost(220L))
        launch { alphaAnim.animateTo(1f, tween(210, easing = FastOutSlowInEasing)) }
        launch { slideY.animateTo(0f, tween(240, easing = FastOutSlowInEasing)) }
    }

    Box(
        modifier = Modifier
            .alpha(alphaAnim.value)
            .graphicsLayer { translationY = slideY.value }
    ) {
        LeaderboardRow(
            rank = rank,
            item = item,
            sortMode = sortMode
        )
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    item: LeaderboardEntry,
    sortMode: LeaderboardSortMode
) {
    val tc = TrumpTheme.colors
    val isMe = item.isCurrentUser
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isMe) EspressoBtnTop else tc.surfaceElevated,
        border = BorderStroke(
            width = if (isMe) 1.5.dp else 1.dp,
            color = if (isMe) BrassGoldBright else tc.border.copy(alpha = 0.45f)
        ),
        shadowElevation = if (isMe) 4.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isMe) BrassGold.copy(alpha = 0.25f) else tc.bgWarm.copy(alpha = 0.65f),
                    modifier = Modifier.width(28.dp)
                ) {
                    Text(
                        text = "$rank",
                        color = if (isMe) BrassGoldBright else tc.textSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }

                // Small Circular Avatar
                Surface(
                    shape = CircleShape,
                    color = when {
                        isMe -> BrassGold
                        item.isBot -> EspressoBtnTop
                        else -> tc.bgWarm
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isMe) BrassGoldBright else tc.border.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (item.isBot) {
                            RoyalBotAvatar(size = 24.dp)
                        } else {
                            Text(
                                text = avatarInitials(item.displayName),
                                color = if (isMe) EspressoBtnTop else tc.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (isMe) "${item.displayName} (You)" else item.displayName,
                            color = if (isMe) EspressoBtnText else tc.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.isBot) {
                            BotBadgeIcon(badgeSize = 14.dp)
                        }
                    }
                    Text(
                        text = buildAccuracySummary(item),
                        color = if (isMe) EspressoBtnText.copy(alpha = 0.78f) else tc.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = primaryMetricLabel(item, sortMode),
                    color = if (isMe) BrassGoldBright else tc.gold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    val tc = TrumpTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrev,
            enabled = currentPage > 0,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous page",
                tint = if (currentPage > 0) tc.textPrimary else tc.textSecondary.copy(alpha = 0.35f)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Page ${currentPage + 1} of $totalPages",
            color = tc.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = onNext,
            enabled = currentPage < totalPages - 1,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next page",
                tint = if (currentPage < totalPages - 1) tc.textPrimary else tc.textSecondary.copy(alpha = 0.35f)
            )
        }
    }
}

private fun primaryMetricNumber(item: LeaderboardEntry, sortMode: LeaderboardSortMode): Int {
    return when (sortMode) {
        LeaderboardSortMode.POINTS -> item.totalPoints
        LeaderboardSortMode.WINS -> item.gamesWon
        LeaderboardSortMode.ACCURACY -> item.effectiveAccuracyPercent
        LeaderboardSortMode.RATING -> item.skillRating
    }
}

private fun formatMetricNumber(value: Int, sortMode: LeaderboardSortMode): String {
    return when (sortMode) {
        LeaderboardSortMode.POINTS -> "$value pts"
        LeaderboardSortMode.WINS -> "$value wins"
        LeaderboardSortMode.ACCURACY -> "$value% acc"
        LeaderboardSortMode.RATING -> "$value SR"
    }
}

private fun primaryMetricLabel(item: LeaderboardEntry, sortMode: LeaderboardSortMode): String {
    return formatMetricNumber(primaryMetricNumber(item, sortMode), sortMode)
}

private fun avatarInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "P"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

private fun buildAccuracySummary(item: LeaderboardEntry): String {
    val accuracyPart = if (item.roundsPlayed > 0) {
        "${item.exactBidsHit}/${item.roundsPlayed} exact (${item.effectiveAccuracyPercent}%)"
    } else {
        "${item.bidAccuracyPercent}% exact"
    }
    return "$accuracyPart • ${item.gamesWon}W/${item.gamesPlayed}G"
}
