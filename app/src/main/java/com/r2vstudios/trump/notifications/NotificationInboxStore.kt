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
enum class InviteStatus { PENDING, JOINED, DECLINED, MISSED }

@Serializable
data class AppNotification(
    val id: String = UUID.randomUUID().toString(),
    val sourceMessageId: String? = null,
    val title: String,
    val body: String,
    val category: NotificationCategory = NotificationCategory.ANNOUNCEMENT,
    val roomCode: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    /** Set only on friend invites, with the sender's uid. */
    val inviteFrom: String? = null,
    val inviteUntilMs: Long = 0,
    val inviteStatus: InviteStatus = InviteStatus.PENDING
) {
    /** A friend invite's status, or null for anything else. An unanswered invite becomes missed when it expires. */
    fun friendInviteStatus(now: Long): InviteStatus? = when {
        inviteFrom == null -> null
        inviteStatus == InviteStatus.PENDING && inviteUntilMs <= now -> InviteStatus.MISSED
        else -> inviteStatus
    }

    fun canJoin(now: Long): Boolean =
        roomCode != null && (inviteFrom == null || friendInviteStatus(now) == InviteStatus.PENDING)
}

/**
 * Adds a friend invite and replaces that friend's older unanswered one. A live invite starts as read,
 * because the Friends tab already counts it.
 */
internal fun List<AppNotification>.withFriendInvite(invite: AppNotification, now: Long): List<AppNotification> =
    (listOf(invite.copy(isRead = true)) + filterNot {
        it.inviteFrom == invite.inviteFrom && it.friendInviteStatus(now) == InviteStatus.PENDING
    }).sortedByDescending { it.createdAtEpochMs }.withMissedInvites(now)

/** Marks expired invites as missed and unread. */
internal fun List<AppNotification>.withMissedInvites(now: Long): List<AppNotification> = map {
    if (it.inviteStatus == InviteStatus.PENDING && it.friendInviteStatus(now) == InviteStatus.MISSED) {
        it.copy(inviteStatus = InviteStatus.MISSED, isRead = false)
    } else it
}

/** Records the answer to the newest friend invite for [roomCode]. */
internal fun List<AppNotification>.withInviteAnswer(roomCode: String, status: InviteStatus): List<AppNotification> {
    val index = indexOfFirst { it.inviteFrom != null && it.roomCode == roomCode }
    return mapIndexed { i, item -> if (i == index) item.copy(inviteStatus = status, isRead = true) else item }
}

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

    /** False once an invite was saved, even if the player has since removed it from Inbox. */
    fun isNewFriendInvite(sender: String, untilMs: Long): Boolean = untilMs > storage.getLastInviteSeenMs(sender)

    fun recordFriendInvite(title: String, body: String, sender: String, roomCode: String, sentAtMs: Long, untilMs: Long) {
        synchronized(LOCK) {
            if (!isNewFriendInvite(sender, untilMs)) return
            storage.markInviteSeen(sender, untilMs)
            val now = System.currentTimeMillis()
            if (now - sentAtMs > OLDEST_INVITE_MS) return
            val invite = AppNotification(
                title = title,
                body = body,
                category = NotificationCategory.TABLE_INVITE,
                roomCode = roomCode,
                createdAtEpochMs = sentAtMs,
                inviteFrom = sender,
                inviteUntilMs = untilMs
            )
            persist(storage.getNotifications().withFriendInvite(invite, now).take(MAX_NOTIFICATIONS))
        }
    }

    fun markMissedInvites() = updateIfChanged { it.withMissedInvites(System.currentTimeMillis()) }

    fun answerInvite(roomCode: String, status: InviteStatus) = updateIfChanged { it.withInviteAnswer(roomCode, status) }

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

    private fun updateIfChanged(transform: (List<AppNotification>) -> List<AppNotification>) {
        synchronized(LOCK) {
            val current = storage.getNotifications()
            val updated = transform(current)
            if (updated != current) persist(updated)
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
        private const val OLDEST_INVITE_MS = 7 * 24 * 60 * 60_000L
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
