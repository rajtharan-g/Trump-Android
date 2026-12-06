package com.rajtharangopal.trump.ui.screens.leaderboard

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajtharangopal.trump.domain.model.LeaderboardEntry
import com.rajtharangopal.trump.ui.components.BotBadgeIcon
import com.rajtharangopal.trump.ui.theme.BeigeLight
import com.rajtharangopal.trump.ui.theme.BeigeWarm
import com.rajtharangopal.trump.ui.theme.BrassGold
import com.rajtharangopal.trump.ui.theme.BrassGoldBright
import com.rajtharangopal.trump.ui.theme.CreamBorder
import com.rajtharangopal.trump.ui.theme.CreamElevated
import com.rajtharangopal.trump.ui.theme.CreamSurface
import com.rajtharangopal.trump.ui.theme.EspressoBtnText
import com.rajtharangopal.trump.ui.theme.EspressoBtnTop
import com.rajtharangopal.trump.ui.theme.EspressoPrimary
import com.rajtharangopal.trump.ui.theme.EspressoSecondary

private const val LEADERBOARD_PAGE_SIZE = 7

private data class RankedLeaderboardItem(
    val rank: Int,
    val entry: LeaderboardEntry
)

@Composable
fun LeaderboardScreen(
    viewModel: LeaderboardViewModel,
    isFirebaseConfigured: Boolean,
    onBack: () -> Unit
) {
    val entries by viewModel.entries.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var currentPage by remember { mutableIntStateOf(0) }

    val sortedEntries = remember(entries) {
        entries.sortedWith(
            compareByDescending<LeaderboardEntry> { it.totalPoints }
                .thenByDescending { it.gamesWon }
                .thenByDescending { it.effectiveAccuracyPercent }
        ).mapIndexed { index, entry ->
            RankedLeaderboardItem(rank = index + 1, entry = entry)
        }
    }

    val topThree = remember(sortedEntries) { sortedEntries.take(3) }
    val restEntries = remember(sortedEntries) { sortedEntries.drop(3) }
    val totalPages = remember(restEntries) {
        if (restEntries.isEmpty()) 1 else ((restEntries.size - 1) / LEADERBOARD_PAGE_SIZE) + 1
    }

    LaunchedEffect(sortedEntries.size) {
        currentPage = 0
    }

    val safePage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val pageItems = remember(restEntries, safePage) {
        val from = safePage * LEADERBOARD_PAGE_SIZE
        val to = minOf(from + LEADERBOARD_PAGE_SIZE, restEntries.size)
        if (from < to) restEntries.subList(from, to) else emptyList()
    }

    val currentUserOutsideTop3 = remember(restEntries) {
        restEntries.firstOrNull { it.entry.isCurrentUser }
    }
    val currentUserPage = remember(restEntries, currentUserOutsideTop3) {
        val idx = restEntries.indexOfFirst { it.entry.isCurrentUser }
        if (idx >= 0) idx / LEADERBOARD_PAGE_SIZE else null
    }
    val showPinnedSelfBanner = currentUserOutsideTop3 != null &&
        currentUserPage != null &&
        currentUserPage != safePage

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BeigeLight, BeigeWarm)))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Centered Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = EspressoPrimary
                )
            }
            Text(
                text = "Leaderboard",
                color = EspressoPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.Center)
            )
            IconButton(
                onClick = { viewModel.refresh() },
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = "Refresh",
                    tint = BrassGold
                )
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BrassGold)
            }
        } else if (sortedEntries.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Play a match to appear on the Leaderboard.",
                    color = EspressoSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            Spacer(modifier = Modifier.height(6.dp))

            // Open Top-3 Crown Podium directly on the Beige background
            TopThreeOpenPodium(topThree = topThree)

            Spacer(modifier = Modifier.height(14.dp))

            // Rounded Frosted-Cream Sheet for #4+ and Pagination
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = CreamSurface,
                border = BorderStroke(1.dp, CreamBorder.copy(alpha = 0.55f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 14.dp, start = 14.dp, end = 14.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showPinnedSelfBanner && currentUserOutsideTop3 != null && currentUserPage != null) {
                        LeaderboardRow(
                            rank = currentUserOutsideTop3.rank,
                            item = currentUserOutsideTop3.entry,
                            onClick = { currentPage = currentUserPage },
                            pageJumpHint = "Page ${currentUserPage + 1}"
                        )
                    }

                    if (restEntries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "More challengers will appear here as players join.",
                                color = EspressoSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(pageItems, key = { it.entry.uid }) { ranked ->
                                LeaderboardRow(
                                    rank = ranked.rank,
                                    item = ranked.entry
                                )
                            }
                        }
                    }

                    if (restEntries.size > LEADERBOARD_PAGE_SIZE) {
                        PaginationBar(
                            currentPage = safePage,
                            totalPages = totalPages,
                            onPrev = { if (safePage > 0) currentPage = safePage - 1 },
                            onNext = { if (safePage < totalPages - 1) currentPage = safePage + 1 }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopThreeOpenPodium(topThree: List<RankedLeaderboardItem>) {
    val first = topThree.getOrNull(0)
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
            if (second != null) {
                PodiumAvatarColumn(
                    ranked = second,
                    avatarSize = 68.dp,
                    ringColor = Color(0xFF8B939E),
                    topPadding = 28.dp
                )
            }
        }
        Box(modifier = Modifier.weight(1.1f), contentAlignment = Alignment.BottomCenter) {
            if (first != null) {
                PodiumAvatarColumn(
                    ranked = first,
                    avatarSize = 84.dp,
                    ringColor = BrassGoldBright,
                    topPadding = 0.dp,
                    showCrown = true
                )
            }
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
            if (third != null) {
                PodiumAvatarColumn(
                    ranked = third,
                    avatarSize = 68.dp,
                    ringColor = Color(0xFFA8703E),
                    topPadding = 28.dp
                )
            }
        }
    }
}

@Composable
private fun PodiumAvatarColumn(
    ranked: RankedLeaderboardItem,
    avatarSize: Dp,
    ringColor: Color,
    topPadding: Dp,
    showCrown: Boolean = false
) {
    val item = ranked.entry
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showCrown) {
            CrownIcon(
                color = BrassGoldBright,
                modifier = Modifier
                    .size(width = 30.dp, height = 20.dp)
                    .offset(y = 4.dp)
            )
        }

        // Circular Avatar + Overlapping Rank Badge
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (item.isCurrentUser) EspressoBtnTop else CreamSurface,
                border = BorderStroke(2.5.dp, if (item.isCurrentUser) BrassGoldBright else ringColor),
                shadowElevation = 4.dp,
                modifier = Modifier.size(avatarSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = avatarInitials(item.displayName),
                        color = if (item.isCurrentUser) BrassGoldBright else EspressoPrimary,
                        fontSize = if (showCrown) 26.sp else 20.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = if (showCrown) BrassGold else EspressoBtnTop,
                border = BorderStroke(1.5.dp, CreamSurface),
                modifier = Modifier
                    .offset(y = 10.dp)
                    .size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${ranked.rank}",
                        color = EspressoBtnText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (item.isCurrentUser) "You" else item.displayName,
                color = if (item.isCurrentUser) BrassGold else EspressoPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (item.isBot) {
                BotBadgeIcon(badgeSize = 14.dp)
            }
        }

        Text(
            text = "♠ ${item.totalPoints} pts",
            color = EspressoPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${item.effectiveAccuracyPercent}% acc • ${item.gamesWon}W/${item.gamesPlayed}G",
            color = EspressoSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CrownIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.08f, h * 0.92f)
            lineTo(w * 0.0f, h * 0.25f)
            lineTo(w * 0.30f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.05f)
            lineTo(w * 0.70f, h * 0.56f)
            lineTo(w * 1.0f, h * 0.25f)
            lineTo(w * 0.92f, h * 0.92f)
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    item: LeaderboardEntry,
    onClick: (() -> Unit)? = null,
    pageJumpHint: String? = null
) {
    val isMe = item.isCurrentUser
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isMe) EspressoBtnTop else CreamElevated,
        border = BorderStroke(
            width = if (isMe) 1.5.dp else 1.dp,
            color = if (isMe) BrassGoldBright else CreamBorder.copy(alpha = 0.45f)
        ),
        shadowElevation = if (isMe) 3.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "$rank",
                    color = if (isMe) BrassGoldBright else EspressoSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(24.dp)
                )

                // Small Circular Avatar
                Surface(
                    shape = CircleShape,
                    color = if (isMe) BrassGold else BeigeWarm,
                    border = BorderStroke(
                        1.dp,
                        if (isMe) BrassGoldBright else CreamBorder.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = avatarInitials(item.displayName),
                            color = if (isMe) EspressoBtnTop else EspressoPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (isMe) "${item.displayName} (You)" else item.displayName,
                            color = if (isMe) EspressoBtnText else EspressoPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.isBot) {
                            BotBadgeIcon(badgeSize = 14.dp)
                        }
                    }
                    Text(
                        text = buildAccuracySummary(item),
                        color = if (isMe) EspressoBtnText.copy(alpha = 0.78f) else EspressoSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${item.totalPoints} pts",
                    color = if (isMe) BrassGoldBright else EspressoPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = pageJumpHint ?: "Lv.${item.level}",
                    color = if (isMe) EspressoBtnText.copy(alpha = 0.78f) else EspressoSecondary,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun PaginationBar(
    currentPage: Int,
    totalPages: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrev,
            enabled = currentPage > 0,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous page",
                tint = if (currentPage > 0) EspressoPrimary else EspressoSecondary.copy(alpha = 0.35f)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Page ${currentPage + 1} of $totalPages",
            color = EspressoSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(
            onClick = onNext,
            enabled = currentPage < totalPages - 1,
            modifier = Modifier.size(34.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next page",
                tint = if (currentPage < totalPages - 1) EspressoPrimary else EspressoSecondary.copy(alpha = 0.35f)
            )
        }
    }
}

private fun avatarInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "P"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}

private fun buildAccuracySummary(item: LeaderboardEntry): String {
    val accuracyPart = if (item.roundsPlayed > 0) {
        "${item.exactBidsHit}/${item.roundsPlayed} exact (${item.effectiveAccuracyPercent}%)"
    } else {
        "${item.bidAccuracyPercent}% exact"
    }
    return "$accuracyPart • ${item.gamesWon}W/${item.gamesPlayed}G"
}
