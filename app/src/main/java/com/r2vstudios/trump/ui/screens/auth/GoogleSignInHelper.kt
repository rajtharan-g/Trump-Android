package com.r2vstudios.trump.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

data class GoogleSignInResult(
    val idToken: String,
    val displayName: String? = null,
    val photoUrl: String? = null
)

object GoogleSignInHelper {

    suspend fun clearCredentialState(context: Context) {
        CredentialManager.create(context.findActivity() ?: context)
            .clearCredentialState(ClearCredentialStateRequest())
    }

    fun getWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId == 0) return null
        return context.getString(resId).takeIf { it.isNotBlank() }
    }

    suspend fun requestGoogleSignIn(context: Context): Result<GoogleSignInResult> {
        val webClientId = getWebClientId(context)
            ?: return Result.failure(
                IllegalStateException(
                    "Google Sign-In is not configured yet. Enable Google provider + SHA-1 in Firebase Console and re-download app/google-services.json."
                )
            )

        val activityContext: Context = context.findActivity() ?: context
        val credentialManager = CredentialManager.create(activityContext)

        // Primary flow for explicit "Sign in with Google" button
        val signInResult = runCatching {
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = activityContext
            )
            GoogleIdTokenCredential.createFrom(response.credential.data).toSignInResult()
        }

        if (signInResult.isSuccess) return signInResult

        val firstError = signInResult.exceptionOrNull()
        if (firstError is GetCredentialCancellationException) {
            return Result.failure(IllegalStateException("Google sign-in cancelled."))
        }

        // Fallback to GetGoogleIdOption if GetSignInWithGoogleOption is unavailable on older Play Services
        return runCatching {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = credentialManager.getCredential(
                request = fallbackRequest,
                context = activityContext
            )
            GoogleIdTokenCredential.createFrom(response.credential.data).toSignInResult()
        }.recoverCatching { err ->
            val message = when (err) {
                is GetCredentialCancellationException -> "Google sign-in cancelled."
                is NoCredentialException -> "No Google account available or app SHA-1 is not registered in Firebase Console. Sign into a Google account on your emulator/phone, add your debug SHA-1 in Firebase, and re-download google-services.json."
                is GetCredentialException -> "Google sign-in failed (${err.type}): ${err.errorMessage ?: err.message ?: "check debug SHA-1 in Firebase Console"}."
                else -> err.message ?: "Google sign-in failed."
            }
            throw IllegalStateException(message, err)
        }
    }

    private fun GoogleIdTokenCredential.toSignInResult(): GoogleSignInResult {
        return GoogleSignInResult(
            idToken = idToken,
            displayName = displayName?.takeIf { it.isNotBlank() },
            photoUrl = profilePictureUri?.toString()?.takeIf { it.isNotBlank() }
        )
    }

    internal tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
