package com.zerocall.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ZeroCallDarkScheme =
  darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF1A0B3B),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF062536),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFF472B6),
    background = Color(0xFF090710),
    onBackground = Color(0xFFF3F0FA),
    surface = Color(0xFF110E1C),
    onSurface = Color(0xFFF3F0FA),
    surfaceVariant = Color(0xFF1B172B),
    onSurfaceVariant = Color(0xFFB5ADC8),
    outline = Color(0xFF372F4D),
    error = Color(0xFFF87171),
    onError = Color(0xFF3B0909)
  )

@Composable
fun ZeroCallTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = ZeroCallDarkScheme,
    typography = Typography,
    content = content
  )
}
