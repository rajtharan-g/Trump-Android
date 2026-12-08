package com.r2vstudios.trump.ui.screens.home

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.CoinCosmeticKind
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.ui.components.CoinWalletDialog
import com.r2vstudios.trump.ui.components.GoldCoinBadge
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.RoyalBotAvatar
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.SettingsModalDialog
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.TrumpDisplayFontFamily
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import java.time.LocalDate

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
    onlinePlayersCount: Int = 0,
    isNetworkOnline: Boolean = true,
    pendingLocalMatch: MatchState? = null,
    onResumeLocalMatch: () -> Unit = {},
    onDiscardLocalMatch: () -> Unit = {},
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onQuickMatch: (Int) -> Unit,
    onPrivateRoom: (Int) -> Unit,
    onJoinRoomCode: (String) -> Unit = {},
    onSoloMatch: (Int, BotDifficulty) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenFullProfile: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenTrickSchool: () -> Unit = onOpenRules,
    onPlayPracticeMatch: () -> Unit = {},
    onPracticeOffline: (Int) -> Unit = {},
    unreadNotificationsCount: Int = 0,
    applyNavigationBarPadding: Boolean = true,
    hasDismissedFirstRoundSpotlight: Boolean = false,
    onDismissFirstRoundSpotlight: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    isFirebaseConfigured: Boolean = false,
    isAccountBusy: Boolean = false,
    accountStatusMessage: String? = null,
    onGoogleSignIn: (com.r2vstudios.trump.ui.screens.auth.GoogleSignInResult) -> Unit = {},
    onSignOut: () -> Unit = {},
    onPurchaseCosmetic: suspend (String) -> Boolean = { false }
) {
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showCoinWalletDialog by remember { mutableStateOf(false) }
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

    val showFirstRoundSpotlight = gamesPlayed == 0 &&
        pendingLocalMatch == null &&
        !dismissedFirstRoundSpotlight
    val dismissFirstRoundSpotlight = {
        dismissedFirstRoundSpotlight = true
        onDismissFirstRoundSpotlight()
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val activity = LocalContext.current as? Activity
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val compactLayout = screenHeightDp < 760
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

    val heroTransition = rememberInfiniteTransition(label = "homeHero")
    val floatOffset by heroTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )
    val fanBreath by heroTransition.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fanBreath"
    )
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        drawerContent = {
            HomeMenuDrawerContent(
                userProfile = userProfile,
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
        val completedLessonCount = playerStats?.completedLessons.orEmpty().size.coerceAtMost(3)
        Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgBase, tc.bgWarm)))
                .windowInsetsPadding(WindowInsets.statusBars)
                .then(
                    if (applyNavigationBarPadding) {
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    } else {
                        Modifier
                    }
                )
        ) {
            val scrollFallback = maxHeight < (if (applyNavigationBarPadding) 575.dp else 520.dp)
            val rootModifier = Modifier
                .fillMaxWidth()
                .then(
                    if (scrollFallback) {
                        Modifier.verticalScroll(rememberScrollState())
                    } else {
                        Modifier.fillMaxSize()
                    }
                )
                .padding(horizontal = if (compactLayout) 16.dp else 20.dp, vertical = if (compactLayout) 8.dp else 14.dp)

            Column(
                modifier = rootModifier,
                verticalArrangement = if (scrollFallback) Arrangement.spacedBy(10.dp) else Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // Header actions keep account and preferences one tap away without a drawer.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = tc.surfaceElevated,
                    border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.62f)),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .widthIn(max = 196.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenFullProfile)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = tc.goldSoft,
                            border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.72f)),
                            modifier = Modifier.size(34.dp)
                        ) {
                            UserAvatarContent(
                                photoUrl = if (preferences.useCustomAvatar) null else userProfile?.photoUrl,
                                fallbackText = preferences.avatarIcon,
                                fallbackColor = tc.textPrimary,
                                fallbackFontSize = 17.sp
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Text(
                                text = userProfile?.displayName?.ifBlank { "Player" } ?: "Player",
                                color = tc.textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "LEVEL ${(playerStats?.experiencePoints ?: 0).coerceAtLeast(0) / 100 + 1}",
                                color = tc.gold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tc.goldSoft,
                        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showCoinWalletDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GoldCoinBadge(size = 20.dp)
                            Text(
                                text = (playerStats?.coins ?: 0).toString(),
                                color = tc.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = tc.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Center Showcase: Vertically centered hero matching Splash polish
            Box(
                modifier = Modifier
                    .then(if (scrollFallback) Modifier else Modifier.weight(1f))
                    .fillMaxWidth()
                    .padding(vertical = if (scrollFallback) 4.dp else 0.dp),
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
                                            listOf(tc.goldBright.copy(alpha = 0.24f), Color.Transparent)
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
                                text = "Four players. One trump suit. Every trick counts.",
                                color = tc.textSecondary,
                                fontSize = if (veryShortLayout) 11.sp else 12.sp,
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
                ) + fadeIn(tween(260))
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
                        pendingLocalMatch != null -> {
                            HomeResumeMatchCard(
                                pendingMatch = pendingLocalMatch,
                                compactLayout = compactLayout,
                                onResume = onResumeLocalMatch,
                                onDiscard = onDiscardLocalMatch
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
                        title = "PLAY ONLINE",
                        subtitle = if (onlinePlayersCount >= 10) "Quick Match · $onlinePlayersCount players online" else "Quick Match · Find a table",
                        visual = ModeTileVisual.ONLINE,
                        onClick = { showOnlineSetupDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        compactLayout = compactLayout,
                        primary = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (compactLayout) 6.dp else 10.dp)
                    ) {
                        CompactModeCard(
                            title = "WITH FRIENDS",
                            subtitle = "Create or join a table",
                            visual = ModeTileVisual.FRIENDS,
                            onClick = { showFriendsSetupDialog = true },
                            modifier = Modifier.weight(1f),
                            compactLayout = compactLayout
                        )
                        CompactModeCard(
                            title = "VS COMPUTER",
                            subtitle = "Offline Bots",
                            visual = ModeTileVisual.COMPUTER,
                            onClick = { showSoloSetupDialog = true },
                            modifier = Modifier.weight(1f),
                            compactLayout = compactLayout
                        )
                    }
                    HomeDailyQuestBar(
                        completed = playerStats?.dailyCoinQuestEpochDay == LocalDate.now().toEpochDay(),
                        onClick = onOpenStats
                    )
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
                            text = "NEW TO TRUMP?",
                            color = BrassGoldBright,
                            fontSize = 10.5.sp,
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
                                text = "I know how to play · Let's go ›",
                                color = EspressoBtnText.copy(alpha = 0.92f),
                                fontSize = 12.5.sp,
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
                onQuickMatch(selectedRounds)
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
            onJoinRoom = { code ->
                showFriendsSetupDialog = false
                onJoinRoomCode(code)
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
            onStart = {
                showSoloSetupDialog = false
                onSoloMatch(selectedRounds, selectedDifficulty)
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
            unlockedTableThemes = playerStats?.unlockedTableThemes ?: setOf("SATIN_OAK"),
            unlockedCardBacks = playerStats?.unlockedCardBacks ?: setOf("CLASSIC"),
            onUpdatePreferences = onUpdatePreferences,
            onGoogleSignIn = onGoogleSignIn,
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
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showCoinWalletDialog) {
        CoinWalletDialog(
            stats = playerStats ?: PlayerStats(
                uid = userProfile?.uid ?: "local_guest",
                displayName = userProfile?.displayName ?: "Player"
            ),
            activeCardBack = preferences.cardBackStyle,
            activeTableTheme = preferences.tableTheme,
            onEquip = { item ->
                onUpdatePreferences { current ->
                    when (item.kind) {
                        CoinCosmeticKind.CARD_BACK -> current.copy(cardBackStyle = item.key)
                        CoinCosmeticKind.TABLE_THEME -> current.copy(tableTheme = item.key)
                    }
                }
            },
            onDismiss = { showCoinWalletDialog = false },
            onPurchase = { item: CoinShopItem ->
                val purchased = onPurchaseCosmetic(item.id)
                if (purchased) {
                    onUpdatePreferences { current ->
                        when (item.kind) {
                            CoinCosmeticKind.CARD_BACK -> current.copy(cardBackStyle = item.key)
                            CoinCosmeticKind.TABLE_THEME -> current.copy(tableTheme = item.key)
                        }
                    }
                }
                purchased
            }
        )
    }

    if (showPrivacyDialog) {
        val context = LocalContext.current
        val tc = TrumpTheme.colors
        RoyalGameDialog(
            title = "Privacy Policy",
            subtitle = "Trump Data & Safety",
            onDismiss = { showPrivacyDialog = false }
        ) {
            Text(
                text = "Trump uses Firebase for sign-in, online tables, rankings, notifications, analytics, and crash reports. Gameplay analytics include match starts, bids, round and match completion, and rematches. Offline match history stays on your device. No data is sold.",
                color = tc.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = "Close",
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    onClick = { showPrivacyDialog = false },
                    modifier = Modifier.weight(1f)
                )
                TactileGameButton(
                    text = "Web Policy",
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
            title = "Log Out?",
            subtitle = "End your current session",
            onDismiss = { showLogoutConfirm = false }
        ) {
            Text(
                text = "Are you sure you want to log out? You can sign back in anytime to restore your synced progress.",
                color = tc.textSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = "Cancel",
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    onClick = { showLogoutConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                TactileGameButton(
                    text = "Log Out",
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
            title = "Exit Trump?",
            subtitle = "Close Application",
            onDismiss = { showExitAppConfirm = false }
        ) {
            Text(
                text = "Are you sure you want to exit Trump?",
                color = tc.textSecondary,
                fontSize = 14.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = "Stay",
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    onClick = { showExitAppConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                TactileGameButton(
                    text = "Exit",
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
    primary: Boolean = false
) {
    val tc = TrumpTheme.colors
    val accent = when (visual) {
        ModeTileVisual.ONLINE -> tc.gold
        ModeTileVisual.FRIENDS -> Color(0xFF9C604B)
        ModeTileVisual.COMPUTER -> Color(0xFF557A5A)
        ModeTileVisual.RULES -> tc.gold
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
    val borderColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (pressed) tc.goldBright else if (primary) tc.gold else tc.border,
        animationSpec = tween(120),
        label = "modeCardBorder"
    )

    Box(
        modifier = modifier
            .scale(pressScale)
            .clip(RoundedCornerShape(18.dp))
            .background(if (primary) tc.gold.copy(alpha = 0.76f) else tc.border.copy(alpha = 0.8f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = lipHeight),
            shape = RoundedCornerShape(18.dp),
            color = if (primary) EspressoBtnTop else tc.surface,
            border = BorderStroke(if (primary) 1.8.dp else 1.dp, borderColor)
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
                            else Brush.verticalGradient(listOf(tc.bgWarm, tc.surfaceElevated))
                        )
                ) {
                    ModeSceneGraphic(
                        visual = visual,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Bottom Gold-Cream / Dark-Espresso Title Banner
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
                                maxLines = 1
                            )
                            Text(
                                text = subtitle,
                                color = EspressoBtnText.copy(alpha = 0.88f),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(shape = CircleShape, color = tc.gold, modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("›", color = EspressoBtnTop, fontSize = 27.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(tc.surface, accent.copy(alpha = 0.07f))))
                            .padding(horizontal = 6.dp, vertical = if (compactLayout) 6.dp else 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            color = tc.textPrimary,
                            fontFamily = TrumpUiFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            color = tc.textSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeDailyQuestBar(completed: Boolean, onClick: () -> Unit) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = tc.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.52f)),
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
            Text(if (completed) "✓" else "♠", color = tc.gold, fontSize = 15.sp, fontWeight = FontWeight.Black)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("DAILY QUEST", color = tc.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.7.sp)
                Text(
                    if (completed) "Exact-bid quest complete" else "Make an exact bid · Earn 10 coins",
                    color = tc.textSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(if (completed) "DONE" else "VIEW ›", color = tc.gold, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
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
                    val phoneW = if (visual == ModeTileVisual.ONLINE) 28.dp.toPx() else 21.dp.toPx()
                    val phoneH = if (visual == ModeTileVisual.ONLINE) 42.dp.toPx() else 32.dp.toPx()
                    val leftX = if (visual == ModeTileVisual.ONLINE) 22.dp.toPx() else 12.dp.toPx()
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
                            drawRoundRect(
                                color = Color(0xFF38664C),
                                topLeft = Offset(center.x - 6.dp.toPx(), centerY - 4.dp.toPx()),
                                size = Size(12.dp.toPx(), 16.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.75f),
                                topLeft = Offset(center.x - 4.dp.toPx(), centerY - 2.dp.toPx()),
                                size = Size(8.dp.toPx(), 6.dp.toPx()),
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
                    val globeRadius = 13.5.dp.toPx()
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

                    // Left & Right golden friend phones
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

                    // Dotted connection arcs
                    val arcStart = leftX + phoneW + 3.dp.toPx()
                    val arcEnd = rightX - 3.dp.toPx()
                    val dotCount = 11
                    for (i in 0 until dotCount) {
                        val t = i.toFloat() / (dotCount - 1)
                        val x = arcStart + (arcEnd - arcStart) * t
                        val archOffset = sin(t * PI).toFloat() * 14.dp.toPx()
                        val active = ((i / dotCount.toFloat() - loopPhase + 1f) % 1f) < 0.25f
                        val c = if (active) Color(0xFFFF7A76) else CreamSurface.copy(alpha = 0.55f)
                        val r = if (active) 1.8.dp.toPx() else 1.2.dp.toPx()
                        drawCircle(c, r, Offset(x, centerY - archOffset - 2.dp.toPx()))
                        drawCircle(c, r, Offset(x, centerY + archOffset + 2.dp.toPx()))
                    }

                    // Animated twin beating hearts in center
                    fun drawMiniHeart(cx: Float, cy: Float, hs: Float, tint: Color) {
                        val heart = Path().apply {
                            moveTo(cx, cy + hs * 0.45f)
                            cubicTo(cx - hs * 0.9f, cy - hs * 0.1f, cx - hs * 0.55f, cy - hs * 0.75f, cx, cy - hs * 0.25f)
                            cubicTo(cx + hs * 0.55f, cy - hs * 0.75f, cx + hs * 0.9f, cy - hs * 0.1f, cx, cy + hs * 0.45f)
                            close()
                        }
                        drawPath(heart, color = tint)
                        drawPath(heart, color = BrassGoldBright.copy(alpha = 0.85f), style = Stroke(width = 1.2.dp.toPx()))
                    }

                    val heartSize = 21.dp.toPx() * pulse
                    drawMiniHeart(w / 2f - 9.5.dp.toPx(), centerY, heartSize, Color(0xFFE53935))
                    drawMiniHeart(w / 2f + 9.5.dp.toPx(), centerY, heartSize * 0.96f, Color(0xFFD32F2F))
                }
            }

            ModeTileVisual.COMPUTER -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Static Human Player chip
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CreamSurface,
                        border = BorderStroke(1.2.dp, BrassGold),
                        modifier = Modifier.size(28.dp)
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

                    // Static VS label
                    Text(
                        text = "VS",
                        color = BrassGoldBright,
                        fontFamily = TrumpUiFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )

                    // Animated theme-matched Bot character
                    RoyalBotAvatar(
                        size = 34.dp,
                        isThinking = true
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
    avatarIcon: String,
    useCustomAvatar: Boolean,
    countryCode: String,
    onOpenFullProfile: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenLeaderboard: () -> Unit,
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
                    color = tc.surfaceElevated,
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
                        text = if (country != null) "${country.flag} ${userProfile?.displayName ?: "Player"}" else (userProfile?.displayName ?: "Player"),
                        color = EspressoBtnText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isGuest) "Guest profile · Tap to view" else (userProfile?.email ?: "Synced account · Tap to view"),
                        color = BrassGoldBright,
                        fontSize = 11.5.sp,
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
                text = "PLAY & CLUB",
                color = tc.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            NavigationDrawerItem(
                label = { Text("Profile", fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenFullProfile,
                icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text("Stats", fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenStats,
                icon = { Icon(Icons.Filled.BarChart, contentDescription = null, tint = tc.gold) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text("Leaderboard", fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenLeaderboard,
                icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = tc.gold) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text("Notifications", fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenNotifications,
                icon = { Icon(Icons.Filled.Notifications, contentDescription = null, tint = if (unreadNotificationsCount > 0) tc.gold else tc.textPrimary) },
                badge = if (unreadNotificationsCount > 0) {
                    {
                        Surface(
                            shape = CircleShape,
                            color = tc.ctaTop
                        ) {
                            Text(
                                text = unreadNotificationsCount.toString(),
                                color = tc.ctaText,
                                fontSize = 11.sp,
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
                label = { Text("How to Play", fontWeight = FontWeight.Bold) },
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
                text = "ACCOUNT & APP",
                color = tc.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            NavigationDrawerItem(
                label = {
                    Column {
                        Text("Account", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isGuest) "Sign in, sync or reset guest data" else "Cloud backup & account settings",
                            color = tc.textSecondary,
                            fontSize = 10.5.sp
                        )
                    }
                },
                selected = false,
                onClick = onOpenAccount,
                icon = { Icon(Icons.Filled.ManageAccounts, contentDescription = null, tint = tc.gold) },
                badge = {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isGuest) tc.goldSoft else tc.exactGreen.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (isGuest) "Guest" else "Synced",
                            color = if (isGuest) tc.gold else tc.exactGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text("Settings", fontWeight = FontWeight.Bold) },
                selected = false,
                onClick = onOpenSettings,
                icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            NavigationDrawerItem(
                label = { Text("Privacy Policy", fontWeight = FontWeight.Bold) },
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
                label = { Text("Log Out", color = tc.dangerCoral, fontWeight = FontWeight.ExtraBold) },
                selected = false,
                onClick = onSignOut,
                icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = tc.dangerCoral) },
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
    val title = if (isFirstRound) "Play a Guided Practice Game" else "Continue Practice"
    val subtitle = if (isFirstRound) {
        "Easy bots with live hints · No timer"
    } else {
        "Guided practice · Hints & scoring tips"
    }
    val ctaLabel = if (isFirstRound) "Play" else "Continue"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tc.surface,
        border = BorderStroke(1.5.dp, tc.gold),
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
                    color = tc.goldSoft,
                    border = BorderStroke(1.dp, tc.gold),
                    modifier = Modifier.size(if (compactLayout) 34.dp else 38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "♠",
                            color = tc.gold,
                            fontSize = if (compactLayout) 17.sp else 19.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = tc.textPrimary,
                        fontSize = if (compactLayout) 12.5.sp else 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = tc.textSecondary,
                        fontSize = if (compactLayout) 10.sp else 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.ctaTop,
                    border = BorderStroke(1.dp, tc.gold),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPlayPractice() }
                ) {
                    Text(
                        text = ctaLabel,
                        color = tc.ctaText,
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
                    .background(tc.surfaceElevated.copy(alpha = 0.72f))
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
                        tint = tc.gold,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = when {
                            completedLessons >= 3 -> "Rules complete · Review anytime"
                            completedLessons > 0 -> "Quick rules · $completedLessons of 3 done"
                            else -> "Learn the 3 basic rules in 1 min"
                        },
                        color = tc.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        completedLessons >= 3 -> "Review ›"
                        completedLessons > 0 -> "Continue ›"
                        else -> "Learn ›"
                    },
                    color = tc.gold,
                    fontSize = 11.sp,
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
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tc.surface,
        border = BorderStroke(1.5.dp, tc.gold),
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
                    text = if (pendingMatch.config.isGuidedPractice) "Resume guided practice" else "Resume match",
                    color = tc.textPrimary,
                    fontSize = if (compactLayout) 12.5.sp else 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${if (pendingMatch.config.isGuidedPractice) "Practice · " else ""}Round ${pendingMatch.currentRound}/${pendingMatch.totalRounds} • Trick ${pendingMatch.trickNumber}/${pendingMatch.cardsPerHand}",
                    color = tc.textSecondary,
                    fontSize = 10.5.sp,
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
                    color = tc.surfaceElevated,
                    border = BorderStroke(1.dp, tc.border.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onDiscard() }
                ) {
                    Text(
                        text = "Discard",
                        color = tc.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.ctaTop,
                    border = BorderStroke(1.dp, tc.gold),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onResume() }
                ) {
                    Text(
                        text = "Resume",
                        color = tc.ctaText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
