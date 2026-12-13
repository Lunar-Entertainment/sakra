package com.lunar.sakra.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SakraDarkColorScheme =
    darkColorScheme(
        primary = NeonCyan,
        onPrimary = DeepVoid,
        secondary = NeonMagenta,
        onSecondary = DeepVoid,
        tertiary = NeonGold,
        onTertiary = DeepVoid,
        background = DeepVoid,
        onBackground = TextPrimary,
        surface = CyberSurface,
        onSurface = TextPrimary,
        surfaceVariant = CyberCard,
        onSurfaceVariant = TextMuted,
        outline = CyberBorder,
        error = NeonRed,
    )

@Composable
fun SakraTheme(content: @Composable () -> Unit) {
  MaterialTheme(
      colorScheme = SakraDarkColorScheme,
      typography = SakraTypography,
      content = content,
  )
}
