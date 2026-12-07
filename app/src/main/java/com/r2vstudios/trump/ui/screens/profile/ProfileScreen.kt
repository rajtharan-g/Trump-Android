package com.r2vstudios.trump.ui.screens.profile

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BronzeInlay
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.OakDark
import com.r2vstudios.trump.ui.theme.OakLight
import com.r2vstudios.trump.ui.theme.OakMid
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme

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

    val selectedCountry = ProfileCatalog.countryForCode(preferences.countryCode)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                Text(
                    text = "PROFILE",
                    color = tc.textPrimary,
                    fontFamily = TrumpUiFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.surface,
                border = BorderStroke(1.2.dp, tc.border),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onEditAccount)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ManageAccounts,
                        contentDescription = null,
                        tint = tc.gold,
                        modifier = Modifier.size(18.dp)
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

        // Player Identity + Country + Edit Profile Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = tc.surface,
            border = BorderStroke(1.4.dp, tc.gold),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CreamSurface,
                        border = BorderStroke(1.6.dp, tc.gold),
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showEditProfileDialog = true }
                    ) {
                        UserAvatarContent(
                            photoUrl = if (preferences.useCustomAvatar) null else userProfile?.photoUrl,
                            fallbackText = preferences.avatarIcon.ifBlank {
                                (userProfile?.displayName ?: "P").trim().take(1).uppercase().ifEmpty { "P" }
                            },
                            fallbackColor = tc.textPrimary,
                            fallbackFontSize = 26.sp
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showEditProfileDialog = true },
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = userProfile?.displayName ?: stats.displayName.ifBlank { "Player" },
                                color = tc.textPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit display name",
                                tint = tc.gold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = when {
                                selectedCountry == null -> "🌍 Country not selected · private"
                                preferences.showCountryInOnline -> "${selectedCountry.flag} ${selectedCountry.name} · shown online"
                                else -> "${selectedCountry.flag} ${selectedCountry.name} · private"
                            },
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Edit Profile Action Row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tc.surfaceElevated,
                    border = BorderStroke(1.dp, tc.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showEditProfileDialog = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = tc.gold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = " Edit name, avatar & country",
                            color = tc.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

            }
        }

        ProfileBadgeShelf(stats = stats)

        CollectionShowcase(
            stats = stats,
            preferences = preferences,
            onSelectCardBack = { style -> onUpdatePreferences { it.copy(cardBackStyle = style) } },
            onSelectTableTheme = { theme -> onUpdatePreferences { it.copy(tableTheme = theme.name) } }
        )

        if (stats.gamesPlayed == 0) {
            Surface(
                shape = RoundedCornerShape(20.dp),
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
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Your wins, bids, and match history will show up here.",
                        color = tc.textSecondary,
                        fontSize = 13.sp
                    )
                    TactileGameButton(
                        text = "Play",
                        tone = TactileButtonTone.PRIMARY,
                        height = 46.dp,
                        onClick = onPlayFirstMatch,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            WinRateShowcase(
                gamesWon = stats.gamesWon,
                gamesPlayed = stats.gamesPlayed,
                winRatePercent = stats.winRatePercent,
                currentWinStreak = stats.currentWinStreak,
                bestWinStreak = stats.bestWinStreak
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Exact Bid Rate", "${stats.bidAccuracyPercent}%", tc.exactGreen, "🎯", Modifier.weight(1f))
                StatTile("Best Match", "${stats.bestMatchScore} pts", tc.gold, "🏆", Modifier.weight(1f))
            }

            Text(
                text = "RECENT MATCHES",
                color = tc.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )

            if (history.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tc.surface,
                    border = BorderStroke(1.2.dp, tc.border.copy(alpha = 0.7f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No recent matches yet.",
                        color = tc.textSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
            history.take(if (showAllHistory) history.size else 5).forEach { entry ->
                val modeTitle = when (entry.mode) {
                    GameMode.ONLINE_MULTIPLAYER -> "Online Match"
                    GameMode.SINGLE_PLAYER -> "Vs Computer"
                    GameMode.PASS_AND_PLAY -> "Pass & Play"
                }
                val isFirst = entry.rankPosition == 1
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tc.surface,
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = if (isFirst) tc.gold else tc.border.copy(alpha = 0.7f)
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isFirst) tc.goldSoft else tc.surfaceElevated,
                                border = BorderStroke(1.dp, if (isFirst) tc.gold else tc.border.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = if (isFirst) "🏆" else "#${entry.rankPosition}",
                                    color = if (isFirst) tc.gold else tc.textSecondary,
                                    fontSize = if (isFirst) 17.sp else 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "$modeTitle • ${entry.roundsPlayed} rounds",
                                    color = tc.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${entry.exactBidsInMatch} exact bids hit",
                                    color = tc.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Text(
                            text = if (entry.finalScore >= 0) "+${entry.finalScore} pts" else "${entry.finalScore} pts",
                            color = if (entry.finalScore >= 0) tc.exactGreen else tc.dangerCoral,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            if (history.size > 5) {
                Text(
                    text = if (showAllHistory) "Show fewer matches" else "Show all ${history.size} matches",
                    color = tc.gold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showAllHistory = !showAllHistory }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            currentName = userProfile?.displayName ?: stats.displayName,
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BADGES",
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = if (stats.gamesPlayed == 0) "Earn your first one" else "Milestones",
                    color = tc.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                badges.forEach { badge ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (badge.earned) tc.goldSoft else tc.surfaceElevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (badge.earned) tc.gold.copy(alpha = 0.65f) else tc.border.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (badge.earned) tc.ctaTop else tc.surface,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (badge.earned) tc.gold else tc.border.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (badge.earned) badge.symbol else "🔒",
                                        fontSize = 17.sp
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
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
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (badge.earned) tc.exactGreen.copy(alpha = 0.14f) else tc.surface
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
    val allCardBackLabels = listOf(
        "CLASSIC" to "Classic",
        "RUBY" to "Ruby",
        "EMERALD" to "Emerald",
        "GOLD" to "Gold",
        "ONYX" to "Onyx"
    )
    val cardBacks = allCardBackLabels.filter { it.first in stats.unlockedCardBacks }
    val themes = TableThemeOption.entries.filter { it.name in stats.unlockedTableThemes }
    val activeTheme = TableThemeOption.fromKey(preferences.tableTheme)
    val activeCardBackLabel = allCardBackLabels.firstOrNull { it.first == preferences.cardBackStyle }?.second ?: "Classic"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tc.surface,
        border = BorderStroke(1.dp, tc.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("YOUR COLLECTION", color = tc.gold, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
            Text("${ownedAvatars.size} characters · ${cardBacks.size} card backs · ${themes.size} table themes", color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(ownedAvatars.joinToString("  "), color = tc.textPrimary, fontSize = 23.sp)

            // Live Tabletop Preview combining active Card Back & Table Theme
            CollectionLiveTablePreview(
                theme = activeTheme,
                cardBackStyle = preferences.cardBackStyle,
                cardBackLabel = activeCardBackLabel
            )

            Text("CARD BACKS", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.9.sp)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                cardBacks.forEach { (style, label) ->
                    val isSelected = preferences.cardBackStyle == style
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = if (isSelected) tc.goldSoft else tc.surfaceElevated,
                        border = BorderStroke(if (isSelected) 1.6.dp else 1.dp, if (isSelected) tc.gold else tc.border.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { onSelectCardBack(style) }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                        ) {
                            CardBackView(width = 44.dp, height = 62.dp, style = style)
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
            Text("Tap an item to preview and equip. Learn and play to unlock more.", color = tc.textSecondary, fontSize = 11.sp)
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
            .height(106.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            TableSurfaceBackdropCanvas(
                theme = theme,
                watermarkSizeSp = 48f,
                grainStreaks = 14
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "ACTIVE SETUP",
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
                        width = 46.dp,
                        height = 66.dp,
                        style = cardBackStyle,
                        modifier = Modifier.graphicsLayer { rotationZ = -8f }
                    )
                    PlayingCardView(
                        card = Card(Suit.SPADES, Rank.ACE),
                        width = 46.dp,
                        height = 66.dp,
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
        modifier = Modifier.size(width = 104.dp, height = 64.dp)
    ) {
        TableSurfaceBackdropCanvas(
            theme = theme,
            watermarkSizeSp = 26f,
            grainStreaks = 9
        )
    }
}

@Composable
private fun TableSurfaceBackdropCanvas(
    theme: TableThemeOption,
    watermarkSizeSp: Float,
    grainStreaks: Int
) {
    val (gradColors, grainColor, watermarkColor) = when (theme) {
        TableThemeOption.SATIN_OAK -> Triple(
            listOf(OakLight, OakMid, OakDark),
            BronzeInlay,
            BronzeInlay.copy(alpha = 0.14f)
        )
        TableThemeOption.ROYAL_EMERALD -> Triple(
            listOf(Color(0xFF1A5E46), Color(0xFF114432), Color(0xFF0A2E21)),
            BrassGold.copy(alpha = 0.65f),
            BrassGold.copy(alpha = 0.16f)
        )
        TableThemeOption.ESPRESSO_LOUNGE -> Triple(
            listOf(Color(0xFF422C1C), Color(0xFF2D1E13), Color(0xFF1E130B)),
            BrassGold.copy(alpha = 0.55f),
            BrassGold.copy(alpha = 0.14f)
        )
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(brush = Brush.verticalGradient(colors = gradColors))
            val step = h / grainStreaks.coerceAtLeast(1)
            for (i in 0 until grainStreaks) {
                val y = i * step + (i % 3) * 2f
                val alpha = if (i % 2 == 0) 0.08f else 0.04f
                drawLine(
                    color = grainColor.copy(alpha = alpha),
                    start = Offset(0f, y),
                    end = Offset(w, y + ((i % 5) - 2) * 2.5f),
                    strokeWidth = (1f + (i % 2)).dp.toPx()
                )
            }
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (theme == TableThemeOption.SATIN_OAK) 0.18f else 0.10f),
                        Color.Transparent,
                        Color(0xFF0B0704).copy(alpha = if (theme == TableThemeOption.SATIN_OAK) 0.14f else 0.28f)
                    ),
                    center = Offset(w / 2f, h * 0.44f),
                    radius = maxOf(w, h) * 0.72f
                )
            )
        }
        Text(
            text = "♠",
            color = watermarkColor,
            fontSize = watermarkSizeSp.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun WinRateShowcase(
    gamesWon: Int,
    gamesPlayed: Int,
    winRatePercent: Int,
    currentWinStreak: Int,
    bestWinStreak: Int
) {
    val tc = TrumpTheme.colors
    val animatedWinRate by animateFloatAsState(
        targetValue = (winRatePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 1000),
        label = "profileWinRate"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = tc.surface,
        border = BorderStroke(1.4.dp, tc.gold),
        shadowElevation = 5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(tc.surface, tc.goldSoft.copy(alpha = 0.72f))))
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 8.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = androidx.compose.ui.geometry.Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = androidx.compose.ui.geometry.Size(diameter, diameter)
                    drawArc(
                        color = tc.border.copy(alpha = 0.75f),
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
                        style = Stroke(width = strokeWidth, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$winRatePercent%",
                        color = tc.textPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "WIN RATE",
                        color = tc.textSecondary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = tc.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "MATCH RECORD",
                        color = tc.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    )
                }
                Text(
                    text = if (gamesPlayed == 0) "Start your first match" else "$gamesWon wins from $gamesPlayed matches",
                    color = tc.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StreakPill(label = "CURRENT", wins = currentWinStreak, modifier = Modifier.weight(1f))
                    StreakPill(label = "PERSONAL BEST", wins = bestWinStreak, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StreakPill(label: String, wins: Int, modifier: Modifier = Modifier) {
    val tc = TrumpTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = tc.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = label,
                color = tc.textSecondary,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = "$wins ${if (wins == 1) "win" else "wins"}",
                color = tc.textPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    valueColor: Color,
    symbol: String,
    modifier: Modifier = Modifier
) {
    val tc = TrumpTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = tc.surface,
        border = BorderStroke(1.2.dp, tc.border.copy(alpha = 0.75f)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = symbol, fontSize = 19.sp)
            Text(
                text = value,
                color = valueColor,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                color = tc.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
