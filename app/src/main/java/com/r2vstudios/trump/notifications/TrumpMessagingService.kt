package com.r2vstudios.trump.notifications

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.auth.FirebaseAuth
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

        val prefs = LocalStorage(applicationContext).getAppPreferences()
        val isInvite = message.data["type"] == "friend_invite"
        val roomCode = (message.data["roomCode"] ?: message.data["inviteCode"])
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.length in 4..8 }
        val title: String
        val body: String
        if (isInvite) {
            val recipient = message.data["recipientUid"] ?: return
            val expires = message.data["expiresAtMs"]?.toLongOrNull() ?: return
            val sender = message.data["sender"] ?: return
            if (!prefs.friendInvitesEnabled || !prefs.notificationsEnabled ||
                FirebaseAuth.getInstance().currentUser?.uid != recipient ||
                expires <= System.currentTimeMillis() || roomCode?.matches(Regex("[A-Z0-9]{6}")) != true
            ) return
            title = getString(R.string.friends_invite_notification_title)
            body = getString(R.string.friends_invite_notification_body, sender)
        } else {
            title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name)
            body = message.notification?.body ?: message.data["body"] ?: return
        }
        val isForeground = NotificationHelper.isAppInForeground

        // Always persist so the push remains available in the Notifications inbox.
        NotificationInboxStore.get(applicationContext).recordPushMessage(
            title = title,
            body = body,
            roomCode = roomCode,
            sourceMessageId = if (isInvite) message.data["inviteId"] else message.messageId,
            showInApp = isForeground && prefs.notificationsEnabled
        )

        // Foreground pushes are presented by the in-app banner instead of duplicating
        // that banner with a system notification.
        if (isForeground) return
        if (!prefs.notificationsEnabled || !NotificationHelper.hasNotificationPermission(applicationContext)) return

        val launchIntent = if (roomCode != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse("${com.r2vstudios.trump.BuildConfig.INVITE_SCHEME}://join/$roomCode"), this, MainActivity::class.java)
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
                .notify(if (isInvite) roomCode.hashCode() else (System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        }
    }
}
