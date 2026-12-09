package com.r2vstudios.trump.data.firebase

import android.content.Context
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import java.io.IOException

/** Turns known failures into useful UI text and reports unexpected failures without payloads. */
object AppErrorHandler {
    fun message(context: Context, operation: String, error: Throwable): String {
        if (error is CancellationException) throw error
        val known = knownMessage(error)
        if (known != null) return known
        reportUnexpected(context, operation, error)
        return "Something went wrong. Please try again."
    }

    fun reportUnexpected(context: Context, operation: String, error: Throwable) {
        if (error is CancellationException) throw error
        if (knownMessage(error) != null || !FirebaseAvailability.isConfigured(context)) return
        runCatching {
            FirebaseCrashlytics.getInstance().apply {
                setCustomKey("failed_operation", operation.take(60))
                val sanitized = IllegalStateException("Unexpected $operation: ${error.javaClass.simpleName}")
                sanitized.stackTrace = error.stackTrace
                recordException(sanitized)
            }
        }
    }

    private fun knownMessage(error: Throwable): String? {
        val text = error.message.orEmpty()
        if (error is IOException || error is FirebaseFirestoreException &&
            error.code in setOf(FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED)) {
            return "Connection lost. Check your internet and try again."
        }
        if (error is FirebaseFirestoreException &&
            error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
            text.contains("permission denied", ignoreCase = true)) {
            return "Access denied. Sign in again and retry."
        }
        if (error is FirebaseAuthException) {
            return when (error.errorCode) {
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_EMAIL" ->
                    "Check your email and password, then try again."
                "ERROR_EMAIL_ALREADY_IN_USE" -> "This email already has an account. Sign in instead."
                "ERROR_WEAK_PASSWORD" -> "Choose a stronger password and try again."
                "ERROR_USER_NOT_FOUND" -> "No account found for that email. Check it or create an account."
                "ERROR_USER_DISABLED" -> "This account is unavailable. Contact support if you need help."
                "ERROR_REQUIRES_RECENT_LOGIN" -> "Sign in again before deleting your account."
                "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Wait a moment and try again."
                "ERROR_NETWORK_REQUEST_FAILED" -> "Connection lost. Check your internet and try again."
                else -> null
            }
        }
        return when {
            text.contains("sign-in cancelled", true) || text.contains("sign-in was cancelled", true) ->
                "Sign-in cancelled. You can try again when ready."
            text.contains("No Google account available", true) ->
                "No Google account is available on this device. Try another sign-in method."
            text.contains("Firebase is not configured", true) ||
                text.contains("Realtime Database URL missing", true) ->
                "Online play is unavailable right now. Please try again later."
            text.contains("room", true) && text.contains("not found", true) -> "Room not found. Check the code and try again."
            text.contains("room", true) && text.contains("expired", true) -> "This room has expired. Start a new match."
            text.contains("room", true) && text.contains("full", true) -> "This room is full. Find another match."
            text.contains("already started", true) -> "This match has already started. Find another room."
            text.contains("host changed", true) -> "The room host changed. Please try again."
            text.contains("room changed", true) -> "The room changed. Please try again."
            text.contains("No seats are available", true) -> "This room is full. Find another match."
            text.contains("Removed from table", true) -> "You were removed after being away for several turns. Start a new match."
            text.contains("match changed", true) -> "The match changed. Please try that move again."
            text.contains("sign in", true) -> "Sign in and try again."
            else -> null
        }
    }
}
