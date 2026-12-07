package com.r2vstudios.trump.ui.screens.profile

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.Card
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
    history: List<MatchHistoryEntry>,
    preferences: AppPreferences,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onBack: () -> Unit,
    onEditAccount: () -> Unit,
    onPlayFirstMatch: () -> Unit = {}
) {
    val tc = TrumpTheme.colors
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAllHistory by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Stats & History, 1 = Collection & Badges

    val selectedCountry = ProfileCatalog.countryForCode(preferences.countryCode)
    val displayName = userProfile?.displayName ?: stats.displayName.ifBlank { "Player" }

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
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = tc.textPrimary
                    )
                }
                Column {
                    Text(
                        text = "PROFILE",
                        color = tc.textPrimary,
                        fontFamily = TrumpUiFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = if (userProfile?.isGuest != false) "Guest profile · Level ${stats.level}" else "Cloud synced · Level ${stats.level}",
                        color = tc.textSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.surface,
                border = BorderStroke(1.2.dp, tc.border),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onEditAccount)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ManageAccounts,
                        contentDescription = null,
                        tint = tc.gold,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Account",
                        color = tc.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Compact Identity + Level Summary Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = tc.surface,
            border = BorderStroke(1.3.dp, tc.gold),
            shadowElevation = 5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = CreamSurface,
                        border = BorderStroke(1.5.dp, tc.gold),
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .clickable { showEditProfileDialog = true }
                    ) {
                        UserAvatarContent(
                            photoUrl = if (preferences.useCustomAvatar) null else userProfile?.photoUrl,
                            fallbackText = preferences.avatarIcon.ifBlank {
                                displayName.trim().take(1).uppercase().ifEmpty { "P" }
                            },
                            fallbackColor = tc.textPrimary,
                            fallbackFontSize = 24.sp
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = displayName,
                            color = tc.textPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                selectedCountry == null -> "Country private"
                                preferences.showCountryInOnline -> "${selectedCountry.flag} ${selectedCountry.name} · Public"
                                else -> "${selectedCountry.flag} ${selectedCountry.name} · Private"
                            },
                            color = tc.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tc.surfaceElevated,
                        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showEditProfileDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit profile",
                                tint = tc.gold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Edit",
                                color = tc.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                HorizontalDivider(color = tc.border.copy(alpha = 0.35f))

                // Level & XP Progress Strip
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Level ${stats.level} · ${stats.experiencePoints} XP",
                            color = tc.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum")
                        )
                        if (stats.currentDailyStreak > 0) {
                            Text(
                                text = "🔥 ${stats.currentDailyStreak}d streak",
                                color = tc.gold,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (stats.levelProgressPercent / 100f).coerceIn(0f, 1f) },
                        color = tc.gold,
                        trackColor = tc.bgWarm,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }

        // Clean 2-Section Switcher to avoid clutter & endless scrolling
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = tc.surface,
            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Stats & History", "Collection & Badges").forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) tc.ctaTop else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, tc.gold) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedTab = idx }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) tc.ctaText else tc.textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (selectedTab == 0) {
            StatsAndHistorySection(
                stats = stats,
                history = history,
                showAllHistory = showAllHistory,
                onToggleShowAllHistory = { showAllHistory = !showAllHistory },
                onPlayFirstMatch = onPlayFirstMatch
            )
        } else {
            CollectionAndBadgesSection(
                stats = stats,
                preferences = preferences,
                onSelectCardBack = { style -> onUpdatePreferences { it.copy(cardBackStyle = style) } },
                onSelectTableTheme = { theme -> onUpdatePreferences { it.copy(tableTheme = theme.name) } }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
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
            shape = RoundedCornerShape(18.dp),
            color = tc.surface,
            border = BorderStroke(1.3.dp, tc.gold),
            shadowElevation = 4.dp,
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
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleShowAllHistory)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }

    if (history.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = tc.surface,
            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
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
            shape = RoundedCornerShape(18.dp),
            color = tc.surface,
            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.8f)),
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
        shape = RoundedCornerShape(20.dp),
        color = tc.surface,
        border = BorderStroke(1.2.dp, tc.gold.copy(alpha = 0.85f)),
        shadowElevation = 4.dp,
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
    preferences: AppPreferences,
    onSelectCardBack: (String) -> Unit,
    onSelectTableTheme: (TableThemeOption) -> Unit
) {
    ProfileBadgeShelf(stats = stats)
    CollectionShowcase(
        stats = stats,
        preferences = preferences,
        onSelectCardBack = onSelectCardBack,
        onSelectTableTheme = onSelectTableTheme
    )
}

@Composable
private fun ProfileBadgeShelf(stats: PlayerStats) {
    val tc = TrumpTheme.colors
    val badges = listOf(
        ProfileBadge("🎴", "First match", stats.gamesPlayed > 0, "Play 1 match"),
        ProfileBadge("🎯", "Exact bid", stats.exactBidsHit > 0, "Call and win your bid"),
        ProfileBadge("🔥", "3-win streak", stats.bestWinStreak >= 3, "Win 3 matches in a row")
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.8f)),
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
                    text = "${badges.count { it.earned }}/${badges.size} earned",
                    color = tc.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            badges.forEachIndexed { index, badge ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (badge.earned) tc.goldSoft else tc.surfaceElevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (badge.earned) tc.gold else tc.border.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (badge.earned) badge.symbol else "🔒",
                                fontSize = 16.sp
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = badge.label,
                            color = if (badge.earned) tc.textPrimary else tc.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!badge.earned) {
                            Text(
                                text = badge.requirement,
                                color = tc.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (badge.earned) tc.exactGreen.copy(alpha = 0.14f) else tc.surfaceElevated
                    ) {
                        Text(
                            text = if (badge.earned) "✓ Earned" else "Locked",
                            color = if (badge.earned) tc.exactGreen else tc.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
                if (index < badges.lastIndex) {
                    HorizontalDivider(color = tc.border.copy(alpha = 0.28f))
                }
            }
        }
    }
}

private data class ProfileBadge(
    val symbol: String,
    val label: String,
    val earned: Boolean,
    val requirement: String
)

@Composable
private fun CollectionShowcase(
    stats: PlayerStats,
    preferences: AppPreferences,
    onSelectCardBack: (String) -> Unit,
    onSelectTableTheme: (TableThemeOption) -> Unit
) {
    val tc = TrumpTheme.colors
    val ownedAvatars = ProfileCatalog.availableAvatarsFor(stats.unlockedAvatars)
    val cardBacks = ProfileCatalog.CARD_BACK_STYLES.filter { it.first in stats.unlockedCardBacks }
    val themes = TableThemeOption.entries.filter { it.name in stats.unlockedTableThemes }
    val activeTheme = TableThemeOption.fromKey(preferences.tableTheme)
    val activeCardBackLabel = ProfileCatalog.cardBackLabelFor(preferences.cardBackStyle)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("YOUR COLLECTION", color = tc.gold, fontSize = 11.5.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text(
                    text = "${ownedAvatars.size} chars · ${cardBacks.size} backs · ${themes.size} themes",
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
                Text("CARD BACKS", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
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
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectCardBack(style) }
                                .padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) tc.goldSoft else Color.Transparent)
                                    .padding(2.dp)
                            ) {
                                CardBackView(width = 44.dp, height = 62.dp, style = style)
                            }
                            Text(
                                text = if (isSelected) "✓ $label" else label,
                                color = if (isSelected) tc.gold else tc.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("TABLE THEMES", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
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
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { onSelectTableTheme(theme) }
                                .padding(2.dp)
                        ) {
                            TableThemeThumbnail(theme = theme, selected = isSelected)
                            Text(
                                text = if (isSelected) "✓ ${theme.displayName}" else theme.displayName,
                                color = if (isSelected) tc.gold else tc.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Text(
                text = "Characters unlocked (${ownedAvatars.size}): ${ownedAvatars.joinToString(" ")}",
                color = tc.textSecondary,
                fontSize = 11.5.sp
            )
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
    Surface(
        shape = RoundedCornerShape(14.dp),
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
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) tc.gold else tc.border.copy(alpha = 0.7f)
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
