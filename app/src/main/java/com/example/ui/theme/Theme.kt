package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val JewelColorScheme = darkColorScheme(
    primary = GoldBright,
    onPrimary = Color(0xFF1A1026),
    primaryContainer = ModalTopBg,
    onPrimaryContainer = AmberSoft,
    secondary = PauseBlueTop,
    onSecondary = Color.White,
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    background = SkyTop,
    onBackground = Color.White,
    surface = ModalBottomBg,
    onSurface = Color.White,
    surfaceVariant = BoardCellLight,
    onSurfaceVariant = AmberSoft,
    outline = GoldBorder,
    error = CrimsonAlert,
    onError = Color.White,
)

@Composable
fun JewelInfiniteTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = JewelColorScheme,
        typography = JewelTypography,
        content = content,
    )
}
