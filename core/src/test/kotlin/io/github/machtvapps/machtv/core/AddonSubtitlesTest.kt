package io.github.machtvapps.machtv.core

import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddonSubtitlesTest {
    private fun subtitles(content: Loadable?) = AddonSubtitles(ResourceRequest("base", ResourcePath("subtitles", "movie", "tt1")), content)

    @Test
    fun aRequestSettlesWhenItIsAnsweredOrFails() {
        assertTrue(subtitles(Loadable("Ready")).settled())
        assertTrue(subtitles(Loadable("Err")).settled())
        assertFalse(subtitles(Loadable("Loading")).settled())
        assertFalse(subtitles(null).settled())
    }

    @Test
    fun anEmptyListSettlesOnlyOnceVideoParamsAreKnown() {
        assertFalse(PlayerState().subtitlesSettled())
        assertTrue(PlayerState(videoParams = JsonObject(emptyMap())).subtitlesSettled())
    }

    @Test
    fun aListSettlesWhenEveryAddonHasAnswered() {
        val ready = subtitles(Loadable("Ready"))
        assertTrue(PlayerState(subtitles = listOf(ready)).subtitlesSettled())
        assertFalse(PlayerState(subtitles = listOf(ready, subtitles(Loadable("Loading")))).subtitlesSettled())
    }
}
