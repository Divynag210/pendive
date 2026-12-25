package com.pendive.photosync.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val Indigo = Color(0xFF2A1B6E)
val Violet = Color(0xFF6C3BFF)
val Teal = Color(0xFF00C2B2)
val Mint = Color(0xFF7CF5E4)
val Amber = Color(0xFFFFB547)
val Coral = Color(0xFFFF6B7A)

// Solid indigo along the top edge, so it meets the status bar without a seam.
val HeaderBrush = Brush.verticalGradient(0f to Indigo, 0.6f to Violet, 1f to Teal)
val ActionBrush = Brush.horizontalGradient(listOf(Violet, Color(0xFF3D7BFF), Teal))

private val Light = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    secondary = Teal,
    background = Color(0xFFF4F2FC),
    surface = Color.White,
    onBackground = Color(0xFF1B1636),
    onSurface = Color(0xFF1B1636)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA48BFF),
    onPrimary = Color(0xFF1B1636),
    secondary = Teal,
    background = Color(0xFF100D20),
    surface = Color(0xFF1C1833),
    onBackground = Color(0xFFEDEAFF),
    onSurface = Color(0xFFEDEAFF)
)

@Composable
fun PhotoSyncTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(22.dp),
            large = RoundedCornerShape(28.dp)
        ),
        content = content
    )
}
