package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BroadcastDarkColorScheme =
  darkColorScheme(
    primary = BeinPurpleBright,
    onPrimary = Color.White,
    primaryContainer = BeinPurple,
    onPrimaryContainer = Color.White,
    secondary = PitchEmerald,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = PitchEmeraldBright,
    tertiary = TurboGold,
    onTertiary = Color.Black,
    background = StadiumNight,
    onBackground = TextPrimary,
    surface = StadiumSurface,
    onSurface = TextPrimary,
    surfaceVariant = StadiumCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = StadiumCardElevated,
    outline = StadiumBorder,
    error = LiveCrimson,
    onError = Color.White,
  )

@Composable
fun BeinLiveTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = BroadcastDarkColorScheme,
    typography = AppTypography,
    content = content,
  )
}
