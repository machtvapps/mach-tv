package io.github.machtvapps.machtv

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppThemeTest {
    @Test
    fun missingThemeReadsAsDark() {
        assertEquals(AppTheme.Dark, parseTheme(null))
    }

    @Test
    fun storedThemesReadBack() {
        assertEquals(AppTheme.Light, parseTheme("light"))
        assertEquals(AppTheme.Dark, parseTheme("dark"))
    }

    @Test
    fun unknownThemeReadsAsDark() {
        assertEquals(AppTheme.Dark, parseTheme("sepia"))
    }

    @Test
    fun themeRowOffersLightThenDark() {
        assertEquals(listOf("Light", "Dark"), AppTheme.entries.map { it.label })
    }

    @Test
    fun lightInksInTheDayMenuInk() {
        val palette = AppTheme.Light.palette
        assertEquals(Color(0xFF15171B), palette.ink)
        assertEquals(Color.White, palette.focusInk)
        assertFalse(palette.shadow)
    }

    @Test
    fun darkKeepsWhiteInk() {
        val palette = AppTheme.Dark.palette
        assertEquals(Color.White, palette.ink)
        assertEquals(Color(0xDD000000), palette.focusInk)
        assertTrue(palette.shadow)
    }

    @Test
    fun lightShowsWhiteFrostAndDarkShowsBlackMirror() {
        assertTrue(AppTheme.Light.day)
        assertFalse(AppTheme.Dark.day)
    }

    @Test
    fun windowColoursMatchTheMaterialsBeforeTheyArePainted() {
        assertEquals(0xFFECEEF1.toInt(), AppTheme.Light.windowColor)
        assertEquals(0xFF050608.toInt(), AppTheme.Dark.windowColor)
    }
}
