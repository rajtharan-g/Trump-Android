package com.r2vstudios.trump.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.GameMode
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.ui.components.EditProfileDialog
import com.r2vstudios.trump.ui.components.UserAvatarContent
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
    onOpenAnimoji: () -> Unit = {}
) {
    val tc = TrumpTheme.colors
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showMoreStats by remember { mutableStateOf(false) }
    var showAllHistory by remember { mutableStateOf(false) }

    val gamesLost = (stats.gamesPlayed - stats.gamesWon).coerceAtLeast(0)
    val avgPoints = if (stats.gamesPlayed > 0) stats.totalPoints / stats.gamesPlayed else 0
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
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = tc.textPrimary
                    )
                }
                Text(
                    text = "Profile",
                    color = tc.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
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
                        color = tc.ctaTop,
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
                            fallbackColor = tc.ctaText,
                            fallbackFontSize = 26.sp
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = userProfile?.displayName ?: stats.displayName.ifBlank { "Player" },
                            color = tc.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (selectedCountry != null) {
                                "${selectedCountry.flag} ${selectedCountry.name}"
                            } else {
                                "🌍 Country not selected"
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
                            text = " Edit Profile, Animoji & Country",
                            color = tc.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

            }
        }

        OutlinedButton(
            onClick = onOpenAnimoji,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Face, contentDescription = null, tint = tc.gold)
            Text("  Try Live Animoji", color = tc.textPrimary, fontWeight = FontWeight.Bold)
        }

        Text(
            text = "YOUR GAME AT A GLANCE",
            color = tc.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )

        // Four primary stats, presented as a compact dashboard.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatTile("Matches", "${stats.gamesPlayed}", tc.textPrimary, Modifier.weight(1f))
            StatTile("Win Rate", "${stats.winRatePercent}%", tc.textPrimary, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatTile("Exact Bid Rate", "${stats.bidAccuracyPercent}%", tc.exactGreen, Modifier.weight(1f))
            StatTile("Best Match", "${stats.bestMatchScore} pts", tc.gold, Modifier.weight(1f))
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tc.surface,
            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showMoreStats = !showMoreStats }
        ) {
            Text(
                text = if (showMoreStats) "Hide extra stats  ▲" else "More stats  ▼",
                color = tc.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
            )
        }

        if (showMoreStats) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Games Won", "${stats.gamesWon}", tc.exactGreen, Modifier.weight(1f))
                StatTile("Games Lost", "$gamesLost", tc.dangerCoral, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Total Points", "${stats.totalPoints}", tc.gold, Modifier.weight(1f))
                StatTile("Avg / Match", "${avgPoints} pts", tc.textPrimary, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Zero Bids Hit", "${stats.zeroBidsHit}", tc.exactGreen, Modifier.weight(1f))
                StatTile("Current Win Streak", "${stats.currentWinStreak}", tc.textPrimary, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatTile("Best Win Streak", "${stats.bestWinStreak}", tc.gold, Modifier.weight(1f))
                StatTile("Daily Streak", "${stats.currentDailyStreak} days", tc.textPrimary, Modifier.weight(1f))
            }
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
                    text = "Play a match to see your recent results and game stats here.",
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
                                    text = "#${entry.rankPosition}",
                                    color = if (isFirst) tc.gold else tc.textSecondary,
                                    fontSize = 13.sp,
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
        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            currentName = userProfile?.displayName ?: stats.displayName,
            currentAvatar = preferences.avatarIcon,
            useCustomAvatar = preferences.useCustomAvatar,
            photoUrl = userProfile?.photoUrl,
            currentCountryCode = preferences.countryCode,
            isGuest = userProfile?.isGuest ?: true,
            email = userProfile?.email,
            onDismiss = { showEditProfileDialog = false },
            onSave = { newName, newAvatar, customMode, newCountryCode ->
                onUpdatePreferences {
                    it.copy(
                        avatarIcon = newAvatar,
                        useCustomAvatar = customMode,
                        countryCode = newCountryCode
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
private fun StatTile(
    label: String,
    value: String,
    valueColor: Color,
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
