package io.github.machtvapps.machtv

import androidx.compose.ui.graphics.Color
import io.github.machtvapps.machtv.core.Subtitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleSettingsTest {
    private val subtitles = listOf(Subtitle("1", "spa", "a"), Subtitle("2", "eng", "b"), Subtitle("3", "eng", "c"))

    @Test
    fun noCodeBelongsToTwoLanguages() {
        val codes = LANGUAGES.flatMap { it.aliases + it.code }
        assertEquals(codes.size, codes.toSet().size)
        assertEquals(codes.map { it.lowercase() }, codes)
    }

    @Test
    fun everyOpenSubtitlesLanguageIsOffered() {
        val served = (
            "ara ben bos bul cat ces dan deu ell eng est eus fas fin fra glg heb hin hrv hun ind ita jpn lav lit mal mkd " +
                "nld nor pob pol por ron rus slk slv spa sqi srp swe tha tur ukr vie zho zht"
            ).split(" ")
        assertEquals(emptyList<String>(), served.filter { code -> LANGUAGES.none { sameLanguage(it.code, code) } })
        assertEquals(served.size, served.map { languageName(it, "Off") }.toSet().size)
    }

    @Test
    fun languagesMatchAcrossCodeForms() {
        assertTrue(sameLanguage("fre", "fr"))
        assertTrue(sameLanguage("fra", "fre"))
        assertTrue(sameLanguage("en-US", "eng"))
        assertTrue(sameLanguage("mkd", "mac"))
        assertTrue(sameLanguage("pob", "pt-BR"))
        assertTrue(sameLanguage("por", "pt-PT"))
        assertTrue(sameLanguage("zht", "zh-TW"))
        assertFalse(sameLanguage("por", "pt-BR"))
        assertFalse(sameLanguage("chi", "zh-Hant"))
        assertFalse(sameLanguage("hrv", "srp"))
        assertFalse(sameLanguage("eng", "spa"))
        assertFalse(sameLanguage(null, "eng"))
    }

    @Test
    fun languageNames() {
        assertEquals("English", languageName("eng", "Off"))
        assertEquals("French", languageName("fr", "Off"))
        assertEquals("Off", languageName(null, "Off"))
        assertEquals("xyz", languageName("xyz", "Off"))
    }

    @Test
    fun optionsCarryCoreValues() {
        assertEquals(listOf(75, 100, 125, 150), SubtitleSize.entries.map { it.percent })
        assertEquals(listOf("#FFFFFFFF", "#FFFF00FF"), SubtitleColour.entries.map { it.value })
        assertEquals(listOf("#00000000", "#00000099", "#000000FF"), SubtitleBackground.entries.map { it.value })
    }

    @Test
    fun parsesRgba() {
        assertEquals(Color(255, 255, 0, 255), parseRgba("#FFFF00FF"))
        assertEquals(Color(0, 0, 0, 0x99), parseRgba("#00000099"))
        assertNull(parseRgba("white"))
    }

    @Test
    fun attachesTheFirstAddonSubtitleInTheLanguage() {
        assertEquals(AutoSubtitle("eng", subtitles[1]), autoSubtitle("eng", null, listOf(null, "es"), subtitles, addonsSettled = false))
    }

    @Test
    fun attachesNothingWhenEmbeddedMatchesOrSubtitlesAreOff() {
        assertNull(autoSubtitle("eng", null, listOf("en"), subtitles, addonsSettled = true))
        assertNull(autoSubtitle(null, null, emptyList(), subtitles, addonsSettled = true))
        assertNull(autoSubtitle("jpn", null, emptyList(), subtitles, addonsSettled = true))
    }

    @Test
    fun theFirstLanguageWinsOverTheFallback() {
        assertEquals(AutoSubtitle("spa", subtitles[0]), autoSubtitle("spa", "eng", listOf("en"), subtitles, addonsSettled = true))
        assertNull(autoSubtitle("jpn", "eng", listOf("en", "ja"), subtitles, addonsSettled = true))
    }

    @Test
    fun theFallbackWaitsForEveryAddon() {
        assertNull(autoSubtitle("jpn", "eng", emptyList(), subtitles, addonsSettled = false))
        assertNull(autoSubtitle("jpn", "eng", listOf("en"), subtitles, addonsSettled = false))
        assertEquals(AutoSubtitle("eng", subtitles[1]), autoSubtitle("jpn", "eng", emptyList(), subtitles, addonsSettled = true))
    }

    @Test
    fun anEmbeddedFallbackWinsOverAnAddonOne() {
        assertEquals(AutoSubtitle("eng", null), autoSubtitle("jpn", "eng", listOf("en"), subtitles, addonsSettled = true))
    }

    @Test
    fun aFallbackFoundNowhereOrWithSubtitlesOffPicksNothing() {
        assertNull(autoSubtitle("jpn", "kor", listOf("en"), subtitles, addonsSettled = true))
        assertNull(autoSubtitle(null, "eng", listOf("en"), subtitles, addonsSettled = true))
    }
}
