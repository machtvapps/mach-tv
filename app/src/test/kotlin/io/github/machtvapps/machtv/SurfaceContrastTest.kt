package io.github.machtvapps.machtv

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class SurfaceContrastTest {
    private val small = 4.5
    private val large = 3.0

    private val surfaces = mapOf(false to distinct(materialPixels(1920, 1080, false)), true to distinct(materialPixels(1920, 1080, true)))

    private fun distinct(pixels: IntArray) = pixels.map { it or (0xFF shl 24) }.distinct().toIntArray()

    private fun over(top: Color, below: Int): Int {
        val a = top.alpha
        fun mix(c: Float, b: Int) = (c * 255 * a + b * (1 - a)).roundToInt().coerceIn(0, 255)
        return (0xFF shl 24) or (mix(top.red, (below shr 16) and 0xFF) shl 16) or (mix(top.green, (below shr 8) and 0xFF) shl 8) or mix(top.blue, below and 0xFF)
    }

    private fun lum(c: Int) = luminanceOf((c shr 16) and 0xFF, (c shr 8) and 0xFF, c and 0xFF).toDouble()

    private fun ratio(a: Int, b: Int): Double {
        val x = lum(a)
        val y = lum(b)
        return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
    }

    private fun worst(day: Boolean, ink: Color, fill: Color? = null): Double = surfaces.getValue(day).minOf { pixel ->
        val ground = fill?.let { over(it, pixel) } ?: pixel
        ratio(over(ink, ground), ground)
    }

    private val failures = mutableListOf<String>()

    private fun check(name: String, day: Boolean, ink: Color, need: Double, fill: Color? = null) {
        val got = worst(day, ink, fill)
        if (got < need) failures += "${if (day) "Light" else "Dark"} $name: ${"%.2f".format(got)} < $need"
    }

    @org.junit.After
    fun noFailures() {
        assertTrue(failures.joinToString("; "), failures.isEmpty())
    }

    private fun screenInk(day: Boolean) = if (day) AppTheme.Light.palette.ink else AppTheme.Dark.palette.ink

    @Test
    fun rowTitlesMeetSmallText() {
        for (day in listOf(false, true)) check("row title", day, screenInk(day), small)
    }

    @Test
    fun idleTabLabelsMeetSmallText() {
        for (day in listOf(false, true)) {
            val capsule = if (day) DAY_CAPSULE else NIGHT_CAPSULE
            check("idle tab label", day, capsule.restInk.copy(alpha = NavIdle.alpha), small)
        }
    }

    @Test
    fun screenGlyphsMeetLargeText() {
        for (day in listOf(false, true)) check("glyph", day, screenInk(day), large)
    }

    @Test
    fun capsuleLabelsAtRestMeetSmallText() {
        for (day in listOf(false, true)) {
            val capsule = if (day) DAY_CAPSULE else NIGHT_CAPSULE
            check("capsule label", day, capsule.restInk, small, capsule.restFill)
        }
    }

    @Test
    fun menuInkMeetsSmallTextOnTheMaterialAndOnRows() {
        for (day in listOf(false, true)) {
            val menu = if (day) DAY_MENU else NIGHT_MENU
            check("menu ink", day, menu.ink, small)
            check("menu ink on a row", day, menu.ink, small, menu.rowTop)
            check("menu secondary", day, menu.secondary, small)
            check("menu secondary on a row", day, menu.secondary, small, menu.rowTop)
        }
    }

    @Test
    fun menuChevronsMeetLargeText() {
        for (day in listOf(false, true)) {
            val menu = if (day) DAY_MENU else NIGHT_MENU
            check("chevron", day, menu.chevron, large)
            check("chevron on a row", day, menu.chevron, large, menu.rowTop)
        }
    }

    @Test
    fun focusedPlaceholderMeetsSmallTextOnTheFocusFill() {
        for (menu in listOf(NIGHT_MENU, DAY_MENU)) {
            val fill = over(menu.focusFill, 0xFF000000.toInt())
            val got = ratio(over(placeholderInk(menu, 1f), fill), fill)
            if (got < small) failures += "${if (menu.day) "Light" else "Dark"} focused placeholder: ${"%.2f".format(got)} < $small"
        }
    }

    @Test
    fun overToArgbAgreesForOpaqueInk() {
        assertTrue(over(Color.White, 0xFF000000.toInt()) == Color.White.toArgb())
    }
}
