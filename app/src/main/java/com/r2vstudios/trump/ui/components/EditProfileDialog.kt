package com.r2vstudios.trump.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r2vstudios.trump.domain.model.AvatarUnlockMilestone
import com.r2vstudios.trump.domain.model.CountryOption
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun EditProfileDialog(
    currentName: String,
    currentAvatar: String,
    useCustomAvatar: Boolean,
    photoUrl: String?,
    currentCountryCode: String,
    currentCountryVisibleInOnline: Boolean = false,
    unlockedAvatars: Set<String> = setOf("🦁"),
    isGuest: Boolean,
    email: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, avatar: String, useCustomAvatar: Boolean, countryCode: String, showCountryInOnline: Boolean) -> Unit,
    onOpenFullStats: (() -> Unit)? = null,
    showNameEditor: Boolean = true
) {
    val tc = TrumpTheme.colors
    val config = LocalConfiguration.current
    val isSmallPhone = config.screenHeightDp < 740 || config.screenWidthDp < 380

    var name by remember(currentName) { mutableStateOf(currentName) }
    val availableAvatars = remember(unlockedAvatars, currentAvatar) {
        ProfileCatalog.availableAvatarsFor(unlockedAvatars, currentAvatar)
    }
    val earnedAvatarCount = remember(unlockedAvatars) {
        val earnable = ProfileCatalog.AVATAR_UNLOCK_MILESTONES.map { it.icon }.toSet()
        unlockedAvatars.count { it in earnable }
    }
    var avatar by remember(currentAvatar, availableAvatars) {
        mutableStateOf(currentAvatar.takeIf { it in availableAvatars } ?: ProfileCatalog.STARTER_AVATARS.first())
    }
    var customAvatarMode by remember(useCustomAvatar, photoUrl) {
        mutableStateOf(useCustomAvatar || photoUrl.isNullOrBlank())
    }
    var countryCode by remember(currentCountryCode) { mutableStateOf(currentCountryCode) }
    var showCountryOnline by remember(currentCountryVisibleInOnline) {
        mutableStateOf(currentCountryVisibleInOnline)
    }
    var showCountryPicker by remember { mutableStateOf(false) }

    val selectedCountry: CountryOption = ProfileCatalog.countryForCode(countryCode)
        ?: ProfileCatalog.COUNTRIES.first()
    val nextUnlock = remember(unlockedAvatars) {
        ProfileCatalog.nextUnlockFor(unlockedAvatars)
    }
    val subtitleText = email ?: if (isGuest) "Guest Session" else "Connected Account"

    val saveAction = {
        onSave(name.trim(), avatar, customAvatarMode, countryCode, showCountryOnline)
    }

    if (isSmallPhone) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = tc.surface
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Full-screen Royal Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom)))
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(end = 40.dp)
                        ) {
                            Text(
                                text = "Edit Player Profile",
                                color = EspressoBtnText,
                                fontFamily = TrumpUiFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = subtitleText,
                                color = BrassGoldBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = EspressoBtnText,
                                    modifier = Modifier.size(16.dp)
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

                    // Scrollable Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        EditProfileBody(
                            name = name,
                            onNameChange = { name = it },
                            avatar = avatar,
                            customAvatarMode = customAvatarMode,
                            onSelectAvatar = {
                                avatar = it
                                customAvatarMode = true
                            },
                            onToggleCustomAvatarMode = { customAvatarMode = it },
                            photoUrl = photoUrl,
                            availableAvatars = availableAvatars,
                            earnedAvatarCount = earnedAvatarCount,
                            nextUnlock = nextUnlock,
                            showNameEditor = showNameEditor,
                            selectedCountry = selectedCountry,
                            countryCode = countryCode,
                            showCountryOnline = showCountryOnline,
                            onOpenCountryPicker = { showCountryPicker = true },
                            onToggleCountryOnline = { showCountryOnline = it }
                        )
                    }

                    // Always-visible sticky Save footer
                    Surface(
                        color = tc.surface,
                        shadowElevation = 8.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            HorizontalDivider(color = tc.border.copy(alpha = 0.45f))
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                EditProfileFooter(
                                    onOpenFullStats = onOpenFullStats,
                                    onDismiss = onDismiss,
                                    onSave = saveAction
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        RoyalGameDialog(
            title = "Edit Player Profile",
            subtitle = subtitleText,
            onDismiss = onDismiss
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EditProfileBody(
                    name = name,
                    onNameChange = { name = it },
                    avatar = avatar,
                    customAvatarMode = customAvatarMode,
                    onSelectAvatar = {
                        avatar = it
                        customAvatarMode = true
                    },
                    onToggleCustomAvatarMode = { customAvatarMode = it },
                    photoUrl = photoUrl,
                    availableAvatars = availableAvatars,
                    earnedAvatarCount = earnedAvatarCount,
                    nextUnlock = nextUnlock,
                    showNameEditor = showNameEditor,
                    selectedCountry = selectedCountry,
                    countryCode = countryCode,
                    showCountryOnline = showCountryOnline,
                    onOpenCountryPicker = { showCountryPicker = true },
                    onToggleCountryOnline = { showCountryOnline = it }
                )
            }

            HorizontalDivider(color = tc.border.copy(alpha = 0.35f))
            EditProfileFooter(
                onOpenFullStats = onOpenFullStats,
                onDismiss = onDismiss,
                onSave = saveAction
            )
        }
    }

    if (showCountryPicker) {
        RoyalGameDialog(
            title = "Select Country",
            subtitle = "Optional · private unless you choose to share",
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
                                if (option.code.isBlank()) showCountryOnline = false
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
private fun EditProfileBody(
    name: String,
    onNameChange: (String) -> Unit,
    avatar: String,
    customAvatarMode: Boolean,
    onSelectAvatar: (String) -> Unit,
    onToggleCustomAvatarMode: (Boolean) -> Unit,
    photoUrl: String?,
    availableAvatars: List<String>,
    earnedAvatarCount: Int,
    nextUnlock: AvatarUnlockMilestone?,
    showNameEditor: Boolean,
    selectedCountry: CountryOption,
    countryCode: String,
    showCountryOnline: Boolean,
    onOpenCountryPicker: () -> Unit,
    onToggleCountryOnline: (Boolean) -> Unit
) {
    val tc = TrumpTheme.colors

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
                text = "Your character",
                color = tc.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (!photoUrl.isNullOrBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AvatarModeChip(
                        label = "Google Photo",
                        selected = !customAvatarMode,
                        onClick = { onToggleCustomAvatarMode(false) }
                    )
                    AvatarModeChip(
                        label = "Animoji",
                        selected = customAvatarMode,
                        onClick = { onToggleCustomAvatarMode(true) }
                    )
                }
            } else {
                Text(
                    text = "${ProfileCatalog.STARTER_AVATARS.size} starters · $earnedAvatarCount unlocked",
                    color = tc.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
    }

    // Starter & Unlocked Characters (no wall of locks)
    val avatarCells = remember(availableAvatars, photoUrl) {
        val cells = buildList<String> {
            if (!photoUrl.isNullOrBlank()) add("__google_photo__")
            availableAvatars.take(if (!photoUrl.isNullOrBlank()) 4 else 5).forEach { add(it) }
            val flame = "🔥"
            if (flame !in availableAvatars) add(flame)
        }
        cells.take(6)
    }
    val avatarRows = remember(avatarCells) { avatarCells.chunked(3) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        avatarRows.forEach { rowIcons ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowIcons.forEach { icon ->
                    val isPhoto = icon == "__google_photo__"
                    val locked = icon == "🔥" && icon !in availableAvatars
                    val selected = if (isPhoto) !customAvatarMode else customAvatarMode && avatar == icon
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                            color = if (selected) tc.ctaTop else tc.surfaceElevated,
                        border = BorderStroke(
                            width = if (selected) 1.8.dp else 1.dp,
                            color = if (selected) tc.gold else tc.border.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !locked) {
                                if (isPhoto) onToggleCustomAvatarMode(false) else onSelectAvatar(icon)
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            if (isPhoto) {
                                UserAvatarContent(
                                    photoUrl = photoUrl,
                                    fallbackText = "🙂",
                                    fallbackColor = tc.textPrimary,
                                    fallbackFontSize = 22.sp,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp))
                                )
                            } else {
                                AnimojiAvatar(icon = icon, modifier = Modifier.fillMaxSize().alpha(if (locked) 0.42f else 1f))
                            }
                            if (locked) {
                                Icon(Icons.Filled.Lock, contentDescription = "Flame avatar locked", tint = tc.textSecondary, modifier = Modifier.align(Alignment.TopEnd).size(13.dp))
                            } else if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected avatar", tint = BrassGoldBright, modifier = Modifier.align(Alignment.TopEnd).size(15.dp))
                            }
                        }
                    }
                }
                repeat(3 - rowIcons.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        if (nextUnlock != null && nextUnlock.icon != "🔥") NextAvatarUnlockCard(nextUnlock)
    }

    if (showNameEditor) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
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
    }

    // Country can be omitted or shared explicitly.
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
                .clickable(onClick = onOpenCountryPicker)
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
            color = tc.surfaceElevated,
            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = countryCode.isNotBlank()) {
                    if (countryCode.isNotBlank()) onToggleCountryOnline(!showCountryOnline)
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Show country in online games",
                        color = tc.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Shown on tables & leaderboards", color = tc.textSecondary, fontSize = 10.sp)
                }
                Switch(
                    checked = countryCode.isNotBlank() && showCountryOnline,
                    enabled = countryCode.isNotBlank(),
                    onCheckedChange = onToggleCountryOnline
                )
            }
        }
    }

}

@Composable
private fun NextAvatarUnlockCard(
    nextUnlock: AvatarUnlockMilestone?
) {
    val tc = TrumpTheme.colors
    if (nextUnlock == null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tc.goldSoft,
            border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "🏅 All characters unlocked!",
                color = tc.textPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tc.surfaceElevated,
        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.size(46.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tc.goldSoft.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(4.dp)
                            .alpha(0.85f)
                    ) {
                        AnimojiAvatar(icon = nextUnlock.icon, modifier = Modifier.fillMaxSize())
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = tc.ctaTop,
                    border = BorderStroke(1.dp, tc.gold),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = tc.goldBright,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "NEXT UNLOCK · ${nextUnlock.name.uppercase()}",
                    color = tc.gold,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = nextUnlock.requirement,
                    color = tc.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EditProfileFooter(
    onOpenFullStats: (() -> Unit)?,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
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
            onClick = onSave,
            modifier = Modifier.weight(1.2f)
        )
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
