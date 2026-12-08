package com.r2vstudios.trump.ui.screens.auth

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.UserAvatarContent
import com.r2vstudios.trump.ui.theme.TrumpDisplayFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.domain.model.GuestNameGenerator
import kotlinx.coroutines.launch

private const val SHOW_GOOGLE_SIGN_IN = true

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    isWelcomeMode: Boolean = false,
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

    val isSignedInAccount = user != null && user?.isGuest == false && !isWelcomeMode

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
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = tc.textPrimary
                    )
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
                        text = if (isSignedInAccount) "Signed in · Cloud progress active" else "Guest account · Local device only",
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

        statusMessage?.let { msg ->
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
                if (isSignedInAccount) {
                    val activeUser = user!!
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
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            UserAvatarContent(
                                photoUrl = activeUser.photoUrl,
                                fallbackText = activeUser.displayName.trim().take(1).uppercase().ifEmpty { "P" },
                                fallbackColor = tc.ctaText,
                                fallbackFontSize = 20.sp
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = activeUser.displayName,
                                color = tc.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = activeUser.email ?: "Play Games / Online Account",
                                color = tc.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tc.exactGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, tc.exactGreen.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = tc.exactGreen,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Linked",
                                    color = tc.exactGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = tc.border.copy(alpha = 0.35f))
                    Text(
                        text = "Stats, XP, badges, and unlocks are linked to this account. Match history stays on this device.",
                        color = tc.textSecondary,
                        fontSize = 12.sp
                    )
                } else {
                    if (!isWelcomeMode) {
                        val activeGuestName = user?.displayName?.takeIf { it.isNotBlank() } ?: "Guest Player"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tc.surfaceElevated,
                            border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeGuestName,
                                        color = tc.textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Saved on this device only",
                                        color = tc.textSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = tc.goldSoft,
                                    border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = "Guest",
                                        color = tc.gold,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "SAVE YOUR PROGRESS",
                                color = tc.gold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Sign in to sync your stats, XP, badges, and unlocks across devices.",
                                color = tc.textSecondary,
                                fontSize = 12.5.sp
                            )
                        }
                    }

                    if (SHOW_GOOGLE_SIGN_IN && viewModel.isFirebaseConfigured && !isWelcomeMode) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    GoogleSignInHelper.requestGoogleSignIn(context)
                                        .onSuccess { result -> viewModel.signInWithGoogle(result) }
                                        .onFailure { err ->
                                            viewModel.showStatusMessage(err.message ?: "Google sign-in cancelled.")
                                        }
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFDADCE0)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF1F1F1F)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            GoogleGLogo(modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign in with Google",
                                color = Color(0xFF1F1F1F),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    PlayGamesSignInHelper.requestPlayGamesSignIn(context)
                                        .onSuccess { result -> viewModel.signInWithPlayGames(result) }
                                        .onFailure { err ->
                                            viewModel.showStatusMessage(err.message ?: "Play Games sign-in cancelled.")
                                        }
                                }
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF01875F),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Sign in with Play Games",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = tc.border.copy(alpha = 0.4f), modifier = Modifier.weight(1f))
                            Text("OR", color = tc.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            HorizontalDivider(color = tc.border.copy(alpha = 0.4f), modifier = Modifier.weight(1f))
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
                    if (isWelcomeMode) {
                        Text("Progress stays on this device. You can link an account later.", color = tc.textSecondary, fontSize = 11.5.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                } else if (user?.isGuest == true) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tc.goldSoft.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (viewModel.isFirebaseConfigured) {
                                "Guest progress is saved on this device. Link Google, Play Games, or email above to keep it backed up."
                            } else {
                                "Guest progress is saved locally on this device."
                            },
                            color = tc.textPrimary,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (!isWelcomeMode && !isSignedInAccount && viewModel.isFirebaseConfigured) {
                    TextButton(
                        onClick = { showEmailForm = !showEmailForm },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = if (showEmailForm) "Hide Email Form" else "Link Email to Save Progress",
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
                    OutlinedButton(
                        onClick = { showSignOutConfirm = true },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, tc.border),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Log Out", color = tc.textPrimary, fontWeight = FontWeight.Bold)
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HorizontalDivider(color = tc.dangerCoral.copy(alpha = 0.28f))
                    Text(
                        "DANGER ZONE",
                        color = tc.dangerCoral.copy(alpha = 0.86f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                    )
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                    ) {
                        Text(
                            text = if (!isSignedInAccount) "Reset Guest Data" else "Delete Account & Data",
                            color = tc.dangerCoral,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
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
                TactileGameButton(
                    text = "Log Out",
                    tone = TactileButtonTone.DANGER,
                    height = 44.dp,
                    onClick = {
                        showSignOutConfirm = false
                        viewModel.signOut()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showDeleteConfirm) {
        val isGuestAccount = !isSignedInAccount
        RoyalGameDialog(
            title = if (isGuestAccount) "Reset Guest Data?" else "Delete Account?",
            subtitle = if (isGuestAccount) "Start fresh on this device" else "This action cannot be undone",
            onDismiss = { showDeleteConfirm = false }
        ) {
            Text(
                text = if (isGuestAccount) {
                    "This clears your local matches, XP, badges, and unlocks and starts a new guest session."
                } else {
                    "This permanently removes your profile, leaderboard entry, and saved stats from this app and Firebase."
                },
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
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.weight(1f)
                )
                TactileGameButton(
                    text = if (isGuestAccount) "Reset Data" else "Delete",
                    tone = TactileButtonTone.DANGER,
                    height = 44.dp,
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount()
                    },
                    modifier = Modifier.weight(1f)
                )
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
