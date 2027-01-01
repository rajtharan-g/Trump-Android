package com.r2vstudios.trump.ui.screens.game

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.r2vstudios.trump.domain.model.Card
import com.r2vstudios.trump.ui.components.PlayingCardView
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.delay

/** How long a finished trick stays readable before the cards move to the winner. */
private const val TRICK_HOLD_MS = 640L
private const val TRICK_GATHER_MS = 150
private const val TRICK_TRAVEL_MS = 300

/** Remembers where the seats, the deck and the hand cards sit, so cards can fly between them. */
internal class TableMotion {
    private var table: LayoutCoordinates? = null
    private val seats = mutableStateMapOf<String, Offset>()
    private val handCards = mutableMapOf<Card, Offset>()
    var deck by mutableStateOf<Offset?>(null)
        private set

    fun seat(playerId: String): Offset? = seats[playerId]
    fun handCard(card: Card): Offset? = handCards[card]

    fun centerOf(coordinates: LayoutCoordinates): Offset? {
        val root = table?.takeIf { it.isAttached } ?: return null
        if (!coordinates.isAttached) return null
        return root.localPositionOf(coordinates, Offset(coordinates.size.width / 2f, coordinates.size.height / 2f))
    }

    fun tableModifier() = Modifier.onGloballyPositioned { table = it }
    fun seatModifier(playerId: String) = Modifier.onGloballyPositioned { place ->
        centerOf(place)?.let { seats[playerId] = it }
    }
    fun deckModifier() = Modifier.onGloballyPositioned { place -> centerOf(place)?.let { deck = it } }
    fun placeHandCard(card: Card, center: Offset) {
        handCards[card] = center
    }
}

/** Progress of a finished trick: the cards gather, then travel to the winner's seat. */
internal class TrickCollection {
    val gather = Animatable(0f)
    val travel = Animatable(0f)
}

@Composable
internal fun rememberTrickCollection(trickKey: String, winnerId: String?): TrickCollection {
    val collection = remember(trickKey) { TrickCollection() }
    LaunchedEffect(collection, winnerId) {
        if (winnerId == null) return@LaunchedEffect
        delay(TRICK_HOLD_MS)
        collection.gather.animateTo(1f, tween(TRICK_GATHER_MS))
        collection.travel.animateTo(1f, tween(TRICK_TRAVEL_MS, easing = FastOutSlowInEasing))
    }
    return collection
}

/** One player's card in the middle. It flies in from the hand or seat it was played from. */
@Composable
internal fun BoxScope.ArenaCard(
    card: Card?,
    playerId: String,
    fromHand: Boolean,
    slot: DpOffset,
    rotation: Float,
    width: Dp,
    height: Dp,
    winnerId: String?,
    motion: TableMotion,
    collection: TrickCollection
) {
    if (card == null) return
    key(card) {
        val handPlace = remember { if (fromHand) motion.handCard(card) else null }
        val origin = handPlace ?: motion.seat(playerId)
        var home by remember { mutableStateOf<Offset?>(null) }
        val flight = remember { Animatable(0f) }
        LaunchedEffect(Unit) { flight.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 420f)) }
        val isWinner = winnerId == playerId

        Box(
            Modifier
                .align(Alignment.Center)
                .zIndex(if (isWinner) 1f else 0f)
                .offset(slot.x, slot.y)
                .onGloballyPositioned { place -> motion.centerOf(place)?.let { home = it } }
                .graphicsLayer {
                    val rest = home
                    if (rest == null) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    val flown = flight.value
                    val start = (origin ?: rest) - rest
                    // Playable cards sit slightly raised in the hand, so start from there.
                    val startY = if (handPlace != null) start.y - 8.dp.toPx() else start.y
                    val gathered = collection.gather.value
                    val travelled = collection.travel.value
                    val slotX = slot.x.toPx()
                    val slotY = slot.y.toPx()
                    val pile = Offset(rest.x - slotX, rest.y - slotY)
                    val target = winnerId?.let(motion::seat) ?: pile
                    translationX = start.x * (1f - flown) - slotX * gathered * 0.9f + (target.x - pile.x) * travelled
                    translationY = startY * (1f - flown) - slotY * gathered * 0.9f + (target.y - pile.y) * travelled
                    val size = lerp(if (handPlace != null) 1.05f else 0.45f, 1f, flown) * lerp(1f, 0.38f, travelled)
                    scaleX = size
                    scaleY = size
                    rotationZ = rotation * flown
                    val shown = if (handPlace != null) 1f else (flown * 4f).coerceIn(0f, 1f)
                    alpha = shown * (1f - ((travelled - 0.7f) / 0.3f).coerceIn(0f, 1f))
                }
        ) {
            PlayingCardView(
                card = card,
                width = width,
                height = height,
                showCourtCardMedallion = false,
                announce = true,
                cornerRadius = 8.dp,
                isWinnerGlow = isWinner
            )
        }
    }
}

/** A short "Round 1 of 3" note over the empty table while the cards are dealt. */
@Composable
internal fun BoxScope.RoundStartNote(roundKey: String, isRoundStart: Boolean, text: String) {
    val show = remember(roundKey) { isRoundStart }
    if (!show) return
    val tc = TrumpTheme.colors
    var done by remember(roundKey) { mutableStateOf(false) }
    val progress = remember(roundKey) { Animatable(0f) }
    LaunchedEffect(roundKey) {
        progress.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 380f))
        delay(800L)
        progress.animateTo(0f, tween(220))
        done = true
    }
    if (done) return
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = tc.surface,
        border = BorderStroke(1.4.dp, tc.goldAccent),
        shadowElevation = 6.dp,
        modifier = Modifier
            .align(Alignment.Center)
            .graphicsLayer {
                val size = 0.7f + 0.3f * progress.value
                scaleX = size
                scaleY = size
                alpha = progress.value.coerceIn(0f, 1f)
            }
    ) {
        Text(
            text = text,
            color = tc.textPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}
