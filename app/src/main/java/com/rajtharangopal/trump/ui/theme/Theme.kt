package com.rajtharangopal.trump.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TrumpColorScheme = lightColorScheme(
    primary = EspressoBtnTop,
    onPrimary = EspressoBtnText,
    primaryContainer = BrassGoldSoft,
    onPrimaryContainer = EspressoPrimary,
    secondary = BrassGold,
    onSecondary = Color.White,
    secondaryContainer = CreamElevated,
    onSecondaryContainer = EspressoPrimary,
    background = BeigeBase,
    onBackground = EspressoPrimary,
    surface = CreamSurface,
    onSurface = EspressoPrimary,
    surfaceVariant = CreamElevated,
    onSurfaceVariant = EspressoSecondary,
    outline = CreamBorder,
    error = DangerCoral,
    onError = Color.White
)

@Composable
fun TrumpTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TrumpColorScheme,
        typography = TrumpTypography,
        content = content
    )
}
