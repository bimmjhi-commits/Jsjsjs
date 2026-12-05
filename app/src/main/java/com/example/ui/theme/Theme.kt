package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val NeoBrutalColorScheme =
  lightColorScheme(
    primary = NeoRed,
    onPrimary = NeoWhite,
    secondary = NeoPink,
    onSecondary = NeoBlack,
    tertiary = NeoBlue,
    onTertiary = NeoBlack,
    background = NeoCream,
    onBackground = NeoBlack,
    surface = NeoWhite,
    onSurface = NeoBlack,
    surfaceVariant = NeoYellow,
    onSurfaceVariant = NeoBlack,
    outline = NeoBlack
  )

@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = NeoBrutalColorScheme,
    typography = Typography,
    content = content
  )
}
