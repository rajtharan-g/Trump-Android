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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import com.r2vstudios.trump.ui.components.BrandedLoadingScreen
import com.r2vstudios.trump.ui.components.AnimojiAvatar
import com.r2vstudios.trump.ui.components.avatarBackgroundColor
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private const val LEADERBOARD_PAGE_SIZE = 7
private const val REFRESH_SPIN_MILLIS = 800
private val RefreshGold = Color(0xFFD4AF37)
private val RefreshCream = Color(0xFFFAF6EE)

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    viewModel: LeaderboardViewModel,
    isFirebaseConfigured: Boolean,
    currentCountryCode: String = "",
    currentAvatarIcon: String = "T",
    currentPhotoUrl: String? = null,
    currentUseCustomAvatar: Boolean = false,
    showBackButton: Boolean = true,
    applyNavigationBarPadding: Boolean = true,
    onBack: () -> Unit
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val pullRefreshState = rememberPullToRefreshState()
    var sortMode by remember { mutableStateOf(LeaderboardSortMode.POINTS) }
    var currentPage by remember { mutableIntStateOf(0) }
    var sheetVisible by remember { mutableStateOf(false) }
    var selectedTimeframe by remember { mutableStateOf("All-time") }
    var showTimeframeMenu by remember { mutableStateOf(false) }

    val sortedEntries = remember(entries, sortMode, currentCountryCode) {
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
        entries.orEmpty().map { entry ->
            if (entry.isCurrentUser && entry.countryCode.isBlank()) entry.copy(countryCode = currentCountryCode) else entry
        }.sortedWith(comparator).mapIndexed { index, entry ->
            RankedLeaderboardItem(rank = index + 1, entry = entry)
        }
    }

    val topThree = remember(sortedEntries) { sortedEntries.take(3) }
    val restEntries = remember(sortedEntries) {
        sortedEntries.drop(3).filterNot { it.entry.isCurrentUser }
    }
    val pinnedCurrentUser = remember(sortedEntries) {
        sortedEntries.firstOrNull { it.entry.isCurrentUser }
    }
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

    val refreshAngle = remember { Animatable(0f) }
    var refreshRequest by remember { mutableIntStateOf(0) }
    var lastCompletedSpin by remember { mutableIntStateOf(0) }
    val onRefresh: () -> Unit = {
        if (viewModel.refresh()) refreshRequest++
    }
    LaunchedEffect(isRefreshing, refreshRequest) {
        val request = refreshRequest
        // Restart only at a full turn so both repeat and settle have the same angular velocity.
        if (isRefreshing || request != lastCompletedSpin || refreshAngle.value > 0f) {
            do {
                val remainingMillis = (REFRESH_SPIN_MILLIS * (360f - refreshAngle.value) / 360f)
                    .roundToInt()
                refreshAngle.animateTo(360f, tween(remainingMillis, easing = LinearEasing))
                refreshAngle.snapTo(0f)
                lastCompletedSpin = request
            } while (isRefreshing)
        }
    }

    val tc = TrumpTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .height(52.dp)
        ) {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart).size(48.dp)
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
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                    textAlign = TextAlign.Center
                )
                Box {
                    Text(
                        text = "${if (isFirebaseConfigured) "Global" else "Local"} · $selectedTimeframe ▾",
                        color = Color(0xFF6E5840),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable {
                            showTimeframeMenu = true
                        }.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    DropdownMenu(
                        expanded = showTimeframeMenu,
                        onDismissRequest = { showTimeframeMenu = false }
                    ) {
                        listOf("All-time", "This Week", "Season").forEach { timeframe ->
                            DropdownMenuItem(
                                text = { Text(timeframe) },
                                onClick = {
                                    selectedTimeframe = timeframe
                                    showTimeframeMenu = false
                                }
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onRefresh,
                enabled = !isLoading && !isRefreshing,
                modifier = Modifier.align(Alignment.CenterEnd).size(36.dp).clip(CircleShape)
                    .background(RefreshCream)
                    .border(1.5.dp, RefreshGold, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh",
                    tint = Color(0xFFC89D54),
                    modifier = Modifier.graphicsLayer {
                        rotationZ = refreshAngle.value
                    }.size(20.dp)
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            state = pullRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                    color = RefreshGold,
                    containerColor = RefreshCream
                )
            },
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
            Column(Modifier.fillMaxSize()) {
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
                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                        item {
                            Box(
                                modifier = Modifier.fillParentMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                LeaderboardStatusCard(
                                    unavailable = entries == null,
                                    isRefreshing = isRefreshing,
                                    onRetry = onRefresh
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(4.dp))

                    // Animated Stepped Top-3 Champion Podium
                    TopThreeSteppedPodium(
                        topThree = topThree,
                        sortMode = sortMode,
                        currentAvatarIcon = currentAvatarIcon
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
                            color = Color(0xFFFAF6EE),
                            border = BorderStroke(1.dp, Color(0xFFE5DCC5)),
                            shadowElevation = 8.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = 14.dp, start = 14.dp, end = 14.dp, bottom = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (restEntries.isEmpty()) {
                                    LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                                        item {
                                            Box(
                                                modifier = Modifier.fillParentMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "More challengers will appear here as players join.",
                                                    color = tc.textSecondary,
                                                    fontSize = 13.sp,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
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
                                                    sortMode = sortMode,
                                                    currentAvatarIcon = currentAvatarIcon,
                                                    currentPhotoUrl = currentPhotoUrl,
                                                    currentUseCustomAvatar = currentUseCustomAvatar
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

                                // Keep the player's own standing visible below the scrolling list.
                                pinnedCurrentUser?.let { pinned ->
                                    val goalCallout = leaderboardGoalCallout(
                                        rank = pinned.rank,
                                        entry = pinned.entry,
                                        first = sortedEntries.getOrNull(0)?.entry,
                                        second = sortedEntries.getOrNull(1)?.entry,
                                        third = sortedEntries.getOrNull(2)?.entry,
                                        sortMode = sortMode
                                    )
                                    LeaderboardRow(
                                        rank = pinned.rank,
                                        item = pinned.entry,
                                        sortMode = sortMode,
                                        goalCallout = goalCallout,
                                        currentAvatarIcon = currentAvatarIcon,
                                        currentPhotoUrl = currentPhotoUrl,
                                        currentUseCustomAvatar = currentUseCustomAvatar
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardStatusCard(
    unavailable: Boolean,
    isRefreshing: Boolean,
    onRetry: () -> Unit
) {
    val tc = TrumpTheme.colors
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
                text = if (unavailable) "Leaderboard Unavailable" else "No Rankings Yet",
                color = tc.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (unavailable) {
                    "Rankings couldn’t be loaded. Try again."
                } else {
                    "Sign in and complete a match to earn a spot on the leaderboard."
                },
                color = tc.textSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            if (unavailable) {
                Button(
                    onClick = onRetry,
                    enabled = !isRefreshing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EspressoBtnBottom,
                        contentColor = RefreshCream,
                        disabledContainerColor = EspressoBtnBottom
                    )
                ) {
                    Box(
                        modifier = Modifier.widthIn(min = 76.dp).height(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = RefreshCream,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Try Again")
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
    sortMode: LeaderboardSortMode,
    currentAvatarIcon: String
) {
    val isShortScreen = LocalConfiguration.current.screenHeightDp < 680
    val sideAvatar = if (isShortScreen) 48.dp else 60.dp
    val centerAvatar = if (isShortScreen) 58.dp else 74.dp
    val sidePedestal = if (isShortScreen) 44.dp else 58.dp
    val centerPedestal = (if (isShortScreen) 74.dp else 94.dp) * 1.1f
    val first = topThree.getOrNull(0)
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .offset(y = (-7).dp),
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
                    pedestalHeight = sidePedestal + if (isShortScreen) 6.dp else 8.dp,
                    pedestalColors = listOf(Color(0xFF94A0AE), Color(0xFF626C78)),
                    entranceDelayMs = 110L,
                    currentAvatarColor = avatarBackgroundColor(currentAvatarIcon)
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
                    medalPrimary = Color(0xFFD4AF37),
                    medalSecondary = Color(0xFFB7831F),
                    pedestalHeight = centerPedestal,
                    pedestalColors = listOf(BrassGoldBright, BrassGold),
                    showCrown = true,
                    entranceDelayMs = 20L,
                    currentAvatarColor = avatarBackgroundColor(currentAvatarIcon)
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
                    pedestalHeight = sidePedestal,
                    pedestalColors = listOf(Color(0xFFC07F47), Color(0xFF8A5226)),
                    entranceDelayMs = 190L,
                    currentAvatarColor = avatarBackgroundColor(currentAvatarIcon)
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
    pedestalHeight: Dp,
    pedestalColors: List<Color>,
    showCrown: Boolean = false,
    entranceDelayMs: Long = 0L,
    currentAvatarColor: Color
) {
    val tc = TrumpTheme.colors
    val item = ranked.entry
    val winnerIdentityShift = if (showCrown) 12.dp else 0.dp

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
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "champSparkle"
    )
    val watermarkAlpha by championLoop.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "podiumWatermarkAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alphaAnim.value),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showCrown) {
            AnimojiAvatar(
                icon = "👑",
                modifier = Modifier
                    .size(50.dp)
                    .graphicsLayer { translationY = crownFloatY + winnerIdentityShift.toPx() }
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
                        .offset(y = winnerIdentityShift)
                        .alpha(haloAlpha)
                        .background(
                            Brush.radialGradient(
                                listOf(tc.goldBright, Color.Transparent)
                            ),
                            CircleShape
                        )
                )
                // Rising ambient stardust sparkles around #1 champion
                Canvas(modifier = Modifier.size(avatarSize + 30.dp).offset(y = winnerIdentityShift)) {
                    val offsets = listOf(
                        0.12f to 0.28f, 0.30f to 0.05f, 0.70f to 0.05f, 0.88f to 0.28f,
                        0.10f to 0.68f, 0.28f to 0.92f, 0.72f to 0.92f, 0.90f to 0.68f
                    )
                    offsets.forEachIndexed { idx, (xf, yf) ->
                        val localPhase = (sparklePhase + idx * 0.125f) % 1f
                        val twinkle = kotlin.math.sin(localPhase * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
                        val alpha = 0.18f + twinkle * 0.82f
                        val radius = (1.7f + twinkle * 1.8f).dp.toPx()
                        val yShift = (0.5f - localPhase) * 12.dp.toPx()
                        val center = Offset(size.width * xf, size.height * yf + yShift)
                        drawCircle(
                            color = BrassGoldBright.copy(alpha = alpha),
                            radius = radius,
                            center = center
                        )
                        if (twinkle > 0.62f) {
                            val rayAlpha = ((twinkle - 0.62f) / 0.38f).coerceIn(0f, 1f)
                            drawLine(
                                color = Color(0xFFFFF3C4).copy(alpha = rayAlpha),
                                start = Offset(center.x - radius * 1.7f, center.y),
                                end = Offset(center.x + radius * 1.7f, center.y),
                                strokeWidth = 1.dp.toPx()
                            )
                            drawLine(
                                color = Color(0xFFFFF3C4).copy(alpha = rayAlpha),
                                start = Offset(center.x, center.y - radius * 1.7f),
                                end = Offset(center.x, center.y + radius * 1.7f),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = when {
                    item.isCurrentUser -> currentAvatarColor
                    item.isBot -> leaderboardBotTint(item.uid).copy(alpha = 0.22f)
                    else -> tc.surface
                },
                border = BorderStroke(2.6.dp, if (item.isCurrentUser) tc.goldBright else ringColor),
                shadowElevation = if (showCrown) 8.dp else 4.dp,
                modifier = Modifier.size(avatarSize).offset(y = winnerIdentityShift)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (item.isBot) {
                        LeaderboardBotAvatar(uid = item.uid, size = avatarSize * 0.72f)
                    } else {
                        Text(
                            text = avatarInitials(item.displayName),
                            color = tc.textPrimary,
                            fontSize = if (showCrown) 24.sp else 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // Matching simple medal coin docked below each avatar.
            RankMedalBadge(
                rank = ranked.rank,
                medalPrimary = medalPrimary,
                medalSecondary = medalSecondary,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = if (ranked.rank == 1) 8.dp else 12.dp)
            )
        }

        // Player Name + Bot indicator
        val flag = ProfileCatalog.flagForCode(item.countryCode)
        Text(
            text = buildString {
                append(if (item.isCurrentUser) "You" else item.displayName)
                if (flag.isNotEmpty()) append(" $flag")
            },
            color = if (item.isCurrentUser) tc.gold else tc.textPrimary,
            fontSize = if (showCrown) 13.sp else 12.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(bottom = 4.dp)
        )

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
                    .background(
                        Brush.verticalGradient(
                            listOf(pedestalColors.first().copy(alpha = 0.96f), pedestalColors.first(), pedestalColors.last())
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${ranked.rank}",
                    color = Color.White.copy(alpha = watermarkAlpha),
                    fontSize = (pedestalHeight.value * 0.62f).sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-8).dp, y = 4.dp)
                )
                Canvas(modifier = Modifier.fillMaxWidth().height(2.dp).align(Alignment.TopCenter)) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.36f),
                        start = Offset.Zero,
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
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
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 4.dp)
                        .offset(y = 8.dp)
                ) {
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
private fun RankMedalBadge(
    rank: Int,
    medalPrimary: Color,
    medalSecondary: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(22.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val coinRadius = minOf(w, h) * 0.48f
            val coinCenter = Offset(w * 0.5f, h * 0.5f)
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
                .size(22.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$rank",
                color = Color(0xFF231709),
                fontFamily = TrumpUiFontFamily,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun AnimatedLeaderboardRow(
    indexInPage: Int,
    rank: Int,
    item: LeaderboardEntry,
    sortMode: LeaderboardSortMode,
    currentAvatarIcon: String,
    currentPhotoUrl: String?,
    currentUseCustomAvatar: Boolean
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
            sortMode = sortMode,
            currentAvatarIcon = currentAvatarIcon,
            currentPhotoUrl = currentPhotoUrl,
            currentUseCustomAvatar = currentUseCustomAvatar
        )
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    item: LeaderboardEntry,
    sortMode: LeaderboardSortMode,
    goalCallout: String? = null,
    currentAvatarIcon: String = "T",
    currentPhotoUrl: String? = null,
    currentUseCustomAvatar: Boolean = false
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "$rank",
                color = if (isMe) BrassGoldBright else tc.textSecondary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(26.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Small Circular Avatar
                val botTint = leaderboardBotTint(item.uid)
                Box(modifier = Modifier.size(if (isMe) 40.dp else 34.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = when {
                            isMe -> avatarBackgroundColor(currentAvatarIcon)
                            item.isBot -> botTint.copy(alpha = 0.18f)
                            else -> tc.bgWarm
                        },
                        border = BorderStroke(
                            if (isMe) 1.5.dp else 1.dp,
                            if (isMe) Color(0xFFD4AF37) else if (item.isBot) botTint.copy(alpha = 0.65f) else tc.border.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                isMe -> UserAvatarContent(
                                    photoUrl = currentPhotoUrl.takeUnless { currentUseCustomAvatar },
                                    fallbackText = currentAvatarIcon,
                                    fallbackColor = tc.textPrimary,
                                    fallbackFontSize = 20.sp
                                )
                                item.isBot -> LeaderboardBotAvatar(uid = item.uid, size = 26.dp)
                                else -> Text(
                                    text = avatarInitials(item.displayName),
                                    color = tc.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.displayName,
                            color = if (isMe) EspressoBtnText else tc.textPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val flag = ProfileCatalog.flagForCode(item.countryCode)
                        if (flag.isNotEmpty()) {
                            Text(flag, fontSize = 13.sp)
                        }
                    }
                    Text(
                        text = buildMetricSummary(item, sortMode),
                        color = if (isMe) Color(0xFFD8CEBE) else Color(0xFF6E5840),
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (goalCallout != null) {
                        Text(
                            text = goalCallout,
                            color = Color(0xFFE5B94C),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            val (metricValue, metricUnit) = compactMetric(item, sortMode)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.widthIn(min = 54.dp, max = 80.dp)
            ) {
                Text(
                    text = metricValue,
                    color = if (isMe) BrassGoldBright else tc.gold,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
                Text(
                    text = metricUnit,
                    color = if (isMe) Color(0xFFD8CEBE) else Color(0xFF6E5840),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1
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
        LeaderboardSortMode.POINTS -> "$value ${if (value == 1) "pt" else "pts"}"
        LeaderboardSortMode.WINS -> "$value ${if (value == 1) "win" else "wins"}"
        LeaderboardSortMode.ACCURACY -> "$value%"
        LeaderboardSortMode.RATING -> NumberFormat.getIntegerInstance(Locale.US).format(value)
    }
}

private fun avatarInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "P"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

private fun buildMetricSummary(item: LeaderboardEntry, sortMode: LeaderboardSortMode): String {
    if (item.gamesPlayed == 0 && item.roundsPlayed == 0) return "No matches yet"
    val games = item.gamesPlayed
    val gameLabel = if (games == 1) "game" else "games"
    val pointsLabel = if (item.totalPoints == 1) "pt" else "pts"
    return when (sortMode) {
        LeaderboardSortMode.POINTS -> "${item.effectiveAccuracyPercent}% exact bids · ${item.gamesWon} of $games won"
        LeaderboardSortMode.WINS -> "${item.winRatePercent}% win rate · ${item.totalPoints} $pointsLabel"
        LeaderboardSortMode.ACCURACY -> "Exact bid rate · $games $gameLabel"
        LeaderboardSortMode.RATING -> "${ratingTierName(item.skillRating)} · $games $gameLabel"
    }
}

private fun compactMetric(item: LeaderboardEntry, sortMode: LeaderboardSortMode): Pair<String, String> = when (sortMode) {
    LeaderboardSortMode.POINTS -> item.totalPoints.toString() to if (item.totalPoints == 1) "pt" else "pts"
    LeaderboardSortMode.WINS -> item.gamesWon.toString() to if (item.gamesWon == 1) "win" else "wins"
    LeaderboardSortMode.ACCURACY -> "${item.effectiveAccuracyPercent}%" to "exact"
    LeaderboardSortMode.RATING -> formatInteger(item.skillRating) to "rating"
}

private fun ratingTierName(rating: Int): String = when {
    rating >= 900 -> "Master"
    rating >= 800 -> "Expert"
    rating >= 700 -> "Strategist"
    rating >= 600 -> "Contender"
    else -> "Novice"
}

private fun leaderboardGoalCallout(
    rank: Int,
    entry: LeaderboardEntry,
    first: LeaderboardEntry?,
    second: LeaderboardEntry?,
    third: LeaderboardEntry?,
    sortMode: LeaderboardSortMode
): String? {
    val currentValue = primaryMetricNumber(entry, sortMode)
    val (label, difference) = when {
        rank == 1 -> "Leading by" to (currentValue - (second?.let { primaryMetricNumber(it, sortMode) } ?: 0)).coerceAtLeast(0)
        rank <= 3 -> "to #1" to ((first?.let { primaryMetricNumber(it, sortMode) } ?: currentValue) - currentValue).coerceAtLeast(0)
        else -> "to Top 3" to ((third?.let { primaryMetricNumber(it, sortMode) } ?: currentValue) - currentValue).coerceAtLeast(0)
    }
    val unit = when (sortMode) {
        LeaderboardSortMode.POINTS -> if (difference == 1) "pt" else "pts"
        LeaderboardSortMode.WINS -> if (difference == 1) "win" else "wins"
        LeaderboardSortMode.ACCURACY -> "pp"
        LeaderboardSortMode.RATING -> "SR"
    }
    return if (rank == 1) "$label ${formatInteger(difference)} $unit"
    else "${formatInteger(difference)} $unit $label"
}

private fun formatInteger(value: Int): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

private fun leaderboardBotAvatar(uid: String): String = when (uid) {
    "bot_vikram" -> "🦁"
    "bot_nova" -> "🦊"
    "bot_aria" -> "🦉"
    "bot_kai" -> "🐸"
    else -> "🤖"
}

private fun leaderboardBotTint(uid: String): Color = when (uid) {
    "bot_vikram" -> Color(0xFFCC713B)
    "bot_nova" -> Color(0xFF7E79C7)
    "bot_aria" -> Color(0xFF438F91)
    "bot_kai" -> Color(0xFF6B9A55)
    else -> BrassGold
}

@Composable
private fun LeaderboardBotAvatar(uid: String, size: Dp) {
    AnimojiAvatar(icon = leaderboardBotAvatar(uid), modifier = Modifier.size(size))
}
