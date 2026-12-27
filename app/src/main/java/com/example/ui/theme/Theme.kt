package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalMinimalPalette = staticCompositionLocalOf { BlushPastelPalette }

private val MinimalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun StudioTheme(
    themeId: ClayThemeId = ClayThemeId.BLUSH_PASTEL,
    content: @Composable () -> Unit,
) {
    val p = themeId.palette()
    val scheme = if (p.id.isDark) {
        darkColorScheme(
            primary = p.accent,
            onPrimary = p.bgBottom,
            secondary = p.inkSecondary,
            background = p.bgBottom,
            onBackground = p.ink,
            surface = p.surface,
            onSurface = p.ink,
            surfaceVariant = p.surfaceSubtle,
            onSurfaceVariant = p.inkSecondary,
            outline = p.divider,
        )
    } else {
        lightColorScheme(
            primary = p.accent,
            onPrimary = ColorWhite,
            secondary = p.inkSecondary,
            background = p.bgTop,
            onBackground = p.ink,
            surface = p.surface,
            onSurface = p.ink,
            surfaceVariant = p.surfaceSubtle,
            onSurfaceVariant = p.inkSecondary,
            outline = p.divider,
        )
    }

    CompositionLocalProvider(LocalMinimalPalette provides p) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MinimalTypography,
            shapes = MinimalShapes,
            content = content,
        )
    }
}

private val ColorWhite = androidx.compose.ui.graphics.Color.White

object Studio {
    val colors: MinimalPalette
        @Composable get() = LocalMinimalPalette.current
}
