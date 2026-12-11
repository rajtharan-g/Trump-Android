package com.r2vstudios.trump.data.firebase

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import com.r2vstudios.trump.data.local.AvatarSelection
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

internal class FirebaseAvatarRepository(private val context: Context) {
    data class Snapshot(val selection: AvatarSelection?, val confirmedMissing: Boolean)

    fun observe(uid: String): Flow<Snapshot> = callbackFlow {
        val profile = profileFor(uid) ?: run {
            close()
            return@callbackFlow
        }
        val listener = profile.addSnapshotListener(MetadataChanges.INCLUDE) { doc, error ->
            if (error != null) close(error)
            if (doc != null) {
                val icon = doc.get("equippedAvatarIcon") as? String
                val selection = icon?.takeIf { it.isNotBlank() && it.length <= 24 }
                    ?.let { AvatarSelection(it, doc.get("useCustomAvatar") as? Boolean ?: true) }
                trySend(Snapshot(selection, !doc.metadata.isFromCache && !doc.metadata.hasPendingWrites() && selection == null))
            }
        }
        awaitClose { listener.remove() }
    }

    fun save(uid: String, selection: AvatarSelection): Task<Void>? =
        profileFor(uid)?.set(selection.cloudFields(), SetOptions.merge())

    suspend fun seedIfMissing(uid: String, selection: AvatarSelection) {
        val profile = profileFor(uid) ?: return
        FirebaseFirestore.getInstance().runTransaction { transaction ->
            if (transaction.get(profile).get("equippedAvatarIcon") == null) {
                transaction.set(profile, selection.cloudFields(), SetOptions.merge())
            }
        }.await()
    }

    private fun profileFor(uid: String): DocumentReference? {
        if (!FirebaseAvailability.isConfigured(context)) return null
        val user = FirebaseAuth.getInstance().currentUser ?: return null
        if (user.uid != uid || (user.isAnonymous && user.providerData.none { it.providerId != "firebase" })) return null
        return FirebaseFirestore.getInstance().collection("users").document(uid)
            .collection("profile").document("main")
    }

    private fun AvatarSelection.cloudFields() = mapOf(
        "equippedAvatarIcon" to icon,
        "useCustomAvatar" to useCustomAvatar
    )
}
