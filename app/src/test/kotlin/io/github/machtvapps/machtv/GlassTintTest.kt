package io.github.machtvapps.machtv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassTintTest {
    private fun flat(rgb: Int) = IntArray(16) { 0xFF000000.toInt() or rgb }

    @Test
    fun darkBackdropKeepsTheQuarterFloor() {
        assertEquals(64, glassTintAlpha(flat(0x101010)))
    }

    private fun onRowCard(alpha: Int): Double {
        val glass = Math.round(255 * (1 - alpha / 255f))
        val card = Math.round(glass + (255 - glass) * NIGHT_MENU.rowTop.alpha)
        return 1.05 / (luminanceOf(card, card, card) + 0.05)
    }

    @Test
    fun whiteBackdropDeepensUntilWhiteInkReachesThreeToOne() {
        val alpha = glassTintAlpha(flat(0xFFFFFF))
        assertTrue("alpha $alpha ratio ${onRowCard(alpha)}", onRowCard(alpha) >= 3.0)
        assertTrue("alpha ${alpha - 1} also passes", onRowCard(alpha - 1) < 3.0)
    }

    @Test
    fun oneBrightPixelSetsTheTint() {
        val pixels = flat(0x101010).also { it[7] = 0xFFFFFFFF.toInt() }
        assertEquals(glassTintAlpha(flat(0xFFFFFF)), glassTintAlpha(pixels))
    }

    @Test
    fun whiteInkMeetsThreeToOneOnARowCardOverTheGlass() {
        val level = 0xC8
        val alpha = glassTintAlpha(flat(level * 0x010101))
        val glass = Math.round(level * (1 - alpha / 255f))
        val lift = NIGHT_MENU.rowTop.alpha
        val card = Math.round(glass + (255 - glass) * lift)
        val ratio = 1.05 / (luminanceOf(card, card, card) + 0.05)
        assertTrue("alpha $alpha ratio $ratio", ratio >= 3.0)
    }
}
