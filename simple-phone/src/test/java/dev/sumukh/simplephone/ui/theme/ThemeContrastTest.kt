package dev.sumukh.simplephone.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class ThemeContrastTest {
    private data class Pair(
        val name: String,
        val foreground: Color,
        val background: Color,
    )

    private val pairs =
        listOf(
            Pair("light background/onSurface", SimplePhoneColors.onSurface, SimplePhoneColors.background),
            Pair("light surface/onSurface", SimplePhoneColors.onSurface, SimplePhoneColors.surface),
            Pair("light surface/onSurfaceMuted", SimplePhoneColors.onSurfaceMuted, SimplePhoneColors.surface),
            Pair("light primary/white", Color.White, SimplePhoneColors.primary),
            Pair("light secondary/white", Color.White, SimplePhoneColors.secondary),
            Pair("light emergency/white", Color.White, SimplePhoneColors.emergency),
            Pair("light sos/white", Color.White, SimplePhoneColors.sos),
            Pair("light checkIn/white", Color.White, SimplePhoneColors.checkIn),
            Pair("light apps/white", Color.White, SimplePhoneColors.apps),
            Pair("light caregiver/white", Color.White, SimplePhoneColors.caregiver),
            Pair("light outline/white", SimplePhoneColors.outline, Color.White),
            Pair("light protected", SimplePhoneColors.protectedText, SimplePhoneColors.protectedBg),
            Pair("light degraded", SimplePhoneColors.degradedText, SimplePhoneColors.degradedBg),
            Pair("light unknown", SimplePhoneColors.unknownText, SimplePhoneColors.unknownBg),
            Pair("light unsupported", SimplePhoneColors.unsupportedText, SimplePhoneColors.unsupportedBg),
            Pair("dark background/onSurface", SimplePhoneDarkColors.onSurface, SimplePhoneDarkColors.background),
            Pair("dark surface/onSurface", SimplePhoneDarkColors.onSurface, SimplePhoneDarkColors.surface),
            Pair("dark protected", SimplePhoneDarkColors.protectedTint, SimplePhoneDarkColors.background),
            Pair("dark degraded", SimplePhoneDarkColors.degradedTint, SimplePhoneDarkColors.background),
            Pair("dark unknown", SimplePhoneDarkColors.unknownTint, SimplePhoneDarkColors.background),
            Pair("dark unsupported", SimplePhoneDarkColors.unsupportedTint, SimplePhoneDarkColors.background),
        )

    @Test
    fun allTokenPairsMeetWcagAaa() {
        for (pair in pairs) {
            val ratio = contrastRatio(pair.foreground, pair.background)
            assertTrue(
                "${pair.name} contrast $ratio is below 7:1",
                ratio >= 7.0,
            )
        }
    }

    private fun contrastRatio(
        first: Color,
        second: Color,
    ): Double {
        val l1 = relativeLuminance(first)
        val l2 = relativeLuminance(second)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        val r = linearize(color.red.toDouble())
        val g = linearize(color.green.toDouble())
        val b = linearize(color.blue.toDouble())
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double = if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}
