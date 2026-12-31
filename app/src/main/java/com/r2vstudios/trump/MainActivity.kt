package com.r2vstudios.trump

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.r2vstudios.trump.domain.model.AppAppearanceMode
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.notifications.NotificationInboxStore
import com.r2vstudios.trump.ui.navigation.TrumpNavGraph
import com.r2vstudios.trump.ui.theme.TrumpTheme

class MainActivity : ComponentActivity() {

    private var pendingInviteRoomCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractInviteCode(intent)?.let { pendingInviteRoomCode = it }

        val appContainer = (application as TrumpApplication).container
        recordNotificationFromPushIntent(appContainer.notificationInbox, intent)
        setContent {
            val preferences by appContainer.appPreferences.collectAsStateWithLifecycle()
            val systemInDark = isSystemInDarkTheme()
            val useDarkTheme = when (AppAppearanceMode.fromKey(preferences.appearanceMode)) {
                AppAppearanceMode.SYSTEM -> systemInDark
                AppAppearanceMode.LIGHT -> false
                AppAppearanceMode.DARK -> true
            }

            LaunchedEffect(useDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT
                    ) { useDarkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT
                    ) { useDarkTheme }
                )
            }

            TrumpTheme(darkTheme = useDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = TrumpTheme.colors.bgBase
                ) {
                    TrumpNavGraph(
                        container = appContainer,
                        pendingInviteRoomCode = pendingInviteRoomCode,
                        onInviteConsumed = { pendingInviteRoomCode = null }
                    )
                }
            }
        }
    }

    override fun onStart() {
        NotificationHelper.isAppInForeground = true
        super.onStart()
        val container = (application as TrumpApplication).container
        container.soundEffectsManager.setAppForeground(true)
        container.commentaryManager.setAppForeground(true)
    }

    override fun onStop() {
        NotificationHelper.isAppInForeground = false
        val container = (application as TrumpApplication).container
        container.soundEffectsManager.setAppForeground(false)
        container.commentaryManager.setAppForeground(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recordNotificationFromPushIntent(
            (application as TrumpApplication).container.notificationInbox,
            intent
        )
        extractInviteCode(intent)?.let { pendingInviteRoomCode = it }
    }

    private fun recordNotificationFromPushIntent(
        inbox: NotificationInboxStore,
        intent: Intent?
    ) {
        val extras = intent?.extras ?: return
        val messageId = extras.getString("google.message_id")
            ?: extras.getString("message_id")
            ?: return
        val title = extras.getString("gcm.n.title")
            ?: extras.getString("gcm.notification.title")
            ?: extras.getString("title")
            ?: return
        val body = extras.getString("gcm.n.body")
            ?: extras.getString("gcm.notification.body")
            ?: extras.getString("body")
            ?: return
        val roomCode = (extras.getString("roomCode") ?: extras.getString("inviteCode"))
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.length in 4..8 && it.all(Char::isLetterOrDigit) }

        inbox.recordPushMessage(
            title = title,
            body = body,
            roomCode = roomCode,
            sourceMessageId = messageId
        )
    }

    private fun extractInviteCode(intent: Intent?): String? {
        val extraCode = (intent?.getStringExtra("roomCode") ?: intent?.getStringExtra("inviteCode"))
            ?.trim()
            ?.uppercase()
        if (!extraCode.isNullOrBlank() && extraCode.length in 4..8 && extraCode.all { it.isLetterOrDigit() }) {
            return extraCode
        }

        if (intent?.action != Intent.ACTION_VIEW) return null
        val data: Uri = intent.data ?: return null
        val isSupportedLink = (data.scheme == BuildConfig.INVITE_SCHEME && data.host == "join") ||
            (data.scheme == "https" && data.host == BuildConfig.INVITE_HOST)
        if (!isSupportedLink) return null

        val queryCode = data.getQueryParameter("code")
        val pathCode = data.lastPathSegment?.takeUnless { it.equals("join", ignoreCase = true) }
        val candidate = (queryCode ?: pathCode)?.trim()?.uppercase().orEmpty()
        return candidate.takeIf { it.length in 4..8 && it.all { ch -> ch.isLetterOrDigit() } }
    }
}
