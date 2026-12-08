package com.r2vstudios.trump.notifications

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.r2vstudios.trump.MainActivity
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.local.LocalStorage

class TrumpMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        NotificationHelper.saveTokenForCurrentUser(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        NotificationHelper.ensureChannels(applicationContext)

        val title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name)
        val body = message.notification?.body ?: message.data["body"] ?: return
        val roomCode = (message.data["roomCode"] ?: message.data["inviteCode"])
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.length in 4..8 }
        val prefs = LocalStorage(applicationContext).getAppPreferences()
        val isForeground = NotificationHelper.isAppInForeground

        // Always persist so the push remains available in the Notifications inbox.
        NotificationInboxStore.get(applicationContext).recordPushMessage(
            title = title,
            body = body,
            roomCode = roomCode,
            sourceMessageId = message.messageId,
            showInApp = isForeground && prefs.notificationsEnabled
        )

        // Foreground pushes are presented by the in-app banner instead of duplicating
        // that banner with a system notification.
        if (isForeground) return
        if (!prefs.notificationsEnabled || !NotificationHelper.hasNotificationPermission(applicationContext)) return

        val launchIntent = if (roomCode != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse("trump52://join/$roomCode"), this, MainActivity::class.java)
        } else {
            Intent(this, MainActivity::class.java)
        }.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (roomCode != null) {
                putExtra("roomCode", roomCode)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            roomCode?.hashCode() ?: System.currentTimeMillis().toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = getString(R.string.default_notification_channel_id)
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(this)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        }
    }
}
