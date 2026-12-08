package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.CoinCosmeticKind
import com.r2vstudios.trump.domain.model.CoinShopCatalog
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.TableThemeOption
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun CoinWalletDialog(
    stats: PlayerStats,
    activeCardBack: String,
    activeTableTheme: String,
    onEquip: (CoinShopItem) -> Unit,
    onDismiss: () -> Unit,
    onPurchase: suspend (CoinShopItem) -> Boolean
) {
    val tc = TrumpTheme.colors
    val scope = rememberCoroutineScope()
    val purchaseLock = remember { AtomicBoolean(false) }
    var busyItemId by remember { mutableStateOf<String?>(null) }
    var purchasedItemIds by remember { mutableStateOf(emptySet<String>()) }
    var message by remember { mutableStateOf<String?>(null) }
    var showEarnInfo by remember { mutableStateOf(false) }
    var selectedItem by remember { mutableStateOf<CoinShopItem?>(null) }
    var insufficientItem by remember { mutableStateOf<CoinShopItem?>(null) }
    var successItem by remember { mutableStateOf<CoinShopItem?>(null) }

    if (selectedItem == null) RoyalGameDialog(
        title = "TRUMP CLUB STORE",
        subtitle = "Your coins. Your style.",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = tc.goldSoft,
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text("YOUR BALANCE", color = tc.textSecondary, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
                    GoldCoinBadge(size = 22.dp)
                    Text("${stats.coins}", color = tc.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("THE COSMETIC COLLECTION", color = tc.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.4.sp)
                Text("${CoinShopCatalog.items.size} ITEMS", color = tc.gold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }

            CoinShopCatalog.items.chunked(2).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    rowItems.forEach { item ->
                        val owned = CoinShopCatalog.isOwned(item, stats) || item.id in purchasedItemIds
                        CoinShopItemCard(
                            item = item,
                            owned = owned,
                            equipped = isEquipped(item, activeCardBack, activeTableTheme),
                            modifier = Modifier.weight(1f),
                            onSelect = { selectedItem = item }
                        )
                    }
                    if (rowItems.size == 1) Box(Modifier.weight(1f))
                }
            }

            message?.let {
                Text(it, color = if (it.contains("unlocked")) tc.exactGreen else tc.dangerCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = tc.surfaceElevated,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { showEarnInfo = !showEarnInfo }
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("How to earn coins", color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(if (showEarnInfo) "−" else "+", color = tc.gold, fontSize = 17.sp, fontWeight = FontWeight.Black)
                    }
                    if (showEarnInfo) {
                        EarnRule("Finish a full match", "+10")
                        EarnRule("Win a match", "+3 bonus")
                        EarnRule("Exact bids", "+1 each · up to +4")
                        EarnRule("First exact bid each day", "+10 quest")
                        EarnRule("Trick School lesson", "+10 once")
                        Text("Earned in-game only — no purchases needed.", color = tc.textSecondary, fontSize = 10.5.sp, maxLines = 1)
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        CoinItemDetailDialog(
            item = item,
            owned = CoinShopCatalog.isOwned(item, stats) || item.id in purchasedItemIds,
            equipped = isEquipped(item, activeCardBack, activeTableTheme),
            balance = stats.coins,
            isBusy = busyItemId == item.id,
            errorMessage = message,
            onDismiss = { selectedItem = null },
            onEquip = {
                onEquip(item)
                selectedItem = null
            },
            onBuy = {
                if (purchaseLock.compareAndSet(false, true)) {
                    if (CoinShopCatalog.isOwned(item, stats) || item.id in purchasedItemIds) {
                        onEquip(item)
                        selectedItem = null
                        purchaseLock.set(false)
                    } else if (stats.coins < item.price) {
                        insufficientItem = item
                        purchaseLock.set(false)
                    } else {
                        scope.launch {
                            busyItemId = item.id
                            message = null
                            try {
                                if (onPurchase(item)) {
                                    purchasedItemIds = purchasedItemIds + item.id
                                    selectedItem = null
                                    onEquip(item)
                                    successItem = item
                                } else {
                                    message = "Your balance or collection changed. Close and reopen the store to refresh."
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                message = "Could not complete the purchase. Please try again."
                            } finally {
                                busyItemId = null
                                purchaseLock.set(false)
                            }
                        }
                    }
                }
            }
        )
    }

    insufficientItem?.let { item ->
        RoyalGameDialog(
            title = "Not enough coins",
            subtitle = "Keep playing to earn more",
            onDismiss = { insufficientItem = null }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GoldCoinBadge(size = 46.dp)
                Text("You need ${item.price - stats.coins} more coins to get ${item.name}.", color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text("Finish matches, win games, and complete daily exact-bid quests to earn coins.", color = tc.textSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                TactileGameButton(
                    text = "Got it",
                    onClick = { insufficientItem = null },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    successItem?.let { item ->
        RoyalGameDialog(
            title = "Purchase complete!",
            subtitle = "${item.name} is yours",
            onDismiss = { successItem = null }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CosmeticPreview(item = item, featured = true, shimmer = true)
                Text("Unlocked and equipped", color = tc.exactGreen, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                Text("${item.price} coins spent · ${stats.coins - item.price} remaining", color = tc.textSecondary, fontSize = 12.sp)
                TactileGameButton(
                    text = "Continue shopping",
                    onClick = { successItem = null },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun EarnRule(label: String, reward: String) {
    val tc = TrumpTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = tc.textSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(reward, color = tc.gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CoinShopItemCard(
    item: CoinShopItem,
    owned: Boolean,
    equipped: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit
) {
    val tc = TrumpTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tc.surfaceElevated,
        border = BorderStroke(1.dp, if (owned) tc.border else tc.gold.copy(alpha = 0.48f)),
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onSelect)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(11.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CosmeticPreview(item)
            Text(item.name.substringBeforeLast(" Back", item.name), color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(
                text = when {
                    equipped -> "EQUIPPED"
                    owned -> "OWNED · EQUIP"
                    else -> "${item.price} COINS · VIEW"
                },
                color = if (equipped) tc.exactGreen else tc.gold,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CosmeticPreview(item: CoinShopItem, featured: Boolean = false, shimmer: Boolean = false) {
    val tc = TrumpTheme.colors
    val focusScale by rememberInfiniteTransition(label = "cosmeticFocus").animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1150), repeatMode = RepeatMode.Reverse),
        label = "cosmeticFocusScale"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (featured) 190.dp else 82.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(tc.bgBase),
        contentAlignment = Alignment.Center
    ) {
        if (item.kind == CoinCosmeticKind.CARD_BACK) {
            Row(
                modifier = Modifier.graphicsLayer { scaleX = focusScale; scaleY = focusScale },
                horizontalArrangement = Arrangement.spacedBy(if (featured) (-28).dp else (-12).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CardBackView(width = if (featured) 92.dp else 37.dp, height = if (featured) 138.dp else 55.dp, style = item.key)
                CardBackView(width = if (featured) 92.dp else 37.dp, height = if (featured) 138.dp else 55.dp, style = item.key)
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tableThemeSwatchColor(TableThemeOption.ROYAL_EMERALD),
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.8f)),
                modifier = Modifier
                    .width(if (featured) 230.dp else 105.dp)
                    .height(if (featured) 122.dp else 54.dp)
                    .graphicsLayer { scaleX = focusScale; scaleY = focusScale }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("♠", color = tc.gold.copy(alpha = 0.75f), fontSize = if (featured) 58.sp else 28.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        RewardShimmerOverlay(
            enabled = shimmer,
            modifier = Modifier.matchParentSize(),
            shape = RoundedCornerShape(9.dp)
        )
    }
}

@Composable
private fun CoinItemDetailDialog(
    item: CoinShopItem,
    owned: Boolean,
    equipped: Boolean,
    balance: Int,
    isBusy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onEquip: () -> Unit,
    onBuy: () -> Unit
) {
    val tc = TrumpTheme.colors
    RoyalGameDialog(
        title = "ITEM PREVIEW",
        subtitle = if (owned) "In your collection" else "A new look for your next match",
        onDismiss = onDismiss,
        dismissible = !isBusy
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to store", tint = tc.gold)
                }
                Text("Back to store", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            CosmeticPreview(item = item, featured = true)
            Text(item.name, color = tc.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Black)
            Text(item.description, color = tc.textSecondary, fontSize = 14.sp, lineHeight = 20.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            errorMessage?.let {
                Text(it, color = tc.dangerCoral, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            TactileGameButton(
                text = when {
                    equipped -> "Equipped"
                    owned -> "Equip"
                    isBusy -> "Purchasing…"
                    else -> "Get this item"
                },
                onClick = if (owned) onEquip else onBuy,
                enabled = !equipped && !isBusy,
                modifier = Modifier.fillMaxWidth()
            )
            if (!owned) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Price:", color = tc.gold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    GoldCoinBadge(size = 19.dp)
                    Text("${item.price} coins", color = tc.gold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (!owned && balance < item.price) {
                Text("Your balance: ${balance} coins", color = tc.textSecondary, fontSize = 12.sp)
            }
        }
    }
}

private fun isEquipped(item: CoinShopItem, activeCardBack: String, activeTableTheme: String): Boolean = when (item.kind) {
    CoinCosmeticKind.CARD_BACK -> item.key == activeCardBack
    CoinCosmeticKind.TABLE_THEME -> item.key == activeTableTheme
}
