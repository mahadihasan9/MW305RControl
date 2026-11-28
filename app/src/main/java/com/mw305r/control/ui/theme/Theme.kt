package com.mw305r.control.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Navy = Color(0xFF0B1020)
val NavyDeep = Color(0xFF080D1A)
val Surface1 = Color(0xFF151D36)
val Surface2 = Color(0xFF1B2544)
val Line = Color(0xFF26325A)
val Teal = Color(0xFF5EEAD4)
val Indigo = Color(0xFF818CF8)
val TextMain = Color(0xFFE8ECFF)
val TextMuted = Color(0xFF8B97BD)
val Ok = Color(0xFF34D399)
val Danger = Color(0xFFFB7185)
val Warn = Color(0xFFFBBF24)

private val Scheme = darkColorScheme(
    primary = Teal,
    onPrimary = Color(0xFF06101F),
    primaryContainer = Color(0xFF123A38),
    onPrimaryContainer = Teal,
    secondary = Indigo,
    onSecondary = Color(0xFF0B1020),
    secondaryContainer = Color(0xFF232A5A),
    onSecondaryContainer = Indigo,
    tertiary = Warn,
    background = Navy,
    onBackground = TextMain,
    surface = Surface1,
    onSurface = TextMain,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextMuted,
    outline = Line,
    error = Danger,
    onError = Color(0xFF2A0A12),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun MW305RTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, shapes = AppShapes, content = content)
}
