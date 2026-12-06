package com.r2vstudios.trump.ui.screens.home

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.BotDifficulty
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.theme.BeigeLight
import com.r2vstudios.trump.ui.theme.BeigeWarm
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.BrassGoldSoft
import com.r2vstudios.trump.ui.theme.BronzeInlay
import com.r2vstudios.trump.ui.theme.CreamBorder
import com.r2vstudios.trump.ui.theme.CreamElevated
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.EspressoSecondary
import com.r2vstudios.trump.ui.theme.ExactGreen
import kotlinx.coroutines.launch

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
    onJoinRoomCode: (String) -> Unit = {},
    onSoloMatch: (Int, BotDifficulty) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenFullProfile: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenAccount: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    var showProfileDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showOnlineSetupDialog by remember { mutableStateOf(false) }
    var showFriendsSetupDialog by remember { mutableStateOf(false) }
    var showSoloSetupDialog by remember { mutableStateOf(false) }
    var selectedRounds by remember { mutableIntStateOf(3) }
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.MEDIUM) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()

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

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HomeMenuDrawerContent(
                userProfile = userProfile,
                avatarIcon = preferences.avatarIcon,
                onEditProfile = {
                    drawerScope.launch { drawerState.close() }
                    showProfileDialog = true
                },
                onOpenFullProfile = {
                    drawerScope.launch { drawerState.close() }
                    onOpenFullProfile()
                },
                onOpenLeaderboard = {
                    drawerScope.launch { drawerState.close() }
                    onOpenLeaderboard()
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
                    onSignOut()
                }
            )
        }
    ) {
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
            // Top Row: Hamburger Menu (left) + Profile Pill & Leaderboard (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CreamSurface,
                    border = BorderStroke(1.2.dp, CreamBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(onClick = { drawerScope.launch { drawerState.open() } }) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Open Menu",
                            tint = EspressoPrimary
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                            modifier = Modifier.padding(start = 5.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = EspressoBtnTop,
                                border = BorderStroke(1.dp, BrassGold),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                            ) {
                                UserAvatarContent(
                                    photoUrl = userProfile?.photoUrl,
                                    fallbackText = preferences.avatarIcon,
                                    fallbackColor = EspressoBtnText,
                                    fallbackFontSize = 15.sp
                                )
                            }
                            Text(
                                text = userProfile?.displayName ?: "Player",
                                color = EspressoPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = CreamSurface,
                        border = BorderStroke(1.2.dp, CreamBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(42.dp)
                    ) {
                        IconButton(onClick = onOpenLeaderboard) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Leaderboard",
                                tint = BrassGold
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

        // Bottom 2x2 Ludo King-Style Mode Grid + Live Online Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CreamSurface,
                border = BorderStroke(1.dp, ExactGreen.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(ExactGreen, CircleShape)
                    )
                    Text(
                        text = "$onlinePlayersCount Online Now",
                        color = ExactGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactModeCard(
                    title = "Play Online",
                    subtitle = "Quick Match",
                    icon = Icons.Filled.Bolt,
                    isPrimary = true,
                    onClick = { showOnlineSetupDialog = true },
                    modifier = Modifier.weight(1f)
                )
                CompactModeCard(
                    title = "With Friends",
                    subtitle = "Create or Join",
                    icon = Icons.Filled.VpnKey,
                    onClick = { showFriendsSetupDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompactModeCard(
                    title = "Vs Computer",
                    subtitle = "Offline Bots",
                    icon = Icons.Filled.SmartToy,
                    onClick = { showSoloSetupDialog = true },
                    modifier = Modifier.weight(1f)
                )
                CompactModeCard(
                    title = "How to Play",
                    subtitle = "Rules & Scoring",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    onClick = onOpenRules,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    }

    if (showOnlineSetupDialog) {
        PlayOnlineSetupDialog(
            selectedRounds = selectedRounds,
            onlinePlayersCount = onlinePlayersCount,
            onSelectRounds = { selectedRounds = it },
            onPlay = {
                showOnlineSetupDialog = false
                onQuickMatch(selectedRounds)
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
            onOpenAccount = {
                showProfileDialog = false
                onOpenAccount()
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
        val context = LocalContext.current
        RoyalGameDialog(
            title = "Privacy Policy",
            subtitle = "Trump Data & Safety",
            onDismiss = { showPrivacyDialog = false }
        ) {
            Text(
                text = "Trump stores your display name, match stats, and online room states via Firebase Authentication, Realtime Database, Cloud Firestore, FCM, and Crashlytics solely to power multiplayer tables, rankings, and stability. No data is sold to third parties.",
                color = EspressoSecondary,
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
}

@Composable
private fun RoundsPickerRow(
    selectedRounds: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CreamElevated,
        border = BorderStroke(1.dp, CreamBorder.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(3, 5).forEach { count ->
                val selected = selectedRounds == count
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) EspressoBtnTop else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, BrassGold) else null,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { onSelect(count) }
                ) {
                    Text(
                        text = "$count Rounds",
                        color = if (selected) EspressoBtnText else EspressoSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayOnlineSetupDialog(
    selectedRounds: Int,
    onlinePlayersCount: Int,
    onSelectRounds: (Int) -> Unit,
    onPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    RoyalGameDialog(
        title = "Play Online",
        subtitle = "$onlinePlayersCount online now • Bots fill open seats",
        onDismiss = onDismiss
    ) {
        Text("Match Length", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        RoundsPickerRow(selectedRounds = selectedRounds, onSelect = onSelectRounds)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileGameButton(
                text = "Cancel",
                tone = TactileButtonTone.SECONDARY,
                height = 46.dp,
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            TactileGameButton(
                text = "Find Table",
                tone = TactileButtonTone.PRIMARY,
                height = 46.dp,
                onClick = onPlay,
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}

@Composable
private fun FriendsSetupDialog(
    selectedRounds: Int,
    onSelectRounds: (Int) -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var createTabSelected by remember { mutableStateOf(true) }
    var codeInput by remember { mutableStateOf("") }

    RoyalGameDialog(
        title = "Play with Friends",
        subtitle = "Private Satin-Oak Table",
        onDismiss = onDismiss
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CreamElevated,
            border = BorderStroke(1.dp, CreamBorder.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(true to "Create", false to "Join").forEach { (isCreate, label) ->
                    val selected = createTabSelected == isCreate
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) EspressoBtnTop else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, BrassGold) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { createTabSelected = isCreate }
                    ) {
                        Text(
                            text = label,
                            color = if (selected) EspressoBtnText else EspressoSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (createTabSelected) {
            Text("Select Rounds", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            RoundsPickerRow(selectedRounds = selectedRounds, onSelect = onSelectRounds)
        } else {
            OutlinedTextField(
                value = codeInput,
                onValueChange = { raw ->
                    codeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(8)
                },
                label = { Text("Enter Table Code") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BrassGold,
                    focusedLabelColor = BrassGold,
                    unfocusedTextColor = EspressoPrimary,
                    focusedTextColor = EspressoPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileGameButton(
                text = "Cancel",
                tone = TactileButtonTone.SECONDARY,
                height = 46.dp,
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            TactileGameButton(
                text = if (createTabSelected) "Create Room" else "Join Table",
                enabled = createTabSelected || codeInput.length >= 4,
                tone = TactileButtonTone.PRIMARY,
                height = 46.dp,
                onClick = { if (createTabSelected) onCreateRoom() else onJoinRoom(codeInput) },
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}

@Composable
private fun SoloSetupDialog(
    selectedRounds: Int,
    selectedDifficulty: BotDifficulty,
    onSelectRounds: (Int) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onStart: () -> Unit,
    onDismiss: () -> Unit
) {
    RoyalGameDialog(
        title = "Vs Computer",
        subtitle = "Offline Instant Table",
        onDismiss = onDismiss
    ) {
        Text("Match Length", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        RoundsPickerRow(selectedRounds = selectedRounds, onSelect = onSelectRounds)

        Text("Bot Difficulty", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BotDifficulty.entries.forEach { diff ->
                val selected = selectedDifficulty == diff
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) EspressoBtnTop else CreamElevated,
                    border = BorderStroke(1.dp, if (selected) BrassGold else CreamBorder.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectDifficulty(diff) }
                ) {
                    Text(
                        text = diff.name.lowercase().replaceFirstChar { it.uppercase() },
                        color = if (selected) EspressoBtnText else EspressoSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileGameButton(
                text = "Cancel",
                tone = TactileButtonTone.SECONDARY,
                height = 46.dp,
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            TactileGameButton(
                text = "Start Match",
                tone = TactileButtonTone.PRIMARY,
                height = 46.dp,
                onClick = onStart,
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}

@Composable
private fun CompactModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (isPrimary) Color(0xFF170D06) else BronzeInlay.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            shape = RoundedCornerShape(18.dp),
            color = if (isPrimary) Color.Transparent else CreamSurface,
            border = BorderStroke(1.3.dp, if (isPrimary) BrassGold else CreamBorder.copy(alpha = 0.85f))
        ) {
            Column(
                modifier = Modifier
                    .then(
                        if (isPrimary) {
                            Modifier.background(Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom)))
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isPrimary) BrassGold.copy(alpha = 0.22f) else BrassGoldSoft,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isPrimary) BrassGold else EspressoPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        color = if (isPrimary) EspressoBtnText else EspressoPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = subtitle,
                        color = if (isPrimary) EspressoBtnText.copy(alpha = 0.8f) else EspressoSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileQuickDialog(
    currentName: String,
    currentAvatar: String,
    isGuest: Boolean,
    email: String?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onOpenFullStats: () -> Unit,
    onOpenAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    var avatar by remember(currentAvatar) { mutableStateOf(currentAvatar) }

    RoyalGameDialog(
        title = "Player Profile",
        subtitle = email ?: if (isGuest) "Guest Session" else "Play Games / Online Account",
        onDismiss = onDismiss
    ) {
        Text("Avatar", color = EspressoSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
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
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { avatar = icon }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = icon, fontSize = 17.sp)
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

        TactileGameButton(
            text = "Stats & Account",
            tone = TactileButtonTone.SECONDARY,
            height = 44.dp,
            onClick = onOpenFullStats,
            modifier = Modifier.fillMaxWidth()
        )

        if (isGuest) {
            TactileGameButton(
                text = "Sign in / Link Account",
                tone = TactileButtonTone.SECONDARY,
                height = 44.dp,
                onClick = onOpenAccount,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            TactileGameButton(
                text = "Log Out",
                tone = TactileButtonTone.DANGER,
                height = 44.dp,
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileGameButton(
                text = "Cancel",
                tone = TactileButtonTone.SECONDARY,
                height = 44.dp,
                onClick = onDismiss,
                modifier = Modifier.weight(1f)
            )
            TactileGameButton(
                text = "Save",
                tone = TactileButtonTone.PRIMARY,
                height = 44.dp,
                onClick = { onSave(name.trim(), avatar) },
                modifier = Modifier.weight(1.3f)
            )
        }
    }
}

@Composable
private fun SettingsModalDialog(
    preferences: AppPreferences,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onOpenPrivacy: () -> Unit,
    onDismiss: () -> Unit
) {
    RoyalGameDialog(
        title = "Settings",
        subtitle = "Audio, Haptics & Privacy",
        onDismiss = onDismiss
    ) {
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
        TactileGameButton(
            text = "Done",
            tone = TactileButtonTone.PRIMARY,
            height = 46.dp,
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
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

@Composable
private fun HomeMenuDrawerContent(
    userProfile: UserProfile?,
    avatarIcon: String,
    onEditProfile: () -> Unit,
    onOpenFullProfile: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val isGuest = userProfile?.isGuest ?: true

    ModalDrawerSheet(
        drawerContainerColor = CreamSurface,
        drawerContentColor = EspressoPrimary
    ) {
        // Royal Espresso Header inside Drawer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom)))
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = CreamElevated,
                    border = BorderStroke(1.5.dp, BrassGoldBright),
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onEditProfile)
                ) {
                    UserAvatarContent(
                        photoUrl = userProfile?.photoUrl,
                        fallbackText = avatarIcon,
                        fallbackColor = EspressoPrimary,
                        fallbackFontSize = 22.sp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userProfile?.displayName ?: "Player",
                        color = EspressoBtnText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = userProfile?.email ?: if (isGuest) "Guest Session" else "Play Games Account",
                        color = BrassGoldBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                IconButton(onClick = onEditProfile) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit Profile",
                        tint = BrassGoldBright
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

        Spacer(modifier = Modifier.height(10.dp))

        val itemColors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = EspressoPrimary,
            unselectedTextColor = EspressoPrimary
        )

        NavigationDrawerItem(
            label = { Text("Profile & Stats", fontWeight = FontWeight.Bold) },
            selected = false,
            onClick = onOpenFullProfile,
            icon = { Icon(Icons.Filled.Person, contentDescription = null) },
            colors = itemColors,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        NavigationDrawerItem(
            label = { Text("Leaderboard", fontWeight = FontWeight.Bold) },
            selected = false,
            onClick = onOpenLeaderboard,
            icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BrassGold) },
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

        Spacer(modifier = Modifier.weight(1f))
        HorizontalDivider(color = CreamBorder.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))

        if (isGuest) {
            NavigationDrawerItem(
                label = { Text("Sign in / Link Account", fontWeight = FontWeight.ExtraBold) },
                selected = false,
                onClick = onOpenAccount,
                icon = { Icon(Icons.Filled.VpnKey, contentDescription = null, tint = BrassGold) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        } else {
            NavigationDrawerItem(
                label = { Text("Log Out", color = DangerCoral, fontWeight = FontWeight.ExtraBold) },
                selected = false,
                onClick = onSignOut,
                icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = DangerCoral) },
                colors = itemColors,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    }
}
