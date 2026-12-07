package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.CountryOption
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun EditProfileDialog(
    currentName: String,
    currentAvatar: String,
    useCustomAvatar: Boolean,
    photoUrl: String?,
    currentCountryCode: String,
    isGuest: Boolean,
    email: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, avatar: String, useCustomAvatar: Boolean, countryCode: String) -> Unit,
    onOpenFullStats: (() -> Unit)? = null
) {
    val tc = TrumpTheme.colors
    var name by remember(currentName) { mutableStateOf(currentName) }
    var avatar by remember(currentAvatar) { mutableStateOf(currentAvatar) }
    var customAvatarMode by remember(useCustomAvatar, photoUrl) {
        mutableStateOf(useCustomAvatar || photoUrl.isNullOrBlank())
    }
    var countryCode by remember(currentCountryCode) { mutableStateOf(currentCountryCode) }
    var showCountryPicker by remember { mutableStateOf(false) }

    val selectedCountry: CountryOption = ProfileCatalog.countryForCode(countryCode)
        ?: ProfileCatalog.COUNTRIES.first()

    RoyalGameDialog(
        title = "Edit Profile",
        subtitle = email ?: if (isGuest) "Guest Session" else "Connected Account",
        onDismiss = onDismiss
    ) {
        // Live Avatar Preview + Photo/Animoji mode switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.ctaTop,
                border = BorderStroke(1.5.dp, tc.gold),
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                UserAvatarContent(
                    photoUrl = if (customAvatarMode) null else photoUrl,
                    fallbackText = avatar.ifBlank { "🦁" },
                    fallbackColor = tc.ctaText,
                    fallbackFontSize = 24.sp
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Profile Picture (Animoji)",
                    color = tc.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (!photoUrl.isNullOrBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AvatarModeChip(
                            label = "Google Photo",
                            selected = !customAvatarMode,
                            onClick = { customAvatarMode = false }
                        )
                        AvatarModeChip(
                            label = "Animoji",
                            selected = customAvatarMode,
                            onClick = { customAvatarMode = true }
                        )
                    }
                } else {
                    Text(
                        text = "Pick an Animoji character below",
                        color = tc.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Predefined Animoji Grid
        val animojiRows = remember { ProfileCatalog.ANIMOJI_AVATARS.chunked(7) }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            animojiRows.forEach { rowIcons ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowIcons.forEach { icon ->
                        val selected = customAvatarMode && avatar == icon
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) tc.ctaTop else tc.surfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.8.dp else 1.dp,
                                color = if (selected) tc.gold else tc.border.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    avatar = icon
                                    customAvatarMode = true
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimojiAvatar(icon = icon, modifier = Modifier.fillMaxSize())
                            }
                        }
                    }
                    repeat(7 - rowIcons.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Display Name
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Display Name") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tc.gold,
                unfocusedBorderColor = tc.border,
                focusedLabelColor = tc.gold,
                unfocusedLabelColor = tc.textSecondary,
                unfocusedTextColor = tc.textPrimary,
                focusedTextColor = tc.textPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Country Selector + Multiplayer Disclosure
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Country",
                color = tc.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tc.surfaceElevated,
                border = BorderStroke(1.2.dp, tc.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showCountryPicker = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = selectedCountry.flag, fontSize = 18.sp)
                        Text(
                            text = selectedCountry.name,
                            color = tc.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Select country",
                        tint = tc.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tc.goldSoft,
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        tint = tc.gold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Your country name and flag will be shown to other players when playing online multiplayer.",
                        color = tc.textPrimary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileGameButton(
                text = if (onOpenFullStats != null) "Full Profile" else "Cancel",
                tone = TactileButtonTone.SECONDARY,
                height = 44.dp,
                onClick = { onOpenFullStats?.invoke() ?: onDismiss() },
                modifier = Modifier.weight(1f)
            )
            TactileGameButton(
                text = "Save Profile",
                tone = TactileButtonTone.PRIMARY,
                height = 44.dp,
                onClick = { onSave(name.trim(), avatar, customAvatarMode, countryCode) },
                modifier = Modifier.weight(1.2f)
            )
        }
    }

    if (showCountryPicker) {
        RoyalGameDialog(
            title = "Select Country",
            subtitle = "Shown with flag in online matches",
            onDismiss = { showCountryPicker = false }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(ProfileCatalog.COUNTRIES, key = { it.code }) { option ->
                    val isSelected = option.code == countryCode
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) tc.goldSoft else tc.surfaceElevated,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) tc.gold else tc.border.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                countryCode = option.code
                                showCountryPicker = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(text = option.flag, fontSize = 20.sp)
                            Text(
                                text = option.name,
                                color = tc.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) tc.ctaTop else tc.surface,
        border = BorderStroke(1.dp, if (selected) tc.gold else tc.border),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) tc.ctaText else tc.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
