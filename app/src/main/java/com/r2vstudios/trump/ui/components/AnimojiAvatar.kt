package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.r2vstudios.trump.R

private val fallbackPalette = listOf(Color(0xFFFFC66D), Color(0xFFB94B27))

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
fun AnimojiAvatar(icon: String, modifier: Modifier = Modifier) {
    val lottieResource = notoLottieMap[icon]
    val composition = if (lottieResource != null) {
        rememberLottieComposition(LottieCompositionSpec.RawRes(lottieResource)).value
    } else {
        null
    }

    BoxWithConstraints(
        modifier = modifier.then(
            if (composition == null) {
                Modifier.background(Brush.linearGradient(fallbackPalette))
            } else {
                Modifier
            }
        ),
        contentAlignment = Alignment.Center
    ) {
        if (composition != null) {
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = icon,
                fontSize = (maxHeight.value * 0.62f).sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = (maxHeight.value * 0.72f).sp
            )
        }
    }
}
