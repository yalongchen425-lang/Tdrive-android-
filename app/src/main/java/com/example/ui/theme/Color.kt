package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand Telegram Sky-Cobalt Palette
val SkyPrimary = Color(0xFF0282C1)
val SkyPrimaryDark = Color(0xFF0369A1)
val SkyPrimaryBright = Color(0xFF38BDF8)
val SkyContainer = Color(0xFFE0F2FE)
val OnSkyContainer = Color(0xFF0C4A6E)

val DarkSkyContainer = Color(0xFF0C4A6E)
val DarkOnSkyContainer = Color(0xFFBAE6FD)

// Neutral Surfaces — Light (Dropbox / Google Drive clean porcelain)
val LightCanvas = Color(0xFFF6F8FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEF2F7)
val LightOutline = Color(0xFFE2E8F0)
val LightInk = Color(0xFF0F172A)
val LightInkMuted = Color(0xFF64748B)

// Neutral Surfaces — Dark (Obsidian Slate)
val DarkCanvas = Color(0xFF0B1220)
val DarkSurface = Color(0xFF131D2E)
val DarkSurfaceVariant = Color(0xFF1C2940)
val DarkOutline = Color(0xFF283750)
val DarkInk = Color(0xFFF1F5F9)
val DarkInkMuted = Color(0xFF94A3B8)

// Semantic Accents
val DangerRed = Color(0xFFDC2626)
val DangerContainer = Color(0xFFFEE2E2)
val DarkDangerContainer = Color(0xFF450A0A)
val StarGold = Color(0xFFF59E0B)
val SuccessGreen = Color(0xFF059669)
val SuccessContainer = Color(0xFFD1FAE5)
val DarkSuccessContainer = Color(0xFF064E3B)
val WarningAmber = Color(0xFFD97706)
val WarningContainer = Color(0xFFFEF3C7)

// Category Curated Palette (Hex integers stored in Room)
object CategoryPalette {
    const val DOC = 0xFF2563EB
    const val IMAGE = 0xFF059669
    const val VIDEO = 0xFFE11D48
    const val AUDIO = 0xFF7C3AED
    const val ARCHIVE = 0xFFD97706
    const val OTHER = 0xFF475569

    val swatches: List<Long> = listOf(
        0xFF0282C1, // Telegram Blue
        0xFF2563EB, // Cobalt
        0xFF4F46E5, // Indigo
        0xFF7C3AED, // Violet
        0xFFDB2777, // Pink
        0xFFE11D48, // Rose
        0xFFEA580C, // Orange
        0xFFD97706, // Amber
        0xFF059669, // Emerald
        0xFF0D9488, // Teal
        0xFF0891B2, // Cyan
        0xFF475569  // Slate
    )
}
