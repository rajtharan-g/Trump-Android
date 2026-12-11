package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInHelper
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.ui.screens.auth.GoogleGLogo
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInResult
import kotlinx.coroutines.launch
import com.r2vstudios.trump.BuildConfig
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.data.local.BackgroundMusicTrack
import com.r2vstudios.trump.domain.model.AppAppearanceMode
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun SettingsModalDialog(
    preferences: AppPreferences,
    userProfile: com.r2vstudios.trump.domain.model.UserProfile? = null,
    isFirebaseConfigured: Boolean = false,
    isAccountBusy: Boolean = false,
    accountStatusMessage: String? = null,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onGoogleSignIn: (GoogleSignInResult) -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onOpenStore: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val activeAppearance = AppAppearanceMode.fromKey(preferences.appearanceMode)
    val tc = TrumpTheme.colors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var isRequestingGoogle by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }
    val isGuest = userProfile?.isGuest != false

    val startGoogleSignIn = {
        if (!isRequestingGoogle && !isAccountBusy && isFirebaseConfigured) {
            scope.launch {
                isRequestingGoogle = true
                googleError = null
                GoogleSignInHelper.requestGoogleSignIn(context)
                    .onSuccess(onGoogleSignIn)
                    .onFailure { error ->
                        if (!error.message.orEmpty().contains("cancel", ignoreCase = true)) {
                            googleError = AppErrorHandler.message(context, "google_credential", error)
                        }
                    }
                isRequestingGoogle = false
            }
        }
    }

    RoyalGameDialog(
        title = "Settings",
        subtitle = "General · Sound · Appearance",
        scrollHeaderShadow = true,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isGuest) Surface(
                shape = RoundedCornerShape(12.dp),
                color = tc.goldSoft.copy(alpha = 0.52f),
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.68f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "♠", color = tc.gold, fontSize = 19.sp, fontWeight = FontWeight.Black)
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "SAVE YOUR PROGRESS",
                                color = tc.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            )
                            Text(
                                text = "Back up badges and points; unlock the ✨ Club Star avatar.",
                                color = tc.textSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                    if (isGuest) {
                        OutlinedButton(
                            onClick = startGoogleSignIn,
                            enabled = isFirebaseConfigured && !isRequestingGoogle && !isAccountBusy,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFDADCE0)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF1F1F1F)
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            GoogleGLogo(modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Sign in with Google",
                                color = Color(0xFF1F1F1F),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isRequestingGoogle || isAccountBusy) {
                            Text("Connecting to Google…", color = tc.textSecondary, fontSize = 10.sp)
                        }
                        if (!isFirebaseConfigured) {
                            Text(
                                "Google sign-in isn’t available in this build yet.",
                                color = tc.textSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                    accountStatusMessage?.takeIf { it.isNotBlank() }?.let { message ->
                        Text(message, color = tc.textPrimary, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                    googleError?.let { message ->
                        Text(message, color = tc.dangerCoral, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                }
            }

            SettingsSectionHeading("General")
            SettingToggleRow(
                icon = Icons.Filled.Vibration,
                title = "Vibration",
                subtitle = "Light taps for cards, bids, and wins",
                checked = preferences.vibrateEnabled,
                onCheckedChange = { checked -> onUpdatePreferences { it.copy(vibrateEnabled = checked) } }
            )
            SettingToggleRow(
                icon = Icons.Filled.Notifications,
                title = "Push notifications",
                checked = preferences.notificationsEnabled,
                onCheckedChange = { checked -> onUpdatePreferences { it.copy(notificationsEnabled = checked) } }
            )

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))
            SettingsSectionHeading("Sound")
            SettingToggleRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "Sound effects",
                subtitle = "Card, bid, trick, and match sounds",
                checked = preferences.soundEnabled,
                onCheckedChange = { checked -> onUpdatePreferences { it.copy(soundEnabled = checked) } }
            )
            Text("Background music", color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            val musicOptions = listOf(
                "Off" to null,
                "Piano & Bass" to BackgroundMusicTrack.PIANO_AND_BASS,
                "Classic Lounge" to BackgroundMusicTrack.CLASSIC_LOUNGE
            )
            val activeTrack = preferences.backgroundMusicTrack.takeIf { preferences.musicEnabled }
            Row(modifier = Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                musicOptions.forEach { (label, track) ->
                    val selected = track == activeTrack
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) tc.ctaTop else tc.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) tc.gold else tc.border),
                        modifier = Modifier.weight(if (track == null) 0.65f else 1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .selectable(selected = selected, role = Role.RadioButton) {
                                    onUpdatePreferences { current ->
                                        current.copy(
                                            musicEnabled = track != null,
                                            backgroundMusicTrack = track ?: current.backgroundMusicTrack
                                        )
                                    }
                                }
                                .heightIn(min = 42.dp)
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) tc.ctaText else tc.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))
            SettingsSectionHeading("Appearance")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppAppearanceMode.entries.forEach { mode ->
                    val selected = mode == activeAppearance
                    val modeIcon = when (mode) {
                        AppAppearanceMode.SYSTEM -> Icons.Filled.SettingsBrightness
                        AppAppearanceMode.LIGHT -> Icons.Filled.LightMode
                        AppAppearanceMode.DARK -> Icons.Filled.DarkMode
                    }
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) tc.ctaTop else tc.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) tc.gold else tc.border.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                onUpdatePreferences { it.copy(appearanceMode = mode.name, appearanceChosenByUser = true) }
                            }
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 46.dp).padding(horizontal = 5.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(modeIcon, contentDescription = mode.displayName, tint = if (selected) tc.ctaText else tc.gold, modifier = Modifier.size(14.dp))
                            Text(mode.displayName, color = if (selected) tc.ctaText else tc.textPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))
            SettingsSectionHeading("Personalization")
            SettingsLinkRow(
                title = "Trump Club Store",
                subtitle = "Browse and equip card decks and table felts",
                onClick = onOpenStore
            )
        }

        SettingsSectionHeading("Account & data")
        SettingsLinkRow(
            title = "Account & Data",
            subtitle = if (isGuest) {
                "Guest account · Data saved on this device"
            } else {
                "${userProfile?.email ?: "Google account"} · Progress synced"
            },
            onClick = onOpenAccount
        )

        SettingsSectionHeading("About & legal")
        SettingsLinkRow(title = "Privacy Policy", onClick = onOpenPrivacy)
        SettingsLinkRow(title = "Help", onClick = onOpenHelp)
        Text(
            text = "Animated avatars by Google Noto Emoji · CC BY 4.0",
            color = tc.textSecondary,
            fontSize = 11.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable {
                uriHandler.openUri("https://googlefonts.github.io/noto-emoji-animation/")
            }.padding(vertical = 3.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("R2V Studios", color = tc.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", color = tc.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingsLinkRow(title: String, subtitle: String? = null, onClick: () -> Unit) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tc.surfaceElevated.copy(alpha = 0.62f),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                subtitle?.let { Text(it, color = tc.textSecondary, fontSize = 11.sp) }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = tc.textSecondary)
        }
    }
}

@Composable
private fun SettingsSectionHeading(title: String) {
    Text(
        text = title,
        color = TrumpTheme.colors.textPrimary,
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold
    )
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tc = TrumpTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tc.gold,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    color = tc.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                subtitle?.let {
                    Text(text = it, color = tc.textSecondary, fontSize = 10.5.sp, lineHeight = 14.sp)
                }
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tc.ctaText,
                checkedTrackColor = tc.gold,
                uncheckedThumbColor = tc.textSecondary,
                uncheckedTrackColor = tc.bgWarm
            ),
            modifier = Modifier.graphicsLayer { scaleX = 0.84f; scaleY = 0.84f }
        )
    }
}
