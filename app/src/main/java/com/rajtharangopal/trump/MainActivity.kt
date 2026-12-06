package com.rajtharangopal.trump

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.rajtharangopal.trump.ui.navigation.TrumpNavGraph
import com.rajtharangopal.trump.ui.theme.SurfaceDark
import com.rajtharangopal.trump.ui.theme.TrumpTheme

class MainActivity : ComponentActivity() {

    private var pendingInviteRoomCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractInviteCode(intent)?.let { pendingInviteRoomCode = it }

        val appContainer = (application as TrumpApplication).container
        setContent {
            TrumpTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = SurfaceDark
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractInviteCode(intent)?.let { pendingInviteRoomCode = it }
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
        val isSupportedLink = (data.scheme == "trump52" && data.host == "join") ||
            (data.scheme == "https" && data.host == "trump-576bd.web.app")
        if (!isSupportedLink) return null

        val queryCode = data.getQueryParameter("code")
        val pathCode = data.lastPathSegment?.takeUnless { it.equals("join", ignoreCase = true) }
        val candidate = (queryCode ?: pathCode)?.trim()?.uppercase().orEmpty()
        return candidate.takeIf { it.length in 4..8 && it.all { ch -> ch.isLetterOrDigit() } }
    }
}
