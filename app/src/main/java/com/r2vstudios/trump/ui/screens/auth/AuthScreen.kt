package com.r2vstudios.trump.ui.screens.auth

import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.EditHandleAvatarSheet
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.theme.TrumpDisplayFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.domain.model.GuestNameGenerator
import com.r2vstudios.trump.domain.repository.ProviderReauthentication
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    isWelcomeMode: Boolean = false,
    currentAvatarIcon: String = "♠",
    currentHandle: String = "tharanit99",
    onSaveInGameProfile: (String, String) -> Unit = { _, _ -> },
    onAccountDeleted: () -> Unit = {},
    onSignedInContinue: () -> Unit = {},
    onBack: () -> Unit
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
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
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegisterMode by remember(user?.isGuest) { mutableStateOf(user?.isGuest == true) }
    var showEmailForm by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var providerToUnlink by remember { mutableStateOf<String?>(null) }
    var showEditHandleAvatar by remember { mutableStateOf(false) }
    var deleteConfirmation by remember { mutableStateOf("") }

    val isSignedInAccount = user != null && user?.isGuest == false && !isWelcomeMode
    val hasGoogleProvider = "google.com" in user?.authProviderIds.orEmpty()
    val hasPlayGamesProvider = "playgames.google.com" in user?.authProviderIds.orEmpty()
    val accountSubtitle = when {
        user?.isGuest != false -> "Guest mode · Saved on this device"
        else -> "Cloud backup active"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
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
                            contentDescription = "Back",
                            tint = Color(0xFF231709),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "ACCOUNT",
                        color = tc.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = accountSubtitle,
                        color = tc.textSecondary,
                        fontSize = 11.5.sp,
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
                        text = "Four players. One trump suit. Every trick counts.",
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
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(msg, color = tc.textPrimary, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
            }
        }

        // Primary Account / Sign-In Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = tc.surface,
            border = BorderStroke(1.2.dp, tc.border),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isWelcomeMode && user?.isGuest != false) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("New to Trump? Start here.", color = tc.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text("No account needed. We’ll guide you through your first round, one move at a time.", color = tc.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("Deal", "Learn", "Play").forEachIndexed { step, label ->
                                Surface(shape = RoundedCornerShape(10.dp), color = tc.surfaceElevated, border = BorderStroke(1.dp, tc.border), modifier = Modifier.weight(1f)) {
                                    Column(Modifier.padding(vertical = 8.dp, horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(listOf("🂠", "♠", "🏆")[step], fontSize = 17.sp)
                                        Text(label, color = tc.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (step < 2) Text("›", color = tc.gold, fontSize = 18.sp, fontWeight = FontWeight.Bold)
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

                    if (isSignedInAccount && activeUser != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = tc.ctaTop,
                                border = BorderStroke(2.dp, Color(0xFFD4AF37)),
                                modifier = Modifier.size(52.dp).clip(CircleShape)
                            ) {
                                UserAvatarContent(
                                    photoUrl = activeUser.photoUrl,
                                    fallbackText = activeUser.displayName.trim().take(1).uppercase().ifEmpty { "P" },
                                    fallbackColor = tc.ctaText,
                                    fallbackFontSize = 20.sp
                                )
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(activeUser.displayName, color = tc.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    accountSubtitle,
                                    color = tc.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = tc.ctaTop,
                                border = BorderStroke(2.dp, Color(0xFFD4AF37)),
                                modifier = Modifier.size(52.dp).clip(CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(currentAvatarIcon, fontSize = 26.sp)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(activeUser?.displayName ?: "Guest Player", color = tc.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                Text(accountSubtitle, color = tc.textSecondary, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tc.surfaceElevated,
                        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).clickable { showEditHandleAvatar = true },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("IN-GAME HANDLE", color = tc.textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Black, letterSpacing = 0.7.sp)
                                Text(currentHandle, color = tc.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("GAME AVATAR", color = tc.textSecondary, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                                Surface(shape = CircleShape, color = tc.ctaTop, border = BorderStroke(1.dp, Color(0xFFD4AF37)), modifier = Modifier.size(32.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Text(currentAvatarIcon, fontSize = 17.sp) }
                                }
                            }
                            IconButton(onClick = { showEditHandleAvatar = true }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit in-game profile", tint = tc.gold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (viewModel.isFirebaseConfigured) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFFFFCF5),
                            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.75f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("SIGN-IN METHODS", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.9.sp)
                                AccountProviderRow(
                                    isGoogle = true,
                                    detail = if (hasGoogleProvider) googleLabel else "Not connected",
                                    connected = hasGoogleProvider,
                                    connectLabel = if (isSignedInAccount) "Link" else "Connect",
                                    canUnlink = hasGoogleProvider && hasPlayGamesProvider,
                                    enabled = !isBusy,
                                    onConnect = {
                                        scope.launch {
                                            GoogleSignInHelper.requestGoogleSignIn(context)
                                                .onSuccess(viewModel::signInWithGoogle)
                                                .onFailure { viewModel.showStatusError("google_credential", it) }
                                        }
                                    },
                                    onUnlink = { providerToUnlink = "google.com" }
                                )
                                HorizontalDivider(color = tc.border.copy(alpha = 0.45f))
                                AccountProviderRow(
                                    isGoogle = false,
                                    detail = if (hasPlayGamesProvider) playGamesLabel else "Not connected",
                                    connected = hasPlayGamesProvider,
                                    connectLabel = if (isSignedInAccount) "Link" else "Connect",
                                    canUnlink = hasGoogleProvider && hasPlayGamesProvider,
                                    enabled = !isBusy,
                                    onConnect = {
                                        scope.launch {
                                            PlayGamesSignInHelper.requestPlayGamesSignIn(context)
                                                .onSuccess(viewModel::signInWithPlayGames)
                                                .onFailure { viewModel.showStatusError("play_games_credential", it) }
                                        }
                                    },
                                    onUnlink = { providerToUnlink = "playgames.google.com" }
                                )
                            }
                        }
                    }
                }

                if (isWelcomeMode) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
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

                    TactileGameButton(
                        text = "Start as Guest",
                        enabled = !isBusy,
                        tone = TactileButtonTone.PRIMARY,
                        height = 50.dp,
                        onClick = { viewModel.updateGuestOrDisplayName(displayName) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Progress stays on this device. You can link an account later.", color = tc.textSecondary, fontSize = 11.5.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }

                if (!isWelcomeMode && !isSignedInAccount && viewModel.isFirebaseConfigured) {
                    TextButton(
                        onClick = { showEmailForm = !showEmailForm },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = if (showEmailForm) "Hide Email Form" else "Use email instead",
                            color = tc.gold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (showEmailForm && viewModel.isFirebaseConfigured) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = tc.surface,
                border = BorderStroke(1.dp, tc.border.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = when {
                            isRegisterMode && user?.isGuest == true -> "Link Email (Keeps Your Stats & Rank)"
                            isRegisterMode -> "Create Account"
                            else -> "Email Sign-In"
                        },
                        color = tc.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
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
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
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
                    Button(
                        onClick = {
                            if (isRegisterMode) {
                                viewModel.registerWithEmail(displayName, email, password)
                            } else {
                                viewModel.signInWithEmail(email, password)
                            }
                        },
                        enabled = !isBusy && email.isNotBlank() && password.length >= 6,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tc.gold,
                            contentColor = Color(0xFF1A1200)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isRegisterMode) "Register" else "Sign In", fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { isRegisterMode = !isRegisterMode },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = if (isRegisterMode) "Already have an account? Sign In" else "New here? Create Account",
                            color = tc.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

            if (!isWelcomeMode) {
                if (isSignedInAccount) {
                    Button(
                        onClick = { showSignOutConfirm = true },
                        enabled = !isBusy,
                        border = BorderStroke(1.5.dp, Color(0xFF231709)),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFAF6EE),
                            contentColor = Color(0xFF231709)
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Log Out", color = Color(0xFF231709), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = Color(0xFFE5DCC5), thickness = 1.dp)
                    OutlinedButton(
                        onClick = { deleteConfirmation = ""; showDeleteConfirm = true },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0x4DC93B2B)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0x0DC93B2B),
                            contentColor = Color(0xFFC93B2B)
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (!isSignedInAccount) "Reset Guest Data" else "Delete Account & Data",
                            color = Color(0xFFC93B2B),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    providerToUnlink?.let { providerId ->
        val providerName = if (providerId == "google.com") "Google" else "Play Games"
        AlertDialog(
            onDismissRequest = { providerToUnlink = null },
            title = { Text("Unlink $providerName?") },
            text = { Text("You can still sign in with the other connected method.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        providerToUnlink = null
                        viewModel.unlinkProvider(providerId)
                    }
                ) { Text("Unlink", color = Color(0xFFC93B2B)) }
            },
            dismissButton = {
                TextButton(onClick = { providerToUnlink = null }) { Text("Keep connected") }
            }
        )
    }

    if (showEditHandleAvatar) {
        EditHandleAvatarSheet(
            currentHandle = currentHandle,
            currentAvatar = currentAvatarIcon,
            onDismiss = { showEditHandleAvatar = false },
            onSave = { handle, avatar ->
                onSaveInGameProfile(handle, avatar)
                showEditHandleAvatar = false
            }
        )
    }

    if (showSignOutConfirm) {
        RoyalGameDialog(
            title = "Log Out?",
            subtitle = "End your current session",
            onDismiss = { showSignOutConfirm = false }
        ) {
            Text(
                text = "Are you sure you want to log out? You can sign back in anytime to restore your synced progress.",
                color = tc.textSecondary,
                fontSize = 14.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TactileGameButton(
                    text = "Cancel",
                    tone = TactileButtonTone.SECONDARY,
                    height = 44.dp,
                    onClick = { showSignOutConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        viewModel.signOut()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF231709),
                        contentColor = Color(0xFFFAF6EE)
                    ),
                    modifier = Modifier.weight(1f)
                ) { Text("Log Out", color = Color(0xFFFAF6EE), fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (showDeleteConfirm) {
        val isGuestAccount = !isSignedInAccount
        RoyalGameDialog(
            title = if (isGuestAccount) "Reset Guest Data?" else "Delete Account?",
            subtitle = if (isGuestAccount) "Start fresh on this device" else "This action cannot be undone",
            onDismiss = { if (!isBusy) showDeleteConfirm = false }
        ) {
            Text(
                text = if (isGuestAccount) {
                    "Your local progress cannot be recovered after reset. This clears matches, coins, XP, badges, and unlocks from this device."
                } else {
                    "This permanently removes your profile, leaderboard entry, coins, and saved stats from this app and your cloud backup."
                },
                color = tc.textSecondary,
                fontSize = 14.sp
            )
            if (!isGuestAccount) {
                OutlinedTextField(
                    value = deleteConfirmation,
                    onValueChange = { deleteConfirmation = it.take(16) },
                    placeholder = { Text("Type DELETE to confirm") },
                    singleLine = true,
                    enabled = !isBusy,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = tc.dangerCoral,
                        unfocusedBorderColor = tc.border,
                        focusedLabelColor = tc.dangerCoral,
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
                    text = "Cancel",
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
                        containerColor = Color(0xFFC93B2B),
                        contentColor = Color(0xFFFAF6EE),
                        disabledContainerColor = Color(0xFFC93B2B).copy(alpha = 0.4f),
                        disabledContentColor = Color(0xFFFAF6EE).copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.weight(1f)
                ) { Text(if (isGuestAccount) "Reset Data" else "Delete", fontWeight = FontWeight.Bold) }
                if (isBusy) CircularProgressIndicator(color = tc.gold, modifier = Modifier.size(20.dp))
            }
        }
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
        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            if (isGoogle) {
                GoogleGLogo(Modifier.size(19.dp))
            } else {
                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = Color(0xFF01875F), modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(if (isGoogle) "Google" else "Play Games", color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = tc.textSecondary, fontSize = 10.5.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        if (connected) {
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = CircleShape,
                    color = tc.exactGreen.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, tc.exactGreen.copy(alpha = 0.38f))
                ) {
                    Text("✓ Connected", color = tc.exactGreen, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                if (canUnlink) {
                    TextButton(onClick = onUnlink, enabled = enabled, modifier = Modifier.height(30.dp)) {
                        Text("Unlink", color = tc.textSecondary, fontSize = 10.sp)
                    }
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = Color(0xFFFAF6EE),
                border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                modifier = Modifier.clip(CircleShape).clickable(enabled = enabled, onClick = onConnect)
            ) {
                Text(connectLabel, color = Color(0xFF8A6824), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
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
