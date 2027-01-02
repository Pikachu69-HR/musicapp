package com.example.model

import androidx.compose.ui.graphics.Color

/**
 * Glass surface & text polarity for user-built custom themes.
 */
enum class GlassTintMode(val label: String) {
    FROST_LIGHT("Frost"),
    WARM_CREAM("Cream"),
    DARK_GLASS("Dark"),
}

/**
 * Play/Pause button visual style inside the custom player.
 */
enum class CustomPlayStyle(val label: String) {
    GLASS("Glass"),
    SOFT_FILL("Soft"),
    OUTLINE("Outline"),
    GLOW("Glow"),
}

/**
 * Artwork frame shape inside the Glass Art deck.
 */
enum class CustomArtShape(val label: String) {
    ROUNDED("Rounded"),
    CIRCLE("Circle"),
    ARCH("Arch"),
}

/**
 * Persistent user-built player theme configuration saved via DataStore.
 */
data class CustomThemeConfig(
    val enabled: Boolean = false,
    val backgroundPhotoPath: String? = null,
    val blurDp: Float = 6f,
    val dimAlpha: Float = 0.22f,
    val glassAlpha: Float = 0.34f,
    val cornerRadiusDp: Float = 28f,
    val accentArgb: Long = 0xFFF7BAC6L, // Halka Pink default
    val tintMode: GlassTintMode = GlassTintMode.FROST_LIGHT,
    val playStyle: CustomPlayStyle = CustomPlayStyle.GLASS,
    val artShape: CustomArtShape = CustomArtShape.ROUNDED,
) {
    val accentColor: Color
        get() = Color(accentArgb)

    val hasPhoto: Boolean
        get() = !backgroundPhotoPath.isNullOrBlank()

    val isDarkGlass: Boolean
        get() = tintMode == GlassTintMode.DARK_GLASS

    val glassBaseColor: Color
        get() = when (tintMode) {
            GlassTintMode.FROST_LIGHT -> Color.White
            GlassTintMode.WARM_CREAM -> Color(0xFFFFF8EC)
            GlassTintMode.DARK_GLASS -> Color(0xFF1A1B22)
        }

    val scrimColor: Color
        get() = when (tintMode) {
            GlassTintMode.FROST_LIGHT -> Color(0xFFF6F2EE)
            GlassTintMode.WARM_CREAM -> Color(0xFFF4EDE0)
            GlassTintMode.DARK_GLASS -> Color(0xFF0C0E14)
        }

    companion object {
        val ACCENT_SWATCHES: List<Pair<String, Long>> = listOf(
            "Pink" to 0xFFF7BAC6L,
            "Coral" to 0xFFF3A3A0L,
            "Peach" to 0xFFF7D2B8L,
            "Gold" to 0xFFF7DF8DL,
            "Mint" to 0xFFC2DEC9L,
            "Teal" to 0xFF85BDBBL,
            "Sky" to 0xFFA9C9FFL,
            "Lavender" to 0xFFCFC4DFL,
        )
    }
}
