package com.r2vstudios.trump.notifications

import android.content.Context
import com.r2vstudios.trump.data.local.LocalStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class NotificationCategory {
    TABLE_INVITE,
    REWARD,
    ANNOUNCEMENT
}

@Serializable
data class AppNotification(
    val id: String = UUID.randomUUID().toString(),
    val sourceMessageId: String? = null,
    val title: String,
    val body: String,
    val category: NotificationCategory = NotificationCategory.ANNOUNCEMENT,
    val roomCode: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

class NotificationInboxStore private constructor(
    private val storage: LocalStorage
) {
    private val _notifications = MutableStateFlow(storage.getNotifications())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()
    private val incomingPushChannel = Channel<AppNotification>(Channel.BUFFERED)
    val incomingPushes = incomingPushChannel.receiveAsFlow()

    fun seedInitialIfNeeded() {
        synchronized(LOCK) {
            if (storage.hasSeededWelcomeNotification()) return
            val existing = storage.getNotifications()
            storage.markWelcomeNotificationSeeded()
            if (existing.isEmpty()) {
                val welcome = AppNotification(
                    id = "welcome_trump_club",
                    title = "Welcome to Trump Club",
                    body = "Table invites, earned rewards, and club updates appear here.",
                    category = NotificationCategory.ANNOUNCEMENT,
                    createdAtEpochMs = System.currentTimeMillis(),
                    isRead = false
                )
                persist(listOf(welcome))
            }
        }
    }

    fun recordPushMessage(
        title: String,
        body: String,
        roomCode: String?,
        sourceMessageId: String? = null,
        showInApp: Boolean = false
    ) {
        val cleanCode = roomCode?.trim()?.uppercase()?.takeIf { it.length in 4..8 }
        val category = if (cleanCode != null) {
            NotificationCategory.TABLE_INVITE
        } else {
            NotificationCategory.ANNOUNCEMENT
        }
        val notification = AppNotification(
            title = title.ifBlank { "Trump Club" },
            sourceMessageId = sourceMessageId,
            body = body,
            category = category,
            roomCode = cleanCode,
            createdAtEpochMs = System.currentTimeMillis(),
            isRead = false
        )
        synchronized(LOCK) {
            if (sourceMessageId != null && storage.getNotifications().any { it.sourceMessageId == sourceMessageId }) {
                return
            }
            prepend(notification)
        }
        if (showInApp) incomingPushChannel.trySend(notification)
    }

    fun recordInAppEvent(
        title: String,
        body: String,
        category: NotificationCategory = NotificationCategory.REWARD
    ) {
        prepend(
            AppNotification(
                title = title,
                body = body,
                category = category,
                createdAtEpochMs = System.currentTimeMillis(),
                isRead = false
            )
        )
    }

    fun markAsRead(id: String) {
        update { items ->
            items.map { if (it.id == id && !it.isRead) it.copy(isRead = true) else it }
        }
    }

    fun markAllRead() {
        update { items ->
            items.map { if (!it.isRead) it.copy(isRead = true) else it }
        }
    }

    fun dismiss(id: String) {
        update { items -> items.filterNot { it.id == id } }
    }

    fun resetForSignOut() {
        synchronized(LOCK) {
            while (incomingPushChannel.tryReceive().isSuccess) {
                // Discard queued previews from the previous session.
            }
            _notifications.value = emptyList()
            seedInitialIfNeeded()
        }
    }

    fun clearAll() {
        synchronized(LOCK) {
            storage.markWelcomeNotificationSeeded()
            persist(emptyList())
        }
    }

    private fun prepend(entry: AppNotification) {
        synchronized(LOCK) {
            val current = storage.getNotifications()
            val updated = (listOf(entry) + current).take(MAX_NOTIFICATIONS)
            persist(updated)
        }
    }

    private fun update(transform: (List<AppNotification>) -> List<AppNotification>) {
        synchronized(LOCK) {
            val current = storage.getNotifications()
            persist(transform(current))
        }
    }

    private fun persist(items: List<AppNotification>) {
        storage.saveNotifications(items)
        _notifications.value = items
    }

    companion object {
        private const val MAX_NOTIFICATIONS = 50
        private val LOCK = Any()

        @Volatile
        private var instance: NotificationInboxStore? = null

        fun get(context: Context): NotificationInboxStore {
            return instance ?: synchronized(LOCK) {
                instance ?: NotificationInboxStore(LocalStorage(context.applicationContext)).also {
                    instance = it
                }
            }
        }
    }
}
