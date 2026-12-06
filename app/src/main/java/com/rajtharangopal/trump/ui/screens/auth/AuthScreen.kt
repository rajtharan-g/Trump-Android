package com.rajtharangopal.trump.ui.screens.auth

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SportsEsports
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtharangopal.trump.ui.theme.CreamBorder
import com.rajtharangopal.trump.ui.theme.CreamSurface
import com.rajtharangopal.trump.ui.theme.EspressoBtnText
import com.rajtharangopal.trump.ui.theme.EspressoBtnTop
import com.rajtharangopal.trump.ui.theme.EspressoPrimary
import com.rajtharangopal.trump.ui.theme.GoldPrimary
import com.rajtharangopal.trump.ui.theme.RoyalNavy
import com.rajtharangopal.trump.ui.theme.RoyalObsidian
import com.rajtharangopal.trump.ui.theme.RoyalVelvet
import com.rajtharangopal.trump.ui.theme.SurfaceCard
import com.rajtharangopal.trump.ui.theme.TextPrimary
import com.rajtharangopal.trump.ui.theme.TextSecondary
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

    var displayName by remember(user?.displayName) { mutableStateOf(user?.displayName ?: "Player 1") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegisterMode by remember(user?.isGuest) { mutableStateOf(user?.isGuest == true) }
    var showEmailForm by remember { mutableStateOf(false) }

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
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CreamSurface,
                    border = BorderStroke(1.5.dp, CreamBorder),
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("♠", color = EspressoPrimary, fontSize = 34.sp, fontWeight = FontWeight.Black)
                    }
                }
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
                                GoogleSignInHelper.requestGoogleIdToken(context)
                                    .onSuccess { token -> viewModel.signInWithGoogleIdToken(token) }
                                    .onFailure { err ->
                                        viewModel.showStatusMessage(err.message ?: "Google sign-in cancelled.")
                                    }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, CreamBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = EspressoPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Sign in with Google", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                PlayGamesSignInHelper.requestPlayGamesAuthCode(context)
                                    .onSuccess { code -> viewModel.signInWithPlayGames(code) }
                                    .onFailure { err ->
                                        viewModel.showStatusMessage(err.message ?: "Play Games sign-in cancelled.")
                                    }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, Color(0xFF1E8E5A)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFFF1FAF5),
                            contentColor = Color(0xFF155E3B)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = null,
                            tint = Color(0xFF1E8E5A),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(" Sign in with Play Games", fontSize = 15.sp, fontWeight = FontWeight.Bold)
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

                Button(
                    onClick = { viewModel.updateGuestOrDisplayName(displayName) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EspressoBtnTop,
                        contentColor = EspressoBtnText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = if (user == null) "Play as Guest" else "Save Name",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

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
            OutlinedButton(
                onClick = { viewModel.signOut() },
                border = BorderStroke(1.dp, CreamBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Log Out", color = EspressoPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}
