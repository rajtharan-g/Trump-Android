package com.rajtharangopal.trump.data.firebase

import android.content.Context
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PlayGamesAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.rajtharangopal.trump.data.local.LocalAuthRepository
import com.rajtharangopal.trump.domain.model.UserProfile
import com.rajtharangopal.trump.domain.repository.AuthRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(
    private val context: Context,
    private val localFallback: LocalAuthRepository
) : AuthRepository {

    override val isFirebaseConfigured: Boolean
        get() = FirebaseAvailability.isConfigured(context)

    override fun hasSignedInUser(): Boolean {
        return if (!isFirebaseConfigured) {
            localFallback.hasSignedInUser()
        } else {
            FirebaseAuth.getInstance().currentUser != null
        }
    }

    override val currentUser: Flow<UserProfile?> = flow {
        if (!isFirebaseConfigured) {
            emitAll(localFallback.currentUser)
            return@flow
        }
        val auth = FirebaseAuth.getInstance()
        emitAll(
            callbackFlow {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    val user = firebaseAuth.currentUser
                    if (user != null) {
                        trySend(user.toUserProfile())
                    } else {
                        trySend(null)
                    }
                }
                auth.addAuthStateListener(listener)
                trySend(auth.currentUser?.toUserProfile())
                awaitClose { auth.removeAuthStateListener(listener) }
            }
        )
    }

    override suspend fun signInAsGuest(displayName: String): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.signInAsGuest(displayName)
        }
        return runCatching {
            val auth = FirebaseAuth.getInstance()
            val cleanName = displayName.trim().ifEmpty { "Player" }
            val result = auth.signInAnonymously().await()
            val user = result.user ?: error("Anonymous sign-in returned no user.")
            user.updateProfile(
                userProfileChangeRequest { this.displayName = cleanName }
            ).await()
            user.toUserProfile(overrideName = cleanName)
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.signInWithEmail(email, password)
        }
        return runCatching {
            val auth = FirebaseAuth.getInstance()
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: error("Email sign-in failed.")
            user.toUserProfile()
        }
    }

    override suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String
    ): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.registerWithEmail(displayName, email, password)
        }
        return runCatching {
            val auth = FirebaseAuth.getInstance()
            val cleanName = displayName.trim().ifEmpty { "Player" }
            val existingGuest = auth.currentUser?.takeIf { it.isAnonymous }
            val user = if (existingGuest != null) {
                // Link anonymous guest to email so UID, points, XP, and leaderboard rank stay unified.
                val credential = EmailAuthProvider.getCredential(email.trim(), password)
                existingGuest.linkWithCredential(credential).await().user ?: existingGuest
            } else {
                auth.createUserWithEmailAndPassword(email.trim(), password).await().user
                    ?: error("Registration failed.")
            }
            user.updateProfile(
                userProfileChangeRequest { this.displayName = cleanName }
            ).await()
            user.toUserProfile(overrideName = cleanName)
        }
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.signInWithGoogleIdToken(idToken)
        }
        return signInOrLinkCredential(
            credential = GoogleAuthProvider.getCredential(idToken, null),
            errorMessage = "Google sign-in returned no user."
        )
    }

    override suspend fun signInWithPlayGamesAuthCode(serverAuthCode: String): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.signInWithPlayGamesAuthCode(serverAuthCode)
        }
        return signInOrLinkCredential(
            credential = PlayGamesAuthProvider.getCredential(serverAuthCode),
            errorMessage = "Play Games sign-in returned no user."
        )
    }

    private suspend fun signInOrLinkCredential(
        credential: AuthCredential,
        errorMessage: String
    ): Result<UserProfile> {
        return runCatching {
            val auth = FirebaseAuth.getInstance()
            val existingGuest = auth.currentUser?.takeIf { it.isAnonymous }
            val user = if (existingGuest != null) {
                try {
                    existingGuest.linkWithCredential(credential).await().user ?: existingGuest
                } catch (_: FirebaseAuthUserCollisionException) {
                    auth.signInWithCredential(credential).await().user ?: error(errorMessage)
                }
            } else {
                auth.signInWithCredential(credential).await().user ?: error(errorMessage)
            }
            user.toUserProfile()
        }
    }

    override suspend fun updateDisplayName(displayName: String): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.updateDisplayName(displayName)
        }
        return runCatching {
            val clean = displayName.trim()
            require(clean.isNotEmpty()) { "Display name cannot be empty." }
            val user = FirebaseAuth.getInstance().currentUser
                ?: error("Sign in before updating your display name.")
            user.updateProfile(
                userProfileChangeRequest { this.displayName = clean }
            ).await()
            user.toUserProfile(overrideName = clean)
        }
    }

    override suspend fun signOut() {
        if (!isFirebaseConfigured) {
            localFallback.signOut()
        } else {
            FirebaseAuth.getInstance().signOut()
        }
    }

    private fun FirebaseUser.toUserProfile(overrideName: String? = null): UserProfile {
        return UserProfile(
            uid = uid,
            displayName = overrideName ?: displayName?.takeIf { it.isNotBlank() } ?: "Player",
            email = email,
            isGuest = isAnonymous,
            isCloudBacked = true
        )
    }
}
