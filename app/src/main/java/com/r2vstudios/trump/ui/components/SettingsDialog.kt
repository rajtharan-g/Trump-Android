package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.BuildConfig
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.AppAppearanceMode
import com.r2vstudios.trump.domain.model.TableThemeOption
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.OakMid
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun SettingsModalDialog(
    preferences: AppPreferences,
    unlockedTableThemes: Set<String> = setOf("SATIN_OAK"),
    unlockedCardBacks: Set<String> = setOf("CLASSIC"),
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit,
    onDismiss: () -> Unit
) {
    val activeTheme = TableThemeOption.fromKey(preferences.tableTheme)
    val activeAppearance = AppAppearanceMode.fromKey(preferences.appearanceMode)
    val tc = TrumpTheme.colors

    RoyalGameDialog(
        title = "Settings",
        subtitle = "Appearance, Audio & Table Preferences",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingToggleRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "Audio (Sound Effects)",
                checked = preferences.soundEnabled,
                onCheckedChange = { checked ->
                    onUpdatePreferences { it.copy(soundEnabled = checked) }
                }
            )
            SettingToggleRow(
                icon = Icons.Filled.MusicNote,
                title = "BG Music",
                checked = preferences.musicEnabled,
                onCheckedChange = { checked ->
                    onUpdatePreferences { it.copy(musicEnabled = checked) }
                }
            )
            SettingToggleRow(
                icon = Icons.Filled.Vibration,
                title = "Vibration",
                checked = preferences.vibrateEnabled,
                onCheckedChange = { checked ->
                    onUpdatePreferences { it.copy(vibrateEnabled = checked) }
                }
            )
            SettingToggleRow(
                icon = Icons.Filled.Notifications,
                title = "Notifications",
                checked = preferences.notificationsEnabled,
                onCheckedChange = { checked ->
                    onUpdatePreferences { it.copy(notificationsEnabled = checked) }
                }
            )

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))

            // Light / Dark / System Appearance Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Brightness4,
                        contentDescription = null,
                        tint = tc.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Appearance",
                        color = tc.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppAppearanceMode.entries.forEach { mode ->
                        val selected = mode == activeAppearance
                        val modeIcon = when (mode) {
                            AppAppearanceMode.SYSTEM -> Icons.Filled.SettingsBrightness
                            AppAppearanceMode.LIGHT -> Icons.Filled.LightMode
                            AppAppearanceMode.DARK -> Icons.Filled.DarkMode
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) tc.ctaTop else tc.surfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) tc.gold else tc.border.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdatePreferences {
                                        it.copy(
                                            appearanceMode = mode.name,
                                            appearanceChosenByUser = true
                                        )
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = modeIcon,
                                    contentDescription = mode.displayName,
                                    tint = if (selected) tc.ctaText else tc.gold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = mode.displayName,
                                    color = if (selected) tc.ctaText else tc.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))

            // Table Theme Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = null,
                        tint = tc.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Table Themes",
                        color = tc.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TableThemeOption.entries.forEach { option ->
                        val selected = option == activeTheme
                        val swatchColor = when (option) {
                            TableThemeOption.SATIN_OAK -> OakMid
                            TableThemeOption.ROYAL_EMERALD -> Color(0xFF14533D)
                            TableThemeOption.ESPRESSO_LOUNGE -> EspressoBtnTop
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) tc.ctaTop else tc.surfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) tc.gold else tc.border.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = option.name in unlockedTableThemes) {
                                    onUpdatePreferences { it.copy(tableTheme = option.name) }
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .background(swatchColor, CircleShape)
                                        .border(1.dp, tc.gold, CircleShape)
                                )
                                Text(
                                    text = if (option.name in unlockedTableThemes) option.displayName else "🔒 ${option.displayName}",
                                    color = if (selected) tc.ctaText else tc.textPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Text("Card backs", color = tc.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("CLASSIC", "RUBY", "EMERALD", "GOLD", "ONYX").forEach { style ->
                    val unlocked = style in unlockedCardBacks
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (preferences.cardBackStyle == style) tc.goldSoft else tc.surfaceElevated,
                        border = BorderStroke(
                            if (preferences.cardBackStyle == style) 1.6.dp else 1.dp,
                            if (preferences.cardBackStyle == style) tc.gold else tc.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 86.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = unlocked) {
                            onUpdatePreferences { it.copy(cardBackStyle = style) }
                        }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CardBackView(
                                    width = 38.dp,
                                    height = 54.dp,
                                    style = style,
                                    modifier = Modifier.alpha(if (unlocked) 1f else 0.48f)
                                )
                                if (!unlocked) Text("🔒", fontSize = 13.sp)
                            }
                            Text(
                                if (unlocked) style.take(3) else "Locked",
                                color = if (unlocked) tc.textSecondary else tc.textSecondary.copy(alpha = 0.8f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))

            // App Version Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "R2V Studios",
                    color = tc.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    color = tc.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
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
            )
        )
    }
}
