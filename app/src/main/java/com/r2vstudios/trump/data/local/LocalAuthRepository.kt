package com.r2vstudios.trump.data.local

import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.domain.model.GuestNameGenerator
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.domain.repository.ProviderReauthentication
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class LocalAuthRepository(
    private val storage: LocalStorage
) : AuthRepository {

    private val _currentUser = MutableStateFlow(ensureDefaultGuest())
    override val currentUser: Flow<UserProfile?> = _currentUser.asStateFlow()
    override val isFirebaseConfigured: Boolean = false

    override fun hasSignedInUser(): Boolean = true

    private fun ensureDefaultGuest(): UserProfile {
        val existing = storage.getCurrentProfile()
        if (existing != null) {
            if (existing.isGuest && existing.displayName == "Player 1") {
                val updated = existing.copy(displayName = GuestNameGenerator.forId(existing.uid))
                storage.saveCurrentProfile(updated)
                return updated
            }
            return existing
        }
        val guest = UserProfile(
            uid = "local_${UUID.randomUUID().toString().take(8)}",
            displayName = GuestNameGenerator.next(),
            isGuest = true,
            isCloudBacked = false
        )
        storage.saveCurrentProfile(guest)
        return guest
    }

    override suspend fun signInAsGuest(displayName: String): Result<UserProfile> {
        val cleanName = displayName.trim().ifEmpty { GuestNameGenerator.next() }
        val existingUid = _currentUser.value?.uid ?: "local_${UUID.randomUUID().toString().take(8)}"
        val profile = UserProfile(
            uid = existingUid,
            displayName = cleanName,
            isGuest = true,
            isCloudBacked = false
        )
        storage.saveCurrentProfile(profile)
        _currentUser.value = profile
        return Result.success(profile)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> {
        return Result.failure(
            IllegalStateException("Cloud email sign-in requires Firebase (add google-services.json). You can continue playing offline as a local profile.")
        )
    }

    override suspend fun registerWithEmail(
        displayName: String,
        email: String,
        password: String
    ): Result<UserProfile> {
        return Result.failure(
            IllegalStateException("Cloud registration requires Firebase (add google-services.json). You can continue playing offline as a local profile.")
        )
    }

    override suspend fun signInWithGoogleIdToken(
        idToken: String,
        preferredName: String?,
        preferredPhotoUrl: String?
    ): Result<UserProfile> {
        return Result.failure(
            IllegalStateException("Google Sign-In requires Firebase (add google-services.json with Google provider enabled).")
        )
    }

    override suspend fun signInWithPlayGamesAuthCode(
        serverAuthCode: String,
        preferredName: String?,
        preferredPhotoUrl: String?
    ): Result<UserProfile> {
        return Result.failure(
            IllegalStateException("Play Games Sign-In requires Firebase with the Play Games provider enabled.")
        )
    }

    override suspend fun updateDisplayName(displayName: String): Result<UserProfile> {
        val clean = displayName.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty."))
        val updated = (_currentUser.value ?: ensureDefaultGuest()).copy(displayName = clean)
        storage.saveCurrentProfile(updated)
        _currentUser.value = updated
        return Result.success(updated)
    }

    override suspend fun unlinkAuthProvider(providerId: String): Result<UserProfile> =
        Result.failure(IllegalStateException("Connected sign-in methods require Firebase."))

    override suspend fun signOut() {
        val guest = UserProfile(
            uid = "local_${UUID.randomUUID().toString().take(8)}",
            displayName = GuestNameGenerator.next(),
            isGuest = true,
            isCloudBacked = false
        )
        storage.saveCurrentProfile(guest)
        _currentUser.value = guest
    }

    override suspend fun deleteAccount(
        reauthenticate: suspend (Set<String>) -> ProviderReauthentication
    ): Result<Unit> {
        signOut()
        return Result.success(Unit)
    }
}
