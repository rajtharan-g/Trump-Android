package com.r2vstudios.trump.ui.screens.rules

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.r2vstudios.trump.domain.repository.AuthRepository
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.data.local.activePlayerHandle
import com.r2vstudios.trump.data.firebase.FirebaseAnalyticsEvents
import android.content.Context
import com.r2vstudios.trump.domain.model.TrickSchoolLesson
import com.r2vstudios.trump.domain.repository.StatsRepository
import com.r2vstudios.trump.notifications.NotificationCategory
import com.r2vstudios.trump.notifications.NotificationInboxStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrickSchoolViewModel(
    private val authRepository: AuthRepository,
    private val statsRepository: StatsRepository,
    private val notificationInbox: NotificationInboxStore,
    private val appContext: Context? = null
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val completedLessons: StateFlow<Set<String>> = authRepository.currentUser
        .flatMapLatest { user -> statsRepository.observeLocalStats(user?.uid ?: "local_guest") }
        .map { it.completedLessons }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun completeLesson(lessonId: String) {
        viewModelScope.launch {
            val user = authRepository.currentUser.firstOrNull()
            val uid = user?.uid ?: "local_guest"
            val displayName = appContext?.let { LocalStorage(it).getAppPreferences().activePlayerHandle(user) }
                ?: user?.displayName
                ?: "Player"
            val unlockedNew = statsRepository.completeTrickSchoolLesson(uid, displayName, lessonId)
            if (unlockedNew) FirebaseAnalyticsEvents.log(appContext, "lesson_completed") {
                putString("lesson_id", lessonId)
            }
            if (unlockedNew && TrickSchoolLesson.areAllCompleted(completedLessons.value + lessonId)) {
                notificationInbox.recordInAppEvent(
                    title = "Trick School Graduate",
                    body = "All 3 lessons complete. Your Onyx card back is in your Collection.",
                    category = NotificationCategory.REWARD
                )
            }
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val statsRepository: StatsRepository,
        private val notificationInbox: NotificationInboxStore,
        private val appContext: Context? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TrickSchoolViewModel(authRepository, statsRepository, notificationInbox, appContext) as T
    }
}
