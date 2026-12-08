package com.r2vstudios.trump.ui.screens.notifications

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.r2vstudios.trump.notifications.AppNotification
import com.r2vstudios.trump.notifications.NotificationCategory
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily

private enum class NotificationFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    INVITES("Invites"),
    REWARDS("Rewards"),
    UPDATES("Updates")
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    notificationsEnabled: Boolean,
    onToggleNotifications: (Boolean) -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenInviteRoom: (String) -> Unit,
    onCreateInviteRoom: () -> Unit,
    onBack: () -> Unit,
    showBackButton: Boolean = true,
    applyNavigationBarPadding: Boolean = true
) {
    val tc = TrumpTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasSystemPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(NotificationFilter.ALL) }
    var selectedNotification by remember { mutableStateOf<AppNotification?>(null) }
    var showNotificationSettings by remember(notificationsEnabled) { mutableStateOf(!notificationsEnabled) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasSystemPermission = NotificationHelper.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasSystemPermission = granted
    }

    val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
    val unreadCountByCategory = remember(notifications) {
        mapOf(
            NotificationFilter.ALL to unreadCount,
            NotificationFilter.UNREAD to unreadCount,
            NotificationFilter.INVITES to notifications.count { !it.isRead && it.category == NotificationCategory.TABLE_INVITE },
            NotificationFilter.REWARDS to notifications.count { !it.isRead && it.category == NotificationCategory.REWARD },
            NotificationFilter.UPDATES to notifications.count { !it.isRead && it.category == NotificationCategory.ANNOUNCEMENT }
        )
    }
    val filteredNotifications = remember(notifications, activeFilter) {
        when (activeFilter) {
            NotificationFilter.ALL -> notifications
            NotificationFilter.UNREAD -> notifications.filter { !it.isRead }
            NotificationFilter.INVITES -> notifications.filter { it.category == NotificationCategory.TABLE_INVITE }
            NotificationFilter.REWARDS -> notifications.filter { it.category == NotificationCategory.REWARD }
            NotificationFilter.UPDATES -> notifications.filter { it.category == NotificationCategory.ANNOUNCEMENT }
        }
    }
    val (emptyTitle, emptyDescription) = when {
        notifications.isEmpty() && activeFilter == NotificationFilter.ALL ->
            "Your inbox is clear" to "Invite friends to play. Rewards and updates arrive here."
        activeFilter == NotificationFilter.UNREAD ->
            "You’re all caught up" to "There are no unread notifications right now."
        activeFilter == NotificationFilter.INVITES ->
            "No invites yet" to "Invitations to join a friend’s table will appear here."
        activeFilter == NotificationFilter.REWARDS ->
            "No rewards yet" to "Play matches to earn rewards and unlock badges."
        activeFilter == NotificationFilter.UPDATES ->
            "No updates yet" to "Trump Club news and announcements will appear here."
        else -> "Nothing in All" to "Invite friends to play. Rewards and updates arrive here."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .then(if (applyNavigationBarPadding) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(52.dp)) {
            if (showBackButton) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = tc.textPrimary)
                }
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "INBOX",
                    color = tc.textPrimary,
                    fontFamily = TrumpUiFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = if (unreadCount > 0) "$unreadCount unread inbox item${if (unreadCount == 1) "" else "s"}" else "Your game updates",
                    color = tc.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            IconButton(
                onClick = { showNotificationSettings = !showNotificationSettings },
                modifier = Modifier.align(Alignment.CenterEnd).size(44.dp)
            ) {
                Icon(
                    imageVector = if (showNotificationSettings) Icons.Filled.Close else Icons.Filled.Notifications,
                    contentDescription = if (showNotificationSettings) "Hide notification settings" else "Notification settings",
                    tint = tc.gold,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        if (unreadCount > 0) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tc.surface,
                    border = BorderStroke(1.dp, tc.gold),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onMarkAllRead)
                ) {
                    Text(
                        text = "Mark all read",
                        color = tc.gold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Notification settings stay tucked away once enabled; the header bell can reopen them.
        if (showNotificationSettings) Surface(
            shape = RoundedCornerShape(18.dp),
            color = tc.surface,
            border = BorderStroke(1.2.dp, if (!hasSystemPermission) tc.gold else tc.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (notificationsEnabled) tc.goldSoft else tc.surfaceElevated,
                            border = BorderStroke(1.dp, if (notificationsEnabled) tc.gold else tc.border.copy(alpha = 0.6f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (notificationsEnabled) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (notificationsEnabled) tc.gold else tc.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "Push notifications",
                                color = tc.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Get room invites and game alerts",
                                color = tc.textSecondary,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = onToggleNotifications
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSystemPermission && notificationsEnabled) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tc.goldSoft,
                        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Allow Android notifications to catch invites",
                                color = tc.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = tc.ctaTop,
                                border = BorderStroke(1.dp, tc.gold),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        if (!permissionRequestedOnce) {
                                            permissionRequestedOnce = true
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            }
                                            runCatching { context.startActivity(settingsIntent) }
                                                .onFailure {
                                                    val appInfo = Intent(
                                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                        Uri.fromParts("package", context.packageName, null)
                                                    )
                                                    context.startActivity(appInfo)
                                                }
                                        }
                                    }
                            ) {
                                Text(
                                    text = if (!permissionRequestedOnce) "Allow" else "Settings",
                                    color = tc.ctaText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(Modifier.width(16.dp))
            NotificationFilter.entries.forEach { filter ->
                val selected = filter == activeFilter
                val badgeCount = unreadCountByCategory[filter] ?: 0
                val label = if (badgeCount > 0) "${filter.label} · $badgeCount" else filter.label
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) tc.ctaTop else tc.surface,
                    border = BorderStroke(1.dp, if (selected) tc.gold else tc.border.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { activeFilter = filter }
                ) {
                    Text(
                        text = label,
                        color = if (selected) tc.ctaText else tc.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Notification Feed
        if (filteredNotifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = tc.surface,
                    border = BorderStroke(1.2.dp, tc.border.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InboxIllustration()
                        Text(
                            text = emptyTitle,
                            color = tc.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = emptyDescription,
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                        if (activeFilter == NotificationFilter.ALL && notifications.isEmpty()) {
                            TactileGameButton(
                                text = "Invite friends",
                                tone = TactileButtonTone.PRIMARY,
                                onClick = onCreateInviteRoom,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 6.dp)
            ) {
                items(filteredNotifications, key = { it.id }) { item ->
                    NotificationItemCard(
                        item = item,
                        onOpen = {
                            onMarkRead(item.id)
                            selectedNotification = item.copy(isRead = true)
                        },
                        onDismiss = { onDismissNotification(item.id) }
                    )
                }
            }

            if (notifications.isNotEmpty()) {
                TactileGameButton(
                    text = "Clear inbox",
                    tone = TactileButtonTone.SECONDARY,
                    height = 42.dp,
                    onClick = onClearAll,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.width(16.dp))
        }
    }

    selectedNotification?.let { notification ->
        NotificationDetailDialog(
            notification = notification,
            onDismissRequest = { selectedNotification = null },
            onDismissNotification = {
                onDismissNotification(notification.id)
                selectedNotification = null
            },
            onJoinRoom = {
                selectedNotification = null
                notification.roomCode?.let(onOpenInviteRoom)
            }
        )
    }
}

@Composable
private fun InboxIllustration() {
    val tc = TrumpTheme.colors
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
        Surface(
            shape = CircleShape,
            color = tc.goldSoft,
            border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxSize()
        ) {}
        Canvas(modifier = Modifier.size(42.dp, 32.dp)) {
            val envelopeBounds = Size(size.width, size.height)
            drawRoundRect(
                color = tc.gold,
                topLeft = Offset.Zero,
                size = envelopeBounds,
                cornerRadius = CornerRadius(5.dp.toPx())
            )
            val flap = Path().apply {
                moveTo(1.dp.toPx(), 3.dp.toPx())
                lineTo(size.width / 2f, size.height * 0.57f)
                lineTo(size.width - 1.dp.toPx(), 3.dp.toPx())
                close()
            }
            drawPath(flap, color = tc.ctaTop)
            val fold = Path().apply {
                moveTo(2.dp.toPx(), size.height - 3.dp.toPx())
                lineTo(size.width * 0.34f, size.height * 0.55f)
                moveTo(size.width - 2.dp.toPx(), size.height - 3.dp.toPx())
                lineTo(size.width * 0.66f, size.height * 0.55f)
            }
            drawPath(
                path = fold,
                color = Color.White.copy(alpha = 0.8f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}

@Composable
private fun NotificationDetailDialog(
    notification: AppNotification,
    onDismissRequest: () -> Unit,
    onDismissNotification: () -> Unit,
    onJoinRoom: () -> Unit
) {
    val tc = TrumpTheme.colors
    val iconGlyph = when (notification.category) {
        NotificationCategory.TABLE_INVITE -> "🎴"
        NotificationCategory.REWARD -> "🏆"
        NotificationCategory.ANNOUNCEMENT -> "📣"
    }
    val categoryLabel = when (notification.category) {
        NotificationCategory.TABLE_INVITE -> "TABLE INVITE"
        NotificationCategory.REWARD -> "REWARD"
        NotificationCategory.ANNOUNCEMENT -> "CLUB UPDATE"
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = tc.surface,
            border = BorderStroke(1.2.dp, tc.gold.copy(alpha = 0.75f)),
            shadowElevation = 16.dp,
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tc.goldSoft,
                        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.6f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(iconGlyph, fontSize = 23.sp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            categoryLabel,
                            color = tc.gold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            formatRelativeTime(notification.createdAtEpochMs),
                            color = tc.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(onClick = onDismissRequest, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close notification details",
                            tint = tc.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = notification.title,
                    color = tc.textPrimary,
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = notification.body,
                    color = tc.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )

                notification.roomCode?.let { roomCode ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tc.surfaceElevated,
                        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("ROOM CODE", color = tc.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(roomCode, color = tc.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        }
                    }
                }

                if (notification.roomCode != null) {
                    TactileGameButton(
                        text = "Join table",
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = onJoinRoom,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    TactileGameButton(
                        text = "Got it",
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = onDismissRequest,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(
                    onClick = onDismissNotification,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Dismiss notification", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(
    item: AppNotification,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val tc = TrumpTheme.colors
    val iconGlyph = when (item.category) {
        NotificationCategory.TABLE_INVITE -> "🎴"
        NotificationCategory.REWARD -> "🏆"
        NotificationCategory.ANNOUNCEMENT -> "📣"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (!item.isRead) tc.surface else tc.surface.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (!item.isRead) 1.4.dp else 1.dp,
            color = if (!item.isRead) tc.gold else tc.border.copy(alpha = 0.65f)
        ),
        shadowElevation = if (!item.isRead) 4.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!item.isRead) tc.goldSoft else tc.surfaceElevated,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (!item.isRead) tc.gold.copy(alpha = 0.7f) else tc.border.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = iconGlyph, fontSize = 18.sp)
                    }
                }
                if (!item.isRead) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(9.dp)
                            .background(tc.gold, CircleShape)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        color = tc.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = if (!item.isRead) FontWeight.ExtraBold else FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatRelativeTime(item.createdAtEpochMs),
                        color = tc.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }

                Text(
                    text = item.body,
                    color = tc.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                if (item.roomCode != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = tc.ctaTop,
                        border = BorderStroke(1.dp, tc.gold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(onClick = onOpen)
                    ) {
                        Text(
                            text = "Join Room ${item.roomCode} ›",
                            color = tc.ctaText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss notification",
                    tint = tc.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        mins < 1_440 -> "${mins / 60}h ago"
        else -> "${mins / 1_440}d ago"
    }
}
