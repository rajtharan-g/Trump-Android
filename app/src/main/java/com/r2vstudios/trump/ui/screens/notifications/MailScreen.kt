package com.r2vstudios.trump.ui.screens.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r2vstudios.trump.notifications.AppNotification
import com.r2vstudios.trump.notifications.NotificationCategory
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun MailScreen(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onDeleteAll: () -> Unit,
    onBack: () -> Unit
) {
    val tc = TrumpTheme.colors
    val mail = remember(notifications) {
        notifications.filter {
            it.category != NotificationCategory.TABLE_INVITE && it.id != "welcome_trump_club"
        }
    }
    var selected by remember { mutableStateOf<AppNotification?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tc.textPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("MAIL", color = tc.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
                Text(if (mail.isEmpty()) "A quiet inbox" else "${mail.size} club message${if (mail.size == 1) "" else "s"}", color = tc.textSecondary, fontSize = 11.5.sp)
            }
            if (mail.isNotEmpty()) {
                Text(
                    "DELETE ALL",
                    color = tc.dangerCoral,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { confirmDeleteAll = true }.padding(9.dp)
                )
            }
        }

        if (mail.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tc.surface,
                    border = BorderStroke(1.dp, tc.border.copy(alpha = 0.78f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Icon(Icons.Filled.MailOutline, contentDescription = null, tint = tc.gold, modifier = Modifier.size(32.dp))
                        Text("Your mailbox is quiet", color = tc.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                        Text(
                            "The Trump Club team must be busy at the table. Updates and earned rewards will find their way here.",
                            color = tc.textSecondary,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(mail, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tc.surface,
                        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                            onMarkRead(item.id)
                            selected = item
                        }
                    ) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(item.title, color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                if (!item.isRead) Text("NEW", color = tc.gold, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                            Text(item.body, color = tc.textSecondary, fontSize = 11.5.sp, maxLines = 2)
                        }
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
        }
    }

    selected?.let { item ->
        Dialog(onDismissRequest = { selected = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tc.surface,
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(item.title, color = tc.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text(item.body, color = tc.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                    if (item.category == NotificationCategory.REWARD) {
                        Text("This reward has been added to your collection.", color = tc.gold, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    TactileGameButton("CLOSE", tone = TactileButtonTone.SECONDARY, height = 42.dp, onClick = { selected = null }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text("Delete all mail?", color = tc.textPrimary, fontWeight = FontWeight.ExtraBold) },
            text = { Text("Club updates and reward notices will be removed. Table invites will stay in Notifications.", color = tc.textSecondary) },
            confirmButton = {
                Text(
                    "DELETE ALL",
                    color = tc.dangerCoral,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clickable {
                        onDeleteAll()
                        confirmDeleteAll = false
                    }.padding(12.dp)
                )
            },
            dismissButton = {
                Text("CANCEL", color = tc.textSecondary, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { confirmDeleteAll = false }.padding(12.dp))
            },
            containerColor = tc.surface
        )
    }
}
