package com.r2vstudios.trump.ui.screens.profile

import android.content.Intent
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.CountryOption
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.domain.model.TableThemeOption
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.ui.components.CardBackView
import com.r2vstudios.trump.ui.components.AnimojiAvatar
import com.r2vstudios.trump.ui.components.AchievementBadgeArtwork
import com.r2vstudios.trump.ui.components.AchievementBadgeType
import com.r2vstudios.trump.ui.components.GoldCoinBadge
import com.r2vstudios.trump.ui.components.RewardShimmerOverlay
import com.r2vstudios.trump.ui.components.EditProfileDialog
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.TableSurfaceBackdrop
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.TrumpTheme
import java.time.LocalDate
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInResult
import com.r2vstudios.trump.ui.screens.auth.GoogleGLogo

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    stats: PlayerStats,
    preferences: AppPreferences,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onGoogleSignIn: (GoogleSignInResult) -> Unit = {},
    isFirebaseConfigured: Boolean = false,
    isAccountBusy: Boolean = false,
    accountStatusMessage: String? = null,
    onOpenAccount: () -> Unit = {},
    onEditProfile: (() -> Unit)? = null,
    popupMode: Boolean = false,
    showBackButton: Boolean = true,
    applyNavigationBarPadding: Boolean = true,
    onBack: () -> Unit
) {
    val tc = TrumpTheme.colors
    var showEditProfileDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val selectedCountry = ProfileCatalog.countryForCode(preferences.countryCode)
    val displayName = userProfile?.displayName ?: stats.displayName.ifBlank { "Player" }

    val rootModifier = if (popupMode) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
    Column(modifier = rootModifier.background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))) {
        if (popupMode) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom)))
                        .height(66.dp)
                        .padding(horizontal = 18.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart).padding(end = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Profile",
                            color = EspressoBtnText,
                            fontFamily = TrumpUiFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (userProfile?.isGuest != false) "Guest profile" else "Cloud synced",
                            color = BrassGoldBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
                        modifier = Modifier.align(Alignment.CenterEnd).size(30.dp).clip(CircleShape)
                            .clickable(onClick = onBack)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Profile", tint = EspressoBtnText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth().height(2.dp)
                        .background(Brush.horizontalGradient(listOf(BrassGold, BrassGoldBright, BrassGold)))
                )
            }
        } else {
            Surface(
                color = tc.surface.copy(alpha = 0.98f),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                    Box(modifier = Modifier.fillMaxWidth().height(82.dp).padding(horizontal = 10.dp)) {
                        if (showBackButton) {
                            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).size(48.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tc.textPrimary)
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.Center)) {
                            Text("PROFILE", color = tc.textPrimary, fontFamily = TrumpUiFontFamily, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.2.sp, textAlign = TextAlign.Center)
                            Text(if (userProfile?.isGuest != false) "Guest profile" else "Cloud synced", color = tc.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        }
                    }
                    HorizontalDivider(color = tc.border.copy(alpha = 0.55f), thickness = 1.dp)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (popupMode) Modifier else Modifier.weight(1f))
                .then(if (applyNavigationBarPadding) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ProfileIdentityCard(
                displayName = displayName,
                selectedCountry = selectedCountry,
                userProfile = userProfile,
                preferences = preferences,
                onEdit = { if (popupMode && onEditProfile != null) onEditProfile() else showEditProfileDialog = true }
            )
            ProfileProgressStrip(stats)
            ProfileHubAction(
                icon = Icons.Filled.ManageAccounts,
                title = "Account & sync",
                subtitle = if (userProfile?.isGuest == false) {
                    userProfile.email ?: "Progress synced to your account"
                } else {
                    "Guest account · progress stays on this device"
                },
                onClick = onOpenAccount
            )
            ProfileHubAction(
                icon = Icons.Filled.Share,
                title = "Share profile",
                subtitle = "Invite a friend to challenge you",
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Join me for a game of Trump! Player ID: ${userProfile?.uid.orEmpty()}")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share your profile"))
                }
            )
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            currentName = displayName,
            currentAvatar = preferences.avatarIcon,
            useCustomAvatar = preferences.useCustomAvatar,
            photoUrl = userProfile?.photoUrl,
            currentCountryCode = preferences.countryCode,
            currentCountryVisibleInOnline = preferences.showCountryInOnline,
            unlockedAvatars = stats.unlockedAvatars,
            isGuest = userProfile?.isGuest ?: true,
            email = userProfile?.email,
            onDismiss = { showEditProfileDialog = false },
            onSave = { newName, newAvatar, customMode, newCountryCode, showCountryOnline ->
                onUpdatePreferences {
                    it.copy(
                        avatarIcon = newAvatar,
                        useCustomAvatar = customMode,
                        countryCode = newCountryCode,
                        showCountryInOnline = showCountryOnline
                    )
                }
                if (newName.isNotBlank() && newName != userProfile?.displayName) {
                    onSaveDisplayName(newName)
                }
                showEditProfileDialog = false
            }
        )
    }
}

@Composable
private fun ProfileHubAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(shape = CircleShape, color = tc.goldSoft, modifier = Modifier.size(38.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tc.gold, modifier = Modifier.size(19.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, color = tc.textSecondary, fontSize = 10.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text("›", color = tc.gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProfileProgressStrip(stats: PlayerStats) {
    val tc = TrumpTheme.colors
    val xp = stats.experiencePoints.coerceAtLeast(0)
    val level = xp / 100 + 1
    val levelProgress = (xp % 100) / 100f
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("LEVEL $level", color = tc.gold, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.7.sp)
                Text("${stats.gamesWon} wins", color = tc.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text("${stats.bidAccuracyPercent}% exact", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
            LinearProgressIndicator(
                progress = { levelProgress },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = tc.gold,
                trackColor = tc.goldSoft
            )
            Text("$xp XP · ${100 - xp % 100} XP to level ${level + 1}", color = tc.textSecondary, fontSize = 9.sp)
        }
    }
}

@Composable
private fun ProfileIdentityCard(
    displayName: String,
    selectedCountry: CountryOption?,
    userProfile: UserProfile?,
    preferences: AppPreferences,
    onEdit: () -> Unit
) {
    val tc = TrumpTheme.colors
    val clipboard = LocalClipboardManager.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                onClick = onEdit,
                shape = RoundedCornerShape(9.dp),
                color = CreamSurface,
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.58f)),
                modifier = Modifier.size(62.dp)
                ) {
                UserAvatarContent(
                    photoUrl = if (preferences.useCustomAvatar) null else userProfile?.photoUrl,
                    fallbackText = preferences.avatarIcon.ifBlank { displayName.trim().take(1).uppercase().ifEmpty { "P" } },
                    fallbackColor = tc.textPrimary,
                    fallbackFontSize = 24.sp,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(displayName, color = tc.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                selectedCountry?.let { Text("${it.flag} ${it.name}", color = tc.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                userProfile?.uid?.let { uid ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ID  ${uid.takeLast(10).uppercase()}",
                            color = tc.gold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.35.sp,
                            maxLines = 1
                        )
                        IconButton(
                            onClick = { clipboard.setText(AnnotatedString(uid)) },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy player ID", tint = tc.gold, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = tc.surfaceElevated,
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.58f)),
                modifier = Modifier.clip(RoundedCornerShape(7.dp)).clickable(onClick = onEdit)
            ) {
                Box(
                    modifier = Modifier.size(34.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit profile", tint = tc.gold, modifier = Modifier.size(16.dp))
                }
                }
            }
        }
    }
}

@Composable
fun ProgressScreen(
    stats: PlayerStats,
    onPlayFirstMatch: () -> Unit,
    onPlayBadgeMatch: () -> Unit = onPlayFirstMatch
) {
    val tc = TrumpTheme.colors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(58.dp)) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "PROGRESS",
                    color = tc.textPrimary,
                    fontFamily = TrumpUiFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "Your stats and milestones",
                    color = tc.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
            Surface(
                shape = RoundedCornerShape(11.dp),
                color = tc.goldSoft,
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.55f)),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    GoldCoinBadge(size = 24.dp)
                    Text("${stats.coins}", color = tc.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        RewardsProgressCard(stats, onPlayFirstMatch)

        PerformanceStatsSection(stats = stats, onPlayFirstMatch = onPlayFirstMatch)

        ProfileBadgeShelf(stats = stats, onPlayMatch = onPlayBadgeMatch)
    }
}

@Composable
private fun RewardsProgressCard(stats: PlayerStats, onPlayQuest: () -> Unit) {
    val tc = TrumpTheme.colors
    val questComplete = stats.dailyCoinQuestEpochDay == LocalDate.now().toEpochDay()
    var minutesUntilReset by remember { mutableIntStateOf(minutesUntilDailyReset().toInt()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            minutesUntilReset = minutesUntilDailyReset().toInt()
        }
    }
    val resetText = "Resets in ${minutesUntilReset / 60}h ${minutesUntilReset % 60}m"
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tc.surface,
        border = BorderStroke(1.2.dp, tc.gold.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("DAILY QUEST", color = tc.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (questComplete) tc.exactGreen.copy(alpha = 0.12f) else tc.goldSoft,
                    border = BorderStroke(1.dp, if (questComplete) tc.exactGreen.copy(alpha = 0.55f) else tc.gold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = if (questComplete) "1 / 1 DONE" else "0 / 1",
                        color = if (questComplete) tc.exactGreen else tc.gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (questComplete) tc.exactGreen.copy(alpha = 0.13f) else tc.goldSoft,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (questComplete) Icons.Filled.CheckCircle else Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (questComplete) tc.exactGreen else tc.gold,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (questComplete) "Exact bid complete!" else "Land an exact bid",
                        color = tc.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (questComplete) "You earned 10 coins today" else "Make an exact bid in a match to earn 10 coins",
                        color = tc.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
                if (!questComplete) {
                    TactileGameButton(
                        text = "Play",
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = onPlayQuest
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        GoldCoinBadge(size = 26.dp)
                        RewardShimmerOverlay(
                            enabled = questComplete,
                            modifier = Modifier.size(22.dp),
                            shape = CircleShape
                        )
                    }
                    Text("+10 coins", color = tc.gold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                Text(resetText, color = tc.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

private fun minutesUntilDailyReset(): Long {
    val now = LocalDateTime.now()
    val nextReset = LocalDate.now().plusDays(1).atStartOfDay()
    return Duration.between(now, nextReset).toMinutes().coerceAtLeast(0)
}

@Composable
fun StatsScreen(
    stats: PlayerStats,
    history: List<MatchHistoryEntry>,
    onBack: () -> Unit,
    onPlayFirstMatch: () -> Unit
) {
    val tc = TrumpTheme.colors
    var showAllHistory by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = tc.textPrimary
                )
            }
            Column {
                Text(
                    text = "STATS",
                    color = tc.textPrimary,
                    fontFamily = TrumpUiFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "Your match record and recent results",
                    color = tc.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        StatsAndHistorySection(
            stats = stats,
            history = history,
            showAllHistory = showAllHistory,
            onToggleShowAllHistory = { showAllHistory = !showAllHistory },
            onPlayFirstMatch = onPlayFirstMatch
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun StatsAndHistorySection(
    stats: PlayerStats,
    history: List<MatchHistoryEntry>,
    showAllHistory: Boolean,
    onToggleShowAllHistory: () -> Unit,
    onPlayFirstMatch: () -> Unit
) {
    PerformanceStatsSection(stats = stats, onPlayFirstMatch = onPlayFirstMatch)
    if (stats.gamesPlayed == 0) return

    val tc = TrumpTheme.colors

    // Recent Matches List
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "RECENT MATCHES",
            color = tc.textSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
        if (history.size > 5) {
            Text(
                text = if (showAllHistory) "Show fewer" else "Show all (${history.size})",
                color = tc.gold,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .clickable(onClick = onToggleShowAllHistory)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }

    if (history.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = tc.surface,
            border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "No recent matches recorded yet.",
                color = tc.textSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(16.dp)
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = tc.surface,
            border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            val visibleEntries = history.take(if (showAllHistory) history.size else 5)
            Column(modifier = Modifier.fillMaxWidth()) {
                visibleEntries.forEachIndexed { index, entry ->
                    RecentMatchRow(entry = entry)
                    if (index < visibleEntries.lastIndex) {
                        HorizontalDivider(
                            color = tc.border.copy(alpha = 0.3f),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformanceStatsSection(stats: PlayerStats, onPlayFirstMatch: () -> Unit) {
    val tc = TrumpTheme.colors
    if (stats.gamesPlayed == 0) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = tc.surface,
            border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.48f)),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Play your first match to start your record",
                    color = tc.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Your win rate, exact bids, streaks, and match history will appear here.",
                    color = tc.textSecondary,
                    fontSize = 12.5.sp
                )
                TactileGameButton(
                    text = "Play Guided Match",
                    tone = TactileButtonTone.PRIMARY,
                    height = 46.dp,
                    onClick = onPlayFirstMatch,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    UnifiedPerformanceCard(stats = stats)
}

@Composable
private fun UnifiedPerformanceCard(stats: PlayerStats) {
    val tc = TrumpTheme.colors
    val animatedWinRate by animateFloatAsState(
        targetValue = (stats.winRatePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 900),
        label = "profileWinRate"
    )

    Surface(
        shape = RoundedCornerShape(9.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.5f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.size(84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 7.5.dp.toPx()
                        val diameter = size.minDimension - strokeWidth
                        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                        val arcSize = Size(diameter, diameter)
                        drawArc(
                            color = tc.border.copy(alpha = 0.55f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = tc.gold,
                            startAngle = -90f,
                            sweepAngle = animatedWinRate * 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stats.winRatePercent}%",
                            color = tc.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = "WIN RATE",
                            color = tc.textSecondary,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(72.dp)
                        .background(tc.border.copy(alpha = 0.55f))
                )

                // Clean 2x2 Key Metrics right next to Win Rate Ring
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactMetric(
                            label = "Matches Won",
                            value = "${stats.gamesWon}/${stats.gamesPlayed}",
                            valueColor = tc.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        CompactMetric(
                            label = "Exact Bids",
                            value = "${stats.bidAccuracyPercent}%",
                            valueColor = tc.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompactMetric(
                            label = "Best Match",
                            value = "${stats.bestMatchScore} pts",
                            valueColor = tc.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        CompactMetric(
                            label = "Win Streak",
                            value = "${stats.currentWinStreak}",
                            valueColor = tc.textPrimary,
                            modifier = Modifier.weight(1f),
                            detail = "Best: ${stats.bestWinStreak}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetric(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    detail: String? = null
) {
    val tc = TrumpTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            color = tc.textSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        detail?.let {
            Text(
                text = it,
                color = tc.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentMatchRow(entry: MatchHistoryEntry) {
    val tc = TrumpTheme.colors
    val modeTitle = when (entry.mode) {
        GameMode.ONLINE_MULTIPLAYER -> "Online"
        GameMode.SINGLE_PLAYER -> "Vs Bots"
        GameMode.PASS_AND_PLAY -> "Pass & Play"
    }
    val isFirst = entry.rankPosition == 1

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isFirst) tc.goldSoft else tc.surfaceElevated,
                border = BorderStroke(1.dp, if (isFirst) tc.gold else tc.border.copy(alpha = 0.55f)),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isFirst) "🏆" else "#${entry.rankPosition}",
                        color = if (isFirst) tc.gold else tc.textSecondary,
                        fontSize = if (isFirst) 15.sp else 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "$modeTitle • ${entry.roundsPlayed} rounds",
                    color = tc.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${entry.exactBidsInMatch} exact bid${if (entry.exactBidsInMatch == 1) "" else "s"}",
                    color = tc.textSecondary,
                    fontSize = 11.5.sp
                )
            }
        }
        Text(
            text = if (entry.finalScore >= 0) "+${entry.finalScore} pts" else "${entry.finalScore} pts",
            color = if (entry.finalScore >= 0) tc.exactGreen else tc.dangerCoral,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun CollectionAndBadgesSection(
    stats: PlayerStats,
    onPlayPracticeMatch: () -> Unit,
    preferences: AppPreferences,
    onSelectCardBack: (String) -> Unit,
    onSelectTableTheme: (TableThemeOption) -> Unit
) {
    ProfileBadgeShelf(stats = stats, onPlayMatch = onPlayPracticeMatch)
    CollectionShowcase(
        stats = stats,
        preferences = preferences,
        onSelectCardBack = onSelectCardBack,
        onSelectTableTheme = onSelectTableTheme
    )
}

@Composable
private fun ProfileBadgeShelf(stats: PlayerStats, onPlayMatch: () -> Unit) {
    val tc = TrumpTheme.colors
    val badges = listOf(
        ProfileBadge("First match", stats.gamesPlayed > 0, stats.gamesPlayed.coerceAtMost(1), 1, "Finish your first match", "Play a match", "matches", AchievementBadgeType.FIRST_MATCH, "First match complete"),
        ProfileBadge("Exact bid", stats.exactBidsHit > 0, stats.exactBidsHit.coerceAtMost(1), 1, "Call and win your bid", "Play a match", "exact bids", AchievementBadgeType.EXACT_BID, "Exact bid landed!"),
        ProfileBadge("3-win streak", stats.bestWinStreak >= 3, stats.bestWinStreak.coerceAtMost(3), 3, "Win 3 matches in a row", "Play a match", "wins", AchievementBadgeType.WIN_STREAK, "Three straight wins!")
    )
    val displayedBadgeCount = badges.size + 1 // Includes the visible "Coming soon" badge slot.
    var selectedBadgeLabel by remember { mutableStateOf<String?>(null) }
    val selectedBadge = badges.firstOrNull { it.label == selectedBadgeLabel }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Badge collection", color = tc.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (badges.any { it.earned }) tc.goldSoft else tc.surfaceElevated,
                border = BorderStroke(1.dp, if (badges.any { it.earned }) tc.gold.copy(alpha = 0.55f) else tc.border)
            ) {
                Text(
                    "${badges.count { it.earned }} / $displayedBadgeCount EARNED",
                    color = if (badges.any { it.earned }) tc.gold else tc.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            badges.chunked(2).forEach { rowBadges ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowBadges.forEach { badge ->
                        val selected = selectedBadgeLabel == badge.label
                        val progress = (badge.progress.toFloat() / badge.goal).coerceIn(0f, 1f)
                        val badgePrimaryText = if (badge.earned) Color(0xFF2B1E14) else tc.textPrimary
                        val badgeSecondaryText = if (badge.earned) Color(0xFF6E5641) else tc.textSecondary
                        Surface(
                            onClick = { selectedBadgeLabel = if (selected) null else badge.label },
                            shape = RoundedCornerShape(16.dp),
                            color = if (badge.earned) Color(0xFFFFFBF4) else tc.surfaceElevated,
                            border = BorderStroke(
                                width = if (selected || badge.earned) 1.6.dp else 1.dp,
                                color = when {
                                    selected -> tc.goldBright
                                    badge.earned -> tc.gold.copy(alpha = 0.88f)
                                    else -> tc.border.copy(alpha = 0.72f)
                                }
                            ),
                            modifier = Modifier.weight(1f).height(164.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AchievementBadgeArtwork(type = badge.artwork, earned = badge.earned, size = 48.dp)
                                Text(
                                    badge.label,
                                    color = badgePrimaryText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    if (badge.earned) badge.earnedMessage else badge.requirement,
                                    color = badgeSecondaryText,
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.weight(1f))
                                if (badge.earned) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = tc.exactGreen.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, tc.exactGreen.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = tc.exactGreen, modifier = Modifier.size(14.dp))
                                            Text("EARNED", color = tc.exactGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${badge.progress} / ${badge.goal} ${badge.progressUnit}", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = tc.textSecondary, modifier = Modifier.size(13.dp))
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        color = tc.gold,
                                        trackColor = tc.border.copy(alpha = 0.5f),
                                        strokeCap = StrokeCap.Round,
                                        drawStopIndicator = {},
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }
                    }
                    if (rowBadges.size == 1) ComingSoonBadgeCard(modifier = Modifier.weight(1f))
                }
            }
        }

        selectedBadge?.let { badge ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tc.surface,
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.38f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(badge.label, color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        if (badge.earned) badge.earnedMessage else "${badge.requirement} · ${badge.progress} of ${badge.goal} ${badge.progressUnit} so far.",
                        color = tc.textSecondary,
                        fontSize = 12.sp
                    )
                    if (!badge.earned) {
                        TactileGameButton(
                            text = "${badge.actionLabel}  →",
                            tone = TactileButtonTone.PRIMARY,
                            height = 48.dp,
                            onClick = onPlayMatch,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private data class ProfileBadge(
    val label: String,
    val earned: Boolean,
    val progress: Int,
    val goal: Int,
    val requirement: String,
    val actionLabel: String,
    val progressUnit: String,
    val artwork: AchievementBadgeType,
    val earnedMessage: String
)

@Composable
private fun ComingSoonBadgeCard(modifier: Modifier = Modifier) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = tc.surfaceElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.38f)),
        modifier = modifier.height(164.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AnimojiAvatar(
                icon = "✨",
                modifier = Modifier.size(48.dp)
            )
            Text("Coming soon", color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(
                "More badges on the way",
                color = tc.textSecondary,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            Text("STAY TUNED", color = tc.gold, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun CollectionShowcase(
    stats: PlayerStats,
    preferences: AppPreferences,
    onSelectCardBack: (String) -> Unit,
    onSelectTableTheme: (TableThemeOption) -> Unit
) {
    val tc = TrumpTheme.colors
    val cardBacks = ProfileCatalog.CARD_BACK_STYLES.filter { it.first in stats.unlockedCardBacks }
    val themes = TableThemeOption.entries.filter { it.name in stats.unlockedTableThemes }
    val activeTheme = TableThemeOption.fromKey(preferences.tableTheme)
    val activeCardBackLabel = ProfileCatalog.cardBackLabelFor(preferences.cardBackStyle)

    Surface(
        shape = RoundedCornerShape(9.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("PERSONALIZE", color = tc.gold, fontSize = 11.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text(
                    text = "Earn more by playing and learning",
                    color = tc.textSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Live Tabletop Preview combining active Card Back & Table Theme
            CollectionLiveTablePreview(
                theme = activeTheme,
                cardBackStyle = preferences.cardBackStyle,
                cardBackLabel = activeCardBackLabel
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CARD DECKS", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    cardBacks.forEach { (style, label) ->
                        val isSelected = preferences.cardBackStyle == style
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectCardBack(style) }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isSelected) tc.goldSoft else Color.Transparent)
                                    .padding(2.dp)
                            ) {
                                CardBackView(width = 44.dp, height = 62.dp, style = style)
                            }
                            Text(
                                text = label,
                                color = if (isSelected) tc.gold else tc.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("BOARDS", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    themes.forEach { theme ->
                        val isSelected = activeTheme == theme
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onSelectTableTheme(theme) }
                                .padding(2.dp)
                        ) {
                            TableThemeThumbnail(theme = theme, selected = isSelected)
                            Text(
                                text = theme.displayName,
                                color = if (isSelected) tc.gold else tc.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun CollectionLiveTablePreview(
    theme: TableThemeOption,
    cardBackStyle: String,
    cardBackLabel: String
) {
    val tc = TrumpTheme.colors
    val sheenTransition = rememberInfiniteTransition(label = "profileCollectionSheen")
    val sheenPosition by sheenTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing)
        ),
        label = "profileCollectionSheenPosition"
    )
    Surface(
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(1.3.dp, tc.gold.copy(alpha = 0.8f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            TableSurfaceBackdrop(
                tableTheme = theme,
                modifier = Modifier.fillMaxSize(),
                grainStreaks = 12,
                watermarkSize = 44.sp,
                watermarkAlphaScale = 1.6f
            )
            Text(
                text = "♠",
                color = Color.White.copy(alpha = 0.055f),
                fontSize = 82.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer { rotationZ = -14f }
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = sheenPosition * size.width
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.035f),
                            BrassGold.copy(alpha = 0.075f),
                            Color.Transparent
                        ),
                        start = Offset(centerX - size.width * 0.22f, 0f),
                        end = Offset(centerX + size.width * 0.22f, size.height)
                    )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "ACTIVE TABLE",
                        color = BrassGold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "$cardBackLabel Deck",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = theme.displayName,
                        color = Color.White.copy(alpha = 0.82f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy((-14).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CardBackView(
                        width = 44.dp,
                        height = 62.dp,
                        style = cardBackStyle,
                        modifier = Modifier.graphicsLayer { rotationZ = -8f }
                    )
                    PlayingCardView(
                        card = Card(Suit.SPADES, Rank.ACE),
                        width = 44.dp,
                        height = 62.dp,
                        isWinnerGlow = true,
                        modifier = Modifier.graphicsLayer { rotationZ = 7f }
                    )
                }
            }
        }
    }
}

@Composable
private fun TableThemeThumbnail(
    theme: TableThemeOption,
    selected: Boolean
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) tc.gold else tc.gold.copy(alpha = 0.3f)
        ),
        modifier = Modifier.size(width = 104.dp, height = 62.dp)
    ) {
        TableSurfaceBackdrop(
            tableTheme = theme,
            modifier = Modifier.fillMaxSize(),
            grainStreaks = 9,
            watermarkSize = 24.sp,
            watermarkAlphaScale = 1.6f
        )
    }
}
