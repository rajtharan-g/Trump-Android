package com.r2vstudios.trump.ui.screens.profile

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.MailOutline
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboardManager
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
import com.r2vstudios.trump.ui.components.EditProfileDialog
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.TableSurfaceBackdrop
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    stats: PlayerStats,
    preferences: AppPreferences,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onPlayPracticeMatch: () -> Unit,
    showBackButton: Boolean = true,
    applyNavigationBarPadding: Boolean = true,
    unreadNotificationsCount: Int = 0,
    mailCount: Int = 0,
    onOpenNotifications: (() -> Unit)? = null,
    onOpenMail: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val tc = TrumpTheme.colors
    var showEditProfileDialog by remember { mutableStateOf(false) }

    val selectedCountry = ProfileCatalog.countryForCode(preferences.countryCode)
    val displayName = userProfile?.displayName ?: stats.displayName.ifBlank { "Player" }
    var activeSection by remember { mutableStateOf(ProfileSection.INFO) }
    var activeInfoTab by remember { mutableStateOf(ProfileInfoTab.BASIC_INFO) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
    ) {
        // Framed Top Navigation Bar matching Leaderboard & Trick School
        Surface(
            color = tc.surface.copy(alpha = 0.98f),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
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
                            text = "PROFILE",
                            color = tc.textPrimary,
                            fontFamily = TrumpUiFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.2.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (userProfile?.isGuest != false) "Guest profile" else "Cloud synced",
                            color = tc.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (onOpenNotifications != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications",
                                    tint = if (unreadNotificationsCount > 0) tc.gold else tc.textPrimary
                                )
                            }
                            if (unreadNotificationsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 10.dp, end = 10.dp)
                                        .size(8.dp)
                                        .background(tc.dangerCoral, CircleShape)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = tc.border.copy(alpha = 0.55f), thickness = 1.dp)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (applyNavigationBarPadding) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
        ) {
            val wideLayout = maxWidth >= 600.dp
            Row(Modifier.fillMaxSize()) {
                if (wideLayout) {
                    ProfileSectionNavigation(
                        activeSection = activeSection,
                        mailCount = mailCount,
                        onSelect = { section ->
                            if (section == ProfileSection.MAIL && onOpenMail != null) onOpenMail()
                            else activeSection = section
                        },
                        vertical = true
                    )
                }

                Column(Modifier.weight(1f).fillMaxSize()) {
                    if (!wideLayout) {
                        ProfileSectionNavigation(
                            activeSection = activeSection,
                            mailCount = mailCount,
                            onSelect = { section ->
                                if (section == ProfileSection.MAIL && onOpenMail != null) onOpenMail()
                                else activeSection = section
                            },
                            vertical = false
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = if (wideLayout) 18.dp else 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (activeSection) {
                            ProfileSection.INFO -> {
                                ProfileInfoNavigation(activeInfoTab, onSelect = { activeInfoTab = it })
                                if (activeInfoTab == ProfileInfoTab.BASIC_INFO) {
                                    ProfileIdentityCard(
                                        displayName = displayName,
                                        stats = stats,
                                        selectedCountry = selectedCountry,
                                        userProfile = userProfile,
                                        preferences = preferences,
                                        onEdit = { showEditProfileDialog = true }
                                    )
                                    ProfileStatsSummary(stats)
                                } else {
                                    ProfileBadgeShelf(stats = stats, onPlayPracticeMatch = onPlayPracticeMatch)
                                }
                            }
                            ProfileSection.PERSONALIZE -> CollectionShowcase(
                                stats = stats,
                                preferences = preferences,
                                onSelectCardBack = { style -> onUpdatePreferences { it.copy(cardBackStyle = style) } },
                                onSelectTableTheme = { theme -> onUpdatePreferences { it.copy(tableTheme = theme.name) } }
                            )
                            ProfileSection.MAIL -> {
                                Text(
                                    "Your mailbox is quiet. The Trump Club team must be busy at the table.",
                                    color = tc.textSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }
            }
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

private enum class ProfileSection(val label: String) {
    INFO("Info"), PERSONALIZE("Personalize"), MAIL("Mail")
}

private enum class ProfileInfoTab(val label: String) {
    BASIC_INFO("Basic info"), BADGES("Badges")
}

@Composable
private fun ProfileSectionNavigation(
    activeSection: ProfileSection,
    mailCount: Int,
    onSelect: (ProfileSection) -> Unit,
    vertical: Boolean
) {
    val tc = TrumpTheme.colors
    if (vertical) {
        Column(
            modifier = Modifier.width(122.dp).padding(start = 10.dp, end = 8.dp, top = 18.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ProfileSection.entries.forEach { section ->
                ProfileSectionTab(section, activeSection == section, mailCount, Modifier.fillMaxWidth(), onSelect)
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ProfileSection.entries.forEach { section ->
                ProfileSectionTab(section, activeSection == section, mailCount, Modifier.weight(1f), onSelect)
            }
        }
    }
}

@Composable
private fun ProfileSectionTab(
    section: ProfileSection,
    selected: Boolean,
    mailCount: Int,
    modifier: Modifier,
    onSelect: (ProfileSection) -> Unit
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) tc.ctaTop else tc.surface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, if (selected) tc.gold.copy(alpha = 0.8f) else tc.border.copy(alpha = 0.62f)),
        modifier = modifier.clip(RoundedCornerShape(8.dp)).clickable { onSelect(section) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = section.label.uppercase(),
                color = if (selected) tc.ctaText else tc.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.35.sp,
                maxLines = 1
            )
            if (section == ProfileSection.MAIL && mailCount > 0) {
                Text(" $mailCount", color = if (selected) tc.ctaText else tc.gold, fontSize = 8.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun ProfileInfoNavigation(activeTab: ProfileInfoTab, onSelect: (ProfileInfoTab) -> Unit) {
    val tc = TrumpTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        ProfileInfoTab.entries.forEach { tab ->
            val selected = tab == activeTab
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = if (selected) tc.surfaceElevated else Color.Transparent,
                border = BorderStroke(1.dp, if (selected) tc.gold.copy(alpha = 0.72f) else tc.border.copy(alpha = 0.5f)),
                modifier = Modifier.clip(RoundedCornerShape(7.dp)).clickable { onSelect(tab) }
            ) {
                Text(
                    tab.label.uppercase(),
                    color = if (selected) tc.gold else tc.textSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.65.sp,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileIdentityCard(
    displayName: String,
    stats: PlayerStats,
    selectedCountry: CountryOption?,
    userProfile: UserProfile?,
    preferences: AppPreferences,
    onEdit: () -> Unit
) {
    val tc = TrumpTheme.colors
    val clipboard = LocalClipboardManager.current
    val level = (preferences.avatarIcon.length + 1).coerceAtLeast(1)
    val levelProgress = (stats.experiencePoints % 50) / 50f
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
                    Text(
                        text = "ID  ${uid.takeLast(10).uppercase()}  ·  COPY",
                        color = tc.gold,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.35.sp,
                        modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable { clipboard.setText(AnnotatedString(uid)) }.padding(vertical = 2.dp)
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = tc.surfaceElevated,
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.58f)),
                modifier = Modifier.clip(RoundedCornerShape(7.dp)).clickable(onClick = onEdit)
            ) {
                Row(Modifier.padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = tc.gold, modifier = Modifier.size(13.dp))
                    Text("EDIT", color = tc.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = tc.goldSoft,
                    border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.75f)),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(level.toString(), color = tc.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
                LinearProgressIndicator(
                    progress = { levelProgress },
                    color = tc.gold,
                    trackColor = tc.border.copy(alpha = 0.45f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier.weight(1f).height(7.dp).clip(RoundedCornerShape(4.dp))
                )
                Text("XP ${stats.experiencePoints} / ${(level * 50)}", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ProfileStatsSummary(stats: PlayerStats) {
    val tc = TrumpTheme.colors
    val items = listOf(
        "MATCHES" to stats.gamesPlayed.toString(),
        "WINS" to stats.gamesWon.toString(),
        "EXACT" to stats.exactBidsHit.toString(),
        "XP" to stats.experiencePoints.toString()
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("PLAYER RECORD", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        items.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { (label, value) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tc.surface,
                        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.68f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(label, color = tc.textSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                            Text(value, color = tc.gold, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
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

    // Unified Stats Card (no fragmented nested stat cards)
    UnifiedPerformanceCard(stats = stats)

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
                horizontalArrangement = Arrangement.spacedBy(16.dp)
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
                            style = Stroke(width = strokeWidth)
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
                            valueColor = tc.exactGreen,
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
                            valueColor = tc.gold,
                            modifier = Modifier.weight(1f)
                        )
                        CompactMetric(
                            label = "Win Streak",
                            value = "${stats.currentWinStreak} (Best ${stats.bestWinStreak})",
                            valueColor = tc.textPrimary,
                            modifier = Modifier.weight(1f)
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
    modifier: Modifier = Modifier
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
    ProfileBadgeShelf(stats = stats, onPlayPracticeMatch = onPlayPracticeMatch)
    CollectionShowcase(
        stats = stats,
        preferences = preferences,
        onSelectCardBack = onSelectCardBack,
        onSelectTableTheme = onSelectTableTheme
    )
}

@Composable
private fun ProfileBadgeShelf(stats: PlayerStats, onPlayPracticeMatch: () -> Unit) {
    val tc = TrumpTheme.colors
    val badges = listOf(
        ProfileBadge("🏆", "First match", stats.gamesPlayed > 0, stats.gamesPlayed.coerceAtMost(1), 1, "Finish your first match", "Play a match"),
        ProfileBadge("🎯", "Exact bid", stats.exactBidsHit > 0, stats.exactBidsHit.coerceAtMost(1), 1, "Call and win your bid", "Practice a bid"),
        ProfileBadge("🔥", "3-win streak", stats.bestWinStreak >= 3, stats.bestWinStreak.coerceAtMost(3), 3, "Win 3 matches in a row", "Play a match")
    )
    var selectedBadgeLabel by remember { mutableStateOf<String?>(null) }
    val selectedBadge = badges.firstOrNull { it.label == selectedBadgeLabel }
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BADGES",
                    color = tc.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "${badges.count { it.earned }} of ${badges.size} earned",
                    color = tc.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            val badgeScrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(badgeScrollState),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                badges.forEach { badge ->
                    val selected = selectedBadgeLabel == badge.label
                    val tileBorderWidth by animateDpAsState(
                        targetValue = if (selected) 1.7.dp else 1.dp,
                        animationSpec = tween(180),
                        label = "badgeTileBorder_${badge.label}"
                    )
                    Surface(
                        onClick = { selectedBadgeLabel = if (selected) null else badge.label },
                        shape = RoundedCornerShape(9.dp),
                        color = if (badge.earned) tc.goldSoft.copy(alpha = 0.3f) else tc.surface.copy(alpha = 0.9f),
                        border = BorderStroke(
                            width = tileBorderWidth,
                            color = when {
                                selected -> tc.goldBright
                                badge.earned -> tc.gold.copy(alpha = 0.95f)
                                else -> tc.border.copy(alpha = 0.45f)
                            }
                        ),
                        modifier = Modifier.width(148.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier.size(38.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (badge.earned) tc.gold.copy(alpha = 0.18f) else tc.surfaceElevated,
                                        border = BorderStroke(
                                            if (badge.earned) 1.5.dp else 1.dp,
                                            if (badge.earned) tc.goldBright else tc.border.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(text = badge.symbol, fontSize = 22.sp)
                                        }
                                    }
                                    if (!badge.earned) {
                                        Text(
                                            text = "🔒",
                                            fontSize = 9.sp,
                                            modifier = Modifier.align(Alignment.BottomEnd)
                                        )
                                    }
                                }
                                Text(
                                    text = if (badge.earned) "OWNED" else "${badge.progress} / ${badge.goal}",
                                    color = if (badge.earned) tc.goldBright else tc.textSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = badge.label,
                                color = tc.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!badge.earned) {
                                LinearProgressIndicator(
                                    progress = { (badge.progress.toFloat() / badge.goal).coerceIn(0f, 1f) },
                                    color = tc.gold,
                                    trackColor = tc.border.copy(alpha = 0.45f),
                                    strokeCap = StrokeCap.Round,
                                    drawStopIndicator = {},
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = tc.gold.copy(alpha = 0.2f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "IN YOUR COLLECTION",
                                        color = tc.goldBright,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.8.sp,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            selectedBadge?.let { badge ->
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = tc.surfaceElevated,
                    border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = if (badge.earned) "${badge.symbol} ${badge.label} · Collected" else "How to earn ${badge.symbol} ${badge.label}",
                            color = tc.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (badge.earned) "Great play — keep building your collection." else "${badge.requirement} · Progress: ${badge.progress} of ${badge.goal}",
                            color = tc.textSecondary,
                            fontSize = 11.sp
                        )
                        if (!badge.earned) {
                            TactileGameButton(
                                text = badge.actionLabel,
                                tone = TactileButtonTone.PRIMARY,
                                height = 48.dp,
                                onClick = onPlayPracticeMatch,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ProfileBadge(
    val symbol: String,
    val label: String,
    val earned: Boolean,
    val progress: Int,
    val goal: Int,
    val requirement: String,
    val actionLabel: String
)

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
