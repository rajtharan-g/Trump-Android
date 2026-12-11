package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.AvatarCatalog
import com.r2vstudios.trump.domain.model.AvatarUnlockMilestone
import com.r2vstudios.trump.domain.model.CountryOption
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.ui.theme.TrumpTheme

private val ProfileFieldBorder = Color(0xFFD5C8B2)
private val ProfileEspresso = Color(0xFF231709)
private const val PlayerNameCharacter =
    """(?:[A-Za-z0-9_]|[\x{2639}\x{263A}\x{1F600}-\x{1F644}\x{1F910}-\x{1F92F}\x{1F970}-\x{1F976}]\uFE0F?)"""
private val PlayerNamePattern = Regex("$PlayerNameCharacter+(?: $PlayerNameCharacter+)*")
private const val MaxPlayerNameLength = 16

private fun playerNameLength(name: String): Int {
    val withoutEmojiSelectors = name.replace("\uFE0F", "")
    return withoutEmojiSelectors.codePointCount(0, withoutEmojiSelectors.length)
}

@Composable
fun EditPlayerProfileDialog(
    preferences: AppPreferences,
    currentName: String,
    avatarCatalog: AvatarCatalog,
    unlockedAvatars: Set<String>,
    experiencePoints: Int,
    photoUrl: String?,
    onDismiss: () -> Unit,
    onOpenPlay: () -> Unit,
    onSave: ((AppPreferences) -> AppPreferences) -> Unit
) {
    val tc = TrumpTheme.colors
    val availableAvatars = remember(avatarCatalog, unlockedAvatars) {
        avatarCatalog.availableAvatarsFor(unlockedAvatars)
    }
    var name by remember(currentName) { mutableStateOf(currentName) }
    val photoEquipped = !preferences.useCustomAvatar && !photoUrl.isNullOrBlank()
    var avatarDraft by remember(preferences.avatarIcon) { mutableStateOf(preferences.avatarIcon) }
    val avatar = avatarDraft.takeIf { it in availableAvatars } ?: availableAvatars.first()
    var useCustomAvatar by remember(photoEquipped) { mutableStateOf(!photoEquipped) }
    var inspectedAvatar by remember { mutableStateOf<String?>(null) }
    val inspectedMilestone = avatarCatalog.avatars.firstOrNull {
        it.icon == inspectedAvatar && it.icon !in availableAvatars
    }
    var countryCode by remember(preferences.countryCode) { mutableStateOf(preferences.countryCode) }
    var showCountryOnline by remember(preferences.showCountryInOnline) {
        mutableStateOf(preferences.showCountryInOnline)
    }
    var countryMenuExpanded by remember { mutableStateOf(false) }
    val selectedCountry = ProfileCatalog.countryForCode(countryCode) ?: ProfileCatalog.COUNTRIES.first()
    var countryFocused by remember { mutableStateOf(false) }
    val validName = playerNameLength(name) in 3..MaxPlayerNameLength && PlayerNamePattern.matches(name)
    val nameChanged = name != currentName

    RoyalGameDialog(
        title = stringResource(R.string.edit_player_profile_edit_player_profile),
        onDismiss = onDismiss,
        scrollHeaderShadow = true,
        eyebrow = "CLUB IDENTITY",
        headerColor = ProfileEspresso,
        eyebrowColor = ProfileAntiqueGold
    ) {
        AvatarPickerGrid(
            catalog = avatarCatalog,
            availableAvatars = availableAvatars,
            equippedAvatar = preferences.avatarIcon.takeUnless { photoEquipped },
            photoEquipped = photoEquipped,
            selectedAvatar = avatar.takeIf { useCustomAvatar },
            previewedMilestone = inspectedMilestone?.icon,
            onInspectLocked = { inspectedAvatar = it },
            photoUrl = photoUrl,
            onSelectPhoto = {
                inspectedAvatar = null
                useCustomAvatar = false
            },
            onSelectAvatar = {
                inspectedAvatar = null
                avatarDraft = it
                useCustomAvatar = true
            }
        )
        (inspectedMilestone ?: avatarCatalog.nextUnlockFor(unlockedAvatars))?.let { next ->
            val canPlayForUnlock = inspectedMilestone?.let { it.requiredXp != null || it.minimumWinStreak != null } == true
            AvatarUnlockCard(
                milestone = next,
                experiencePoints = experiencePoints,
                actionLabel = "Go to Play".takeIf { canPlayForUnlock },
                onAction = {
                    onDismiss()
                    onOpenPlay()
                }
            )
        }
        ProfileNameField(
            name = name,
            onNameChange = { candidate ->
                val fitsNameLimit = candidate.length <= MaxPlayerNameLength * 3 &&
                    playerNameLength(candidate) <= MaxPlayerNameLength
                if (fitsNameLimit || candidate.length < name.length) {
                    name = candidate
                }
            },
            isError = nameChanged && !validName
        )
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(stringResource(R.string.edit_player_profile_country), color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Box {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = (tc.fieldSurface),
                    contentColor = if (tc.isDark) tc.textPrimary else ProfileEspresso,
                    border = if (countryFocused || countryMenuExpanded) {
                        BorderStroke(1.5.dp, ProfileAntiqueGold)
                    } else {
                        BorderStroke(1.dp, if (tc.isDark) tc.border else ProfileFieldBorder)
                    },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .onFocusChanged { countryFocused = it.isFocused }
                        .clickable { countryMenuExpanded = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(selectedCountry.flag, fontSize = 19.sp)
                        Text(
                            selectedCountry.name,
                            color = if (tc.isDark) tc.textPrimary else ProfileEspresso,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f).padding(start = 9.dp)
                        )
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.edit_player_profile_choose_country),
                            tint = if (tc.isDark) tc.textPrimary else ProfileEspresso
                        )
                    }
                }
                DropdownMenu(
                    expanded = countryMenuExpanded,
                    onDismissRequest = { countryMenuExpanded = false },
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    ProfileCatalog.COUNTRIES.forEach { option: CountryOption ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(option.flag, fontSize = 18.sp)
                                    Text(option.name, modifier = Modifier.padding(start = 10.dp))
                                }
                            },
                            onClick = {
                                countryCode = option.code
                                showCountryOnline = option.code.isNotBlank()
                                countryMenuExpanded = false
                            }
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.edit_player_profile_show_country_in_online_games), color = tc.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.edit_player_profile_your_choice_can_be_changed_anytime), color = tc.textSecondary, fontSize = 10.sp)
                }
                Switch(
                    checked = countryCode.isNotBlank() && showCountryOnline,
                    enabled = countryCode.isNotBlank(),
                    modifier = Modifier.alpha(if (countryCode.isNotBlank()) 1f else 0.45f),
                    onCheckedChange = { showCountryOnline = it }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFAF6EE), contentColor = Color(0xFF231709)),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text(stringResource(R.string.common_cancel), fontWeight = FontWeight.SemiBold) }
            Button(
                onClick = {
                    onSave { current ->
                        current.copy(
                            playerHandle = if (nameChanged) name else current.playerHandle,
                            playerHandleCustom = current.playerHandleCustom || nameChanged,
                            avatarIcon = avatar,
                            useCustomAvatar = useCustomAvatar,
                            countryCode = countryCode,
                            showCountryInOnline = countryCode.isNotBlank() && showCountryOnline
                        )
                    }
                    onDismiss()
                },
                enabled = !nameChanged || validName,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF231709), contentColor = Color(0xFFFAF6EE)),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text(stringResource(R.string.common_save), fontWeight = FontWeight.Bold) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileNameField(name: String, onNameChange: (String) -> Unit, isError: Boolean) {
    val tc = TrumpTheme.colors
    val fieldText = if (tc.isDark) tc.textPrimary else ProfileEspresso
    val fieldSurface = tc.fieldSurface
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    val colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = fieldText,
        unfocusedTextColor = fieldText,
        errorTextColor = fieldText,
        focusedContainerColor = fieldSurface,
        unfocusedContainerColor = fieldSurface,
        errorContainerColor = fieldSurface,
        focusedBorderColor = ProfileAntiqueGold,
        unfocusedBorderColor = if (tc.isDark) tc.border else ProfileFieldBorder
    )
    BasicTextField(
        value = name,
        onValueChange = onNameChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = LocalTextStyle.current.copy(color = fieldText),
        cursorBrush = SolidColor(fieldText),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = name,
                innerTextField = innerTextField,
                enabled = true,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                isError = isError,
                label = { Text(stringResource(R.string.edit_player_profile_name), color = fieldText) },
                supportingText = { Text(stringResource(R.string.edit_player_profile_3_16_characters_letters_numbers_underscores_spaces)) },
                colors = colors,
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = true,
                        isError = isError,
                        interactionSource = interactionSource,
                        colors = colors,
                        shape = shape,
                        focusedBorderThickness = 1.5.dp,
                        unfocusedBorderThickness = 1.dp
                    )
                }
            )
        }
    )
}

@Composable
private fun AvatarUnlockCard(
    milestone: AvatarUnlockMilestone,
    experiencePoints: Int,
    actionLabel: String?,
    onAction: () -> Unit
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tc.elevatedSurface,
        border = BorderStroke(1.dp, tc.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(46.dp)) {
                Surface(
                    shape = CircleShape,
                    border = BorderStroke(1.dp, tc.goldAccent),
                    modifier = Modifier.size(42.dp)
                ) {
                    AnimojiAvatar(
                        icon = milestone.icon,
                        animate = false,
                        inactiveOpacity = 1f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = ProfileEspresso,
                    border = BorderStroke(1.dp, ProfileAntiqueGold),
                    modifier = Modifier.align(Alignment.BottomEnd).size(17.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = ProfileAntiqueGold, modifier = Modifier.size(9.dp))
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    stringResource(R.string.edit_player_profile_how_to_unlock),
                    color = tc.textPrimary,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = milestone.name,
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = milestone.requirement,
                    color = tc.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
                milestone.requiredXp?.let { target ->
                    val current = experiencePoints.coerceIn(0, target)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LinearProgressIndicator(
                            progress = { current.toFloat() / target },
                            modifier = Modifier.weight(1f).height(3.dp),
                            color = ProfileAntiqueGold,
                            trackColor = tc.border,
                            gapSize = 0.dp
                        )
                        Text(stringResource(R.string.edit_player_profile_xp, current, target), color = tc.textSecondary, fontSize = 10.sp, lineHeight = 12.sp)
                    }
                }
            }
            if (actionLabel != null) {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        actionLabel,
                        color = tc.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
