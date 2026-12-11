package com.r2vstudios.trump.ui.screens.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r2vstudios.trump.domain.model.AvatarCatalog
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.domain.model.CoinCalculator
import com.r2vstudios.trump.domain.model.CoinCosmeticKind
import com.r2vstudios.trump.domain.model.CoinShopCatalog
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.domain.model.DailyQuestLoadState
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.StoreCatalogState
import com.r2vstudios.trump.domain.model.Rank
import com.r2vstudios.trump.domain.model.Suit
import com.r2vstudios.trump.domain.model.TableThemeOption
import com.r2vstudios.trump.domain.model.TrickSchoolLesson
import com.r2vstudios.trump.ui.components.AnimojiAvatar
import com.r2vstudios.trump.ui.components.CardBackView
import com.r2vstudios.trump.ui.components.GoldConfettiOverlay
import com.r2vstudios.trump.ui.components.GoldCoinBadge
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.components.RewardShimmerOverlay
import com.r2vstudios.trump.ui.components.RoyalGameDialog
import com.r2vstudios.trump.ui.components.TactileGameButton
import com.r2vstudios.trump.ui.components.TableSurfaceBackdrop
import com.r2vstudios.trump.ui.components.tableThemeSwatchColor
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

private val Ivory = Color(0xFFFFFBF4)
private val Cream = Color(0xFFF6F0E3)
private val Espresso = Color(0xFF2B1E14)
private val StoreHeaderEspresso = Color(0xFF231709)
private val StoreAntiqueGold = Color(0xFFD4AF37)
private val Brass = Color(0xFFC68A20)
private val BrightGold = Color(0xFFF3BA44)
private val StoreTileShape = RoundedCornerShape(14.dp)
private val StoreTileIvory = Color(0xFFFAF6EE)
private val StoreTileParchment = Color(0xFFF6EFE0)
private val StoreTileBorder = Color(0xFFD5C8B2)
private val StoreTileMuted = Color(0xFFF3E9D2)
private val StoreTileMutedText = Color(0xFF7A6348)
private val StoreTileEmerald = Color(0xFF1E7E48)
private val StorePriceGold = Color(0xFFFFE9A9)

@Composable
fun TrumpClubStoreScreen(
    stats: PlayerStats,
    displayedCoinBalance: Int,
    vibrateEnabled: Boolean,
    catalog: StoreCatalogState,
    avatarCatalog: AvatarCatalog,
    activeCardBack: String,
    activeTableTheme: String,
    activeAvatar: String?,
    dailyQuestState: DailyQuestLoadState,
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
    var showFullTablePreview by remember { mutableStateOf(false) }
    val catalogScroll = rememberScrollState()
    var showEarnInfo by remember { mutableStateOf(false) }
    var focusedItem by remember { mutableStateOf<CoinShopItem?>(null) }
    var unlockedItem by remember { mutableStateOf<CoinShopItem?>(null) }
    var busyItemId by remember { mutableStateOf<String?>(null) }
    var purchasedItems by remember { mutableStateOf(emptySet<String>()) }
    var message by remember { mutableStateOf<String?>(null) }
    val balance = stats.coins

    val items = remember(tab, storeItems) {
        storeItems.filter { it.kind == tab.kind }.sortedBy { it.price > 0 }
    }
    val previewCardBack = focusedItem?.takeIf { it.kind == CoinCosmeticKind.CARD_BACK }?.key ?: activeCardBack
    val previewTableTheme = focusedItem?.takeIf { it.kind == CoinCosmeticKind.TABLE_THEME }?.key ?: activeTableTheme
    val isPreview = previewCardBack != activeCardBack || previewTableTheme != activeTableTheme
    val previewDeckName = itemsForKind(storeItems, CoinCosmeticKind.CARD_BACK)
        .firstOrNull { it.key == previewCardBack }?.name ?: ProfileCatalog.cardBackLabelFor(previewCardBack)
    val previewTableName = itemsForKind(storeItems, CoinCosmeticKind.TABLE_THEME)
        .firstOrNull { it.key == previewTableTheme }?.name ?: TableThemeOption.fromKey(previewTableTheme).displayName

    Column(
        modifier = Modifier.fillMaxSize().background(Cream)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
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
                    Text("$displayedCoinBalance", modifier = Modifier.padding(start = 5.dp), color = Espresso, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }
        }

        Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
            StoreTabs(selected = tab, onSelect = { selected ->
                if (tab != selected) {
                    tab = selected
                    scope.launch { catalogScroll.scrollTo(0) }
                }
            })
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .verticalScroll(catalogScroll)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (tab != StoreTab.AVATARS) {
                StorePreviewStage(
                    deckStyle = previewCardBack,
                    tableTheme = previewTableTheme,
                    combinationLabel = "$previewDeckName · $previewTableName",
                    isPreview = isPreview,
                    modifier = Modifier.fillMaxWidth().height(174.dp),
                    vibrateEnabled = vibrateEnabled,
                    onExpand = { showFullTablePreview = true }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(tab.title.uppercase(), color = Espresso, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.55.sp)
                Text("${items.size} styles", color = tc.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            if (catalog.isLoading && !catalog.hasSnapshot) {
                Text("Loading store items…", color = tc.textSecondary)
            } else if (catalog.error != null) {
                Text(catalog.error, color = tc.dangerCoral)
                Text("Retry", modifier = Modifier.clickable(onClick = onRefreshCatalog), color = Brass, fontWeight = FontWeight.Bold)
            } else if (storeItems.isEmpty()) {
                Text("No store items are available right now.", color = tc.textSecondary)
                Text("Refresh", modifier = Modifier.clickable(onClick = onRefreshCatalog), color = Brass, fontWeight = FontWeight.Bold)
            }
            if (items.isEmpty() && storeItems.isNotEmpty() && catalog.error == null && !catalog.isLoading) {
                Text("No ${tab.title.lowercase()} are available right now.", color = Espresso)
            }
            EarnCoinsFooter(
                expanded = showEarnInfo,
                dailyQuestState = dailyQuestState,
                stats = stats,
                onToggle = { showEarnInfo = !showEarnInfo },
                onOpenProgress = onOpenProgress,
                onOpenLearn = onOpenLearn,
                onOpenPlay = onDismiss
            )
            val tiles: List<CoinShopItem?> = if (tab != StoreTab.AVATARS && items.isNotEmpty()) {
                items + listOf(null)
            } else items
            tiles.chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach tile@{ item ->
                        if (item == null) {
                            ComingSoonStoreTile(tab, Modifier.weight(1f))
                            return@tile
                        }
                        val owned = isOwned(item, stats, purchasedItems)
                        val equipped = item.key == when (item.kind) {
                            CoinCosmeticKind.CARD_BACK -> activeCardBack
                            CoinCosmeticKind.TABLE_THEME -> activeTableTheme
                            CoinCosmeticKind.AVATAR -> activeAvatar
                        }
                        val previewItem = {
                            message = null
                            focusedItem = item
                        }
                        StoreItemTile(
                            item = item,
                            owned = owned,
                            equipped = equipped,
                            affordable = balance >= item.price,
                            vibrateEnabled = vibrateEnabled,
                            modifier = Modifier.weight(1f),
                            onPreview = previewItem
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            message?.let { Text(it, color = tc.dangerCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(2.dp))
        }
    }

    if (showFullTablePreview) {
        Dialog(
            onDismissRequest = { showFullTablePreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Column(
                Modifier.fillMaxSize().background(StoreHeaderEspresso)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showFullTablePreview = false }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to store", tint = Ivory)
                    }
                    Text("Table preview", color = Ivory, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                StorePreviewStage(
                    deckStyle = previewCardBack,
                    tableTheme = previewTableTheme,
                    combinationLabel = "$previewDeckName · $previewTableName",
                    isPreview = isPreview,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    expanded = true
                )
            }
        }
    }

    focusedItem?.let { item ->
        val owned = isOwned(item, stats, purchasedItems)
        val equipped = item.key == when (item.kind) {
            CoinCosmeticKind.CARD_BACK -> activeCardBack
            CoinCosmeticKind.TABLE_THEME -> activeTableTheme
            CoinCosmeticKind.AVATAR -> activeAvatar
        }
        val canAfford = balance >= item.price
        RoyalGameDialog(
            title = item.name,
            eyebrow = when (item.kind) {
                CoinCosmeticKind.CARD_BACK -> "CARD BACK"
                CoinCosmeticKind.TABLE_THEME -> "TABLE FELT"
                CoinCosmeticKind.AVATAR -> "CLUB AVATAR"
            },
            headerColor = StoreHeaderEspresso,
            eyebrowColor = StoreAntiqueGold,
            titleColor = Color.White,
            onDismiss = {
                if (busyItemId == null) {
                    focusedItem = null
                    message = null
                }
            },
            dismissible = busyItemId == null
        ) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val previewHeight = when (item.kind) {
                    CoinCosmeticKind.CARD_BACK -> 230.dp
                    CoinCosmeticKind.TABLE_THEME -> 215.dp
                    CoinCosmeticKind.AVATAR -> 156.dp
                }
                Box(Modifier.fillMaxWidth().height(previewHeight).clip(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    CosmeticPreview(
                        item,
                        Modifier.fillMaxSize(),
                        featured = true,
                        animateFan = true,
                        shimmer = item.kind == CoinCosmeticKind.CARD_BACK
                    )
                }
                if (item.kind != CoinCosmeticKind.AVATAR || owned) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.kind != CoinCosmeticKind.AVATAR) {
                            RarityPill(rarityFor(item))
                        }
                        if (owned) {
                            Text(
                                text = when {
                                    equipped -> "Equipped"
                                    item.price == 0 -> "Free"
                                    else -> "Owned"
                                },
                                color = tc.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                if (item.description.isNotBlank()) {
                    Text(item.description, color = tc.textPrimary, fontSize = 13.sp, lineHeight = 18.sp)
                }
                if (item.kind == CoinCosmeticKind.AVATAR && !owned) {
                    avatarCatalog.avatars.firstOrNull {
                        it.icon == item.key && (it.minimumLevel != null || it.minimumWinStreak != null || it.googleReward)
                    }?.let {
                        Text("Also earn it: ${it.requirement}", color = tc.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
                if (!owned) {
                    StorePurchaseSummary(price = item.price, balance = balance)
                }
                message?.let { Text(it, color = tc.dangerCoral, fontSize = 12.sp, lineHeight = 16.sp) }
                when {
                    owned && equipped -> Unit
                    owned -> TactileGameButton(
                        text = "Equip", onClick = { onEquip(item); focusedItem = null }, modifier = Modifier.fillMaxWidth()
                    )
                    !canAfford -> TactileGameButton(
                        text = "Earn coins",
                        onClick = {
                            focusedItem = null
                            onOpenProgress()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    else -> TactileGameButton(
                        text = if (busyItemId == item.id) "Unlocking…" else "Unlock",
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
                        enabled = busyItemId == null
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
                    CosmeticPreview(
                        item,
                        Modifier.fillMaxSize(),
                        rarity = rarityFor(item).takeUnless { item.kind == CoinCosmeticKind.AVATAR },
                        featured = true
                    )
                    GoldConfettiOverlay(Modifier.matchParentSize())
                }
                Surface(color = Color(0xFFE2F0E3), shape = RoundedCornerShape(999.dp)) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF327449), modifier = Modifier.size(15.dp))
                        Text("UNLOCKED & EQUIPPED", color = Color(0xFF327449), fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }
                Text("${item.price} coins spent · $balance coins left", color = tc.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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

private enum class StoreTab(val title: String, val kind: CoinCosmeticKind) {
    CARD_DECKS("Card Decks", CoinCosmeticKind.CARD_BACK),
    TABLE_FELTS("Table Felts", CoinCosmeticKind.TABLE_THEME),
    AVATARS("Avatars", CoinCosmeticKind.AVATAR)
}

@Composable
private fun StoreTabs(selected: StoreTab, onSelect: (StoreTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFE9DFC9)).padding(4.dp).selectableGroup()
    ) {
        StoreTab.entries.forEach { tab ->
            val active = tab == selected
            Surface(
                color = if (active) Ivory else Color.Transparent,
                shape = RoundedCornerShape(11.dp),
                shadowElevation = if (active) 2.dp else 0.dp,
                modifier = Modifier.weight(1f).selectable(selected = active, role = Role.Tab) { onSelect(tab) }
            ) {
                Box(Modifier.heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                    Text(tab.title, color = if (active) Espresso else Espresso.copy(alpha = 0.72f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StorePreviewStage(
    deckStyle: String,
    tableTheme: String,
    combinationLabel: String,
    isPreview: Boolean,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    vibrateEnabled: Boolean = false,
    onExpand: (() -> Unit)? = null
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(110),
        label = "tablePreviewPress"
    )
    val expand: () -> Unit = {
        if (vibrateEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onExpand?.invoke()
    }
    val interactive = if (onExpand == null) Modifier else {
        Modifier.clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button,
            onClickLabel = "Open full-screen table preview",
            onClick = expand
        )
    }
    Surface(
        color = Espresso,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, Brass),
        modifier = modifier.graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        }.clip(RoundedCornerShape(20.dp)).then(interactive)
    ) {
        Column(Modifier.fillMaxSize().padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    combinationLabel, color = Ivory, fontSize = if (expanded) 14.sp else 11.sp,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                val badgeColor = if (isPreview) StoreAntiqueGold else Color(0xFFB2DBBF)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        if (isPreview) "PREVIEW" else "EQUIPPED",
                        color = badgeColor, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                if (onExpand != null) {
                    IconButton(
                        onClick = expand,
                        interactionSource = interaction,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Filled.Fullscreen, contentDescription = "Expand table preview", tint = Ivory, modifier = Modifier.size(19.dp))
                    }
                }
            }
            BoxWithConstraints(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                val tableCardWidth = minOf(maxWidth * 0.17f, maxHeight * 0.14f, 70.dp)
                Crossfade(
                    targetState = TableThemeOption.fromKey(tableTheme),
                    modifier = Modifier.matchParentSize(),
                    animationSpec = tween(260),
                    label = "storeFeltChange"
                ) { theme ->
                    TableSurfaceBackdrop(
                        theme,
                        modifier = Modifier.fillMaxSize(),
                        watermarkSize = if (expanded) 160.sp else 72.sp
                    )
                }
                Box(
                    Modifier.matchParentSize().padding(6.dp)
                        .border(1.dp, BrightGold.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                )
                if (expanded) {
                    FourSeatTablePreview(deckStyle, tableCardWidth, Modifier.matchParentSize())
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((-19).dp)
                    ) {
                        PlayingCardView(
                            card = Card.ACE_OF_SPADES, width = 53.dp, height = 75.dp, isPlayable = true,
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

@Composable
private fun FourSeatTablePreview(style: String, cardWidth: Dp, modifier: Modifier = Modifier) {
    val cardHeight = cardWidth * 1.42f
    val seatInset = cardWidth * 0.38f
    Box(modifier, contentAlignment = Alignment.Center) {
        PreviewHand(style, cardWidth, Modifier.align(Alignment.TopCenter).padding(top = seatInset))
        PreviewHand(style, cardWidth, Modifier.align(Alignment.BottomCenter).padding(bottom = seatInset))
        PreviewHand(
            style, cardWidth,
            Modifier.align(Alignment.CenterStart).graphicsLayer {
                rotationZ = 90f
                translationX = seatInset.toPx()
            }
        )
        PreviewHand(
            style, cardWidth,
            Modifier.align(Alignment.CenterEnd).graphicsLayer {
                rotationZ = -90f
                translationX = -seatInset.toPx()
            }
        )
        Box(contentAlignment = Alignment.Center) {
            listOf(
                Triple(Card(Suit.SPADES, Rank.ACE), Offset(0f, -0.6f), -10f),
                Triple(Card(Suit.HEARTS, Rank.KING), Offset(0.65f, 0f), 10f),
                Triple(Card(Suit.CLUBS, Rank.QUEEN), Offset(0f, 0.6f), -8f),
                Triple(Card(Suit.DIAMONDS, Rank.JACK), Offset(-0.65f, 0f), 8f)
            ).forEach { (card, position, rotation) ->
                PlayingCardView(
                    card = card,
                    width = cardWidth,
                    height = cardHeight,
                    showCourtCardMedallion = false,
                    modifier = Modifier.graphicsLayer {
                        rotationZ = rotation
                        translationX = (cardWidth * position.x).toPx()
                        translationY = (cardHeight * position.y).toPx()
                    }
                )
            }
        }
    }
}

@Composable
private fun PreviewHand(style: String, cardWidth: Dp, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(cardWidth * -0.55f)) {
        repeat(3) { CardBackView(width = cardWidth, height = cardWidth * 1.42f, style = style) }
    }
}

@Composable
private fun StoreItemTile(
    item: CoinShopItem,
    owned: Boolean,
    equipped: Boolean,
    affordable: Boolean,
    vibrateEnabled: Boolean,
    modifier: Modifier,
    onPreview: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(110),
        label = "storeTilePress"
    )
    val haptics = LocalHapticFeedback.current
    val locked = !owned && !equipped
    StoreTileLayout(
        title = item.name,
        surfaceColor = if (equipped) StoreTileParchment else StoreTileIvory,
        border = if (equipped) BorderStroke(2.dp, StoreAntiqueGold) else BorderStroke(1.dp, StoreTileBorder),
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }.clip(StoreTileShape).clickable(
            interactionSource = interaction,
            indication = null,
            role = Role.Button
        ) {
            if (vibrateEnabled) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onPreview()
        },
        artwork = {
            CosmeticPreview(item, modifier = Modifier.matchParentSize())
            if (equipped || locked) {
                Surface(
                    color = if (equipped) StoreTileEmerald else StoreTileMuted,
                    border = BorderStroke(1.dp, if (equipped) Color.White else StoreTileBorder),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(18.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (equipped) Icons.Filled.Check else Icons.Filled.Lock,
                            contentDescription = if (locked) "Locked" else null,
                            tint = if (equipped) Color.White else StoreTileMutedText,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        },
        showSubtitle = item.kind != CoinCosmeticKind.AVATAR,
        subtitle = { RarityPill(rarityFor(item)) },
        footer = {
            Box(Modifier.weight(1f)) {
                if (locked) {
                    Surface(
                        color = if (affordable) StorePriceGold else StoreTileMuted,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (affordable) StoreAntiqueGold else StoreTileBorder)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GoldCoinBadge(size = 16.dp)
                            Text(
                                "${item.price} coins",
                                color = if (affordable) StoreHeaderEspresso else StoreTileMutedText,
                                fontSize = 13.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                } else {
                    Text(
                        when {
                            equipped -> "Equipped"
                            item.price == 0 -> "Free"
                            else -> "Owned"
                        },
                        color = if (equipped) StoreTileEmerald else StoreHeaderEspresso,
                        fontSize = 11.sp,
                        fontWeight = if (equipped) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = if (locked && !affordable) StoreTileMutedText else Brass,
                modifier = Modifier.size(13.dp)
            )
        }
    )
}

@Composable
private fun StoreTileLayout(
    title: String,
    surfaceColor: Color,
    border: BorderStroke,
    modifier: Modifier = Modifier,
    artwork: @Composable BoxScope.() -> Unit,
    showSubtitle: Boolean = true,
    subtitle: @Composable () -> Unit,
    footer: @Composable RowScope.() -> Unit
) {
    Column(modifier.clip(StoreTileShape).background(surfaceColor).border(border, StoreTileShape)) {
        Box(Modifier.fillMaxWidth().height(108.dp), contentAlignment = Alignment.Center, content = artwork)
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = if (showSubtitle) 8.dp else 6.dp)) {
            Text(
                title,
                color = StoreHeaderEspresso,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                minLines = if (showSubtitle) 2 else 1,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (showSubtitle) {
                Box(Modifier.heightIn(min = 22.dp), contentAlignment = Alignment.CenterStart) {
                    subtitle()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = if (showSubtitle) 5.dp else 2.dp).heightIn(min = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                content = footer
            )
        }
    }
}

@Composable
private fun StorePurchaseSummary(price: Int, balance: Int) {
    val tc = TrumpTheme.colors
    val affordable = balance >= price
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tc.surfaceElevated,
        border = BorderStroke(1.dp, tc.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GoldCoinBadge(size = 22.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text("$price coins", color = tc.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (affordable) "$balance available · ${balance - price} after purchase"
                    else "$balance available · ${price - balance} more needed",
                    color = tc.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun ComingSoonStoreTile(tab: StoreTab, modifier: Modifier = Modifier) {
    StoreTileLayout(
        title = "Coming soon",
        surfaceColor = StoreTileIvory,
        border = BorderStroke(1.dp, StoreTileBorder),
        modifier = modifier,
        artwork = {
            Box(Modifier.matchParentSize().background(Cream), contentAlignment = Alignment.Center) {
                Icon(
                    if (tab == StoreTab.CARD_DECKS) Icons.Filled.Style else Icons.Filled.TableRestaurant,
                    contentDescription = null,
                    tint = StoreTileMutedText,
                    modifier = Modifier.size(48.dp).alpha(0.45f)
                )
            }
        },
        subtitle = {
            Text(
                if (tab == StoreTab.CARD_DECKS) "More card decks" else "More styles",
                color = StoreTileMutedText,
                fontSize = 10.sp,
                lineHeight = 12.sp
            )
        },
        footer = {
            Text(
                "STAY TUNED", color = Color(0xFF9A6B1E), fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp
            )
        }
    )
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
                        isPlayable = true, showCourtCardMedallion = false, modifier = Modifier.graphicsLayer { rotationZ = 10f }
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
        } else if (item.kind == CoinCosmeticKind.AVATAR) {
            AnimojiAvatar(
                icon = item.key,
                animate = featured,
                inactiveOpacity = 1f,
                modifier = Modifier.size(if (featured) 120.dp else 72.dp).clip(CircleShape)
            )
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
                        PlayingCardView(card = Card(Suit.CLUBS, Rank.QUEEN), width = 44.dp, height = 66.dp,
                            isPlayable = true, showCourtCardMedallion = false, modifier = Modifier.graphicsLayer { rotationZ = 9f })
                    }
                }
            }
        }
        rarity?.let { RarityPill(it, Modifier.align(Alignment.TopStart).padding(5.dp)) }

    }
}

@Composable
private fun RarityPill(rarity: Rarity, modifier: Modifier = Modifier) {
    val isClassic = rarity == Rarity.CLUB_CLASSIC
    val tagSurface = when (rarity) {
        Rarity.CLUB_CLASSIC -> Color(0xFFF3E9D2)
        Rarity.ROYAL_EDITION -> Color(0xFF6B2634)
        Rarity.GRANDMASTER -> Color(0xFF35445A)
    }
    val ink = if (isClassic) Color(0xFF634819) else BrightGold
    val emblem = when (rarity) {
        Rarity.CLUB_CLASSIC -> "♠"
        Rarity.ROYAL_EDITION -> "✦"
        Rarity.GRANDMASTER -> "♛"
    }
    Surface(
        color = tagSurface,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (isClassic) Color(0xFFC3A36B) else BrightGold),
        modifier = modifier
    ) {
        Row(
            Modifier.heightIn(min = 22.dp).padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(emblem, color = if (isClassic) Color(0xFF9A6B1E) else ink, fontSize = 10.sp, lineHeight = 12.sp)
            Text(rarity.label, color = ink, fontSize = 9.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.25.sp)
        }
    }
}

@Composable
private fun EarnCoinsFooter(
    expanded: Boolean,
    dailyQuestState: DailyQuestLoadState,
    stats: PlayerStats,
    onToggle: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenLearn: () -> Unit,
    onOpenPlay: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(15.dp), color = Ivory, border = BorderStroke(1.dp, Color(0xFFD5C8B4)),
        modifier = Modifier.fillMaxWidth().animateContentSize(animationSpec = tween(200))
    ) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(onClick = onToggle),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("How to earn coins", color = Espresso, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                StoreExpandIcon(expanded)
            }
            if (expanded) {
                var today by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
                LaunchedEffect(Unit) {
                    while (true) {
                        today = LocalDate.now().toEpochDay()
                        delay(60_000L)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    when (dailyQuestState) {
                        is DailyQuestLoadState.Available -> {
                            val quest = dailyQuestState.quest
                            val claimed = stats.dailyCoinQuestEpochDay == today
                            EarnRule(
                                label = quest.title,
                                detail = if (claimed) "Completed today" else quest.description,
                                reward = if (claimed) "Claimed" else "+${quest.rewardCoins} coins",
                                destination = "Progress",
                                onClick = onOpenProgress
                            )
                        }
                        DailyQuestLoadState.Loading -> EarnRule("Daily quest", "Loading…")
                        DailyQuestLoadState.Unavailable -> EarnRule("Daily quest", "Unavailable right now")
                    }
                    EarnRule(
                        label = "Matches & wins",
                        detail = "+${CoinCalculator.MATCH_WIN_BONUS} for a win · +${CoinCalculator.EXACT_BID} per exact bid (max ${CoinCalculator.MAX_EXACT_BID_BONUS} bids)",
                        reward = "+${CoinCalculator.MATCH_COMPLETION} coins",
                        destination = "Play",
                        onClick = onOpenPlay
                    )
                    val lessons = TrickSchoolLesson.entries
                    val completed = lessons.count { it.id in stats.completedLessons }
                    val remaining = lessons.size - completed
                    EarnRule(
                        label = "Trick School",
                        detail = "$completed/${lessons.size} lessons completed · ${CoinCalculator.LESSON_COMPLETION} coins each",
                        reward = if (remaining == 0) "Claimed" else "+${remaining * CoinCalculator.LESSON_COMPLETION} left",
                        destination = "Learn",
                        onClick = onOpenLearn
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreExpandIcon(expanded: Boolean) {
    val verticalScale by animateFloatAsState(
        targetValue = if (expanded) 0f else 1f,
        animationSpec = tween(200),
        label = "storeEarnExpand"
    )
    Canvas(Modifier.size(16.dp)) {
        val half = size.width * 0.33f
        val stroke = 1.5.dp.toPx()
        drawLine(Brass, Offset(center.x - half, center.y), Offset(center.x + half, center.y), stroke, StrokeCap.Round)
        if (verticalScale > 0f) {
            val arm = half * verticalScale
            drawLine(Brass, Offset(center.x, center.y - arm), Offset(center.x, center.y + arm), stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun EarnRule(
    label: String,
    detail: String,
    reward: String? = null,
    destination: String? = null,
    onClick: () -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .then(if (destination != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 5.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = Espresso, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = Espresso.copy(alpha = 0.72f), fontSize = 10.sp, lineHeight = 13.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            reward?.let { Text(it, color = Espresso, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            if (destination != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(destination, color = Espresso.copy(alpha = 0.72f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Brass, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

private fun itemsForKind(items: List<CoinShopItem>, kind: CoinCosmeticKind) = items.filter { it.kind == kind }

private fun isOwned(item: CoinShopItem, stats: PlayerStats, purchasedItems: Set<String>) =
    item.price == 0 || CoinShopCatalog.isOwned(item, stats) || item.id in purchasedItems
