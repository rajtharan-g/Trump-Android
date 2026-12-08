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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInHelper
import com.r2vstudios.trump.ui.screens.auth.GoogleGLogo
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInResult
import kotlinx.coroutines.launch
import com.r2vstudios.trump.BuildConfig
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.AppAppearanceMode
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.TableThemeOption
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun SettingsModalDialog(
    preferences: AppPreferences,
    userProfile: com.r2vstudios.trump.domain.model.UserProfile? = null,
    isFirebaseConfigured: Boolean = false,
    isAccountBusy: Boolean = false,
    accountStatusMessage: String? = null,
    unlockedTableThemes: Set<String> = setOf("SATIN_OAK"),
    unlockedCardBacks: Set<String> = setOf("CLASSIC"),
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onGoogleSignIn: (GoogleSignInResult) -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val activeTheme = TableThemeOption.fromKey(preferences.tableTheme)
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
                        val message = error.message.orEmpty()
                        if (!message.contains("cancel", ignoreCase = true)) googleError = message
                    }
                isRequestingGoogle = false
            }
        }
    }

    RoyalGameDialog(
        title = "Settings",
        subtitle = "General · Sound · Table",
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
                checked = preferences.soundEnabled,
                onCheckedChange = { checked -> onUpdatePreferences { it.copy(soundEnabled = checked) } }
            )
            SettingToggleRow(
                icon = Icons.Filled.MusicNote,
                title = "Background music",
                checked = preferences.musicEnabled,
                onCheckedChange = { checked -> onUpdatePreferences { it.copy(musicEnabled = checked) } }
            )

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
            SettingsSectionHeading("Table & cards")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TableThemeOption.entries.forEach { option ->
                    val selected = option == activeTheme
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) tc.ctaTop else tc.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) tc.gold else tc.border.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(enabled = option.name in unlockedTableThemes) {
                                onUpdatePreferences { it.copy(tableTheme = option.name) }
                            }
                    ) {
                        Column(
                            modifier = Modifier.heightIn(min = 58.dp).padding(horizontal = 5.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(16.dp).background(tableThemeSwatchColor(option), CircleShape).border(1.dp, tc.gold, CircleShape)
                            )
                            Text(
                                text = if (option.name in unlockedTableThemes) option.displayName else "🔒 ${option.displayName}",
                                color = if (selected) tc.ctaText else tc.textPrimary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Card back · ${ProfileCatalog.cardBackLabelFor(preferences.cardBackStyle)}",
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                ProfileCatalog.CARD_BACK_STYLES.forEach { (style, _) ->
                    val unlocked = style in unlockedCardBacks
                    val selected = preferences.cardBackStyle == style
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) tc.goldSoft else tc.surfaceElevated,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) tc.goldBright else tc.border),
                        modifier = Modifier
                            .width(62.dp)
                            .heightIn(min = 78.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = unlocked) { onUpdatePreferences { it.copy(cardBackStyle = style) } }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CardBackView(width = 34.dp, height = 48.dp, style = style, modifier = Modifier.alpha(if (unlocked) 1f else 0.48f))
                                if (!unlocked) Text("🔒", fontSize = 12.sp)
                                if (selected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = tc.goldBright,
                                        modifier = Modifier.align(Alignment.TopEnd).size(17.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = tc.ctaText, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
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
            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, tint = tc.textSecondary)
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tc.gold,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                color = tc.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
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
