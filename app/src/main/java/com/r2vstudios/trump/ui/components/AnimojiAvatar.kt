package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.r2vstudios.trump.R

private val avatarBackdrops = mapOf(
    "🦁" to listOf(Color(0xFFFFE8B5), Color(0xFFF2D08A)),
    "♠" to listOf(Color(0xFFE4EAF3), Color(0xFFCCD7E7)),
    "😎" to listOf(Color(0xFFDFF1F5), Color(0xFFBFE0E9)),
    "🦊" to listOf(Color(0xFFFFE3CF), Color(0xFFF3C5A4)),
    "🐸" to listOf(Color(0xFFE3F1D9), Color(0xFFC8E1B7)),
    "🐍" to listOf(Color(0xFFDFF1E8), Color(0xFFBDE0D0)),
    "🦅" to listOf(Color(0xFFF2E8D3), Color(0xFFE1CFA7)),
    "🦄" to listOf(Color(0xFFF1E4FA), Color(0xFFDCC8EE)),
    "🐉" to listOf(Color(0xFFDDF0EC), Color(0xFFBBDDD6)),
    "🦉" to listOf(Color(0xFFF0E8DC), Color(0xFFDDD0BD)),
    "👑" to listOf(Color(0xFFFFF0C7), Color(0xFFEED995)),
    "🔥" to listOf(Color(0xFFFFE1D8), Color(0xFFF3BFB0)),
    "✨" to listOf(Color(0xFFEDE5FA), Color(0xFFD5C8EF))
)
private val fallbackBackdropPalettes = listOf(
    listOf(Color(0xFFE7E0F0), Color(0xFFD5CAE5)),
    listOf(Color(0xFFDDEAE5), Color(0xFFC5DDD4)),
    listOf(Color(0xFFF2E2CD), Color(0xFFE5CFB1)),
    listOf(Color(0xFFDCE7F1), Color(0xFFC5D6E8)),
    listOf(Color(0xFFF5DFE3), Color(0xFFEAC8D0))
)

private fun avatarBackdropPalette(icon: String): List<Color> = avatarBackdrops[icon]
    ?: fallbackBackdropPalettes[Math.floorMod(icon.hashCode(), fallbackBackdropPalettes.size)]

fun avatarBackgroundColor(icon: String): Color = avatarBackdropPalette(icon).first()

private val notoLottieMap = mapOf(
    // Card & Game Symbols
    "♠" to R.raw.noto_spade,
    "♥" to R.raw.noto_heart,
    "👑" to R.raw.noto_crown,
    "🔥" to R.raw.noto_fire,
    "🏆" to R.raw.noto_trophy,
    "🎯" to R.raw.noto_target,
    "🥇" to R.raw.noto_medal_gold,
    "🥈" to R.raw.noto_medal_silver,
    "🥉" to R.raw.noto_medal_bronze,
    "✨" to R.raw.noto_sparkles,
    "💯" to R.raw.noto_hundred,
    "🍀" to R.raw.noto_clover,
    // Expressive Faces & Gestures
    "😂" to R.raw.noto_laughing,
    "😍" to R.raw.noto_heart_eyes,
    "😎" to R.raw.noto_sunglasses,
    "🤔" to R.raw.noto_thinking,
    "🥳" to R.raw.noto_partying,
    "🥰" to R.raw.noto_smiling_hearts,
    "😉" to R.raw.noto_wink,
    "🤯" to R.raw.noto_mind_blown,
    "🫡" to R.raw.noto_salute,
    "😅" to R.raw.noto_grin_sweat,
    "👏" to R.raw.noto_clap,
    // Animals & Characters
    "🦁" to R.raw.noto_lion,
    "🐯" to R.raw.noto_tiger,
    "🦊" to R.raw.noto_fox,
    "🐼" to R.raw.noto_panda,
    "🐸" to R.raw.noto_frog,
    "🐍" to R.raw.noto_snake,
    "🦅" to R.raw.noto_eagle,
    "🐉" to R.raw.noto_dragon,
    "🐺" to R.raw.noto_wolf,
    "🦈" to R.raw.noto_shark,
    "🐙" to R.raw.noto_octopus,
    "🐧" to R.raw.noto_penguin,
    "🦝" to R.raw.noto_raccoon,
    "🐢" to R.raw.noto_turtle,
    "🦉" to R.raw.noto_owl,
    "🦇" to R.raw.noto_bat,
    "🐝" to R.raw.noto_bee,
    "🦄" to R.raw.noto_unicorn,
    "🦎" to R.raw.noto_lizard,
    "🦍" to R.raw.noto_gorilla,
    "🤖" to R.raw.noto_robot
)

fun isAnimatedEmojiSupported(icon: String): Boolean = icon in notoLottieMap

/** Renders animated Google Noto Lottie characters with a clean emoji fallback while loading. */
@Composable
fun AnimojiAvatar(
    icon: String,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    replayKey: Int = 0,
    showBackdrop: Boolean = true,
    inactiveOpacity: Float = 0.7f
) {
    val lottieResource = notoLottieMap[icon]
    val composition = if (lottieResource != null) {
        rememberLottieComposition(LottieCompositionSpec.RawRes(lottieResource)).value
    } else {
        null
    }

    BoxWithConstraints(
        modifier = modifier.then(
            if (showBackdrop) Modifier.background(Brush.linearGradient(avatarBackdropPalette(icon))) else Modifier
        ),
        contentAlignment = Alignment.Center
    ) {
        if (composition != null) {
            key(icon, animate, replayKey) {
                val progress by animateLottieCompositionAsState(
                    composition = composition,
                    isPlaying = animate,
                    iterations = if (animate) LottieConstants.IterateForever else 1,
                    restartOnPlay = true
                )
                LottieAnimation(
                    composition = composition,
                    progress = { progress },
                    modifier = Modifier.fillMaxSize().graphicsLayer(alpha = if (animate) 1f else inactiveOpacity.coerceIn(0f, 1f))
                )
            }
        } else {
            Text(
                text = icon,
                fontSize = (maxHeight.value * 0.62f).sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = (maxHeight.value * 0.72f).sp,
                modifier = Modifier.graphicsLayer(alpha = if (animate) 1f else inactiveOpacity.coerceIn(0f, 1f))
            )
        }
    }
}
