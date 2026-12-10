package com.r2vstudios.trump.data.firebase

import android.content.Context
import android.net.Uri
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PlayGamesAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.r2vstudios.trump.data.local.LocalAuthRepository
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.model.GuestNameGenerator
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.ProviderReauthentication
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
            val cleanName = displayName.trim().ifEmpty { GuestNameGenerator.next() }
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
            val existingGuest = auth.currentUser?.takeIf { it.isAnonymous && !it.hasExternalSignInProvider() }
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

    override suspend fun signInWithGoogleIdToken(
        idToken: String,
        preferredName: String?,
        preferredPhotoUrl: String?
    ): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.signInWithGoogleIdToken(idToken, preferredName, preferredPhotoUrl)
        }
        return signInOrLinkCredential(
            credential = GoogleAuthProvider.getCredential(idToken, null),
            providerId = GoogleAuthProvider.PROVIDER_ID,
            preferredName = preferredName,
            preferredPhotoUrl = preferredPhotoUrl,
            errorMessage = "Google sign-in returned no user."
        )
    }

    override suspend fun signInWithPlayGamesAuthCode(
        serverAuthCode: String,
        preferredName: String?,
        preferredPhotoUrl: String?
    ): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.signInWithPlayGamesAuthCode(serverAuthCode, preferredName, preferredPhotoUrl)
        }
        return signInOrLinkCredential(
            credential = PlayGamesAuthProvider.getCredential(serverAuthCode),
            providerId = PlayGamesAuthProvider.PROVIDER_ID,
            preferredName = preferredName,
            preferredPhotoUrl = preferredPhotoUrl,
            errorMessage = "Play Games sign-in returned no user."
        )
    }

    private suspend fun signInOrLinkCredential(
        credential: AuthCredential,
        providerId: String,
        preferredName: String?,
        preferredPhotoUrl: String?,
        errorMessage: String
    ): Result<UserProfile> {
        return runCatching {
            val auth = FirebaseAuth.getInstance()
            val currentUser = auth.currentUser
            val hasLinkedProvider = currentUser?.providerData.orEmpty().any { it.providerId == providerId }
            val isGuestAccount = currentUser?.let { it.isAnonymous && !it.hasExternalSignInProvider() } == true
            val user = if (currentUser != null && !hasLinkedProvider) {
                try {
                    currentUser.linkWithCredential(credential).await().user ?: currentUser
                } catch (_: FirebaseAuthUserCollisionException) {
                    if (!isGuestAccount) {
                        error("This sign-in method is already connected to a different Trump account. Sign in to that account to use it, or keep using the current account.")
                    }
                    auth.signInWithCredential(credential).await().user ?: error(errorMessage)
                }
            } else if (currentUser != null && hasLinkedProvider) {
                currentUser
            } else {
                auth.signInWithCredential(credential).await().user ?: error(errorMessage)
            }

            val resolvedName = preferredName?.trim()?.takeIf { it.isNotEmpty() }
                ?: user.displayName?.takeIf { it.isNotBlank() }
            val resolvedPhoto = preferredPhotoUrl?.trim()?.takeIf { it.isNotEmpty() }
                ?: user.photoUrl?.toString()?.takeIf { it.isNotBlank() }

            if (resolvedName != user.displayName || resolvedPhoto != user.photoUrl?.toString()) {
                user.updateProfile(
                    userProfileChangeRequest {
                        if (resolvedName != null) this.displayName = resolvedName
                        if (resolvedPhoto != null) this.photoUri = Uri.parse(resolvedPhoto)
                    }
                ).await()
            }

            user.toUserProfile(overrideName = resolvedName, overridePhotoUrl = resolvedPhoto)
        }
    }

    override suspend fun updateDisplayName(displayName: String): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.updateDisplayName(displayName)
        }
        val clean = displayName.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        val existingUser = FirebaseAuth.getInstance().currentUser
            ?: return signInAsGuest(clean)
        return runCatching {
            existingUser.updateProfile(
                userProfileChangeRequest { this.displayName = clean }
            ).await()
            existingUser.toUserProfile(overrideName = clean)
        }
    }

    override suspend fun unlinkAuthProvider(providerId: String): Result<UserProfile> {
        if (!isFirebaseConfigured) {
            return localFallback.unlinkAuthProvider(providerId)
        }
        return runCatching {
            val user = FirebaseAuth.getInstance().currentUser
                ?: error("Sign in before changing connected methods.")
            val linkedProviderIds = user.providerData
                .map { it.providerId }
                .filter { it.isNotBlank() && it != "firebase" }
                .toSet()
            if (providerId !in linkedProviderIds) return@runCatching user.toUserProfile()
            if (linkedProviderIds.size <= 1) {
                error("Connect another sign-in method before unlinking this one.")
            }
            val updatedUser = user.unlink(providerId).await().user
                ?: error("Could not unlink this sign-in method.")
            updatedUser.toUserProfile()
        }
    }

    override suspend fun signOut() {
        if (!isFirebaseConfigured) {
            localFallback.signOut()
        } else {
            FirebaseAuth.getInstance().signOut()
        }
    }

    override suspend fun deleteAccount(
        reauthenticate: suspend (Set<String>) -> ProviderReauthentication
    ): Result<Unit> {
        if (!isFirebaseConfigured) {
            return localFallback.deleteAccount(reauthenticate)
        }
        return runCatching {
            val auth = FirebaseAuth.getInstance()
            val user = auth.currentUser
                ?: error("No signed-in user to delete.")
            try {
                user.delete().await()
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                val linkedProviderIds = user.providerData.mapNotNull { it.providerId.takeIf(String::isNotBlank) }.toSet()
                val credential = reauthenticate(linkedProviderIds)
                val authCredential = when (credential.providerId) {
                    GoogleAuthProvider.PROVIDER_ID -> GoogleAuthProvider.getCredential(credential.token, null)
                    PlayGamesAuthProvider.PROVIDER_ID -> PlayGamesAuthProvider.getCredential(credential.token)
                    else -> throw IllegalStateException("Reconnect a linked sign-in method and try again.", e)
                }
                user.reauthenticate(authCredential).await()
                user.delete().await()
            }
            auth.signOut()
            Unit
        }
    }

    private fun FirebaseUser.toUserProfile(
        overrideName: String? = null,
        overridePhotoUrl: String? = null
    ): UserProfile {
        // Play Games accounts can be represented by Firebase as anonymous users
        // on projects where the provider is configured for server-side access.
        // Treat the account as linked when Firebase reports the Play Games
        // provider, even if isAnonymous is still true.
        val linkedProviders = providerData.mapNotNull { it.providerId.takeIf(String::isNotBlank) }.toSet()
        val providerLabels = providerData.mapNotNull { info ->
            info.providerId.takeIf(String::isNotBlank)?.let { providerId ->
                val label = info.email?.takeIf { it.isNotBlank() }
                    ?: info.displayName?.takeIf { it.isNotBlank() }
                label?.let { providerId to it }
            }
        }.toMap()
        val hasLinkedSignInProvider = hasExternalSignInProvider()
        return UserProfile(
            uid = uid,
            displayName = overrideName ?: displayName?.takeIf { it.isNotBlank() }
                ?: if (isAnonymous) GuestNameGenerator.forId(uid) else "Player",
            email = email,
            isGuest = isAnonymous && !hasLinkedSignInProvider,
            isCloudBacked = true,
            photoUrl = overridePhotoUrl ?: photoUrl?.toString()?.takeIf { it.isNotBlank() },
            authProviderIds = linkedProviders,
            authProviderLabels = providerLabels
        )
    }

    private fun FirebaseUser.hasExternalSignInProvider(): Boolean =
        providerData.any { it.providerId.isNotBlank() && it.providerId != "firebase" }
}
