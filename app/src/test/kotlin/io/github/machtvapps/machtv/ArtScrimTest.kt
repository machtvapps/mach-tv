package io.github.machtvapps.machtv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtScrimTest {
    private fun flat(rgb: Int) = IntArray(16) { 0xFF000000.toInt() or rgb }

    private fun whiteRatio(level: Int): Double = 1.05 / (luminanceOf(level, level, level) + 0.05)

    private fun dimmed(alpha: Int) = Math.round(255 * (1 - alpha / 255f))

    @Test
    fun blackArtNeedsNoScrim() {
        assertEquals(0, scrimFor(flat(0x000000), small = true))
    }

    @Test
    fun whiteArtUnderSmallTextDeepensToFourAndAHalf() {
        val alpha = scrimFor(flat(0xFFFFFF), small = true)
        assertTrue("alpha $alpha", whiteRatio(dimmed(alpha)) >= 4.5)
        assertTrue("alpha ${alpha - 1} also passes", whiteRatio(dimmed(alpha - 1)) < 4.5)
    }

    @Test
    fun largeTextNeedsLessThanSmallText() {
        assertTrue(scrimFor(flat(0xFFFFFF), small = false) < scrimFor(flat(0xFFFFFF), small = true))
    }

    @Test
    fun cropWindowOfAPosterInAWideCardIsItsMiddleBand() {
        val window = CropWindow.of(300, 450, 284f, 160f)
        assertEquals(0f, window.left, 0.001f)
        assertEquals(1f, window.right, 0.001f)
        assertEquals(0.312f, window.y(0f), 0.002f)
        assertEquals(0.688f, window.y(1f), 0.002f)
    }

    @Test
    fun cropWindowOfAMatchingImageIsTheWholeImage() {
        val window = CropWindow.of(1920, 1080, 960f, 540f)
        assertEquals(0.25f, window.x(0.25f), 0.0001f)
        assertEquals(0.75f, window.y(0.75f), 0.0001f)
    }
}
