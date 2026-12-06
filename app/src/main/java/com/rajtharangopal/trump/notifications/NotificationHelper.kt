package com.rajtharangopal.trump.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.rajtharangopal.trump.BuildConfig
import com.rajtharangopal.trump.R
import com.rajtharangopal.trump.data.firebase.FirebaseAvailability
import kotlinx.coroutines.tasks.await

object NotificationHelper {

    private const val TOPIC_ALL_PLAYERS = "all_players"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channelId = context.getString(R.string.default_notification_channel_id)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(channelId) != null) return

        val channel = NotificationChannel(
            channelId,
            "Game & Table Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Table invites, turn alerts, and Trump updates"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun syncCurrentFcmToken(context: Context, uid: String?) {
        if (!FirebaseAvailability.isConfigured(context)) return
        runCatching {
            val messaging = FirebaseMessaging.getInstance()
            messaging.subscribeToTopic(TOPIC_ALL_PLAYERS).await()
            val token = messaging.token.await()
            if (uid != null && !uid.startsWith("local_") && token.isNotBlank()) {
                saveTokenDocument(uid, token)
            }
        }
    }

    fun saveTokenForCurrentUser(context: Context, token: String) {
        if (!FirebaseAvailability.isConfigured(context) || token.isBlank()) return
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        runCatching {
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .set(buildTokenPayload(uid, token), SetOptions.merge())
        }
    }

    private suspend fun saveTokenDocument(uid: String, token: String) {
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .set(buildTokenPayload(uid, token), SetOptions.merge())
            .await()
    }

    private fun buildTokenPayload(uid: String, token: String): Map<String, Any> = mapOf(
        "uid" to uid,
        "fcmToken" to token,
        "platform" to "android",
        "appVersionCode" to BuildConfig.VERSION_CODE,
        "updatedAtMs" to System.currentTimeMillis()
    )
}
