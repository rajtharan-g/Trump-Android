package com.r2vstudios.trump.ui.screens.notifications

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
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
import com.r2vstudios.trump.R
import com.r2vstudios.trump.notifications.AppNotification
import com.r2vstudios.trump.notifications.InviteStatus
import com.r2vstudios.trump.notifications.NotificationCategory
import com.r2vstudios.trump.notifications.NotificationHelper
import com.r2vstudios.trump.ui.components.TactileButtonTone
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.theme.TrumpTheme
import com.r2vstudios.trump.ui.theme.TrumpUiFontFamily
import kotlinx.coroutines.delay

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
    friendInvitesEnabled: Boolean,
    onToggleFriendInvites: (Boolean) -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenInviteRoom: (String, String) -> Unit,
    onOpenRewards: () -> Unit,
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

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(notifications) {
        now = System.currentTimeMillis()
        while (true) {
            val until = notifications.filter { it.friendInviteStatus(now) == InviteStatus.PENDING }.minOfOrNull { it.inviteUntilMs } ?: break
            delay(until - now)
            now = System.currentTimeMillis()
        }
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
        else -> stringResource(R.string.notifications_nothing_in_all) to stringResource(R.string.notifications_invite_friends_to_play_rewards_and)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(tc.bgTop, tc.bgWarmEnd)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .then(if (applyNavigationBarPadding) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 18.dp)) {
            if (showBackButton) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart).size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = tc.textPrimary)
                }
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(R.string.notifications_inbox),
                    color = tc.textPrimary,
                    fontFamily = TrumpUiFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = if (unreadCount > 0) {
                        pluralStringResource(R.plurals.notifications_unread_items, unreadCount, unreadCount)
                    } else {
                        stringResource(R.string.notifications_your_game_updates)
                    },
                    color = tc.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Surface(
                onClick = { showNotificationSettings = !showNotificationSettings },
                shape = CircleShape,
                color = tc.ivoryControl,
                border = BorderStroke(1.5.dp, Color(0xFFD4AF37)),
                modifier = Modifier.align(Alignment.CenterEnd).size(36.dp)
            ) {
                Icon(
                    imageVector = if (showNotificationSettings) Icons.Filled.Close else Icons.Filled.Notifications,
                    contentDescription = if (showNotificationSettings) stringResource(R.string.notifications_hide_notification_settings) else stringResource(R.string.notifications_notification_settings),
                    tint = tc.navigationIcon,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = showNotificationSettings,
            enter = expandVertically(animationSpec = tween(200, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f))) + fadeIn(tween(160)),
            exit = shrinkVertically(animationSpec = tween(200, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f))) + fadeOut(tween(120))
        ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tc.surface,
            border = BorderStroke(1.2.dp, if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSystemPermission) tc.goldAccent else tc.border),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).animateContentSize(
                animationSpec = tween(200, easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f))
            )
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
                            color = if (notificationsEnabled) tc.softGoldTint else tc.elevatedSurface,
                            border = BorderStroke(1.dp, if (notificationsEnabled) tc.goldAccent else tc.border.copy(alpha = 0.6f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (notificationsEnabled) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (notificationsEnabled) tc.goldAccent else tc.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.settings_push_notifications),
                                color = tc.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = stringResource(R.string.notifications_get_room_invites_and_game_alerts),
                                color = tc.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSystemPermission) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF231709),
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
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
                            Text(stringResource(R.string.notifications_enable), color = Color(0xFFFAF6EE), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    } else {
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = Color(0xFF231709),
                                checkedThumbColor = Color(0xFFFAF6EE)
                            )
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.friends_invite_notifications),
                        color = tc.textPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = friendInvitesEnabled,
                        onCheckedChange = onToggleFriendInvites,
                        enabled = notificationsEnabled
                    )
                }
            }
        }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(NotificationFilter.entries) { filter ->
                val selected = filter == activeFilter
                val badgeCount = unreadCountByCategory[filter] ?: 0
                val label = if (badgeCount > 0) "${filter.label} · $badgeCount" else filter.label
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) Color(0xFF231709) else tc.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) Color(0xFFD4AF37) else tc.border.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { activeFilter = filter }
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color(0xFFFAF6EE) else tc.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (unreadCount > 0) {
            Surface(
                onClick = onMarkAllRead,
                shape = RoundedCornerShape(10.dp),
                color = tc.surface,
                border = BorderStroke(1.dp, tc.border),
                modifier = Modifier.align(Alignment.End).padding(horizontal = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.notifications_mark_all_as_read),
                    color = tc.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 22.dp)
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
                                text = stringResource(R.string.notifications_invite_friends),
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
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 6.dp)
            ) {
                items(filteredNotifications, key = { it.id }) { item ->
                    NotificationItemCard(
                        item = item,
                        now = now,
                        onOpen = {
                            onMarkRead(item.id)
                            selectedNotification = item.copy(isRead = true)
                        },
                        onDismiss = { onDismissNotification(item.id) }
                    )
                }
            }

            if (notifications.isNotEmpty()) {
                Surface(
                    onClick = onClearAll,
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, tc.subtleBorder),
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.notifications_clear_inbox), color = tc.mutedLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    selectedNotification?.let { notification ->
        NotificationDetailDialog(
            notification = notification,
            now = now,
            onDismissRequest = { selectedNotification = null },
            onDismissNotification = {
                onDismissNotification(notification.id)
                selectedNotification = null
            },
            onJoinRoom = {
                selectedNotification = null
                notification.roomCode?.let { onOpenInviteRoom(it, notification.inviteFrom.orEmpty()) }
            },
            onOpenRewards = {
                selectedNotification = null
                onOpenRewards()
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
            color = tc.softGoldTint,
            border = BorderStroke(1.dp, tc.goldAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxSize()
        ) {}
        Canvas(modifier = Modifier.size(42.dp, 32.dp)) {
            val envelopeBounds = Size(size.width, size.height)
            drawRoundRect(
                color = tc.goldAccent,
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
            drawPath(flap, color = tc.primaryBtnTop)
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
    now: Long,
    onDismissRequest: () -> Unit,
    onDismissNotification: () -> Unit,
    onJoinRoom: () -> Unit,
    onOpenRewards: () -> Unit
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
            border = BorderStroke(1.2.dp, tc.goldAccent.copy(alpha = 0.75f)),
            shadowElevation = 16.dp,
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 22.dp, top = 22.dp, end = 22.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tc.parchmentAccent,
                        border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (notification.category == NotificationCategory.ANNOUNCEMENT) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, tint = tc.bronzeLabel, modifier = Modifier.size(22.dp))
                            } else {
                                Text(iconGlyph, fontSize = 22.sp)
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            categoryLabel,
                            color = tc.antiqueGoldLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            formatRelativeTime(notification.createdAtEpochMs),
                            color = tc.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    IconButton(onClick = onDismissRequest, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.notifications_close_notification_details),
                            tint = tc.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = notification.title,
                    color = tc.textPrimary,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = notification.body,
                    color = tc.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )

                notification.friendInviteStatus(now)?.let { InviteStatusLabel(it) }
                notification.roomCode?.takeIf { notification.canJoin(now) }?.let { roomCode ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tc.elevatedSurface,
                        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(stringResource(R.string.notifications_room_code), color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(roomCode, color = tc.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        }
                    }
                }

                if (notification.inviteFrom != null && !notification.canJoin(now)) {
                    TactileGameButton(
                        text = stringResource(R.string.profile_got_it),
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = onDismissRequest,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (notification.roomCode != null) {
                    TactileGameButton(
                        text = stringResource(R.string.online_lobby_join_table),
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = onJoinRoom,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    TactileGameButton(
                        text = when (notification.category) {
                            NotificationCategory.REWARD -> stringResource(R.string.notifications_view_collection)
                            NotificationCategory.TABLE_INVITE -> stringResource(R.string.online_lobby_join_table)
                            NotificationCategory.ANNOUNCEMENT -> stringResource(R.string.profile_got_it)
                        },
                        tone = TactileButtonTone.PRIMARY,
                        height = 48.dp,
                        onClick = when (notification.category) {
                            NotificationCategory.REWARD -> onOpenRewards
                            NotificationCategory.TABLE_INVITE -> onJoinRoom
                            NotificationCategory.ANNOUNCEMENT -> onDismissRequest
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(
                    onClick = onDismissNotification,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = tc.mutedLabel, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.notifications_remove_from_inbox), color = tc.mutedLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** How a friend invite ended. A live invite shows a Join button instead. */
@Composable
private fun InviteStatusLabel(status: InviteStatus) {
    val tc = TrumpTheme.colors
    val label = when (status) {
        InviteStatus.PENDING -> return
        InviteStatus.JOINED -> R.string.notifications_invite_joined
        InviteStatus.DECLINED -> R.string.notifications_invite_declined
        InviteStatus.MISSED -> R.string.notifications_invite_missed
    }
    Text(
        text = stringResource(label),
        color = if (status == InviteStatus.JOINED) tc.success else tc.mutedLabel,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun NotificationItemCard(
    item: AppNotification,
    now: Long,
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
        color = if (item.isRead) {
            if (tc.isDark) tc.surface else Color(0xFFF4EDE0)
        } else {
            tc.ivoryControl
        },
        border = BorderStroke(
            width = if (!item.isRead) 1.5.dp else 1.dp,
            color = if (item.isRead) {
                if (tc.isDark) tc.border else Color(0xFFDFD4BE)
            } else {
                tc.medallionGold
            }
        ),
        shadowElevation = if (!item.isRead) 2.dp else 0.dp,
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
                    color = tc.parchmentAccent,
                    border = BorderStroke(1.dp, Color(0xFFD4AF37)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (item.category == NotificationCategory.ANNOUNCEMENT) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, tint = tc.bronzeLabel, modifier = Modifier.size(22.dp))
                        } else {
                            Text(text = iconGlyph, fontSize = 20.sp)
                        }
                    }
                }
                if (!item.isRead) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
                            .size(8.dp)
                            .background(Color(0xFFD4AF37), CircleShape)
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
                        fontSize = 14.sp,
                        fontWeight = if (!item.isRead) FontWeight.ExtraBold else FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatRelativeTime(item.createdAtEpochMs),
                        color = tc.textSecondary,
                        fontSize = 12.sp,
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

                item.friendInviteStatus(now)?.let { InviteStatusLabel(it) }
                if (item.canJoin(now)) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = tc.primaryBtnTop,
                        border = BorderStroke(1.dp, tc.goldAccent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .clickable(onClick = onOpen)
                    ) {
                        Text(
                            text = stringResource(R.string.notifications_join_room, item.roomCode.orEmpty()),
                            color = tc.primaryBtnText,
                            fontSize = 12.sp,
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
                    contentDescription = stringResource(R.string.notifications_dismiss_notification),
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
