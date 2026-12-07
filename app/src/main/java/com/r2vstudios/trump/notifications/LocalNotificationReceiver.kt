package com.r2vstudios.trump.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.r2vstudios.trump.data.local.LocalStorage

class LocalNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SHOW_REMINDER) return
        if (NotificationHelper.isAppInForeground) return

        val appCtx = context.applicationContext
        val title = intent.getStringExtra(EXTRA_TITLE) ?: return
        val body = intent.getStringExtra(EXTRA_BODY) ?: return
        val categoryName = intent.getStringExtra(EXTRA_CATEGORY)
        val category = runCatching {
            if (categoryName != null) NotificationCategory.valueOf(categoryName) else NotificationCategory.ANNOUNCEMENT
        }.getOrDefault(NotificationCategory.ANNOUNCEMENT)

        LocalStorage(appCtx).markReminderShownNow()
        NotificationHelper.showLocalNotification(
            context = appCtx,
            notificationId = NotificationHelper.NOTIF_ID_REMINDER,
            title = title,
            body = body,
            category = category,
            recordInInbox = true
        )
    }

    companion object {
        const val ACTION_SHOW_REMINDER = "com.r2vstudios.trump.action.SHOW_LOCAL_REMINDER"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_CATEGORY = "extra_category"
    }
}
