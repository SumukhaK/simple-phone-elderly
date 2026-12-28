package dev.sumukh.simplephone.ui.theme

import androidx.compose.ui.graphics.Color

/** Light theme color tokens from docs/UI_UX_DESIGN.md section 2.1. */
object SimplePhoneColors {
    val background = Color(0xFFFFFFFF)
    val surface = Color(0xFFF2F2F2)
    val onSurface = Color(0xFF000000)
    val onSurfaceMuted = Color(0xFF333333)
    val outline = Color(0xFF595959)

    val primary = Color(0xFF0B3D91)
    val secondary = Color(0xFF005A5B)
    val emergency = Color(0xFFB00020)
    val sos = Color(0xFF8B0000)
    val checkIn = Color(0xFF0B5D1E)
    val apps = Color(0xFF4A148C)
    val caregiver = Color(0xFF333333)

    val protectedText = Color(0xFF0B5D1E)
    val protectedBg = Color(0xFFE6F4EA)
    val degradedText = Color(0xFF5C3D00)
    val degradedBg = Color(0xFFFFF4D6)
    val unknownText = Color(0xFF0B3D91)
    val unknownBg = Color(0xFFE3ECF9)
    val unsupportedText = Color(0xFF3A3A3A)
    val unsupportedBg = Color(0xFFEDEDED)
}

/** Dark theme color tokens from docs/UI_UX_DESIGN.md section 2.1. */
object SimplePhoneDarkColors {
    val background = Color(0xFF121212)
    val surface = Color(0xFF1E1E1E)
    val onSurface = Color(0xFFFFFFFF)
    val onSurfaceMuted = Color(0xFFE0E0E0)
    val outline = Color(0xFFBDBDBD)

    val protectedTint = Color(0xFFA5D6A7)
    val degradedTint = Color(0xFFFFE082)
    val unknownTint = Color(0xFF90CAF9)
    val unsupportedTint = Color(0xFFE0E0E0)
}
