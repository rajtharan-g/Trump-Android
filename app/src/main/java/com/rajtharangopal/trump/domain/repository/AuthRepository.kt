package com.rajtharangopal.trump.domain.repository

import com.rajtharangopal.trump.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<UserProfile?>
    val isFirebaseConfigured: Boolean

    fun hasSignedInUser(): Boolean
    suspend fun signInAsGuest(displayName: String): Result<UserProfile>
    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile>
    suspend fun registerWithEmail(displayName: String, email: String, password: String): Result<UserProfile>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<UserProfile>
    suspend fun signInWithPlayGamesAuthCode(serverAuthCode: String): Result<UserProfile>
    suspend fun updateDisplayName(displayName: String): Result<UserProfile>
    suspend fun signOut()
}
