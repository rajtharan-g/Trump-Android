package com.r2vstudios.trump.ui.components

import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.BuildConfig
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.firebase.AppErrorHandler
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.data.local.BackgroundMusicTrack
import com.r2vstudios.trump.domain.model.AppAppearanceMode
import com.r2vstudios.trump.ui.screens.auth.GoogleGLogo
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInHelper
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInResult
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.launch

@Composable
fun SettingsModalDialog(
    preferences: AppPreferences,
    userProfile: com.r2vstudios.trump.domain.model.UserProfile? = null,
    isFirebaseConfigured: Boolean = false,
    googleSignInEnabled: Boolean = true,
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
        if (googleSignInEnabled && !isRequestingGoogle && !isAccountBusy && isFirebaseConfigured) {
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
        title = stringResource(R.string.settings_settings),
        subtitle = stringResource(R.string.settings_general_sound_appearance),
        scrollHeaderShadow = true,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isGuest && googleSignInEnabled) Surface(
                shape = RoundedCornerShape(12.dp),
                color = tc.softGoldTint.copy(alpha = 0.52f),
                border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.68f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = "♠", color = tc.antiqueGoldLabel, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = stringResource(R.string.settings_save_your_progress),
                                color = tc.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            )
                            Text(
                                text = stringResource(R.string.settings_back_up_badges_and_points_unlock_the),
                                color = tc.textSecondary,
                                fontSize = 12.sp,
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
                                text = stringResource(R.string.settings_sign_in_with_google),
                                color = Color(0xFF1F1F1F),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isRequestingGoogle || isAccountBusy) {
                            Text(stringResource(R.string.settings_connecting_to_google), color = tc.textSecondary, fontSize = 12.sp)
                        }
                        if (!isFirebaseConfigured) {
                            Text(
                                stringResource(R.string.settings_google_sign_in_isn_t_available_in),
                                color = tc.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                    accountStatusMessage?.takeIf { it.isNotBlank() }?.let { message ->
                        Text(message, color = tc.textPrimary, fontSize = 12.sp, lineHeight = 15.sp)
                    }
                    googleError?.let { message ->
                        Text(message, color = tc.danger, fontSize = 12.sp, lineHeight = 15.sp)
                    }
                }
            }

            SettingsSectionHeading(stringResource(R.string.settings_section_general))
            SettingToggleRow(
                icon = Icons.Filled.Vibration,
                title = stringResource(R.string.settings_vibration),
                subtitle = stringResource(R.string.settings_light_taps_for_cards_bids_and_wins),
                checked = preferences.vibrateEnabled,
                onCheckedChange = { checked -> onUpdatePreferences { it.copy(vibrateEnabled = checked) } }
            )
            SettingToggleRow(
                icon = Icons.Filled.TouchApp,
                title = stringResource(R.string.settings_one_tap_play),
                subtitle = stringResource(R.string.settings_one_tap_play_detail),
                checked = preferences.oneTapPlay,
                onCheckedChange = { checked -> onUpdatePreferences { it.copy(oneTapPlay = checked) } }
            )
            SettingToggleRow(
                icon = Icons.Filled.Notifications,
                title = stringResource(R.string.settings_push_notifications),
                checked = preferences.notificationsEnabled,
                onCheckedChange = { checked -> onUpdatePreferences { it.copy(notificationsEnabled = checked) } }
            )

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))
            SettingsSectionHeading(stringResource(R.string.settings_section_sound))
            SettingToggleRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = stringResource(R.string.settings_sound_effects),
                subtitle = stringResource(R.string.settings_card_bid_trick_and_match_sounds),
                checked = preferences.soundEnabled,
                onCheckedChange = { checked -> onUpdatePreferences { it.copy(soundEnabled = checked) } }
            )
            if (false) {
                SettingToggleRow(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = stringResource(R.string.settings_live_commentary),
                    subtitle = stringResource(R.string.settings_voice_callouts_on_big_plays_match),
                    checked = preferences.commentaryEnabled,
                    onCheckedChange = { checked -> onUpdatePreferences { it.copy(commentaryEnabled = checked) } }
                )
            }
            Text(stringResource(R.string.settings_background_music), color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
                        color = if (selected) tc.primaryBtnTop else tc.elevatedSurface,
                        border = BorderStroke(1.dp, if (selected) tc.goldAccent else tc.border),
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
                                color = if (selected) tc.primaryBtnText else tc.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))
            SettingsSectionHeading(stringResource(R.string.settings_section_appearance))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppAppearanceMode.selectableModes.forEach { mode ->
                    val selected = mode == activeAppearance
                    val modeIcon = when (mode) {
                        AppAppearanceMode.LIGHT -> Icons.Filled.LightMode
                        AppAppearanceMode.DARK -> Icons.Filled.DarkMode
                        AppAppearanceMode.SYSTEM -> Icons.Filled.SettingsBrightness
                    }
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (selected) tc.primaryBtnTop else tc.elevatedSurface,
                        border = BorderStroke(1.dp, if (selected) tc.goldAccent else tc.border.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(role = Role.RadioButton) {
                                onUpdatePreferences { it.copy(appearanceMode = mode.name, appearanceChosenByUser = true) }
                            }
                    ) {
                        Column(
                            modifier = Modifier.heightIn(min = 60.dp).padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                        ) {
                            Icon(modeIcon, contentDescription = null, tint = if (selected) tc.primaryBtnText else tc.goldAccent, modifier = Modifier.size(18.dp))
                            Text(mode.displayName, color = if (selected) tc.primaryBtnText else tc.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))
            SettingsSectionHeading(stringResource(R.string.settings_section_personalization))
            SettingsLinkRow(
                title = stringResource(R.string.settings_trump_club_store),
                subtitle = stringResource(R.string.settings_browse_and_equip_card_decks_and_table),
                onClick = onOpenStore
            )
        }

        SettingsSectionHeading(stringResource(R.string.settings_section_account_data))
        SettingsLinkRow(
            title = stringResource(R.string.settings_account_data),
            subtitle = if (isGuest) {
                stringResource(R.string.settings_guest_account_data_saved_on_this)
            } else {
                "${userProfile?.email ?: "Google account"} · Progress synced"
            },
            onClick = onOpenAccount
        )

        SettingsSectionHeading(stringResource(R.string.settings_section_about_legal))
        SettingsLinkRow(title = stringResource(R.string.settings_privacy_policy), onClick = onOpenPrivacy)
        SettingsLinkRow(title = stringResource(R.string.settings_help), onClick = onOpenHelp)
        Text(
            text = stringResource(R.string.settings_animated_avatars_by_google_noto_emoji_cc),
            color = tc.textSecondary,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable {
                uriHandler.openUri("https://googlefonts.github.io/noto-emoji-animation/")
            }.padding(vertical = 3.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("R2V Studios", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.settings_version, BuildConfig.DISPLAY_VERSION_NAME), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingsLinkRow(title: String, subtitle: String? = null, onClick: () -> Unit) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tc.elevatedSurface.copy(alpha = 0.62f),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                subtitle?.let { Text(it, color = tc.textSecondary, fontSize = 12.sp) }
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
                tint = tc.goldAccent,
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
                    Text(text = it, color = tc.textSecondary, fontSize = 12.sp, lineHeight = 15.sp)
                }
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tc.primaryBtnText,
                checkedTrackColor = tc.goldAccent,
                uncheckedThumbColor = tc.textSecondary,
                uncheckedTrackColor = tc.bgWarmEnd
            ),
            modifier = Modifier.graphicsLayer { scaleX = 0.84f; scaleY = 0.84f }
        )
    }
}
