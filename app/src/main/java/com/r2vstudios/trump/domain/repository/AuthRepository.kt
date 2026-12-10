package com.r2vstudios.trump.domain.repository

import com.r2vstudios.trump.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<UserProfile?>
    val isFirebaseConfigured: Boolean

    fun hasSignedInUser(): Boolean
    suspend fun signInAsGuest(displayName: String): Result<UserProfile>
    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile>
    suspend fun registerWithEmail(displayName: String, email: String, password: String): Result<UserProfile>
    suspend fun signInWithGoogleIdToken(
        idToken: String,
        preferredName: String? = null,
        preferredPhotoUrl: String? = null
    ): Result<UserProfile>
    suspend fun signInWithPlayGamesAuthCode(
        serverAuthCode: String,
        preferredName: String? = null,
        preferredPhotoUrl: String? = null
    ): Result<UserProfile>
    suspend fun updateDisplayName(displayName: String): Result<UserProfile>
    suspend fun unlinkAuthProvider(providerId: String): Result<UserProfile>
    suspend fun signOut()
    suspend fun deleteAccount(
        reauthenticate: suspend (Set<String>) -> ProviderReauthentication
    ): Result<Unit>
}

data class ProviderReauthentication(
    val providerId: String,
    val token: String
)
