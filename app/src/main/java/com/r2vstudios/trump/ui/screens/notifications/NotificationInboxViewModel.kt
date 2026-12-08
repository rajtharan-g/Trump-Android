package com.r2vstudios.trump.ui.screens.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.r2vstudios.trump.notifications.AppNotification
import com.r2vstudios.trump.notifications.NotificationInboxStore
import kotlinx.coroutines.flow.StateFlow

class NotificationInboxViewModel(private val store: NotificationInboxStore) : ViewModel() {
    val notifications: StateFlow<List<AppNotification>> = store.notifications

    fun markAsRead(id: String) = store.markAsRead(id)
    fun markAllRead() = store.markAllRead()
    fun dismiss(id: String) = store.dismiss(id)
    fun clearAll() = store.clearAll()
    fun clearMail() = store.clearMail()

    class Factory(private val store: NotificationInboxStore) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = NotificationInboxViewModel(store) as T
    }
}
