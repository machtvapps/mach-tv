package io.github.machtvapps.machtv.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ActionTest {
    @Test
    fun videoParamsChangedMatchesTheCoreAction() {
        assertEquals(
            """{"action":"Player","args":{"action":"VideoParamsChanged","args":{"videoParams":{"hash":null,"size":null,"filename":null}}}}""",
            Action.PlayerVideoParamsChanged.toJson().toString(),
        )
    }
}
