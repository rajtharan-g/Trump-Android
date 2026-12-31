package com.r2vstudios.trump.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.data.local.activePlayerHandle
import com.r2vstudios.trump.domain.model.AvatarCatalog
import com.r2vstudios.trump.domain.model.GuestNameGenerator
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.repository.ProviderReauthentication
import com.r2vstudios.trump.ui.components.EditPlayerProfileDialog
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.components.avatarBackgroundColor
import com.r2vstudios.trump.ui.theme.TrumpDisplayFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    isWelcomeMode: Boolean = false,
    googleSignInEnabled: Boolean = true,
    playGamesSignInEnabled: Boolean = false,
    preferences: AppPreferences = AppPreferences(),
    avatarCatalog: AvatarCatalog = ProfileCatalog.defaultAvatars,
    unlockedAvatars: Set<String> = emptySet(),
    experiencePoints: Int = 0,
    onUpdatePreferences: ((AppPreferences) -> AppPreferences) -> Unit = {},
    onAccountDeleted: () -> Unit = {},
    onSignOut: () -> Unit,
    onSignedInContinue: () -> Unit = {},
    onOpenPlay: () -> Unit = {},
    onBack: () -> Unit
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val activeHandle = preferences.activePlayerHandle(user)
    val loadingMessage by viewModel.loadingMessage.collectAsStateWithLifecycle()
    val isBusy = loadingMessage != null
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(user?.uid, isWelcomeMode) {
        if (isWelcomeMode && user != null) {
            onSignedInContinue()
        }
    }

    val tc = TrumpTheme.colors
    var displayName by remember(user?.displayName) { mutableStateOf(user?.displayName ?: GuestNameGenerator.next()) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var providerToUnlink by remember { mutableStateOf<String?>(null) }
    var showEditProfile by remember { mutableStateOf(false) }
    var deleteConfirmation by remember { mutableStateOf("") }

    val isSignedInAccount = user != null && user?.isGuest == false && !isWelcomeMode
    val hasGoogleProvider = "google.com" in user?.authProviderIds.orEmpty()
    val hasPlayGamesProvider = "playgames.google.com" in user?.authProviderIds.orEmpty()
    val accountSubtitle = when {
        user?.isGuest != false -> stringResource(R.string.auth_guest_mode_saved_on_this_device)
        else -> stringResource(R.string.auth_cloud_backup_active)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarmEnd)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        if (!isWelcomeMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier.size(40.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.common_back),
                            tint = tc.controlText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.auth_account),
                        color = tc.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = accountSubtitle,
                        color = tc.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = if (isWelcomeMode) 22.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isWelcomeMode) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RoyalSpadeCrest(size = 78.dp)
                    Text(
                        text = "TRUMP",
                        color = tc.textPrimary,
                        fontFamily = TrumpDisplayFontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp
                    )
                    Text(
                        text = stringResource(R.string.auth_four_players_one_trump_suit_every_trick),
                        color = tc.textSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

        statusMessage
            ?.takeUnless {
                it.contains("connected to your account", ignoreCase = true) ||
                    it.startsWith("Signed in with ", ignoreCase = true) ||
                    it.endsWith(" disconnected.", ignoreCase = true)
            }
            ?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tc.surface,
                border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(msg, color = tc.textPrimary, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
            }
        }

        // Primary Account / Sign-In Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = tc.creamPanel,
            border = BorderStroke(1.2.dp, tc.border),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box {
                Text(
                    text = "♠",
                    color = tc.medallionGold.copy(alpha = 0.05f),
                    fontSize = 112.sp,
                    lineHeight = 112.sp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 8.dp, top = 0.dp)
                )
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                if (isWelcomeMode && user?.isGuest != false) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.auth_new_to_trump_start_here), color = tc.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(stringResource(R.string.auth_no_account_needed_we_ll_guide_you), color = tc.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("Deal", "Learn", "Play").forEachIndexed { step, label ->
                                Surface(shape = RoundedCornerShape(10.dp), color = tc.elevatedSurface, border = BorderStroke(1.dp, tc.border), modifier = Modifier.weight(1f)) {
                                    Column(Modifier.padding(vertical = 8.dp, horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(listOf("🂠", "♠", "🏆")[step], fontSize = 17.sp)
                                        Text(label, color = tc.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (step < 2) Text("›", color = tc.antiqueGoldLabel, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (!isWelcomeMode) {
                    val activeUser = user
                    val googleLabel = activeUser?.authProviderLabels?.get("google.com")
                        ?: activeUser?.email
                        ?: "Google account"
                    val playGamesLabel = activeUser?.authProviderLabels?.get("playgames.google.com")
                        ?: activeUser?.displayName
                        ?: "Play Games account"

                    Surface(
                        onClick = { showEditProfile = true },
                        shape = RoundedCornerShape(14.dp),
                        color = tc.warmPanel,
                        border = BorderStroke(1.dp, tc.mutedGoldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = avatarBackgroundColor(preferences.avatarIcon),
                                border = BorderStroke(2.dp, tc.medallionGold),
                                modifier = Modifier.size(52.dp).clip(CircleShape)
                            ) {
                                UserAvatarContent(
                                    photoUrl = activeUser?.photoUrl?.takeUnless { preferences.useCustomAvatar },
                                    fallbackText = preferences.avatarIcon,
                                    fallbackColor = tc.controlText,
                                    fallbackFontSize = 26.sp,
                                    modifier = Modifier.clip(CircleShape)
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.auth_player_name),
                                    color = tc.antiqueGoldLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                )
                                Text(
                                    text = activeHandle,
                                    color = tc.controlText,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.auth_edit_player_profile),
                                tint = tc.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val showGoogleProvider = googleSignInEnabled || hasGoogleProvider
                    val showPlayGamesProvider = false
                    if (viewModel.isFirebaseConfigured && showGoogleProvider) {
                        val onGoogleConnect = {
                            scope.launch {
                                GoogleSignInHelper.requestGoogleSignIn(context)
                                    .onSuccess(viewModel::signInWithGoogle)
                                    .onFailure { viewModel.showStatusError("google_credential", it) }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = tc.creamPanel,
                            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.75f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(stringResource(R.string.auth_linked_accounts), color = tc.antiqueGoldLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                                if (hasGoogleProvider) {
                                    AccountProviderRow(
                                        isGoogle = true,
                                        detail = googleLabel,
                                        connected = true,
                                        connectLabel = "",
                                        canUnlink = false,
                                        enabled = !isBusy,
                                        onConnect = {},
                                        onUnlink = {}
                                    )
                                } else {
                                    GoogleSignInButton(
                                        label = stringResource(if (isSignedInAccount) R.string.auth_link_google else R.string.auth_continue_with_google),
                                        loading = isBusy,
                                        enabled = !isBusy,
                                        onClick = { onGoogleConnect() }
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = tc.parchmentPanel,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (hasGoogleProvider) R.string.auth_google_connected_hint
                                            else R.string.auth_google_backup_hint
                                        ),
                                        color = tc.textSecondary,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isSignedInAccount) {
                        Button(
                            onClick = { showSignOutConfirm = true },
                            enabled = !isBusy,
                            border = BorderStroke(1.5.dp, if (tc.isDark) tc.border else tc.controlText),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = tc.ivoryControl,
                                contentColor = tc.controlText),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(stringResource(R.string.auth_log_out), color = tc.controlText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (isWelcomeMode) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text(stringResource(R.string.auth_player_name_2)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = tc.goldAccent,
                            unfocusedBorderColor = tc.border,
                            focusedLabelColor = tc.goldAccent,
                            unfocusedLabelColor = tc.textSecondary,
                            unfocusedTextColor = tc.textPrimary,
                            focusedTextColor = tc.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    TactileGameButton(
                        text = stringResource(R.string.auth_start_as_guest),
                        enabled = !isBusy,
                        tone = TactileButtonTone.PRIMARY,
                        height = 50.dp,
                        onClick = { viewModel.updateGuestOrDisplayName(displayName) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (viewModel.isFirebaseConfigured && googleSignInEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = tc.border.copy(alpha = 0.6f))
                            Text(stringResource(R.string.auth_or), color = tc.textSecondary, fontSize = 12.sp)
                            HorizontalDivider(modifier = Modifier.weight(1f), color = tc.border.copy(alpha = 0.6f))
                        }
                        GoogleSignInButton(
                            label = stringResource(R.string.auth_continue_with_google),
                            loading = isBusy,
                            enabled = !isBusy,
                            onClick = {
                                scope.launch {
                                    GoogleSignInHelper.requestGoogleSignIn(context)
                                        .onSuccess(viewModel::signInWithGoogle)
                                        .onFailure { viewModel.showStatusError("google_credential", it) }
                                }
                            }
                        )
                    }
                    Text(stringResource(R.string.auth_progress_stays_on_this_device_you_can), color = tc.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }

                }
            }
        }

        }

        if (!isWelcomeMode) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = tc.neutralTrack, thickness = 1.dp)
                OutlinedButton(
                    onClick = { deleteConfirmation = ""; showDeleteConfirm = true },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, tc.destructiveAccent.copy(alpha = 77f / 255f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tc.destructiveAccent.copy(alpha = 13f / 255f),
                        contentColor = tc.destructiveAccent
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (!isSignedInAccount) stringResource(R.string.auth_reset_guest_data) else stringResource(R.string.auth_delete_account_data),
                        color = tc.destructiveAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }

    providerToUnlink?.let { providerId ->
        val providerName = if (providerId == "google.com") stringResource(R.string.auth_google) else stringResource(R.string.auth_play_games)
        AlertDialog(
            onDismissRequest = { providerToUnlink = null },
            title = { Text(stringResource(R.string.auth_unlink, providerName)) },
            text = { Text(stringResource(R.string.auth_you_can_still_sign_in_with_the)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        providerToUnlink = null
                        viewModel.unlinkProvider(providerId)
                    }
                ) { Text(stringResource(R.string.auth_unlink_2), color = tc.destructiveAccent) }
            },
            dismissButton = {
                TextButton(onClick = { providerToUnlink = null }) { Text(stringResource(R.string.auth_keep_connected)) }
            }
        )
    }

    if (showEditProfile) {
        EditPlayerProfileDialog(
            preferences = preferences,
            avatarCatalog = avatarCatalog,
            currentName = activeHandle,
            unlockedAvatars = unlockedAvatars,
            experiencePoints = experiencePoints,
            photoUrl = user?.photoUrl,
            onDismiss = { showEditProfile = false },
            onOpenPlay = onOpenPlay,
            onSave = onUpdatePreferences
        )
    }

    if (showSignOutConfirm) {
        RoyalGameDialog(
            title = stringResource(R.string.auth_log_out_2),
            subtitle = stringResource(R.string.auth_end_your_current_session),
            onDismiss = { showSignOutConfirm = false }
        ) {
            Text(
                text = stringResource(R.string.auth_are_you_sure_you_want_to_log),
                color = tc.textSecondary,
                fontSize = 14.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = stringResource(R.string.common_cancel),
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    onClick = { showSignOutConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.actionSurface,
                        contentColor = tc.onActionSurface
                    ),
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.auth_log_out), color = tc.onActionSurface, fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (showDeleteConfirm) {
        val isGuestAccount = !isSignedInAccount
        RoyalGameDialog(
            title = if (isGuestAccount) stringResource(R.string.auth_reset_guest_data_2) else stringResource(R.string.auth_delete_account),
            subtitle = if (isGuestAccount) stringResource(R.string.auth_start_fresh_on_this_device) else stringResource(R.string.auth_this_action_cannot_be_undone),
            onDismiss = { if (!isBusy) showDeleteConfirm = false }
        ) {
            Text(
                text = if (isGuestAccount) {
                    stringResource(R.string.auth_your_local_progress_cannot_be_recovered)
                } else {
                    stringResource(R.string.auth_this_permanently_removes_your_profile_leaderboard)
                },
                color = tc.textSecondary,
                fontSize = 14.sp
            )
            if (!isGuestAccount) {
                OutlinedTextField(
                    value = deleteConfirmation,
                    onValueChange = { deleteConfirmation = it.take(16) },
                    placeholder = { Text(stringResource(R.string.auth_type_delete_to_confirm)) },
                    singleLine = true,
                    enabled = !isBusy,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.danger,
                        unfocusedBorderColor = tc.border,
                        focusedLabelColor = tc.danger,
                        unfocusedLabelColor = tc.textSecondary,
                        unfocusedTextColor = tc.textPrimary,
                        focusedTextColor = tc.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = stringResource(R.string.common_cancel),
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    enabled = !isBusy,
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        viewModel.deleteAccount(
                            reauthenticate = { linkedProviders ->
                                when {
                                    "google.com" in linkedProviders -> {
                                        val google = GoogleSignInHelper.requestGoogleSignIn(context).getOrThrow()
                                        ProviderReauthentication("google.com", google.idToken)
                                    }
                                    "playgames.google.com" in linkedProviders -> {
                                        val playGames = PlayGamesSignInHelper.requestPlayGamesSignIn(context).getOrThrow()
                                        ProviderReauthentication("playgames.google.com", playGames.serverAuthCode)
                                    }
                                    else -> error("Reconnect a linked sign-in method and try again.")
                                }
                            },
                            onSuccess = {
                                showDeleteConfirm = false
                                scope.launch {
                                    runCatching { GoogleSignInHelper.clearCredentialState(context) }
                                    onAccountDeleted()
                                }
                            }
                        )
                    },
                    enabled = !isBusy && (isGuestAccount || deleteConfirmation.equals("DELETE", ignoreCase = true)),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tc.destructiveAccent,
                        contentColor = tc.onDestructiveAccent,
                        disabledContainerColor = tc.destructiveAccent.copy(alpha = 0.4f),
                        disabledContentColor = tc.onDestructiveAccent.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.weight(1f)
                ) { Text(if (isGuestAccount) stringResource(R.string.auth_reset_data) else stringResource(R.string.auth_delete), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
internal fun GoogleSignInButton(
    label: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val tc = TrumpTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, tc.medallionGold),
        colors = ButtonDefaults.buttonColors(
            containerColor = tc.ivoryControl,
            contentColor = tc.controlText,
            disabledContainerColor = tc.ivoryControl.copy(alpha = 0.6f),
            disabledContentColor = tc.controlText.copy(alpha = 0.6f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = tc.controlText
            )
            Spacer(Modifier.width(10.dp))
        } else {
            GoogleGLogo(Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun AccountProviderRow(
    isGoogle: Boolean,
    detail: String,
    connected: Boolean,
    connectLabel: String,
    canUnlink: Boolean,
    enabled: Boolean,
    onConnect: () -> Unit,
    onUnlink: () -> Unit
) {
    val tc = TrumpTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = tc.ivoryPanel,
            border = BorderStroke(1.dp, tc.neutralTrack),
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
            if (isGoogle) {
                GoogleGLogo(Modifier.size(26.dp))
            } else {
                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = tc.connectedAccountIcon, modifier = Modifier.size(26.dp))
            }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(if (isGoogle) stringResource(R.string.auth_google) else stringResource(R.string.auth_play_games), color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = tc.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        if (connected) {
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = CircleShape,
                    color = tc.success.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tc.success.copy(alpha = 0.38f))
                ) {
                    Text(stringResource(R.string.auth_connected), color = tc.success, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                if (canUnlink) {
                    TextButton(onClick = onUnlink, enabled = enabled, modifier = Modifier.height(30.dp)) {
                        Text(stringResource(R.string.auth_unlink_2), color = tc.textSecondary, fontSize = 12.sp)
                    }
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = tc.ivoryControl,
                border = BorderStroke(1.dp, tc.medallionGold),
                modifier = Modifier.clip(CircleShape).clickable(enabled = enabled, onClick = onConnect)
            ) {
                Text(connectLabel, color = tc.bronzeLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.21f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        drawArc(color = Color(0xFFEA4335), startAngle = 215f, sweepAngle = 105f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        drawArc(color = Color(0xFFFBBC05), startAngle = 145f, sweepAngle = 72f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        drawArc(color = Color(0xFF34A853), startAngle = 48f, sweepAngle = 99f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        drawArc(color = Color(0xFF4285F4), startAngle = -3f, sweepAngle = 54f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset, size.height * 0.50f),
            strokeWidth = strokeWidth
        )
    }
}
