package com.r2vstudios.trump.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.ui.theme.BrassGold
import com.r2vstudios.trump.ui.theme.BrassGoldBright
import com.r2vstudios.trump.ui.theme.EspressoBtnBottom
import com.r2vstudios.trump.ui.theme.EspressoBtnText
import com.r2vstudios.trump.ui.theme.EspressoBtnTop
import com.r2vstudios.trump.ui.theme.EspressoPrimary
import com.r2vstudios.trump.ui.theme.SuitBlack
import com.r2vstudios.trump.ui.theme.SuitRed
import com.r2vstudios.trump.ui.theme.TrumpDisplayFontFamily
import com.r2vstudios.trump.ui.theme.TrumpTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val topSuitsAlpha = remember { Animatable(0f) }
    val crestScale = remember { Animatable(0.55f) }
    val crestAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(22f) }
    val titleSpacing = remember { Animatable(2.5f) }
    val dividerWidthFraction = remember { Animatable(0f) }
    val loadBarProgress = remember { Animatable(0f) }
    val studioAlpha = remember { Animatable(0f) }
    val studioScale = remember { Animatable(0.90f) }
    val studioOffsetY = remember { Animatable(20f) }

    val loopAnim = rememberInfiniteTransition(label = "splashLoop")
    val floatY by loopAnim.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crestFloat"
    )
    val studioGleamX by loopAnim.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, delayMillis = 350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "studioGleam"
    )

    LaunchedEffect(Unit) {
        launch { topSuitsAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        launch { crestAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
        launch {
            crestScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(200L)
            titleAlpha.animateTo(1f, tween(380))
        }
        launch {
            delay(200L)
            titleOffsetY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(220L)
            titleSpacing.animateTo(8.0f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            delay(320L)
            dividerWidthFraction.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            delay(260L)
            loadBarProgress.animateTo(1f, tween(1500, easing = FastOutSlowInEasing))
        }
        launch {
            delay(360L)
            studioAlpha.animateTo(1f, tween(400))
        }
        launch {
            delay(360L)
            studioOffsetY.animateTo(0f, spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMediumLow))
        }
        launch {
            delay(360L)
            studioScale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow))
        }

        delay(1850L)
        onFinished()
    }

    val tc = TrumpTheme.colors
    val compactSplash = LocalConfiguration.current.screenHeightDp < 660
    val suitRedTint = if (tc.isDark) Color(0xFFFF6B63) else SuitRed
    val suitDarkTint = if (tc.isDark) tc.textPrimary else SuitBlack

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F0E3))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Subtle architectural gold table border frame so the screen feels richly composed
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, tc.border.copy(alpha = 0.24f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {}

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = if (compactSplash) 16.dp else 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
            // Top Royal 4-Suit Medallion Quartet (crisp, high-contrast, framed)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .alpha(topSuitsAlpha.value)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val suitMedallions = listOf(
                        "♠" to suitDarkTint,
                        "♥" to suitRedTint,
                        "♦" to suitRedTint,
                        "♣" to suitDarkTint
                    )
                    suitMedallions.forEachIndexed { idx, (symbol, symbolColor) ->
                        val drift = if (idx % 2 == 0) floatY * 0.85f else -floatY * 0.85f
                        Surface(
                            shape = CircleShape,
                            color = tc.surface,
                            border = BorderStroke(1.2.dp, tc.goldAccent.copy(alpha = 0.65f)),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer { translationY = drift }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = symbol,
                                    color = symbolColor,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(0.76f)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, tc.goldAccent.copy(alpha = 0.55f))))
                    )
                    Text(
                        text = stringResource(R.string.splash_royal_52_card_edition),
                        color = tc.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.2.sp
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(Brush.horizontalGradient(listOf(tc.goldAccent.copy(alpha = 0.55f), Color.Transparent)))
                    )
                }
            }

            // The full square brand artwork is displayed here without the platform splash mask.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (compactSplash) 10.dp else 16.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_splash_art),
                    contentDescription = stringResource(R.string.splash_trump_playing_cards_and_crowned_spade),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(if (compactSplash) 260.dp else 330.dp)
                        .graphicsLayer {
                            scaleX = crestScale.value
                            scaleY = crestScale.value
                            translationY = floatY
                        }
                        .alpha(crestAlpha.value)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .alpha(titleAlpha.value)
                        .graphicsLayer { translationY = titleOffsetY.value }
                ) {
                    Text(
                        text = "TRUMP",
                        color = tc.textPrimary,
                        fontFamily = TrumpDisplayFontFamily,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = titleSpacing.value.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width((64f * dividerWidthFraction.value).dp)
                                .height(2.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(Color.Transparent, tc.brightGold)),
                                    RoundedCornerShape(2.dp)
                                )
                        )
                        Text(
                            text = "♠",
                            color = tc.goldAccent,
                            fontSize = 13.sp,
                            modifier = Modifier.alpha(dividerWidthFraction.value)
                        )
                        Box(
                            modifier = Modifier
                                .width((64f * dividerWidthFraction.value).dp)
                                .height(2.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(tc.brightGold, Color.Transparent)),
                                    RoundedCornerShape(2.dp)
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tc.surface,
                        border = BorderStroke(1.dp, tc.border.copy(alpha = 0.7f)),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = stringResource(R.string.splash_spades_trump_call_bid_win_tricks),
                            color = tc.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                // Polished Shuffling Progress Bar filling mid-lower space purposefully
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.alpha(titleAlpha.value)
                ) {
                    Box(
                        modifier = Modifier
                            .width(156.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(tc.border.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(loadBarProgress.value)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(BrassGold, BrassGoldBright))
                                )
                        )
                    }
                    Text(
                        text = stringResource(R.string.splash_shuffling_deck),
                        color = tc.textSecondary.copy(alpha = 0.85f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp
                    )
                }
            }

            // Bottom Elevated R2V Studios Lockup Badge with Shimmer Gleam
            Column(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .alpha(studioAlpha.value)
                    .scale(studioScale.value)
                    .graphicsLayer { translationY = studioOffsetY.value },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = stringResource(R.string.splash_crafted_by),
                    color = tc.textSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.8.sp
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EspressoBtnBottom,
                    border = BorderStroke(1.2.dp, BrassGold),
                    shadowElevation = 6.dp,
                    modifier = Modifier.clip(RoundedCornerShape(16.dp))
                ) {
                    Box(
                        modifier = Modifier.background(
                            Brush.verticalGradient(listOf(EspressoBtnTop, EspressoBtnBottom))
                        )
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val start = Offset(size.width * (studioGleamX - 0.25f), 0f)
                            val end = Offset(size.width * studioGleamX, size.height)
                            drawRect(
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.Transparent,
                                        BrassGoldBright.copy(alpha = 0.20f),
                                        Color.Transparent
                                    ),
                                    start = start,
                                    end = end
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BrassGoldBright,
                                border = BorderStroke(1.dp, EspressoBtnText.copy(alpha = 0.7f)),
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "R2V",
                                        color = EspressoPrimary,
                                        fontFamily = TrumpDisplayFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.3).sp
                                    )
                                }
                            }

                            Text(
                                text = "R2V STUDIOS",
                                color = EspressoBtnText,
                                fontFamily = TrumpDisplayFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 2.2.sp
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
