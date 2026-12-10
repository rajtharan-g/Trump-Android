package com.r2vstudios.trump.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.CoinCosmeticKind
import com.r2vstudios.trump.domain.model.CoinShopCatalog
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.StoreCatalogState
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.domain.model.TableThemeOption
import com.r2vstudios.trump.ui.components.CardBackView
import com.r2vstudios.trump.ui.components.GoldConfettiOverlay
import com.r2vstudios.trump.ui.components.GoldCoinBadge
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.RewardShimmerOverlay
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.tableThemeSwatchColor
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val Ivory = Color(0xFFFFFBF4)
private val Cream = Color(0xFFF6F0E3)
private val Espresso = Color(0xFF2B1E14)
private val Brass = Color(0xFFC68A20)
private val BrightGold = Color(0xFFF3BA44)

@Composable
fun TrumpClubStoreScreen(
    stats: PlayerStats,
    catalog: StoreCatalogState,
    activeCardBack: String,
    activeTableTheme: String,
    onRefreshCatalog: () -> Unit,
    onEquip: (CoinShopItem) -> Unit,
    onDismiss: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenLearn: () -> Unit,
    onPurchase: suspend (CoinShopItem) -> Boolean
) {
    val tc = TrumpTheme.colors
    val storeItems = catalog.items
    val scope = rememberCoroutineScope()
    var tab by remember { mutableStateOf(StoreTab.CARD_DECKS) }
    var previewCardBack by remember(activeCardBack) { mutableStateOf(activeCardBack) }
    var previewTableTheme by remember(activeTableTheme) { mutableStateOf(activeTableTheme) }
    var showEarnInfo by remember { mutableStateOf(false) }
    var focusedItem by remember { mutableStateOf<CoinShopItem?>(null) }
    var unlockedItem by remember { mutableStateOf<CoinShopItem?>(null) }
    var busyItemId by remember { mutableStateOf<String?>(null) }
    var purchasedItems by remember { mutableStateOf(emptySet<String>()) }
    var message by remember { mutableStateOf<String?>(null) }
    val balance = (stats.coins - purchasedItems.sumOf { id ->
        val item = storeItems.firstOrNull { it.id == id }
        if (item != null && !CoinShopCatalog.isOwned(item, stats)) item.price else 0
    }).coerceAtLeast(0)
    val animatedBalance by animateIntAsState(balance, animationSpec = tween(360), label = "storeCoinCount")

    val items = remember(tab, storeItems) {
        storeItems.filter {
            if (tab == StoreTab.CARD_DECKS) it.kind == CoinCosmeticKind.CARD_BACK
            else it.kind == CoinCosmeticKind.TABLE_THEME
        }.sortedBy { it.price > 0 }
    }
    val previewDeckName = itemsForKind(storeItems, CoinCosmeticKind.CARD_BACK)
        .firstOrNull { it.key == previewCardBack }?.name ?: "${previewCardBack.lowercase().replaceFirstChar { it.uppercase() }} Deck"
    val previewTableName = itemsForKind(storeItems, CoinCosmeticKind.TABLE_THEME)
        .firstOrNull { it.key == previewTableTheme }?.name ?: "${TableThemeOption.fromKey(previewTableTheme).displayName} Table"

    Column(
        modifier = Modifier.fillMaxSize().background(Cream)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 18.dp, top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Espresso)
            }
            Column(Modifier.weight(1f)) {
                Text("TRUMP CLUB STORE", color = Espresso, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 0.45.sp)
                Text("Your coins. Your style.", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Surface(shape = RoundedCornerShape(999.dp), color = Ivory, border = BorderStroke(1.5.dp, Brass)) {
                Row(Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    GoldCoinBadge(size = 25.dp)
                    Text("$animatedBalance", modifier = Modifier.padding(start = 5.dp), color = Espresso, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StoreTabs(selected = tab, onSelect = { tab = it })
            StorePreviewStage(
                deckStyle = previewCardBack,
                tableTheme = previewTableTheme,
                combinationLabel = "$previewDeckName · $previewTableName"
            )
        }

        val tabTitle = if (tab == StoreTab.CARD_DECKS) "CARD DECKS" else "TABLE FELTS"
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tabTitle, color = Espresso, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.55.sp)
            Spacer(Modifier.weight(1f))
            Text("${items.size} styles", color = tc.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (catalog.isLoading && !catalog.hasSnapshot) {
                Text("Loading store items…", color = tc.textSecondary)
            } else if (catalog.error != null) {
                Text(catalog.error, color = tc.dangerCoral)
                Text("Retry", modifier = Modifier.clickable(onClick = onRefreshCatalog), color = Brass, fontWeight = FontWeight.Bold)
            } else if (storeItems.isEmpty()) {
                Text("No store items are available right now.", color = tc.textSecondary)
                Text("Refresh", modifier = Modifier.clickable(onClick = onRefreshCatalog), color = Brass, fontWeight = FontWeight.Bold)
            }
            items.chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { item ->
                        val owned = isOwned(item, stats, purchasedItems)
                        val equipped = if (item.kind == CoinCosmeticKind.CARD_BACK) item.key == activeCardBack else item.key == activeTableTheme
                        val previewItem = {
                            if (item.kind == CoinCosmeticKind.CARD_BACK) previewCardBack = item.key
                            else previewTableTheme = item.key
                            focusedItem = item
                        }
                        val itemTap = if (!owned && balance < item.price) onOpenProgress else previewItem
                        StoreItemTile(
                            item = item,
                            owned = owned,
                            equipped = equipped,
                            affordable = balance >= item.price,
                            modifier = Modifier.weight(1f),
                            onPreview = itemTap,
                            onBuy = itemTap
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            message?.let { Text(it, color = tc.dangerCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            EarnCoinsFooter(
                expanded = showEarnInfo,
                onToggle = { showEarnInfo = !showEarnInfo },
                onOpenProgress = onOpenProgress,
                onOpenLearn = onOpenLearn
            )
            Spacer(Modifier.height(2.dp))
        }
    }

    focusedItem?.let { item ->
        val owned = isOwned(item, stats, purchasedItems)
        val equipped = if (item.kind == CoinCosmeticKind.CARD_BACK) item.key == activeCardBack else item.key == activeTableTheme
        val canAfford = balance >= item.price
        RoyalGameDialog(
            title = item.name,
            onDismiss = { if (busyItemId == null) focusedItem = null },
            dismissible = busyItemId == null
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                    CosmeticPreview(
                        item,
                        Modifier.fillMaxSize(),
                        featured = true,
                        animateFan = true,
                        shimmer = item.kind == CoinCosmeticKind.CARD_BACK
                    )
                }
                when {
                    owned && equipped -> Surface(color = Color(0xFFE2F0E3), shape = CircleShape, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Check, contentDescription = "Equipped", tint = Color(0xFF327449), modifier = Modifier.size(29.dp))
                        }
                    }
                    owned -> TactileGameButton(
                        text = "Equip", onClick = { onEquip(item); focusedItem = null }, modifier = Modifier.fillMaxWidth()
                    )
                    else -> TactileGameButton(
                        text = item.price.toString(),
                        onClick = {
                            if (canAfford && busyItemId == null) {
                                scope.launch {
                                    busyItemId = item.id
                                    message = null
                                    try {
                                        if (onPurchase(item)) {
                                            purchasedItems = purchasedItems + item.id
                                            onEquip(item)
                                            focusedItem = null
                                            unlockedItem = item
                                        } else message = "Purchase unavailable or item price changed. Refresh the store and try again."
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        message = "Purchase unavailable. Check your connection and try again."
                                    } finally {
                                        busyItemId = null
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 18.sp,
                        maxLines = 1,
                        leadingContent = { GoldCoinBadge(size = 26.dp) },
                        enabled = canAfford && busyItemId == null
                    )
                }
            }
        }
    }

    unlockedItem?.let { item ->
        RoyalGameDialog(
            title = "UNLOCKED!",
            subtitle = "${item.name} is equipped",
            onDismiss = { unlockedItem = null }
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.fillMaxWidth().height(172.dp).clip(RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
                    CosmeticPreview(item, Modifier.fillMaxSize(), rarity = rarityFor(item), featured = true)
                    GoldConfettiOverlay(Modifier.matchParentSize())
                }
                Surface(color = Color(0xFFE2F0E3), shape = RoundedCornerShape(999.dp)) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF327449), modifier = Modifier.size(15.dp))
                        Text("UNLOCKED & EQUIPPED", color = Color(0xFF327449), fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }
                Text("${item.price} coins spent · $animatedBalance coins left", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                TactileGameButton(
                    text = "Continue Shopping",
                    onClick = { unlockedItem = null },
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 13.sp,
                    maxLines = 1
                )
            }
        }
    }
}

private enum class StoreTab(val title: String) {
    CARD_DECKS("Card Decks"), TABLE_FELTS("Table Felts")
}

@Composable
private fun StoreTabs(selected: StoreTab, onSelect: (StoreTab) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFE9DFC9)).padding(4.dp)) {
        StoreTab.entries.forEach { tab ->
            val active = tab == selected
            Surface(
                color = if (active) Ivory else Color.Transparent,
                shape = RoundedCornerShape(11.dp),
                shadowElevation = if (active) 2.dp else 0.dp,
                modifier = Modifier.weight(1f).clickable { onSelect(tab) }
            ) {
                Box(Modifier.height(40.dp), contentAlignment = Alignment.Center) {
                    Text(tab.title, color = if (active) Espresso else Espresso.copy(alpha = 0.72f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StorePreviewStage(deckStyle: String, tableTheme: String, combinationLabel: String) {
    val tableColor by animateColorAsState(
        targetValue = tableThemeSwatchColor(TableThemeOption.fromKey(tableTheme)),
        animationSpec = tween(260),
        label = "storeFeltChange"
    )
    val cardLift = remember { Animatable(0f) }
    LaunchedEffect(deckStyle, tableTheme) {
        cardLift.snapTo(9f)
        cardLift.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 620f))
    }
    Surface(
        color = Espresso,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, Brass),
        modifier = Modifier.fillMaxWidth().height(174.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(combinationLabel, color = Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(13.dp))
                    .background(tableColor),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(11.dp),
                    border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxSize().padding(6.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("♠", color = BrightGold.copy(alpha = 0.28f), fontSize = 72.sp, fontWeight = FontWeight.Black)
                        Box(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text("♠", Modifier.align(Alignment.TopStart), color = BrightGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            Text("♠", Modifier.align(Alignment.TopEnd), color = BrightGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            Text("♠", Modifier.align(Alignment.BottomStart), color = BrightGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            Text("♠", Modifier.align(Alignment.BottomEnd), color = BrightGold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        }
                        Row(
                            modifier = Modifier.graphicsLayer { translationY = cardLift.value },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((-20).dp)
                        ) {
                            PlayingCardView(
                                card = Card.ACE_OF_SPADES,
                                width = 53.dp,
                                height = 75.dp,
                                isPlayable = true,
                                modifier = Modifier.graphicsLayer { rotationZ = -8f }
                            )
                            Crossfade(targetState = deckStyle, animationSpec = tween(220), label = "storeDeckBack") { style ->
                                CardBackView(width = 53.dp, height = 75.dp, style = style, modifier = Modifier.graphicsLayer { rotationZ = 8f })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreItemTile(
    item: CoinShopItem,
    owned: Boolean,
    equipped: Boolean,
    affordable: Boolean,
    modifier: Modifier,
    onPreview: () -> Unit,
    onBuy: () -> Unit
) {
    Column(
        modifier.height(178.dp).clickable(onClick = onPreview),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
            Box(Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(6.dp)).background(Cream)) {
                CosmeticPreview(item, Modifier.fillMaxSize().padding(top = 22.dp), equipped = equipped)
                if (item.kind == CoinCosmeticKind.TABLE_THEME) {
                    Surface(
                        color = Espresso.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, Brass.copy(alpha = 0.9f)),
                        modifier = Modifier.align(Alignment.Center).offset(y = (-17).dp)
                    ) {
                        Text(
                            item.name,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            color = Ivory,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Clip,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    Text(
                        item.name,
                        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                        color = Espresso,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        minLines = 1,
                        maxLines = 2,
                        overflow = TextOverflow.Clip,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            when {
                equipped || owned -> Spacer(Modifier.height(34.dp))
                else -> StoreAction("${item.price}", price = item.price, onClick = onBuy)
            }
    }
}

private enum class Rarity(val label: String) {
    CLUB_CLASSIC("CLUB CLASSIC"), ROYAL_EDITION("ROYAL EDITION"), GRANDMASTER("GRANDMASTER")
}

private fun rarityFor(item: CoinShopItem): Rarity =
    Rarity.entries.firstOrNull { it.name == item.rarity } ?: Rarity.CLUB_CLASSIC

@Composable
private fun CosmeticPreview(
    item: CoinShopItem,
    modifier: Modifier,
    rarity: Rarity? = null,
    isPreviewed: Boolean = false,
    equipped: Boolean = false,
    featured: Boolean = false,
    animateFan: Boolean = false,
    shimmer: Boolean = false
) {
    val fanProgress = remember(item.id, animateFan) { Animatable(if (animateFan) 0f else 1f) }
    val idleMotion = if (animateFan) {
        rememberInfiniteTransition(label = "focusedCardIdle").animateFloat(
            initialValue = -1.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "focusedCardFloat"
        )
    } else remember { mutableStateOf(0f) }
    LaunchedEffect(item.id, animateFan) {
        if (animateFan) {
            fanProgress.snapTo(0f)
            fanProgress.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 520f))
        }
    }
    Box(modifier.clip(RectangleShape).background(Cream), contentAlignment = Alignment.Center) {
        if (item.kind == CoinCosmeticKind.CARD_BACK) {
            val cardWidth = if (featured) 66.dp else 54.dp
            val cardHeight = if (featured) 98.dp else 80.dp
            val spread = fanProgress.value
            if (featured) {
                Box(Modifier.width(220.dp).height(158.dp).align(Alignment.TopCenter).padding(top = 6.dp), contentAlignment = Alignment.Center) {
                    repeat(7) { index ->
                        val offset = index - 3
                        CardBackView(
                            width = cardWidth,
                            height = cardHeight,
                            style = item.key,
                            modifier = Modifier.align(Alignment.Center).graphicsLayer {
                                rotationZ = offset * 8f * spread + idleMotion.value * 0.35f
                                translationX = offset * 23.dp.toPx() * spread
                                translationY = kotlin.math.abs(offset) * 3.dp.toPx() - idleMotion.value.dp.toPx()
                            }
                        )
                    }
                    if (shimmer) {
                        RewardShimmerOverlay(
                            enabled = true,
                            modifier = Modifier.align(Alignment.Center).width(205.dp).height(110.dp),
                            shape = RectangleShape,
                            repeat = true,
                            durationMillis = 2_100,
                            bandWidthFraction = 0.12f,
                            highlightAlpha = 0.22f
                        )
                    }
                }
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp)
                        .graphicsLayer { translationY = (1f - spread) * 28.dp.toPx() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((-15).dp)
                ) {
                    PlayingCardView(
                        card = Card(Suit.SPADES, Rank.ACE), width = 48.dp, height = 72.dp,
                        isPlayable = true, modifier = Modifier.graphicsLayer { rotationZ = -10f }
                    )
                    PlayingCardView(
                        card = Card(Suit.HEARTS, Rank.KING), width = 48.dp, height = 72.dp,
                        isPlayable = true, modifier = Modifier.graphicsLayer { rotationZ = 0f }
                    )
                    PlayingCardView(
                        card = Card(Suit.CLUBS, Rank.QUEEN), width = 48.dp, height = 72.dp,
                        isPlayable = true, modifier = Modifier.graphicsLayer { rotationZ = 10f }
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((-22).dp)
                ) {
                    CardBackView(width = cardWidth, height = cardHeight, style = item.key, modifier = Modifier.graphicsLayer { rotationZ = -8f })
                    CardBackView(width = cardWidth, height = cardHeight, style = item.key, modifier = Modifier.graphicsLayer { rotationZ = 8f })
                }
            }
        } else {
            val color = tableThemeSwatchColor(TableThemeOption.fromKey(item.key))
            Surface(
                color = Color(0xFF72502B),
                shape = RectangleShape,
                border = BorderStroke(2.dp, Brass),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth(if (featured) 0.92f else 0.84f)
                    .height(if (featured) 210.dp else 96.dp).padding(3.dp)
            ) {
                Box(
                    Modifier.fillMaxSize().padding(4.dp).clip(RoundedCornerShape(6.dp)).background(color),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.76f)),
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("♠", color = BrightGold.copy(alpha = 0.20f), fontSize = 56.sp, fontWeight = FontWeight.Black)
                            Box(Modifier.fillMaxSize().padding(3.dp)) {
                                Text("♠", Modifier.align(Alignment.TopStart), color = BrightGold, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Text("♠", Modifier.align(Alignment.TopEnd), color = BrightGold, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Text("♠", Modifier.align(Alignment.BottomStart), color = BrightGold, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                Text("♠", Modifier.align(Alignment.BottomEnd), color = BrightGold, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
                if (featured) {
                    Row(
                        Modifier.align(Alignment.Center).graphicsLayer { translationY = (1f - fanProgress.value) * 22.dp.toPx() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((-13).dp)
                    ) {
                        PlayingCardView(card = Card(Suit.SPADES, Rank.ACE), width = 44.dp, height = 66.dp, isPlayable = true, modifier = Modifier.graphicsLayer { rotationZ = -9f })
                        PlayingCardView(card = Card(Suit.HEARTS, Rank.KING), width = 44.dp, height = 66.dp, isPlayable = true)
                        PlayingCardView(card = Card(Suit.CLUBS, Rank.QUEEN), width = 44.dp, height = 66.dp, isPlayable = true, modifier = Modifier.graphicsLayer { rotationZ = 9f })
                    }
                }
            }
        }
        rarity?.let { RarityPill(it, Modifier.align(Alignment.TopStart).padding(5.dp)) }
        if (equipped) {
            Surface(
                color = Color(0xFF36A852),
                shape = CircleShape,
                border = BorderStroke(2.dp, Color.White),
                shadowElevation = 5.dp,
                modifier = Modifier.align(Alignment.Center).size(if (featured) 48.dp else 40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = "Equipped", tint = Color.White, modifier = Modifier.size(if (featured) 31.dp else 26.dp))
                }
            }
        }
        if (isPreviewed) {
            Surface(color = Espresso.copy(alpha = 0.88f), shape = RoundedCornerShape(999.dp), modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp)) {
                Text("PREVIEW", color = BrightGold, fontSize = 8.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun RarityPill(rarity: Rarity, modifier: Modifier = Modifier) {
    val tagSurface = when (rarity) {
        Rarity.CLUB_CLASSIC -> Color(0xFF174735)
        Rarity.ROYAL_EDITION -> Color(0xFF6B2634)
        Rarity.GRANDMASTER -> Color(0xFF35445A)
    }
    Surface(
        color = tagSurface,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(if (rarity == Rarity.GRANDMASTER) 1.5.dp else 1.2.dp, BrightGold),
        shadowElevation = if (rarity == Rarity.CLUB_CLASSIC) 3.dp else 2.dp,
        modifier = modifier
    ) {
        Row(Modifier.padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(if (rarity == Rarity.ROYAL_EDITION) "✦" else "♛", color = BrightGold, fontSize = 10.sp, fontWeight = FontWeight.Black)
            Text(rarity.label, color = BrightGold, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 0.4.sp)
        }
    }
}

@Composable
private fun StoreAction(text: String, price: Int, onClick: () -> Unit) {
    Surface(
        color = Color(0xFF198D2C),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            GoldCoinBadge(size = 19.dp)
            Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(start = 4.dp))
        }
    }
}

@Composable
private fun EarnCoinsFooter(expanded: Boolean, onToggle: () -> Unit, onOpenProgress: () -> Unit, onOpenLearn: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(15.dp), color = Ivory, border = BorderStroke(1.dp, Color(0xFFD5C8B4)),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle)
    ) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("How to earn coins", color = Espresso, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text(if (expanded) "−" else "+", color = Brass, fontSize = 19.sp, fontWeight = FontWeight.Black)
            }
            AnimatedVisibility(expanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    EarnRule("Complete a Daily Quest", "+10", "Progress", onOpenProgress)
                    EarnRule("Win matches and land exact bids", "Earn coins", "Progress", onOpenProgress)
                    EarnRule("Complete Trick School milestones", "+10", "Learn", onOpenLearn)
                }
            }
        }
    }
}

@Composable
private fun EarnRule(label: String, reward: String, destination: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 5.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Espresso, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Text(reward, color = Brass, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(destination, color = Espresso.copy(alpha = 0.72f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Open $destination", tint = Brass, modifier = Modifier.size(13.dp))
    }
}

private fun itemsForKind(items: List<CoinShopItem>, kind: CoinCosmeticKind) = items.filter { it.kind == kind }

private fun isOwned(item: CoinShopItem, stats: PlayerStats, purchasedItems: Set<String>) =
    item.price == 0 || CoinShopCatalog.isOwned(item, stats) || item.id in purchasedItems
