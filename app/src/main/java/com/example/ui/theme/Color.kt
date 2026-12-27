package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ClayThemeId(val displayName: String, val isDark: Boolean) {
    BLUSH_PASTEL("Blush", false),
    MINT_VINYL("Mint", false),
    PURE_WHITE("White", false),
    SKY_MIST("Sky", false),
    LAVENDER("Lavender", false),
    MIDNIGHT("Midnight", true),
}

@Immutable
data class MinimalPalette(
    val id: ClayThemeId,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val divider: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val navInactive: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentHalo: Color,
    val badgeBg: Color,
    val badgeInk: Color,
    val deckTop: Color,
    val deckBottom: Color,
    val deckBorder: Color,
    val swatch: Color,
)

// Exact warm blush-pink-to-pure-white gradient matching reference screenshot
val BlushPastelPalette = MinimalPalette(
    id = ClayThemeId.BLUSH_PASTEL,
    bgTop = Color(0xFFF8D5CE),
    bgMid = Color(0xFFFAE6DF),
    bgBottom = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFFDF3F0),
    divider = Color(0xFFF3ECEA),
    ink = Color(0xFF1F1918),
    inkSecondary = Color(0xFF7B6B68),
    inkMuted = Color(0xFFA79895),
    navInactive = Color(0xFFB8B0AF),
    accent = Color(0xFFE09F93),
    accentSoft = Color(0xFFF4CEC6),
    accentHalo = Color(0xFFFBEDEA),
    badgeBg = Color(0xFFE09F93),
    badgeInk = Color(0xFFFFFFFF),
    deckTop = Color(0xFFEEE8E6),
    deckBottom = Color(0xFFD0C5C2),
    deckBorder = Color(0xFFFFFAF8),
    swatch = Color(0xFFF8D5CE),
)

val MintVinylPalette = MinimalPalette(
    id = ClayThemeId.MINT_VINYL,
    bgTop = Color(0xFFD6F2E0),
    bgMid = Color(0xFFEBF9F0),
    bgBottom = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF1F9F4),
    divider = Color(0xFFE5EFE8),
    ink = Color(0xFF161D19),
    inkSecondary = Color(0xFF5D6F65),
    inkMuted = Color(0xFF8E9F95),
    navInactive = Color(0xFFB0BDB5),
    accent = Color(0xFF6BA887),
    accentSoft = Color(0xFFD2EADC),
    accentHalo = Color(0xFFECF6F0),
    badgeBg = Color(0xFF6BA887),
    badgeInk = Color(0xFFFFFFFF),
    deckTop = Color(0xFFDADFE2),
    deckBottom = Color(0xFFB5BDC2),
    deckBorder = Color(0xFFEDF0F2),
    swatch = Color(0xFFD6F2E0),
)

val PureWhitePalette = MinimalPalette(
    id = ClayThemeId.PURE_WHITE,
    bgTop = Color(0xFFF3F4F6),
    bgMid = Color(0xFFFAFAFB),
    bgBottom = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF4F5F7),
    divider = Color(0xFFECEEF1),
    ink = Color(0xFF18191C),
    inkSecondary = Color(0xFF646872),
    inkMuted = Color(0xFF969BA4),
    navInactive = Color(0xFFB7BCC4),
    accent = Color(0xFF3E424B),
    accentSoft = Color(0xFFE5E7EB),
    accentHalo = Color(0xFFF4F5F7),
    badgeBg = Color(0xFF686D76),
    badgeInk = Color(0xFFFFFFFF),
    deckTop = Color(0xFFDCDEE1),
    deckBottom = Color(0xFFB8BCC2),
    deckBorder = Color(0xFFF5F6F8),
    swatch = Color(0xFFECEEF1),
)

val SkyMistPalette = MinimalPalette(
    id = ClayThemeId.SKY_MIST,
    bgTop = Color(0xFFD5E6FA),
    bgMid = Color(0xFFECF4FD),
    bgBottom = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF2F7FD),
    divider = Color(0xFFE5EDF7),
    ink = Color(0xFF16202C),
    inkSecondary = Color(0xFF5D6F84),
    inkMuted = Color(0xFF8EA0B5),
    navInactive = Color(0xFFB1C0D1),
    accent = Color(0xFF6C9DD4),
    accentSoft = Color(0xFFD4E5F8),
    accentHalo = Color(0xFFEDF4FC),
    badgeBg = Color(0xFF6C9DD4),
    badgeInk = Color(0xFFFFFFFF),
    deckTop = Color(0xFFD9E1E8),
    deckBottom = Color(0xFFB3C0CC),
    deckBorder = Color(0xFFF1F5F8),
    swatch = Color(0xFFD5E6FA),
)

val LavenderPalette = MinimalPalette(
    id = ClayThemeId.LAVENDER,
    bgTop = Color(0xFFE6DCF9),
    bgMid = Color(0xFFF4EFFD),
    bgBottom = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF7F4FD),
    divider = Color(0xFFECE6F7),
    ink = Color(0xFF1F192B),
    inkSecondary = Color(0xFF695F7E),
    inkMuted = Color(0xFF9A91AD),
    navInactive = Color(0xFFBBB4C9),
    accent = Color(0xFF957CD4),
    accentSoft = Color(0xFFE4DCF7),
    accentHalo = Color(0xFFF3EFFB),
    badgeBg = Color(0xFF957CD4),
    badgeInk = Color(0xFFFFFFFF),
    deckTop = Color(0xFFDDD9E6),
    deckBottom = Color(0xFFBAB3C9),
    deckBorder = Color(0xFFF4F1FA),
    swatch = Color(0xFFE6DCF9),
)

val MidnightPalette = MinimalPalette(
    id = ClayThemeId.MIDNIGHT,
    bgTop = Color(0xFF281F22),
    bgMid = Color(0xFF1A1619),
    bgBottom = Color(0xFF111012),
    surface = Color(0xFF171619),
    surfaceSubtle = Color(0xFF221F24),
    divider = Color(0xFF2D2830),
    ink = Color(0xFFF5F1F0),
    inkSecondary = Color(0xFFB5A9A6),
    inkMuted = Color(0xFF7D7270),
    navInactive = Color(0xFF5D5555),
    accent = Color(0xFFE5A499),
    accentSoft = Color(0xFF3E2B2B),
    accentHalo = Color(0xFF2B2021),
    badgeBg = Color(0xFFE5A499),
    badgeInk = Color(0xFF1B1515),
    deckTop = Color(0xFF393C44),
    deckBottom = Color(0xFF23252B),
    deckBorder = Color(0xFF4D515B),
    swatch = Color(0xFF2A2124),
)

fun ClayThemeId.palette(): MinimalPalette = when (this) {
    ClayThemeId.BLUSH_PASTEL -> BlushPastelPalette
    ClayThemeId.MINT_VINYL -> MintVinylPalette
    ClayThemeId.PURE_WHITE -> PureWhitePalette
    ClayThemeId.SKY_MIST -> SkyMistPalette
    ClayThemeId.LAVENDER -> LavenderPalette
    ClayThemeId.MIDNIGHT -> MidnightPalette
}
