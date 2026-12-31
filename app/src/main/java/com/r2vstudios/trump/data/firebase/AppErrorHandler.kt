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
        if (operation == "play_games_sign_in" && error is FirebaseAuthException &&
            error.errorCode == "ERROR_INVALID_CREDENTIAL"
        ) {
            return "Firebase rejected the Play Games code. Your setup may be correct; this can also be a Firebase Auth issue. Please try again later or use Google sign-in for now."
        }
        val detail = error.message.orEmpty()
        if ((operation == "quick_match" || operation == "start_room") &&
            detail.contains("room", ignoreCase = true) && detail.contains("not found", ignoreCase = true)
        ) {
            return "This table is no longer available. Start a new match."
        }
        val known = knownMessage(error)
        if (known != null) return known
        reportUnexpected(context, operation, error)
        val readable = detail.lineSequence()
            .firstOrNull()
            ?.trim()
            ?.takeIf {
                it.isNotBlank() &&
                    it.length <= 140 &&
                    !it.contains("Exception", ignoreCase = true) &&
                    !it.contains("com.google.") &&
                    !it.contains("java.")
            }
        return readable ?: operationFallback(operation)
    }

    private fun operationFallback(operation: String): String = when (operation) {
        "online_move" -> "Your move couldn't be sent. Try again."
        "observe_room", "observe_match", "load_match" -> "Lost sync with the match table. Check your connection."
        "quick_match" -> "Couldn't join Quick Match right now. Try again."
        "create_room" -> "Couldn't create the room. Try again."
        "join_room" -> "Couldn't join the room. Check the code and try again."
        "start_room" -> "Couldn't start the match. Try again."
        "set_ready" -> "Couldn't update ready status. Try again."
        "google_sign_in", "play_games_sign_in", "guest_sign_in", "sign_in_for_online" ->
            "Sign-in didn't complete. Please try again."
        "unlink_provider" -> "Couldn't unlink that account method. Try again."
        else -> "Request failed ($operation). Please try again."
    }

    fun reportUnexpected(context: Context, operation: String, error: Throwable) {
        if (error is CancellationException) throw error
        if (knownMessage(error) != null || !FirebaseAvailability.isConfigured(context)) return
        runCatching {
            FirebaseCrashlytics.getInstance().apply {
                setCustomKey("failed_operation", operation.take(60))
                setCustomKey("failed_error_type", error.javaClass.simpleName.take(60))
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
                "ERROR_INVALID_CREDENTIAL" -> "The sign-in credentials could not be verified. Try again."
                "ERROR_USER_DISABLED" -> "This account is unavailable. Contact support if you need help."
                "ERROR_REQUIRES_RECENT_LOGIN" -> "Sign in again before deleting your account."
                "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Wait a moment and try again."
                "ERROR_NETWORK_REQUEST_FAILED" -> "Connection lost. Check your internet and try again."
                else -> null
            }
        }
        return when {
            text.contains("Play Games could not verify an active player", true) ->
                "Play Games isn't ready for this account. Open the Play Games app, choose the same Google account, and confirm this game is available to it."
            text.contains("sign-in cancelled", true) || text.contains("sign-in was cancelled", true) ->
                "Sign-in cancelled. You can try again when ready."
            text.contains("No Google account available", true) ->
                "No Google account is available on this device, or this build's debug SHA-1 isn't registered in Firebase."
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
