package com.r2vstudios.trump.ui.screens.auth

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.RoyalSpadeCrest
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.CreamBorder
import com.r2vstudios.trump.ui.theme.CreamSurface
import com.r2vstudios.trump.ui.theme.DangerCoral
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.GoldPrimary
import com.r2vstudios.trump.ui.theme.RoyalNavy
import com.r2vstudios.trump.ui.theme.RoyalObsidian
import com.r2vstudios.trump.ui.theme.RoyalVelvet
import com.r2vstudios.trump.ui.theme.SurfaceCard
import com.r2vstudios.trump.ui.theme.TextPrimary
import com.r2vstudios.trump.ui.theme.TextSecondary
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
    val user by viewModel.currentUser.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(user?.uid, isWelcomeMode) {
        if (isWelcomeMode && user != null) {
            onSignedInContinue()
        }
    }

    var displayName by remember(user?.displayName) { mutableStateOf(user?.displayName ?: GuestNameGenerator.next()) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegisterMode by remember(user?.isGuest) { mutableStateOf(user?.isGuest == true) }
    var showEmailForm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(RoyalNavy, RoyalObsidian)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!isWelcomeMode) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = "Account",
                    color = EspressoPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RoyalSpadeCrest(size = 78.dp)
                Text(
                    text = "TRUMP",
                    color = EspressoPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp
                )
                Text(
                    text = "Royal Spades • Online Multiplayer",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        statusMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(msg, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
            }
        }

        // Primary Sign-In Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = RoyalVelvet,
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f)),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (SHOW_GOOGLE_SIGN_IN && viewModel.isFirebaseConfigured) {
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
                        HorizontalDivider(color = CreamBorder.copy(alpha = 0.4f), modifier = Modifier.weight(1f))
                        Text("OR", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        HorizontalDivider(color = CreamBorder.copy(alpha = 0.4f), modifier = Modifier.weight(1f))
                    }
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        focusedLabelColor = GoldPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                TactileGameButton(
                    text = if (user == null) "Play as Guest" else "Save Name",
                    enabled = !isBusy,
                    tone = TactileButtonTone.PRIMARY,
                    height = 50.dp,
                    onClick = { viewModel.updateGuestOrDisplayName(displayName) },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isWelcomeMode && viewModel.isFirebaseConfigured) {
                    TextButton(
                        onClick = { showEmailForm = !showEmailForm },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = when {
                                showEmailForm -> "Hide Email Form"
                                user?.isGuest == true -> "Link Email to Save Progress"
                                else -> "Sign in with Email"
                            },
                            color = GoldPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (showEmailForm && viewModel.isFirebaseConfigured) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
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
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedTextColor = TextPrimary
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
                            focusedBorderColor = GoldPrimary,
                            focusedLabelColor = GoldPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedTextColor = TextPrimary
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
                            containerColor = GoldPrimary,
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
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        if (user != null && !isWelcomeMode) {
            if (user?.isGuest == false) {
                OutlinedButton(
                    onClick = { viewModel.signOut() },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, CreamBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Log Out", color = EspressoPrimary, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = { showDeleteConfirm = true },
                enabled = !isBusy,
                border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (user?.isGuest == true) "Reset Guest Data" else "Delete Account & Data",
                    color = DangerCoral,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showDeleteConfirm) {
        RoyalGameDialog(
            title = "Delete Account?",
            subtitle = "This action cannot be undone",
            onDismiss = { showDeleteConfirm = false }
        ) {
            Text(
                text = "This permanently removes your profile, leaderboard entry, and saved stats from this app and Firebase.",
                color = TextSecondary,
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
                    text = "Delete",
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
private fun GoogleGLogo(modifier: Modifier = Modifier) {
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
