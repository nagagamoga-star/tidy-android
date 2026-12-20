package com.naga.tidy.ui

import com.naga.tidy.ui.theme.TidyPalette
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/** WCAG 2.x contrast checks over the raw palette tokens (plain JVM, no Android needed). */
class TidyContrastTest {

    private fun channel(value: Int): Double {
        val c = value / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(argb: Long): Double {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    private fun ratio(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun assertContrast(min: Double, foreground: Long, vararg backgrounds: Long) {
        backgrounds.forEach { bg ->
            val r = ratio(foreground, bg)
            assertTrue(
                "contrast ${"%.2f".format(r)} < $min for fg=${foreground.toString(16)} on bg=${bg.toString(16)}",
                r >= min
            )
        }
    }

    @Test
    fun darkThemeText() {
        val surfaces = longArrayOf(TidyPalette.MIDNIGHT, TidyPalette.NAVY, TidyPalette.NAVY_ELEVATED)
        assertContrast(7.0, TidyPalette.ICE, *surfaces)
        assertContrast(4.5, TidyPalette.SLATE, *surfaces)
        assertContrast(4.5, TidyPalette.CYAN, *surfaces)
        assertContrast(4.5, TidyPalette.MINT, *surfaces)
        assertContrast(4.5, TidyPalette.AMBER, *surfaces)
        assertContrast(4.5, TidyPalette.CORAL, *surfaces)
        assertContrast(4.5, TidyPalette.VIOLET, TidyPalette.MIDNIGHT, TidyPalette.NAVY)
    }

    @Test
    fun darkThemeFilledControls() {
        assertContrast(4.5, TidyPalette.MIDNIGHT, TidyPalette.CYAN, TidyPalette.VIOLET, TidyPalette.CORAL)
        assertContrast(3.0, TidyPalette.DARK_OUTLINE, TidyPalette.MIDNIGHT, TidyPalette.NAVY)
    }

    @Test
    fun lightThemeText() {
        val surfaces = longArrayOf(
            TidyPalette.WHITE,
            TidyPalette.LIGHT_BG,
            TidyPalette.LIGHT_CONTAINER_HIGH
        )
        assertContrast(7.0, TidyPalette.DEEP_NAVY, *surfaces)
        assertContrast(4.5, TidyPalette.LIGHT_TEXT_SECONDARY, *surfaces)
        assertContrast(4.5, TidyPalette.LIGHT_CYAN, TidyPalette.WHITE, TidyPalette.LIGHT_BG)
        assertContrast(4.5, TidyPalette.LIGHT_VIOLET, TidyPalette.WHITE, TidyPalette.LIGHT_BG)
        assertContrast(4.5, TidyPalette.LIGHT_SUCCESS, TidyPalette.WHITE, TidyPalette.LIGHT_BG)
        assertContrast(4.5, TidyPalette.LIGHT_WARNING, TidyPalette.WHITE, TidyPalette.LIGHT_BG)
        assertContrast(4.5, TidyPalette.LIGHT_DANGER, TidyPalette.WHITE, TidyPalette.LIGHT_BG)
    }

    @Test
    fun lightThemeFilledControls() {
        assertContrast(4.5, TidyPalette.DEEP_NAVY, TidyPalette.CYAN, TidyPalette.VIOLET)
        assertContrast(4.5, TidyPalette.WHITE, TidyPalette.LIGHT_CYAN, TidyPalette.LIGHT_DANGER)
        assertContrast(3.0, TidyPalette.LIGHT_OUTLINE, TidyPalette.WHITE, TidyPalette.LIGHT_BG)
    }
}
