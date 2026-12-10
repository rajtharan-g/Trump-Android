package com.r2vstudios.trump.ui.screens.home

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.CoinCosmeticKind
import com.r2vstudios.trump.domain.model.CoinShopCatalog
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.StoreCatalogState
import com.r2vstudios.trump.ui.components.CardBackView
import com.r2vstudios.trump.ui.components.GoldCoinBadge
import com.r2vstudios.trump.ui.components.AnimojiAvatar
import kotlinx.coroutines.launch
import java.time.LocalDate

private val TreasuryCream = Color(0xFFFAF6EE)
private val TreasuryParchment = Color(0xFFF6EFE0)
private val TreasuryEspresso = Color(0xFF231709)
private val TreasuryGold = Color(0xFFD4AF37)
private val TreasuryBorder = Color(0xFFDFC48C)
private val TreasuryBrown = Color(0xFF6E5840)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClubTreasurySheet(
    stats: PlayerStats,
    catalog: StoreCatalogState,
    completedLessons: Set<String>,
    activeCardBack: String,
    activeAvatar: String,
    allowLocalCatalog: Boolean,
    onDismiss: () -> Unit,
    onDailyQuest: () -> Unit,
    onOpenLearn: () -> Unit,
    onEquip: (CoinShopItem) -> Unit,
    onPurchase: suspend (CoinShopItem) -> Boolean
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coins by animateIntAsState(stats.coins, tween(500), label = "treasuryCoinBalance")
    val lessonsComplete = listOf("follow_suit", "use_trump", "make_bid").all { it in completedLessons }
    val dailyQuestClaimed = stats.dailyCoinQuestEpochDay == LocalDate.now().toEpochDay()
    val items = (if (allowLocalCatalog) CoinShopCatalog.LOCAL_ITEMS else catalog.items)
        .filter { it.kind == CoinCosmeticKind.CARD_BACK || it.kind == CoinCosmeticKind.AVATAR }
        .take(6)
    var insufficientCoins by remember { mutableStateOf(false) }
    val dismissAnd: (() -> Unit) -> Unit = { action ->
        scope.launch {
            sheetState.hide()
            action()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = TreasuryEspresso,
        tonalElevation = 0.dp,
        dragHandle = null,
        contentWindowInsets = { WindowInsets.navigationBars }
    ) {
        Surface(
            color = TreasuryCream,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            border = BorderStroke(1.5.dp, TreasuryGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(TreasuryEspresso)
                        .padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("CLUB TREASURY", color = Color(0xFFE5B94C), fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GoldCoinBadge(size = 23.dp)
                            Text("$coins Coins", color = TreasuryCream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 7.dp))
                        }
                    }
                    Surface(
                        onClick = { dismissAnd(onDismiss) },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Close coin store", tint = TreasuryCream, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Column(
                    Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("EARN COINS", color = TreasuryBrown, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.9.sp)
                        TreasuryEarnRow(
                            title = "Complete today's quest",
                            detail = if (dailyQuestClaimed) "Exact bid quest completed today" else "Make an exact bid in a match",
                            reward = "+10 coins",
                            claimed = dailyQuestClaimed,
                            onClick = { dismissAnd(onDailyQuest) }
                        )
                        TreasuryEarnRow(
                            title = "Finish Trick School lessons",
                            detail = if (lessonsComplete) "All 3 lessons complete" else "Complete all 3 lessons",
                            reward = if (lessonsComplete) "Claimed" else "+30 coins",
                            claimed = lessonsComplete,
                            onClick = { dismissAnd(onOpenLearn) }
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("UNLOCKABLES", color = TreasuryBrown, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.9.sp)
                            Spacer(Modifier.weight(1f))
                            Text("Card backs & avatars", color = TreasuryBrown, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                        if (!allowLocalCatalog && catalog.isLoading && !catalog.hasSnapshot) {
                            Text("Loading club styles…", color = TreasuryBrown, fontSize = 12.sp)
                        } else if (items.isEmpty()) {
                            Text("New card-club styles are on the way.", color = TreasuryBrown, fontSize = 12.sp)
                        } else {
                            items.chunked(2).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    row.forEach { item ->
                                        TreasuryCosmeticTile(
                                            item = item,
                                            owned = CoinShopCatalog.isOwned(item, stats),
                                            equipped = if (item.kind == CoinCosmeticKind.CARD_BACK) item.key == activeCardBack else item.key == activeAvatar,
                                            affordable = stats.coins >= item.price,
                                            modifier = Modifier.weight(1f),
                                            onSelect = {
                                                if (CoinShopCatalog.isOwned(item, stats)) onEquip(item)
                                                else if (stats.coins < item.price) insufficientCoins = true
                                                else scope.launch {
                                                    insufficientCoins = false
                                                    if (onPurchase(item)) onEquip(item)
                                                }
                                            }
                                        )
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        if (insufficientCoins) {
                            Text(
                                "Earn more coins in matches or daily quests to unlock",
                                color = TreasuryBrown,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun TreasuryEarnRow(title: String, detail: String, reward: String, claimed: Boolean = false, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = if (claimed) TreasuryParchment else Color.White,
        border = BorderStroke(1.dp, TreasuryBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = TreasuryEspresso, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(detail, color = TreasuryBrown, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (claimed) {
                Surface(shape = RoundedCornerShape(999.dp), color = Color(0xFFE5F0E8)) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF27764B), modifier = Modifier.size(13.dp))
                        Text("Claimed", color = Color(0xFF27764B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else Text(reward, color = Color(0xFF8A6824), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun TreasuryCosmeticTile(
    item: CoinShopItem,
    owned: Boolean,
    equipped: Boolean,
    affordable: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, TreasuryBorder),
        modifier = modifier
    ) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(10.dp)).background(TreasuryParchment), contentAlignment = Alignment.Center) {
                if (item.kind == CoinCosmeticKind.CARD_BACK) {
                    CardBackView(style = item.key, width = 42.dp, height = 60.dp)
                } else {
                    AnimojiAvatar(icon = item.key, animate = true, showBackdrop = false, modifier = Modifier.size(48.dp))
                }
            }
            Text(item.name, color = TreasuryEspresso, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (equipped) {
                Text("Equipped", color = Color(0xFF27764B), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            } else {
                Surface(
                    onClick = onSelect,
                    shape = RoundedCornerShape(999.dp),
                    color = if (owned) TreasuryParchment else if (affordable) TreasuryEspresso else Color(0xFFE8E0D2),
                    border = if (owned) BorderStroke(1.dp, TreasuryBorder) else null,
                    modifier = Modifier.fillMaxWidth().height(31.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        if (!owned) GoldCoinBadge(size = 17.dp)
                        Text(
                            text = when { owned -> "Equip"; else -> "Unlock · ${item.price}" },
                            color = if (owned || affordable) if (owned) TreasuryEspresso else TreasuryCream else TreasuryBrown,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = if (owned) 0.dp else 3.dp)
                        )
                    }
                }
            }
        }
    }
}
