package com.example.astroapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SpaceBg = Color(0xFF0B0E17)
val SpaceCard = Color(0xFF141928)
val AccentPurple = Color(0xFF9C7CE3)
val AccentLilac = Color(0xFFC59CD1)
val AccentPeach = Color(0xFFF1D2C1)
val TextPrimary = Color(0xFFE8ECF5)
val TextSecondary = Color(0xFF9AA3B8)

private val AstroDarkColors = darkColorScheme(
    primary = AccentPurple,
    secondary = AccentLilac,
    tertiary = AccentPeach,
    background = SpaceBg,
    surface = SpaceCard,
    onPrimary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun AstroAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AstroDarkColors,
        content = content
    )
}
