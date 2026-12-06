package com.r2vstudios.trump.ui.screens.auth

import android.content.Context
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.r2vstudios.trump.ui.screens.auth.GoogleSignInHelper.findActivity
import kotlinx.coroutines.tasks.await

data class PlayGamesSignInResult(
    val serverAuthCode: String,
    val displayName: String? = null,
    val photoUrl: String? = null
)

object PlayGamesSignInHelper {

    /**
     * Authenticates with Google Play Games Services v2, retrieves the player's
     * profile name + avatar URI, and returns a server auth code for Firebase.
     */
    suspend fun requestPlayGamesSignIn(context: Context): Result<PlayGamesSignInResult> {
        val webClientId = GoogleSignInHelper.getWebClientId(context)
            ?: return Result.failure(
                IllegalStateException(
                    "Web Client ID missing. Ensure default_web_client_id is present in google-services.json."
                )
            )

        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Play Games sign-in requires an active screen."))

        return runCatching {
            PlayGamesSdk.initialize(activity)
            val signInClient = PlayGames.getGamesSignInClient(activity)

            val alreadySignedIn = signInClient.isAuthenticated.await().isAuthenticated
            val authenticated = if (alreadySignedIn) {
                true
            } else {
                signInClient.signIn().await().isAuthenticated
            }

            if (!authenticated) {
                error("Play Games sign-in was cancelled or not configured in Google Play Console.")
            }

            val serverAuthCode = signInClient.requestServerSideAccess(webClientId, false).await()
                ?.takeIf { it.isNotBlank() }
                ?: error("Play Games returned an empty authorization code.")

            val player = runCatching {
                PlayGames.getPlayersClient(activity).currentPlayer.await()
            }.getOrNull()

            PlayGamesSignInResult(
                serverAuthCode = serverAuthCode,
                displayName = player?.displayName?.takeIf { it.isNotBlank() },
                photoUrl = (player?.hiResImageUri ?: player?.iconImageUri)?.toString()
            )
        }.recoverCatching { err ->
            val message = when (err) {
                is ApiException -> "Play Games sign-in failed (code ${err.statusCode}). Link Play Games in Google Play Console, enable Play Games in Firebase Auth, and add your SHA-1."
                else -> err.message ?: "Play Games sign-in failed."
            }
            throw IllegalStateException(message, err)
        }
    }
}
