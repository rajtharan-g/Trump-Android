package com.rajtharangopal.trump.ui.screens.home

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtharangopal.trump.data.local.AppPreferences
import com.rajtharangopal.trump.domain.model.Card
import com.rajtharangopal.trump.domain.model.Rank
import com.rajtharangopal.trump.domain.model.Suit
import com.rajtharangopal.trump.domain.model.UserProfile
import com.rajtharangopal.trump.ui.components.PlayingCardView
import com.rajtharangopal.trump.ui.theme.BeigeLight
import com.rajtharangopal.trump.ui.theme.BeigeWarm
import com.rajtharangopal.trump.ui.theme.BrassGold
import com.rajtharangopal.trump.ui.theme.BrassGoldSoft
import com.rajtharangopal.trump.ui.theme.CreamBorder
import com.rajtharangopal.trump.ui.theme.CreamElevated
import com.rajtharangopal.trump.ui.theme.CreamSurface
import com.rajtharangopal.trump.ui.theme.DangerCoral
import com.rajtharangopal.trump.ui.theme.EspressoBtnBottom
import com.rajtharangopal.trump.ui.theme.EspressoBtnText
import com.rajtharangopal.trump.ui.theme.EspressoBtnTop
import com.rajtharangopal.trump.ui.theme.EspressoPrimary
import com.rajtharangopal.trump.ui.theme.EspressoSecondary
import com.rajtharangopal.trump.ui.theme.ExactGreen

private val AVATAR_CHOICES = listOf("♠", "👑", "🦁", "🦊", "🦅", "💎")

@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    preferences: AppPreferences,
    onlinePlayersCount: Int = 0,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onQuickMatch: (Int) -> Unit,
    onPrivateRoom: (Int) -> Unit,
    onSoloMatch: (Int) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenFullProfile: () -> Unit,
    onOpenRules: () -> Unit,
    onSignOut: () -> Unit = {}
) {
    var showProfileDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var selectedRounds by remember { mutableIntStateOf(3) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BeigeLight, BeigeWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Row: Profile Pill (left) + Leaderboard & Settings (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CreamSurface,
                border = BorderStroke(1.2.dp, CreamBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { showProfileDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = EspressoBtnTop,
                        border = BorderStroke(1.dp, BrassGold),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = preferences.avatarIcon,
                                color = EspressoBtnText,
                                fontSize = 16.sp
                            )
                        }
                    }
                    Text(
                        text = userProfile?.displayName ?: "Player",
                        color = EspressoPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = CreamSurface,
                    border = BorderStroke(1.2.dp, CreamBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(onClick = onOpenLeaderboard) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Leaderboard",
                            tint = BrassGold
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = CreamSurface,
                    border = BorderStroke(1.2.dp, CreamBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = EspressoPrimary
                        )
                    }
                }
            }
        }

        // Center Showcase: Fanned Royal Cards + TRUMP Branding
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy((-28).dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer { translationY = floatOffset }
            ) {
                val showcase = listOf(
                    Triple(Card(Suit.HEARTS, Rank.KING), -14f, 10f),
                    Triple(Card(Suit.SPADES, Rank.ACE), 0f, 0f),
                    Triple(Card(Suit.DIAMONDS, Rank.QUEEN), 14f, 10f)
                )
                showcase.forEach { (card, angle, yShift) ->
                    PlayingCardView(
                        card = card,
                        width = 76.dp,
                        height = 112.dp,
                        isWinnerGlow = card == Card.ACE_OF_SPADES,
                        modifier = Modifier.graphicsLayer {
                            rotationZ = angle
                            translationY = yShift
                        }
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "TRUMP",
                    color = EspressoPrimary,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 6.sp
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CreamSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, CreamBorder.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = "♠ Spades Trump • 52 Cards",
                        color = EspressoSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Bottom Mode Cards Hub (UNO-inspired 1-tap launch)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Rounds Toggle + Online Presence Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CreamSurface,
                    border = BorderStroke(1.dp, CreamBorder.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(3, 5).forEach { count ->
                            val selected = selectedRounds == count
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) EspressoBtnTop else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, BrassGold) else null,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedRounds = count }
                            ) {
                                Text(
                                    text = "$count Rounds",
                                    color = if (selected) EspressoBtnText else EspressoSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CreamSurface,
                    border = BorderStroke(1.dp, ExactGreen.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(ExactGreen, CircleShape)
                        )
                        Text(
                            text = "$onlinePlayersCount Online",
                            color = ExactGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Primary Mode Card: Quick Match
            ModeSheetOption(
                title = "Quick Match",
                subtitle = if (onlinePlayersCount > 0) {
                    "$onlinePlayersCount online • Auto-fills with bots"
                } else {
                    "Live online players + smart bots"
                },
                icon = Icons.Filled.Bolt,
                primary = true,
                onClick = { onQuickMatch(selectedRounds) }
            )

            // Secondary Mode Cards Side-by-Side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactModeCard(
                    title = "Play Friends",
                    subtitle = "Private table",
                    icon = Icons.Filled.VpnKey,
                    onClick = { onPrivateRoom(selectedRounds) },
                    modifier = Modifier.weight(1f)
                )
                CompactModeCard(
                    title = "Solo vs Bots",
                    subtitle = "Offline instant",
                    icon = Icons.Filled.SmartToy,
                    onClick = { onSoloMatch(selectedRounds) },
                    modifier = Modifier.weight(1f)
                )
            }

            TextButton(onClick = onOpenRules) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = EspressoSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = " How to Play",
                    color = EspressoSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // Profile Modal (Avatar Picker + Player Name + Account Link)
    if (showProfileDialog) {
        ProfileQuickDialog(
            currentName = userProfile?.displayName ?: "Player",
            currentAvatar = preferences.avatarIcon,
            isGuest = userProfile?.isGuest ?: true,
            email = userProfile?.email,
            onDismiss = { showProfileDialog = false },
            onSave = { newName, newAvatar ->
                onUpdatePreferences { it.copy(avatarIcon = newAvatar) }
                if (newName.isNotBlank() && newName != userProfile?.displayName) {
                    onSaveDisplayName(newName)
                }
                showProfileDialog = false
            },
            onOpenFullStats = {
                showProfileDialog = false
                onOpenFullProfile()
            },
            onSignOut = {
                showProfileDialog = false
                onSignOut()
            }
        )
    }

    // Settings Modal (Music, Sound Effects, Vibrate, Privacy Policy)
    if (showSettingsDialog) {
        SettingsModalDialog(
            preferences = preferences,
            onUpdatePreferences = onUpdatePreferences,
            onOpenPrivacy = {
                showSettingsDialog = false
                showPrivacyDialog = true
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = CreamSurface,
            titleContentColor = EspressoPrimary,
            textContentColor = EspressoSecondary,
            title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Trump stores your display name, match stats, and online room states via Firebase Authentication, Realtime Database, and Cloud Firestore solely to power multiplayer tables and rankings. No data is sold to third parties."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", color = EspressoPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ModeSheetOption(
    title: String,
    subtitle: String,
    icon: ImageVector,
    primary: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (primary) Color.Transparent else CreamElevated,
        border = BorderStroke(1.2.dp, if (primary) BrassGold else CreamBorder.copy(alpha = 0.65f)),
        shadowElevation = if (primary) 6.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .then(
                    if (primary) {
                        Modifier.background(Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom)))
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (primary) BrassGold.copy(alpha = 0.22f) else BrassGoldSoft,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (primary) BrassGold else EspressoPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (primary) EspressoBtnText else EspressoPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = subtitle,
                    color = if (primary) EspressoBtnText.copy(alpha = 0.78f) else EspressoSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun CompactModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = CreamSurface,
        border = BorderStroke(1.2.dp, CreamBorder.copy(alpha = 0.75f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Surface(
                shape = CircleShape,
                color = BrassGoldSoft,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = EspressoPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    color = EspressoPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = subtitle,
                    color = EspressoSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileQuickDialog(
    currentName: String,
    currentAvatar: String,
    isGuest: Boolean,
    email: String?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onOpenFullStats: () -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    var avatar by remember(currentAvatar) { mutableStateOf(currentAvatar) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamSurface,
        title = {
            Column {
                Text("Player Profile", color = EspressoPrimary, fontWeight = FontWeight.ExtraBold)
                Text(
                    text = email ?: if (isGuest) "Guest Session" else "Play Games / Online Account",
                    color = EspressoSecondary,
                    fontSize = 11.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Avatar", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AVATAR_CHOICES.forEach { icon ->
                        val selected = avatar == icon
                        Surface(
                            shape = CircleShape,
                            color = if (selected) EspressoBtnTop else CreamElevated,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) BrassGold else CreamBorder
                            ),
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable { avatar = icon }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = icon, fontSize = 18.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Player Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrassGold,
                        focusedLabelColor = BrassGold,
                        unfocusedTextColor = EspressoPrimary,
                        focusedTextColor = EspressoPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = onOpenFullStats,
                    border = BorderStroke(1.dp, CreamBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Stats & Account", color = EspressoPrimary, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Log Out / Switch Account", color = DangerCoral, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name.trim(), avatar) }) {
                Text("Save", color = EspressoPrimary, fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = EspressoSecondary)
            }
        }
    )
}

@Composable
private fun SettingsModalDialog(
    preferences: AppPreferences,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onOpenPrivacy: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamSurface,
        title = {
            Text("Settings", color = EspressoPrimary, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingToggleRow(
                    title = "Music",
                    checked = preferences.musicEnabled,
                    onCheckedChange = { checked ->
                        onUpdatePreferences { it.copy(musicEnabled = checked) }
                    }
                )
                SettingToggleRow(
                    title = "Sound Effects",
                    checked = preferences.soundEnabled,
                    onCheckedChange = { checked ->
                        onUpdatePreferences { it.copy(soundEnabled = checked) }
                    }
                )
                SettingToggleRow(
                    title = "Vibrate",
                    checked = preferences.vibrateEnabled,
                    onCheckedChange = { checked ->
                        onUpdatePreferences { it.copy(vibrateEnabled = checked) }
                    }
                )
                HorizontalDivider(color = CreamBorder.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenPrivacy)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PrivacyTip,
                        contentDescription = null,
                        tint = BrassGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Privacy Policy",
                        color = EspressoPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = EspressoPrimary, fontWeight = FontWeight.ExtraBold)
            }
        }
    )
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = EspressoPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EspressoBtnText,
                checkedTrackColor = BrassGold,
                uncheckedThumbColor = EspressoSecondary,
                uncheckedTrackColor = BeigeWarm
            )
        )
    }
}
