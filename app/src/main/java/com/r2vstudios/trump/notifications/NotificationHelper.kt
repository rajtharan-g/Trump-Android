package com.r2vstudios.trump.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.r2vstudios.trump.BuildConfig
import com.r2vstudios.trump.MainActivity
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.firebase.FirebaseAvailability
import com.r2vstudios.trump.data.local.LocalStorage
import kotlinx.coroutines.tasks.await

object NotificationHelper {

    private const val TOPIC_ALL_PLAYERS = "all_players"
    const val NOTIF_ID_ONLINE_TURN = 4001
    const val NOTIF_ID_LOBBY_READY = 4002
    const val NOTIF_ID_REMINDER = 4003

    private const val PENDING_MATCH_REMINDER_DELAY_MS = 6L * 60L * 60L * 1000L
    private const val DAILY_STREAK_REMINDER_DELAY_MS = 22L * 60L * 60L * 1000L
    private const val REMINDER_COOLDOWN_MS = 48L * 60L * 60L * 1000L
    private const val LIVE_MATCH_ALERT_DEDUP_MS = 30_000L

    @Volatile
    var isAppInForeground: Boolean = true

    @Volatile
    var notifiedTurnThisBackgroundSession: Boolean = false

    @Volatile
    private var lastLiveMatchAlertAtMs: Long = 0L

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channelId = context.getString(R.string.default_notification_channel_id)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            channelId,
            "Push notifications",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Room invites and game alerts"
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

    fun showLocalNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        roomCode: String? = null,
        category: NotificationCategory = NotificationCategory.ANNOUNCEMENT,
        recordInInbox: Boolean = false
    ) {
        val appCtx = context.applicationContext
        if (recordInInbox) {
            NotificationInboxStore.get(appCtx).recordInAppEvent(
                title = title,
                body = body,
                category = category
            )
        }
        val prefs = LocalStorage(appCtx).getAppPreferences()
        if (!prefs.notificationsEnabled || !hasNotificationPermission(appCtx)) return

        val isLiveMatchAlert = notificationId == NOTIF_ID_ONLINE_TURN || notificationId == NOTIF_ID_LOBBY_READY
        if (isLiveMatchAlert) {
            val now = System.currentTimeMillis()
            if (now - lastLiveMatchAlertAtMs < LIVE_MATCH_ALERT_DEDUP_MS) return
            lastLiveMatchAlertAtMs = now
        }

        ensureChannels(appCtx)
        val cleanCode = roomCode?.trim()?.uppercase()?.takeIf { it.length in 4..8 }
        val launchIntent = if (cleanCode != null) {
            Intent(Intent.ACTION_VIEW, Uri.parse("trump52://join/$cleanCode"), appCtx, MainActivity::class.java)
        } else {
            Intent(appCtx, MainActivity::class.java)
        }.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (cleanCode != null) {
                putExtra("roomCode", cleanCode)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            appCtx,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channelId = appCtx.getString(R.string.default_notification_channel_id)
        val notification = NotificationCompat.Builder(appCtx, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setOnlyAlertOnce(isLiveMatchAlert)
            .setPriority(if (isLiveMatchAlert) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(notificationId, notification)
        }
    }

    fun cancelActiveMatchNotifications(context: Context) {
        notifiedTurnThisBackgroundSession = false
        runCatching {
            val manager = NotificationManagerCompat.from(context.applicationContext)
            manager.cancel(NOTIF_ID_ONLINE_TURN)
            manager.cancel(NOTIF_ID_LOBBY_READY)
        }
    }

    fun scheduleBackgroundReminderIfNeeded(
        context: Context,
        pendingMatchSummary: String? = null,
        dailyStreakDays: Int = 0
    ) {
        val appCtx = context.applicationContext
        val storage = LocalStorage(appCtx)
        val prefs = storage.getAppPreferences()
        if (!prefs.notificationsEnabled || !hasNotificationPermission(appCtx)) {
            cancelScheduledReminder(appCtx)
            return
        }

        // Strict cooldown so reminders never feel spammy (max 1 every 48h).
        val sinceLastReminderMs = System.currentTimeMillis() - storage.getLastReminderShownMs()
        if (sinceLastReminderMs < REMINDER_COOLDOWN_MS) return

        val (title, body, delayMs) = when {
            !pendingMatchSummary.isNullOrBlank() -> Triple(
                "Unfinished Match Waiting",
                "You paused at $pendingMatchSummary — tap to finish your hand.",
                PENDING_MATCH_REMINDER_DELAY_MS
            )
            dailyStreakDays >= 2 -> Triple(
                "Keep Your ${dailyStreakDays}d Streak Alive",
                "Play one round of Trump today to keep your daily streak going.",
                DAILY_STREAK_REMINDER_DELAY_MS
            )
            else -> return
        }

        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val reminderIntent = Intent(appCtx, LocalNotificationReceiver::class.java).apply {
            action = LocalNotificationReceiver.ACTION_SHOW_REMINDER
            putExtra(LocalNotificationReceiver.EXTRA_TITLE, title)
            putExtra(LocalNotificationReceiver.EXTRA_BODY, body)
            putExtra(LocalNotificationReceiver.EXTRA_CATEGORY, NotificationCategory.ANNOUNCEMENT.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appCtx,
            NOTIF_ID_REMINDER,
            reminderIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerAtMs = System.currentTimeMillis() + delayMs
        runCatching {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMs, pendingIntent)
        }
    }

    fun cancelScheduledReminder(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val reminderIntent = Intent(appCtx, LocalNotificationReceiver::class.java).apply {
            action = LocalNotificationReceiver.ACTION_SHOW_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appCtx,
            NOTIF_ID_REMINDER,
            reminderIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { alarmManager.cancel(pendingIntent) }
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
                .collection("devices")
                .document(token)
                .set(buildTokenPayload(uid, token), SetOptions.merge())
        }
    }

    private suspend fun saveTokenDocument(uid: String, token: String) {
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .collection("devices")
            .document(token)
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
