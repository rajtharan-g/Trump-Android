package com.r2vstudios.trump.ui.screens.home

import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.Badge
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.TrickSchoolLesson
import com.r2vstudios.trump.domain.model.QuickMode
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.data.local.activePlayerHandle
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.DailyQuestLoadState
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.model.XpCalculator
import com.r2vstudios.trump.ui.components.GoldCoinBadge
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.RoyalBotAvatar
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.SettingsModalDialog
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.components.animatedLevelXp
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.TrumpDisplayFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ModeTileVisual {
    ONLINE,
    FRIENDS,
    COMPUTER,
    RULES
}

@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    preferences: AppPreferences,
    gamesPlayed: Int = 0,
    playerStats: PlayerStats? = null,
    coinBalance: Int = playerStats?.coins ?: 0,
    dailyQuestState: DailyQuestLoadState = DailyQuestLoadState.Loading,
    onlinePlayersCount: Int = 0,
    isNetworkOnline: Boolean = true,
    pendingMatch: MatchState? = null,
    onResumeMatch: () -> Unit = {},
    onDiscardMatch: () -> Unit = {},
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onQuickMatch: (Int, QuickMode) -> Unit,
    onSoloMatch: (Int, BotDifficulty, Boolean) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenFriends: () -> Unit,
    onPrivateRoom: (Int) -> Unit,
    onJoinRoom: (String) -> Unit,
    onOpenFullProfile: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenTrickSchool: () -> Unit = onOpenRules,
    onPlayPracticeMatch: () -> Unit = {},
    onPracticeOffline: (Int) -> Unit = {},
    unreadNotificationsCount: Int = 0,
    applyNavigationBarPadding: Boolean = true,
    hasDismissedFirstRoundSpotlight: Boolean = false,
    firstRoundSpotlightEnabled: Boolean = true,
    onDismissFirstRoundSpotlight: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    isFirebaseConfigured: Boolean = false,
    googleSignInEnabled: Boolean = true,
    isAccountBusy: Boolean = false,
    accountStatusMessage: String? = null,
    onGoogleSignIn: (com.r2vstudios.trump.ui.screens.auth.GoogleSignInResult) -> Unit = {},
    onSignOut: () -> Unit = {},
    onPurchaseCosmetic: suspend (com.r2vstudios.trump.domain.model.CoinShopItem) -> Boolean = { false },
    onOpenClubStore: () -> Unit = {}
) {
    var todayEpochDay by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            todayEpochDay = LocalDate.now().toEpochDay()
        }
    }
    // Saved, so coins won in a match can fly in when the player comes back Home.
    var lastCoinBalance by rememberSaveable { mutableIntStateOf(coinBalance) }
    var hasInitialCoinBalance by rememberSaveable { mutableStateOf(playerStats != null) }
    var coinOwner by rememberSaveable { mutableStateOf(userProfile?.uid) }
    var homeOrigin by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var coinPillCenter by remember { mutableStateOf<Offset?>(null) }
    val coinFlight = remember { Animatable(1f) }
    val shownCoinBalance by animateIntAsState(
        targetValue = if (playerStats != null && hasInitialCoinBalance && coinOwner == userProfile?.uid) lastCoinBalance else coinBalance,
        animationSpec = tween(600),
        label = "homeCoinBalance"
    )
    var coinRewardPulse by remember { mutableIntStateOf(0) }
    var coinBalanceChanged by remember { mutableStateOf(false) }
    val coinIconScale = remember { Animatable(1f) }
    val walletPillScale = remember { Animatable(1f) }
    val coinPillBorder by animateColorAsState(
        targetValue = if (coinBalanceChanged) Color(0xFFF3BA44) else Color(0xFFD4AF37),
        animationSpec = tween(180),
        label = "homeCoinBorder"
    )
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(coinBalance, playerStats != null, userProfile?.uid) {
        if (playerStats == null) return@LaunchedEffect
        // Another account's balance is not a reward.
        if (!hasInitialCoinBalance || coinOwner != userProfile?.uid) {
            coinOwner = userProfile?.uid
            lastCoinBalance = coinBalance
            hasInitialCoinBalance = true
            return@LaunchedEffect
        }
        val earned = coinBalance - lastCoinBalance
        if (earned > 0) {
            coinFlight.snapTo(0f)
            delay(320)
            launch { coinFlight.animateTo(1f, tween(900, easing = LinearEasing)) }
            delay(560)
        }
        lastCoinBalance = coinBalance
        if (earned != 0) {
            coinBalanceChanged = true
            delay(420)
            coinBalanceChanged = false
        }
        if (earned > 0) {
            coinRewardPulse++
        }
    }
    LaunchedEffect(coinRewardPulse) {
        if (coinRewardPulse == 0) return@LaunchedEffect
        coinIconScale.animateTo(1.22f, tween(durationMillis = 110))
        coinIconScale.animateTo(1f, tween(durationMillis = 230))
    }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showOnlineSetupDialog by remember { mutableStateOf(false) }
    var showFriendsSetupDialog by remember { mutableStateOf(false) }
    var showSoloSetupDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showExitAppConfirm by remember { mutableStateOf(false) }
    var dismissedFirstRoundSpotlight by rememberSaveable {
        mutableStateOf(hasDismissedFirstRoundSpotlight)
    }
    var selectedRounds by remember { mutableIntStateOf(3) }
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.MEDIUM) }

    val showFirstRoundSpotlight = firstRoundSpotlightEnabled && gamesPlayed == 0 &&
        pendingMatch == null &&
        !dismissedFirstRoundSpotlight
    val dismissFirstRoundSpotlight = {
        dismissedFirstRoundSpotlight = true
        onDismissFirstRoundSpotlight()
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val activity = LocalContext.current as? Activity
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    // The rows under the mode cards need room, so shrink the artwork sooner when more of them show.
    val lessonsLeft = (playerStats?.completedLessons?.size ?: 0) < TrickSchoolLesson.entries.size
    val compactLayout = screenHeightDp < 820 + (if (lessonsLeft) 60 else 0) + (if (pendingMatch != null) 80 else 0) +
        (if (dailyQuestState is DailyQuestLoadState.Available) 50 else 0)
    val veryShortLayout = screenHeightDp < (if (applyNavigationBarPadding) 660 else 720)

    BackHandler(enabled = drawerState.isOpen) {
        drawerScope.launch { drawerState.close() }
    }
    BackHandler(enabled = showFirstRoundSpotlight && drawerState.isClosed) {
        dismissFirstRoundSpotlight()
    }
    BackHandler(
        enabled = drawerState.isClosed &&
            !showFirstRoundSpotlight &&
            !showSettingsDialog &&
            !showPrivacyDialog &&
            !showOnlineSetupDialog &&
            !showFriendsSetupDialog &&
            !showSoloSetupDialog &&
            !showLogoutConfirm &&
            !showExitAppConfirm
    ) {
        showExitAppConfirm = true
    }

    var heroVisible by remember { mutableStateOf(false) }
    var gridVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        heroVisible = true
        delay(90L)
        gridVisible = true
    }

    val reducedMotion = com.r2vstudios.trump.ui.theme.rememberReducedMotionEnabled()
    val pauseHeroMotion = reducedMotion || drawerState.isOpen
    val floatOffset = if (pauseHeroMotion) {
        0f
    } else {
        val heroTransition = rememberInfiniteTransition(label = "homeHero")
        heroTransition.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2500, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "floatY"
        ).value
    }
    val fanBreath = if (pauseHeroMotion) {
        0f
    } else {
        val heroTransition = rememberInfiniteTransition(label = "homeHeroBreath")
        heroTransition.animateFloat(
            initialValue = -1.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "fanBreath"
        ).value
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        drawerContent = {
            HomeMenuDrawerContent(
                userProfile = userProfile,
                displayName = preferences.activePlayerHandle(userProfile),
                avatarIcon = preferences.avatarIcon,
                useCustomAvatar = preferences.useCustomAvatar,
                countryCode = preferences.countryCode,
                onOpenFullProfile = {
                    drawerScope.launch { drawerState.close() }
                    onOpenFullProfile()
                },
                onOpenStats = {
                    drawerScope.launch { drawerState.close() }
                    onOpenStats()
                },
                onOpenFriends = {
                    drawerScope.launch { drawerState.close() }
                    onOpenFriends()
                },
                onOpenLeaderboard = {
                    drawerScope.launch { drawerState.close() }
                    onOpenLeaderboard()
                },
                unreadNotificationsCount = unreadNotificationsCount,
                onOpenNotifications = {
                    drawerScope.launch { drawerState.close() }
                    onOpenNotifications()
                },
                onOpenRules = {
                    drawerScope.launch { drawerState.close() }
                    onOpenRules()
                },
                onOpenSettings = {
                    drawerScope.launch { drawerState.close() }
                    showSettingsDialog = true
                },
                onOpenPrivacy = {
                    drawerScope.launch { drawerState.close() }
                    showPrivacyDialog = true
                },
                onOpenAccount = {
                    drawerScope.launch { drawerState.close() }
                    onOpenAccount()
                },
                onSignOut = {
                    drawerScope.launch { drawerState.close() }
                    showLogoutConfirm = true
                }
            )
        }
    ) {
        val tc = TrumpTheme.colors
        val animatedXp = if (playerStats != null) animatedLevelXp(playerStats.experiencePoints) else 0f
        val headerXp = animatedXp.toInt()
        val headerLevelXp = headerXp % XpCalculator.XP_PER_LEVEL
        val headerLevelProgress = (animatedXp % XpCalculator.XP_PER_LEVEL) / XpCalculator.XP_PER_LEVEL
        val completedLessonCount = playerStats?.completedLessons.orEmpty().size.coerceAtMost(4)
        Box(modifier = Modifier.fillMaxSize().onGloballyPositioned { homeOrigin = it }) {
        CoinFlight(coinFlight, target = coinPillCenter, modifier = Modifier.matchParentSize().zIndex(1f))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgBase, tc.bgWarmEnd)))
                .windowInsetsPadding(WindowInsets.statusBars)
                .then(
                    if (applyNavigationBarPadding) {
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    } else {
                        Modifier
                    }
                )
        ) {
            // The first-round card already links to the lessons.
            val showLessonsBar = playerStats != null && completedLessonCount < TrickSchoolLesson.entries.size &&
                (gamesPlayed > 0 || dismissedFirstRoundSpotlight || pendingMatch != null)
            // Fill the screen when everything fits, and scroll when it does not, so no card can cover the heading.
            val rootModifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = if (compactLayout) 16.dp else 20.dp, vertical = if (compactLayout) 8.dp else 14.dp)

            Column(
                modifier = rootModifier,
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            HomePlayerCard(
                name = preferences.activePlayerHandle(userProfile),
                photoUrl = if (preferences.useCustomAvatar) null else userProfile?.photoUrl,
                avatarIcon = preferences.avatarIcon,
                level = headerXp / XpCalculator.XP_PER_LEVEL + 1,
                levelXp = headerLevelXp,
                levelProgress = headerLevelProgress,
                coins = shownCoinBalance,
                coinBorder = coinPillBorder,
                coinScale = { coinIconScale.value },
                coinPillScale = { walletPillScale.value },
                unreadCount = unreadNotificationsCount,
                compact = compactLayout,
                onCoinPlaced = { coin ->
                    homeOrigin?.takeIf { it.isAttached }?.let {
                        coinPillCenter = it.localPositionOf(coin, Offset(coin.size.width / 2f, coin.size.height / 2f))
                    }
                },
                onOpenProfile = onOpenFullProfile,
                onOpenCoins = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    drawerScope.launch {
                        walletPillScale.animateTo(0.95f, tween(durationMillis = 70))
                        walletPillScale.animateTo(1f, tween(durationMillis = 100))
                        onOpenClubStore()
                    }
                },
                onOpenInbox = onOpenNotifications,
                onOpenSettings = { showSettingsDialog = true }
            )

            // Center Showcase: Vertically centered hero matching Splash polish
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 10.dp)
                    .graphicsLayer { translationY = -12.dp.toPx() },
                contentAlignment = Alignment.Center
            ) {
                this@Column.AnimatedVisibility(
                    visible = heroVisible,
                    enter = scaleIn(
                        initialScale = 0.90f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(300))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(if (veryShortLayout) 5.dp else if (compactLayout) 7.dp else 9.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.graphicsLayer {
                                translationY = floatOffset * if (compactLayout) 0.55f else 1f
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (veryShortLayout) 92.dp else if (compactLayout) 114.dp else 156.dp)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(tc.brightGold.copy(alpha = 0.24f), Color.Transparent)
                                        ),
                                        CircleShape
                                    )
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(if (veryShortLayout) (-22).dp else if (compactLayout) (-25).dp else (-30).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val outerShift = if (veryShortLayout) 6f else if (compactLayout) 8f else 12f
                                val innerShift = if (compactLayout) 1.5f else 2f
                                val showcase = listOf(
                                    Triple(Card(Suit.HEARTS, Rank.KING), -20f - fanBreath, outerShift),
                                    Triple(Card(Suit.SPADES, Rank.ACE), -6f, innerShift),
                                    Triple(Card(Suit.DIAMONDS, Rank.QUEEN), 6f, innerShift),
                                    Triple(Card(Suit.CLUBS, Rank.JACK), 20f + fanBreath, outerShift)
                                )
                                showcase.forEach { (card, angle, yShift) ->
                                    PlayingCardView(
                                        card = card,
                                        width = if (veryShortLayout) 44.dp else if (compactLayout) 54.dp else 72.dp,
                                        height = if (veryShortLayout) 64.dp else if (compactLayout) 78.dp else 104.dp,
                                        isWinnerGlow = card == Card.ACE_OF_SPADES,
                                        modifier = Modifier.graphicsLayer {
                                            rotationZ = angle
                                            translationY = yShift
                                        }
                                    )
                                }
                            }
                        }

                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "TRUMP",
                                color = tc.textPrimary,
                                fontFamily = TrumpDisplayFontFamily,
                                fontSize = if (veryShortLayout) 24.sp else if (compactLayout) 28.sp else 36.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (compactLayout) 5.5.sp else 6.5.sp,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                            Text(
                                text = stringResource(R.string.auth_four_players_one_trump_suit_every_trick),
                                color = tc.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                lineHeight = if (veryShortLayout) 14.sp else 16.sp,
                                letterSpacing = 0.1.sp,
                                style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false))
                            )
                        }
                    }
                }
            }

            // Primary online action, secondary play modes, and a direct daily quest shortcut.
            AnimatedVisibility(
                visible = gridVisible,
                enter = slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(260)),
                modifier = Modifier.graphicsLayer { translationY = -8.dp.toPx() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (compactLayout) 2.dp else 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (compactLayout) 6.dp else 10.dp)
                ) {
                    // Single Primary Action above the Mode Grid (shown inline once spotlight is dismissed)
                    when {
                        pendingMatch != null -> {
                            HomeResumeMatchCard(
                                pendingMatch = pendingMatch,
                                compactLayout = compactLayout,
                                onResume = onResumeMatch,
                                onDiscard = onDiscardMatch
                            )
                        }
                        gamesPlayed == 0 && !dismissedFirstRoundSpotlight -> {
                            HomePrimaryPracticeCard(
                                isFirstRound = gamesPlayed == 0,
                                completedLessons = completedLessonCount,
                                compactLayout = compactLayout,
                                onPlayPractice = onPlayPracticeMatch,
                                onOpenLessons = onOpenTrickSchool
                            )
                        }
                    }

                    CompactModeCard(
                        title = stringResource(R.string.home_play_online),
                        subtitle = stringResource(R.string.home_quick_match_find_a_table),
                        visual = ModeTileVisual.ONLINE,
                        onlinePlayersCount = onlinePlayersCount,
                        onClick = { showOnlineSetupDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        compactLayout = compactLayout,
                        primary = true,
                        vibrateEnabled = preferences.vibrateEnabled
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (compactLayout) 6.dp else 10.dp)
                    ) {
                        CompactModeCard(
                            title = stringResource(R.string.home_with_friends),
                            subtitle = stringResource(R.string.friends_table_action),
                            visual = ModeTileVisual.FRIENDS,
                            onClick = { showFriendsSetupDialog = true },
                            modifier = Modifier.weight(1f),
                            compactLayout = compactLayout,
                            vibrateEnabled = preferences.vibrateEnabled
                        )
                        CompactModeCard(
                            title = stringResource(R.string.home_vs_computer),
                            subtitle = stringResource(R.string.home_offline_bots),
                            visual = ModeTileVisual.COMPUTER,
                            onClick = { showSoloSetupDialog = true },
                            modifier = Modifier.weight(1f),
                            compactLayout = compactLayout,
                            vibrateEnabled = preferences.vibrateEnabled
                        )
                    }
                    if (showLessonsBar) {
                        HomeLinkBar(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            title = stringResource(R.string.trick_school_trick_school),
                            detail = stringResource(R.string.lessons_progress, completedLessonCount, TrickSchoolLesson.entries.size),
                            action = stringResource(if (completedLessonCount == 0) R.string.lessons_start else R.string.lessons_continue),
                            onClick = onOpenTrickSchool
                        )
                    }
                    val questDoneToday = playerStats?.dailyCoinQuestEpochDay == todayEpochDay
                    if (dailyQuestState is DailyQuestLoadState.Available) {
                        val minutesUntilReset = Duration.between(
                            LocalDateTime.now(),
                            LocalDate.now().plusDays(1).atStartOfDay()
                        ).toMinutes().coerceAtLeast(0L)
                        HomeDailyQuestBar(
                            dailyQuestState = dailyQuestState,
                            completedToday = questDoneToday,
                            resetText = stringResource(R.string.home_quest_resets_in, minutesUntilReset / 60, minutesUntilReset % 60),
                            onClick = onOpenStats
                        )
                    }
                }
        }
    }
    }

        // First-round Soft Spotlight overlay: dims background cleanly & focuses user on first hand
        AnimatedVisibility(
            visible = showFirstRoundSpotlight,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF140D07).copy(alpha = 0.64f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* keep spotlight focus until CTA or Browse is tapped */ }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = EspressoBtnBottom.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, BrassGoldBright.copy(alpha = 0.72f))
                    ) {
                        Text(
                            text = stringResource(R.string.home_new_to_trump),
                            color = BrassGoldBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    HomePrimaryPracticeCard(
                        isFirstRound = true,
                        completedLessons = completedLessonCount,
                        compactLayout = compactLayout,
                        onPlayPractice = onPlayPracticeMatch,
                        onOpenLessons = onOpenTrickSchool
                    )

                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { dismissFirstRoundSpotlight() },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = EspressoBtnBottom.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.42f))
                        ) {
                            Text(
                                text = stringResource(R.string.home_i_know_how_to_play_let_s),
                                color = EspressoBtnText.copy(alpha = 0.92f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showOnlineSetupDialog) {
        PlayOnlineSetupDialog(
            selectedRounds = selectedRounds,
            onlinePlayersCount = onlinePlayersCount,
            isNetworkOnline = isNetworkOnline,
            onSelectRounds = { selectedRounds = it },
            onPlay = {
                showOnlineSetupDialog = false
                onQuickMatch(selectedRounds, it)
            },
            onPracticeOffline = {
                showOnlineSetupDialog = false
                onPracticeOffline(selectedRounds)
            },
            onDismiss = { showOnlineSetupDialog = false }
        )
    }

    if (showFriendsSetupDialog) {
        FriendsSetupDialog(
            selectedRounds = selectedRounds,
            onSelectRounds = { selectedRounds = it },
            onCreateRoom = {
                showFriendsSetupDialog = false
                onPrivateRoom(selectedRounds)
            },
            onJoinRoom = {
                showFriendsSetupDialog = false
                onJoinRoom(it)
            },
            onDismiss = { showFriendsSetupDialog = false }
        )
    }

    if (showSoloSetupDialog) {
        SoloSetupDialog(
            selectedRounds = selectedRounds,
            selectedDifficulty = selectedDifficulty,
            onSelectRounds = { selectedRounds = it },
            onSelectDifficulty = { selectedDifficulty = it },
            onStart = { teams ->
                showSoloSetupDialog = false
                onSoloMatch(selectedRounds, selectedDifficulty, teams)
            },
            onDismiss = { showSoloSetupDialog = false }
        )
    }

    // Settings Modal (Preferences only — no duplicate drawer/account flows)
    if (showSettingsDialog) {
        SettingsModalDialog(
            preferences = preferences,
            userProfile = userProfile,
            isFirebaseConfigured = isFirebaseConfigured,
            isAccountBusy = isAccountBusy,
            accountStatusMessage = accountStatusMessage,
            onUpdatePreferences = onUpdatePreferences,
            onGoogleSignIn = onGoogleSignIn,
            googleSignInEnabled = googleSignInEnabled,
            onOpenPrivacy = {
                showSettingsDialog = false
                showPrivacyDialog = true
            },
            onOpenHelp = {
                showSettingsDialog = false
                onOpenRules()
            },
            onOpenAccount = {
                showSettingsDialog = false
                onOpenAccount()
            },
            onOpenStore = {
                showSettingsDialog = false
                onOpenClubStore()
            },
            onDismiss = { showSettingsDialog = false }
        )
    }


    if (showPrivacyDialog) {
        val context = LocalContext.current
        val tc = TrumpTheme.colors
        RoyalGameDialog(
            title = stringResource(R.string.settings_privacy_policy),
            subtitle = stringResource(R.string.home_trump_data_safety),
            onDismiss = { showPrivacyDialog = false }
        ) {
            Text(
                text = stringResource(R.string.home_trump_uses_firebase_for_sign_in_online),
                color = tc.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = stringResource(R.string.common_close),
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    onClick = { showPrivacyDialog = false },
                    modifier = Modifier.weight(1f)
                )
                TactileGameButton(
                    text = stringResource(R.string.home_web_policy),
                    tone = TactileButtonTone.PRIMARY,
                    height = 44.dp,
                    onClick = {
                        showPrivacyDialog = false
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://trump-576bd.web.app/privacy"))
                            )
                        }
                    },
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }

    if (showLogoutConfirm) {
        val tc = TrumpTheme.colors
        RoyalGameDialog(
            title = stringResource(R.string.auth_log_out_2),
            subtitle = stringResource(R.string.auth_end_your_current_session),
            onDismiss = { showLogoutConfirm = false }
        ) {
            Text(
                text = stringResource(R.string.auth_are_you_sure_you_want_to_log),
                color = tc.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = stringResource(R.string.common_cancel),
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    onClick = { showLogoutConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                TactileGameButton(
                    text = stringResource(R.string.auth_log_out),
                    tone = TactileButtonTone.DANGER,
                    height = 44.dp,
                    onClick = {
                        showLogoutConfirm = false
                        onSignOut()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showExitAppConfirm) {
        val tc = TrumpTheme.colors
        RoyalGameDialog(
            title = stringResource(R.string.home_exit_trump),
            subtitle = stringResource(R.string.home_close_application),
            onDismiss = { showExitAppConfirm = false }
        ) {
            Text(
                text = stringResource(R.string.home_are_you_sure_you_want_to_exit),
                color = tc.textSecondary,
                fontSize = 14.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = stringResource(R.string.home_stay),
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    onClick = { showExitAppConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                TactileGameButton(
                    text = stringResource(R.string.home_exit),
                    tone = TactileButtonTone.DANGER,
                    height = 44.dp,
                    onClick = {
                        showExitAppConfirm = false
                        activity?.finish()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CompactModeCard(
    title: String,
    subtitle: String,
    visual: ModeTileVisual,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactLayout: Boolean = false,
    primary: Boolean = false,
    vibrateEnabled: Boolean = true,
    onlinePlayersCount: Int = 0
) {
    val tc = TrumpTheme.colors
    val accent = when (visual) {
        ModeTileVisual.ONLINE -> tc.goldAccent
        ModeTileVisual.FRIENDS -> Color(0xFF9C604B)
        ModeTileVisual.COMPUTER -> Color(0xFF557A5A)
        ModeTileVisual.RULES -> tc.goldAccent
    }
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lipHeight by animateDpAsState(
        targetValue = if (pressed) 1.dp else 4.dp,
        animationSpec = tween(75),
        label = "modeCardLip"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "modeCardScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed) tc.brightGold else when (visual) {
            ModeTileVisual.FRIENDS -> tc.medallionGold
            ModeTileVisual.COMPUTER -> if (tc.isDark) tc.border else Color(0xFFC5B393)
            else -> if (primary) tc.goldAccent else tc.border
        },
        animationSpec = tween(120),
        label = "modeCardBorder"
    )

    Box(
        modifier = modifier
            .scale(pressScale)
            .then(
                if (primary) Modifier.shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = Color(0x2E231709),
                    spotColor = Color(0x2E231709)
                ) else Modifier
            )
            .clip(RoundedCornerShape(18.dp))
            .background(when (visual) {
                ModeTileVisual.FRIENDS -> if (tc.isDark) tc.goldAccent.copy(alpha = 0.55f) else Color(0xFFD4AF37)
                ModeTileVisual.COMPUTER -> if (tc.isDark) tc.border else Color(0xFFC5B393)
                else -> if (primary) tc.goldAccent.copy(alpha = 0.76f) else tc.border.copy(alpha = 0.8f)
            })
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (vibrateEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = lipHeight),
            shape = RoundedCornerShape(18.dp),
            color = when (visual) {
                ModeTileVisual.FRIENDS -> tc.ivoryControl
                ModeTileVisual.COMPUTER -> if (tc.isDark) tc.elevatedSurface else Color(0xFFEFE6D3)
                else -> if (primary) EspressoBtnTop else tc.surface
            },
            border = BorderStroke(if (primary) 1.8.dp else 1.5.dp, borderColor)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Dark Espresso Framed Artwork Window (inspired by Ludo King tiles)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 6.dp, top = 6.dp)
                        .height(
                            when {
                                primary && compactLayout -> 64.dp
                                primary -> 78.dp
                                compactLayout -> 50.dp
                                else -> 58.dp
                            }
                        )
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (primary) Brush.verticalGradient(listOf(EspressoBtnBottom, EspressoBtnTop))
                            else Brush.verticalGradient(listOf(tc.bgWarmEnd, tc.elevatedSurface))
                        )
                ) {
                    ModeSceneGraphic(
                        visual = visual,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Title banner
                if (primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = title,
                                color = BrassGoldBright,
                                fontFamily = TrumpUiFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp,
                                maxLines = 2
                            )
                            Text(
                                text = subtitle,
                                color = EspressoBtnText.copy(alpha = 0.90f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // The pill makes way for the title on narrow phones and with large text.
                            if (LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale >= 380f) {
                                OnlineStatusPill(onlinePlayersCount = onlinePlayersCount)
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFD4AF37),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = stringResource(R.string.home_open, title),
                                        tint = Color(0xFF231709),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(
                                listOf(tc.surface, if (tc.isDark) tc.elevatedSurface else accent.copy(alpha = 0.07f))
                            ))
                            .padding(horizontal = 6.dp, vertical = if (compactLayout) 6.dp else 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            color = tc.textPrimary,
                            fontFamily = TrumpUiFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.2.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            color = if (tc.isDark) tc.textSecondary else tc.textPrimary.copy(alpha = 0.88f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            // Large text wraps one subtitle, so reserve both lines to keep the cards level.
                            minLines = if (LocalDensity.current.fontScale > 1.15f) 2 else 1,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineStatusPill(onlinePlayersCount: Int) {
    val isBusy = onlinePlayersCount >= 25
    val pulse = rememberInfiniteTransition(label = "onlineStatusPulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "onlineStatusDotAlpha"
    )
    Surface(
        modifier = Modifier.heightIn(min = 28.dp),
        shape = RoundedCornerShape(999.dp),
        color = Color(0x1FFAF6EE),
        border = BorderStroke(1.dp, Color(0x4DD4AF37))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isBusy) {
                Box(
                    modifier = Modifier.size(7.dp).graphicsLayer { alpha = dotAlpha }
                        .background(Color(0xFF62C47A), CircleShape)
                )
                Text(
                    text = stringResource(R.string.home_online, onlinePlayersCount),
                    color = Color(0xFFFAF6EE),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = Color(0xFFD4AF37),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.home_instant_match),
                    color = Color(0xFFFAF6EE),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HomeLinkBar(icon: ImageVector, title: String, detail: String, action: String, onClick: () -> Unit) {
    val tc = TrumpTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = tc.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.52f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tc.goldAccent, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    title,
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                )
                Text(
                    detail,
                    color = tc.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                action,
                color = tc.antiqueGoldLabel, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun HomeDailyQuestBar(
    dailyQuestState: DailyQuestLoadState,
    completedToday: Boolean,
    resetText: String,
    onClick: () -> Unit
) {
    val tc = TrumpTheme.colors
    val quest = (dailyQuestState as? DailyQuestLoadState.Available)?.quest
    if (quest == null) return
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = tc.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.52f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(
                if (completedToday) "✓" else "♠",
                color = if (completedToday) tc.success else tc.antiqueGoldLabel,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    if (completedToday) stringResource(R.string.home_daily_quest_completed) else stringResource(R.string.home_daily_quest),
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                )
                Text(
                    if (completedToday) "Completed today · $resetText"
                    else "${quest.description} · Earn ${quest.rewardCoins} coins",
                    color = tc.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(stringResource(R.string.home_view), color = tc.antiqueGoldLabel, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ModeSceneGraphic(
    visual: ModeTileVisual,
    modifier: Modifier = Modifier
) {
    val anim = rememberInfiniteTransition(label = "modeTile_${visual.name}")
    val loopPhase by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loopPhase"
    )
    val globeSpin by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "globeSpin"
    )
    val pulse by anim.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beatPulse"
    )
    val sway by anim.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swayAngle"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (visual) {
            ModeTileVisual.ONLINE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerY = h / 2f

                    // Left & Right golden player phones
                    val phoneW = 21.dp.toPx()
                    val phoneH = 32.dp.toPx()
                    val leftX = 12.dp.toPx()
                    val rightX = w - 12.dp.toPx() - phoneW
                    val phoneTop = centerY - phoneH / 2f

                    listOf(leftX to -8f, rightX to 8f).forEach { (px, tilt) ->
                        val center = Offset(px + phoneW / 2f, centerY)
                        rotate(degrees = tilt, pivot = center) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(BrassGoldBright, BrassGold)),
                                topLeft = Offset(px, phoneTop),
                                size = Size(phoneW, phoneH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color(0xFFF5E8CD),
                                topLeft = Offset(px + 2.5.dp.toPx(), phoneTop + 3.dp.toPx()),
                                size = Size(phoneW - 5.dp.toPx(), phoneH - 6.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                            drawRoundRect(
                                color = EspressoBtnBottom,
                                topLeft = Offset(center.x - 3.dp.toPx(), phoneTop + 4.dp.toPx()),
                                size = Size(6.dp.toPx(), 1.5.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx())
                            )
                            drawRoundRect(
                                color = BrassGold,
                                topLeft = Offset(center.x - 4.dp.toPx(), phoneTop + phoneH - 5.dp.toPx()),
                                size = Size(8.dp.toPx(), 1.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx())
                            )
                        }
                    }

                    // Flowing dotted connection arcs above and below the globe
                    val arcStart = leftX + phoneW + 3.dp.toPx()
                    val arcEnd = rightX - 3.dp.toPx()
                    val dotCount = 11
                    for (i in 0 until dotCount) {
                        val t = i.toFloat() / (dotCount - 1)
                        val x = arcStart + (arcEnd - arcStart) * t
                        val archOffset = sin(t * PI).toFloat() * 14.dp.toPx()
                        val flowHighlight = ((i / dotCount.toFloat() - loopPhase + 1f) % 1f) < 0.25f
                        val dotColor = if (flowHighlight) BrassGoldBright else CreamSurface.copy(alpha = 0.55f)
                        val r = if (flowHighlight) 1.8.dp.toPx() else 1.2.dp.toPx()
                        drawCircle(dotColor, r, Offset(x, centerY - archOffset - 2.dp.toPx()))
                        drawCircle(dotColor, r, Offset(x, centerY + archOffset + 2.dp.toPx()))
                    }

                    // Slowly Rotating 3D Earth Globe in center (continents & meridians sweep across spherical dome)
                    val globeRadius = 18.dp.toPx()
                    val globeCenter = Offset(w / 2f, centerY)
                    val globeClip = Path().apply {
                        addOval(
                            androidx.compose.ui.geometry.Rect(
                                globeCenter.x - globeRadius,
                                globeCenter.y - globeRadius,
                                globeCenter.x + globeRadius,
                                globeCenter.y + globeRadius
                            )
                        )
                    }

                    clipPath(globeClip) {
                        // Stationary 3D ocean base with upper-left studio light
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF33A3C9), Color(0xFF1A6B8C), Color(0xFF0E3E56)),
                                center = Offset(globeCenter.x - globeRadius * 0.34f, globeCenter.y - globeRadius * 0.34f),
                                radius = globeRadius * 1.45f
                            ),
                            radius = globeRadius,
                            center = globeCenter
                        )

                        // Wrapped landmasses scrolling slowly across the spherical surface
                        val land = Color(0xFF63C879)
                        val northAmerica = Path().apply {
                            moveTo(globeCenter.x - globeRadius * 0.86f, globeCenter.y - globeRadius * 0.38f)
                            cubicTo(globeCenter.x - globeRadius * 0.55f, globeCenter.y - globeRadius * 0.78f, globeCenter.x - globeRadius * 0.18f, globeCenter.y - globeRadius * 0.62f, globeCenter.x - globeRadius * 0.20f, globeCenter.y - globeRadius * 0.30f)
                            cubicTo(globeCenter.x - globeRadius * 0.05f, globeCenter.y - globeRadius * 0.08f, globeCenter.x - globeRadius * 0.35f, globeCenter.y + globeRadius * 0.02f, globeCenter.x - globeRadius * 0.48f, globeCenter.y - globeRadius * 0.10f)
                            cubicTo(globeCenter.x - globeRadius * 0.63f, globeCenter.y - globeRadius * 0.13f, globeCenter.x - globeRadius * 0.60f, globeCenter.y - globeRadius * 0.32f, globeCenter.x - globeRadius * 0.86f, globeCenter.y - globeRadius * 0.38f)
                            close()
                        }
                        val southAmerica = Path().apply {
                            moveTo(globeCenter.x - globeRadius * 0.30f, globeCenter.y + globeRadius * 0.05f)
                            cubicTo(globeCenter.x - globeRadius * 0.05f, globeCenter.y + globeRadius * 0.10f, globeCenter.x - globeRadius * 0.10f, globeCenter.y + globeRadius * 0.43f, globeCenter.x - globeRadius * 0.32f, globeCenter.y + globeRadius * 0.88f)
                            cubicTo(globeCenter.x - globeRadius * 0.54f, globeCenter.y + globeRadius * 0.62f, globeCenter.x - globeRadius * 0.48f, globeCenter.y + globeRadius * 0.30f, globeCenter.x - globeRadius * 0.30f, globeCenter.y + globeRadius * 0.05f)
                            close()
                        }
                        val eurasiaAfrica = Path().apply {
                            moveTo(globeCenter.x + globeRadius * 0.05f, globeCenter.y - globeRadius * 0.58f)
                            cubicTo(globeCenter.x + globeRadius * 0.34f, globeCenter.y - globeRadius * 0.78f, globeCenter.x + globeRadius * 0.75f, globeCenter.y - globeRadius * 0.60f, globeCenter.x + globeRadius * 0.85f, globeCenter.y - globeRadius * 0.30f)
                            cubicTo(globeCenter.x + globeRadius * 0.64f, globeCenter.y - globeRadius * 0.15f, globeCenter.x + globeRadius * 0.50f, globeCenter.y - globeRadius * 0.28f, globeCenter.x + globeRadius * 0.37f, globeCenter.y - globeRadius * 0.08f)
                            cubicTo(globeCenter.x + globeRadius * 0.29f, globeCenter.y + globeRadius * 0.10f, globeCenter.x + globeRadius * 0.40f, globeCenter.y + globeRadius * 0.37f, globeCenter.x + globeRadius * 0.18f, globeCenter.y + globeRadius * 0.61f)
                            cubicTo(globeCenter.x - globeRadius * 0.05f, globeCenter.y + globeRadius * 0.43f, globeCenter.x - globeRadius * 0.05f, globeCenter.y + globeRadius * 0.18f, globeCenter.x + globeRadius * 0.05f, globeCenter.y - globeRadius * 0.02f)
                            cubicTo(globeCenter.x + globeRadius * 0.14f, globeCenter.y - globeRadius * 0.19f, globeCenter.x - globeRadius * 0.05f, globeCenter.y - globeRadius * 0.37f, globeCenter.x + globeRadius * 0.05f, globeCenter.y - globeRadius * 0.58f)
                            close()
                        }
                        val australia = Path().apply {
                            moveTo(globeCenter.x + globeRadius * 0.62f, globeCenter.y + globeRadius * 0.22f)
                            cubicTo(globeCenter.x + globeRadius * 0.88f, globeCenter.y + globeRadius * 0.14f, globeCenter.x + globeRadius * 0.96f, globeCenter.y + globeRadius * 0.42f, globeCenter.x + globeRadius * 0.74f, globeCenter.y + globeRadius * 0.54f)
                            cubicTo(globeCenter.x + globeRadius * 0.54f, globeCenter.y + globeRadius * 0.48f, globeCenter.x + globeRadius * 0.52f, globeCenter.y + globeRadius * 0.30f, globeCenter.x + globeRadius * 0.62f, globeCenter.y + globeRadius * 0.22f)
                            close()
                        }

                        val mapCycle = globeRadius * 2.25f
                        val driftX = globeSpin * mapCycle
                        for (shift in listOf(driftX - mapCycle, driftX)) {
                            translate(left = shift) {
                                drawPath(northAmerica, land)
                                drawPath(southAmerica, land)
                                drawPath(eurasiaAfrica, land)
                                drawPath(australia, land)
                            }
                        }

                        // Fixed latitude parallels
                        val gridColor = Color.White.copy(alpha = 0.34f)
                        drawLine(
                            color = gridColor,
                            start = Offset(globeCenter.x - globeRadius, globeCenter.y),
                            end = Offset(globeCenter.x + globeRadius, globeCenter.y),
                            strokeWidth = 0.7.dp.toPx()
                        )
                        drawOval(
                            color = gridColor,
                            topLeft = Offset(globeCenter.x - globeRadius, globeCenter.y - globeRadius * 0.48f),
                            size = Size(globeRadius * 2f, globeRadius * 0.96f),
                            style = Stroke(width = 0.7.dp.toPx())
                        )

                        // Spherical longitude meridians sweeping across the front hemisphere
                        for (m in 0 until 4) {
                            val lonRad = ((globeSpin + m / 4f) % 1f) * 2f * PI.toFloat()
                            if (cos(lonRad) > 0f) {
                                val projSin = sin(lonRad)
                                val rx = globeRadius * abs(projSin)
                                if (rx < 0.8f) {
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(globeCenter.x, globeCenter.y - globeRadius),
                                        end = Offset(globeCenter.x, globeCenter.y + globeRadius),
                                        strokeWidth = 0.75.dp.toPx()
                                    )
                                } else {
                                    drawArc(
                                        color = gridColor,
                                        startAngle = if (projSin >= 0f) -90f else 90f,
                                        sweepAngle = 180f,
                                        useCenter = false,
                                        topLeft = Offset(globeCenter.x - rx, globeCenter.y - globeRadius),
                                        size = Size(rx * 2f, globeRadius * 2f),
                                        style = Stroke(width = 0.75.dp.toPx())
                                    )
                                }
                            }
                        }

                        // Soft 3D spherical specular highlight & horizon vignette
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                                center = Offset(globeCenter.x - globeRadius * 0.35f, globeCenter.y - globeRadius * 0.35f),
                                radius = globeRadius * 0.72f
                            ),
                            radius = globeRadius,
                            center = globeCenter
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.68f to Color.Transparent,
                                    1.0f to Color(0xFF072333).copy(alpha = 0.45f)
                                ),
                                center = globeCenter,
                                radius = globeRadius
                            ),
                            radius = globeRadius,
                            center = globeCenter
                        )
                    }
                    drawCircle(
                        color = BrassGoldBright.copy(alpha = 0.8f),
                        radius = globeRadius,
                        center = globeCenter,
                        style = Stroke(width = 1.25.dp.toPx())
                    )
                }
            }

            ModeTileVisual.FRIENDS -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerY = h / 2f
                    val phoneW = 21.dp.toPx()
                    val phoneH = 32.dp.toPx()
                    val leftX = 12.dp.toPx()
                    val rightX = w - 12.dp.toPx() - phoneW
                    val phoneTop = centerY - phoneH / 2f
                    listOf(leftX to -8f, rightX to 8f).forEach { (px, tilt) ->
                        val center = Offset(px + phoneW / 2f, centerY)
                        rotate(degrees = tilt, pivot = center) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(BrassGoldBright, BrassGold)),
                                topLeft = Offset(px, phoneTop),
                                size = Size(phoneW, phoneH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color(0xFFF5E8CD),
                                topLeft = Offset(px + 2.5.dp.toPx(), phoneTop + 3.dp.toPx()),
                                size = Size(phoneW - 5.dp.toPx(), phoneH - 6.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                            drawRoundRect(
                                color = EspressoBtnBottom,
                                topLeft = Offset(center.x - 3.dp.toPx(), phoneTop + 4.dp.toPx()),
                                size = Size(6.dp.toPx(), 1.5.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx())
                            )
                            drawRoundRect(
                                color = BrassGold,
                                topLeft = Offset(center.x - 4.dp.toPx(), phoneTop + phoneH - 5.dp.toPx()),
                                size = Size(8.dp.toPx(), 1.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx())
                            )
                        }
                    }
                    val arcStart = leftX + phoneW + 3.dp.toPx()
                    val arcEnd = rightX - 3.dp.toPx()
                    for (i in 0 until 11) {
                        val t = i / 10f
                        val x = arcStart + (arcEnd - arcStart) * t
                        val archOffset = sin(t * PI).toFloat() * 14.dp.toPx()
                        val active = ((i / 11f - loopPhase + 1f) % 1f) < 0.25f
                        val dotColor = if (active) BrassGoldBright else CreamSurface.copy(alpha = 0.68f)
                        val dotRadius = if (active) 1.8.dp.toPx() else 1.2.dp.toPx()
                        drawCircle(dotColor, dotRadius, Offset(x, centerY - archOffset - 2.dp.toPx()))
                        drawCircle(dotColor, dotRadius, Offset(x, centerY + archOffset + 2.dp.toPx()))
                    }

                    // Retain the gently pulsing crossed-card accent at the center.
                    val cardWidth = 13.dp.toPx() * pulse
                    val cardHeight = 19.dp.toPx() * pulse
                    listOf(-15f to -3.dp.toPx(), 15f to 3.dp.toPx()).forEach { (angle, shift) ->
                        val cardLeft = w / 2f - cardWidth / 2f + shift
                        val cardTop = centerY - cardHeight / 2f
                        rotate(angle, pivot = Offset(w / 2f + shift, centerY)) {
                            drawRoundRect(
                                color = Color(0xFFFFF8EC),
                                topLeft = Offset(cardLeft, cardTop),
                                size = Size(cardWidth, cardHeight),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )
                            drawRoundRect(
                                color = BrassGoldBright,
                                topLeft = Offset(cardLeft, cardTop),
                                size = Size(cardWidth, cardHeight),
                                cornerRadius = CornerRadius(2.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            val pip = Path().apply {
                                moveTo(w / 2f + shift, centerY - 4.dp.toPx())
                                lineTo(w / 2f + shift + 3.dp.toPx(), centerY)
                                lineTo(w / 2f + shift, centerY + 4.dp.toPx())
                                lineTo(w / 2f + shift - 3.dp.toPx(), centerY)
                                close()
                            }
                            drawPath(pip, color = BrassGold)
                        }
                    }
                }
            }

            ModeTileVisual.COMPUTER -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CreamSurface,
                        border = BorderStroke(1.2.dp, BrassGold),
                        modifier = Modifier.size(28.dp).graphicsLayer { translationY = sway }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = EspressoPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.home_vs),
                        color = BrassGoldBright,
                        fontFamily = TrumpUiFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    RoyalBotAvatar(
                        size = 34.dp,
                        isThinking = true,
                        modifier = Modifier.graphicsLayer { translationY = -sway }
                    )
                }
            }

            ModeTileVisual.RULES -> {
                val trumpLift = ((sin(loopPhase * 2.0 * PI) + 1.0) / 2.0).toFloat() * -5f
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrassGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.2.dp, BrassGold),
                        modifier = Modifier
                            .size(30.dp)
                            .graphicsLayer { rotationZ = sway * 0.7f }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = BrassGoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-10).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CreamSurface,
                            border = BorderStroke(1.2.dp, BrassGold),
                            modifier = Modifier
                                .width(24.dp)
                                .height(34.dp)
                                .graphicsLayer { rotationZ = -14f + sway * 1.1f }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("♥", color = Color(0xFFC62828), fontSize = 14.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CreamSurface,
                            border = BorderStroke(1.4.dp, BrassGoldBright),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .width(26.dp)
                                .height(36.dp)
                                .graphicsLayer {
                                    rotationZ = 10f - sway * 1.2f
                                    translationY = trumpLift
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("♠", color = EspressoPrimary, fontSize = 16.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeMenuDrawerContent(
    userProfile: UserProfile?,
    displayName: String,
    avatarIcon: String,
    useCustomAvatar: Boolean,
    countryCode: String,
    onOpenFullProfile: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenFriends: () -> Unit,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val tc = TrumpTheme.colors
    val isGuest = userProfile?.isGuest ?: true

    ModalDrawerSheet(
        drawerContainerColor = tc.surface,
        drawerContentColor = tc.textPrimary
    ) {
        // Royal Espresso Header inside Drawer (tapping opens full Profile)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom)))
                .clickable(onClick = onOpenFullProfile)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tc.elevatedSurface,
                    border = BorderStroke(1.5.dp, BrassGoldBright),
                    modifier = Modifier.size(52.dp)
                ) {
                    UserAvatarContent(
                        photoUrl = if (useCustomAvatar) null else userProfile?.photoUrl,
                        fallbackText = avatarIcon,
                        fallbackColor = tc.textPrimary,
                        fallbackFontSize = 24.sp
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val country = ProfileCatalog.countryForCode(countryCode)
                    Text(
                        text = if (country != null) "${country.flag} $displayName" else displayName,
                        color = EspressoBtnText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isGuest) "Guest profile · Tap to view" else (userProfile?.email ?: "Synced account · Tap to view"),
                        color = BrassGoldBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Brush.horizontalGradient(listOf(BrassGold, BrassGoldBright, BrassGold)))
        )

        Spacer(modifier = Modifier.height(8.dp))

        val itemColors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = tc.textPrimary,
            unselectedTextColor = tc.textPrimary
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = stringResource(R.string.home_play_club),
                color = tc.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            NavigationDrawerItem(
                label = { Text(stringResource(R.string.home_profile), fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenFullProfile,
                icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.home_stats), fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenStats,
                icon = { Icon(Icons.Filled.BarChart, contentDescription = null, tint = tc.goldAccent) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.home_leaderboard), fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenLeaderboard,
                icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = tc.goldAccent) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.friends_title), fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenFriends,
                icon = { Icon(Icons.Filled.Groups, contentDescription = null, tint = tc.goldAccent) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.home_notifications), fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenNotifications,
                icon = { Icon(Icons.Filled.Notifications, contentDescription = null, tint = if (unreadNotificationsCount > 0) tc.goldAccent else tc.textPrimary) },
                badge = if (unreadNotificationsCount > 0) {
                    {
                        Surface(
                            shape = CircleShape,
                            color = tc.primaryBtnTop
                        ) {
                            Text(
                                text = unreadNotificationsCount.toString(),
                                color = tc.primaryBtnText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else null,
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.home_how_to_play), fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenRules,
                icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            HorizontalDivider(
                color = tc.border.copy(alpha = 0.35f),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
            )

            Text(
                text = stringResource(R.string.home_account_app),
                color = tc.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            NavigationDrawerItem(
                label = {
                    Column {
                        Text(stringResource(R.string.home_account), fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isGuest) stringResource(R.string.home_sign_in_sync_or_reset_guest_data) else stringResource(R.string.home_cloud_backup_account_settings),
                            color = tc.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                },
                selected = false,
                onClick = onOpenAccount,
                icon = { Icon(Icons.Filled.ManageAccounts, contentDescription = null, tint = tc.goldAccent) },
                badge = {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isGuest) tc.softGoldTint else tc.success.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (isGuest) stringResource(R.string.home_guest) else stringResource(R.string.home_synced),
                            color = if (isGuest) tc.antiqueGoldLabel else tc.success,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.settings_settings), fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenSettings,
                icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.settings_privacy_policy), fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenPrivacy,
                icon = { Icon(Icons.Filled.PrivacyTip, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        if (!isGuest) {
            HorizontalDivider(color = tc.border.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.auth_log_out), color = tc.danger, fontWeight = FontWeight.ExtraBold) },
                selected = false,
                onClick = onSignOut,
                icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = tc.danger) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    }
}

@Composable
private fun HomePrimaryPracticeCard(
    isFirstRound: Boolean,
    completedLessons: Int,
    compactLayout: Boolean,
    onPlayPractice: () -> Unit,
    onOpenLessons: () -> Unit
) {
    val tc = TrumpTheme.colors
    val title = if (isFirstRound) stringResource(R.string.home_guided_practice_title) else stringResource(R.string.home_guided_practice_continue_title)
    val subtitle = if (isFirstRound) {
        stringResource(R.string.home_guided_practice_intro)
    } else {
        stringResource(R.string.home_guided_practice_tips)
    }
    val ctaLabel = if (isFirstRound) stringResource(R.string.profile_play) else stringResource(R.string.home_continue)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tc.surface,
        border = BorderStroke(1.5.dp, tc.goldAccent),
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onPlayPractice() }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = if (compactLayout) 8.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.softGoldTint,
                    border = BorderStroke(1.dp, tc.goldAccent),
                    modifier = Modifier.size(if (compactLayout) 34.dp else 38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "♠",
                            color = tc.antiqueGoldLabel,
                            fontSize = if (compactLayout) 17.sp else 20.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = tc.textPrimary,
                        fontSize = if (compactLayout) 13.sp else 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = tc.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.primaryBtnTop,
                    border = BorderStroke(1.dp, tc.goldAccent),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPlayPractice() }
                ) {
                    Text(
                        text = ctaLabel,
                        color = tc.primaryBtnText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }

            HorizontalDivider(
                color = tc.border.copy(alpha = 0.35f),
                thickness = 0.8.dp
            )

            // Clean secondary rules strip inside the primary card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tc.elevatedSurface.copy(alpha = 0.72f))
                    .clickable { onOpenLessons() }
                    .padding(horizontal = 12.dp, vertical = if (compactLayout) 7.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = tc.goldAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = when {
                            completedLessons >= 4 -> stringResource(R.string.home_rules_complete_review_anytime)
                            completedLessons > 0 -> stringResource(R.string.home_quick_rules_of_4_done, completedLessons)
                            else -> stringResource(R.string.home_learn_the_4_basic_rules_in)
                        },
                        color = tc.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        completedLessons >= 4 -> stringResource(R.string.home_review)
                        completedLessons > 0 -> stringResource(R.string.home_continue_2)
                        else -> stringResource(R.string.home_learn)
                    },
                    color = tc.antiqueGoldLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun HomeResumeMatchCard(
    pendingMatch: MatchState,
    compactLayout: Boolean,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    val tc = TrumpTheme.colors
    val isOnline = pendingMatch.config.mode == GameMode.ONLINE_MULTIPLAYER
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tc.surface,
        border = BorderStroke(1.5.dp, tc.goldAccent),
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onResume() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compactLayout) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        when {
                            isOnline -> R.string.home_rejoin_match
                            pendingMatch.config.isGuidedPractice -> R.string.home_resume_guided_practice
                            else -> R.string.home_resume_match
                        }
                    ),
                    color = tc.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${if (pendingMatch.config.isGuidedPractice) "Practice · " else ""}Round ${pendingMatch.currentRound}/${pendingMatch.totalRounds} • Trick ${pendingMatch.trickNumber}/${pendingMatch.cardsPerHand}",
                    color = tc.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.elevatedSurface,
                    border = BorderStroke(1.dp, tc.border.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onDiscard() }
                ) {
                    Text(
                        text = stringResource(if (isOnline) R.string.scoreboard_leave else R.string.home_discard),
                        color = tc.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.primaryBtnTop,
                    border = BorderStroke(1.dp, tc.goldAccent),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onResume() }
                ) {
                    Text(
                        text = stringResource(if (isOnline) R.string.home_rejoin else R.string.home_resume),
                        color = tc.primaryBtnText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/** Coins that rise from the middle of the screen into the balance at the top. */
@Composable
private fun CoinFlight(progress: Animatable<Float, AnimationVector1D>, target: Offset?, modifier: Modifier = Modifier) {
    if (target == null) return
    Canvas(modifier) {
        val time = progress.value
        if (time >= 1f) return@Canvas
        val start = Offset(size.width / 2f, size.height * 0.62f)
        val radius = 9.dp.toPx()
        repeat(6) { index ->
            // Each coin leaves a little after the one before it.
            val own = ((time - index * 0.07f) / 0.65f).coerceIn(0f, 1f)
            if (own <= 0f || own >= 1f) return@repeat
            val eased = FastOutSlowInEasing.transform(own)
            val spread = (index - 2.5f) * 22.dp.toPx() * sin(own * PI.toFloat())
            val center = Offset(
                start.x + (target.x - start.x) * eased + spread,
                start.y + (target.y - start.y) * eased
            )
            val coinRadius = radius * (1f - 0.25f * eased)
            val fade = (own * 6f).coerceAtMost(1f)
            drawCircle(Color(0xFFB8860B).copy(alpha = fade), coinRadius, center)
            drawCircle(Color(0xFFFFD45C).copy(alpha = fade), coinRadius * 0.78f, center)
        }
    }
}

/** One card for the player: who they are and how far along, with Inbox and Settings beside it and coins below. */
@Composable
private fun HomePlayerCard(
    name: String,
    photoUrl: String?,
    avatarIcon: String,
    level: Int,
    levelXp: Int,
    levelProgress: Float,
    coins: Int,
    coinBorder: Color,
    coinScale: () -> Float,
    coinPillScale: () -> Float,
    unreadCount: Int,
    compact: Boolean,
    onCoinPlaced: (LayoutCoordinates) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCoins: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tc = TrumpTheme.colors
    val unread = if (unreadCount > 0) pluralStringResource(R.plurals.notifications_unread_items, unreadCount, unreadCount) else null
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tc.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.52f)),
        shadowElevation = if (tc.isDark) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = if (compact) 6.dp else 9.dp, bottom = if (compact) 4.dp else 7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onOpenProfile)
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tc.softGoldTint,
                        border = BorderStroke(2.dp, Color(0xFFD4AF37)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        UserAvatarContent(
                            photoUrl = photoUrl,
                            fallbackText = avatarIcon,
                            fallbackColor = tc.textPrimary,
                            fallbackFontSize = 20.sp
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = name,
                            color = tc.controlText,
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.home_level, level),
                            color = tc.antiqueGoldLabel,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
                HomeCardAction(
                    icon = Icons.Filled.Notifications,
                    label = stringResource(R.string.home_inbox),
                    state = unread,
                    badgeCount = unreadCount,
                    onClick = onOpenInbox
                )
                HomeCardAction(
                    icon = Icons.Filled.Settings,
                    label = stringResource(R.string.settings_settings),
                    onClick = onOpenSettings
                )
            }
            Row(
                modifier = Modifier.padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier.weight(1f).height(9.dp)
                        .clip(CircleShape)
                        .background(if (tc.isDark) Color(0xFF423217) else Color(0xFFEFE2C0))
                ) {
                    Box(
                        Modifier.fillMaxHeight()
                            .fillMaxWidth(levelProgress.coerceIn(0f, 1f))
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(Color(0xFFD99A18), Color(0xFFFFCE47))))
                    )
                }
                Text(
                    text = stringResource(R.string.edit_player_profile_xp, levelXp, XpCalculator.XP_PER_LEVEL),
                    color = tc.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = coinPillScale()
                            scaleY = coinPillScale()
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onOpenCoins
                        )
                        .heightIn(min = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (tc.isDark) tc.elevatedSurface else Color(0xFFF3E8CF),
                        border = BorderStroke(1.dp, coinBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 4.dp, end = 7.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GoldCoinBadge(
                                size = 26.dp,
                                modifier = Modifier.onGloballyPositioned(onCoinPlaced).graphicsLayer {
                                    scaleX = coinScale()
                                    scaleY = coinScale()
                                }
                            )
                            Text(
                                text = coins.toString(),
                                color = tc.controlText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.home_open_coin_store),
                                tint = Color(0xFF231709),
                                modifier = Modifier.size(18.dp).background(Color(0xFFD4AF37), CircleShape).padding(2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCardAction(
    icon: ImageVector,
    label: String,
    state: String? = null,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val tc = TrumpTheme.colors
    // The badge sits outside the round touch area, so the clip can't cut it.
    Box(modifier = Modifier.size(48.dp)) {
        Box(
            modifier = Modifier.matchParentSize()
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = label
                    if (state != null) stateDescription = state
                },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(38.dp).background(tc.ivoryControl, CircleShape).border(1.dp, tc.border, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tc.navigationIcon, modifier = Modifier.size(20.dp))
            }
        }
        if (badgeCount > 0) Badge(
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 2.dp).border(1.5.dp, Color.White, CircleShape).clearAndSetSemantics {},
            containerColor = Color(0xFFC83D34),
            contentColor = Color.White
        ) { Text(if (badgeCount > 99) "99+" else badgeCount.toString(), fontWeight = FontWeight.Bold) }
    }
}
