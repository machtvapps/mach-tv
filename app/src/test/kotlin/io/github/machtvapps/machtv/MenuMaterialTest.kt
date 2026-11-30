package io.github.machtvapps.machtv

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuMaterialTest {
    private fun channels(pixel: Int) = intArrayOf((pixel shr 16) and 0xFF, (pixel shr 8) and 0xFF, pixel and 0xFF)

    @Test
    fun blackMirrorPeaksNearLevelTwentyFour() {
        val brightest = materialPixels(1920, 1080, false).maxOf { channels(it).max() }
        assertTrue("brightest $brightest", brightest in 22..26)
    }

    @Test
    fun blackMirrorIsDarkerAtTheCornerThanUnderItsOverheadLight() {
        val pixels = materialPixels(1920, 1080, false)
        val corner = channels(pixels[0]).sum()
        val overhead = channels(pixels[20 * 1920 + 806]).sum()
        assertTrue("corner $corner, overhead $overhead", corner < overhead)
    }

    @Test
    fun whiteFrostStaysLight() {
        val darkest = materialPixels(1920, 1080, true).minOf { channels(it).min() }
        assertTrue("darkest $darkest", darkest >= 120)
    }

    @Test
    fun materialIsTheSameEveryTime() {
        assertArrayEquals(materialPixels(640, 360, true), materialPixels(640, 360, true))
    }
}
