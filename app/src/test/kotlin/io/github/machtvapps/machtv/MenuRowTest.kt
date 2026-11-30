package io.github.machtvapps.machtv

import org.junit.Assert.assertEquals
import org.junit.Test

class MenuRowTest {
    @Test
    fun rowWithAnIconBoxIsFiftySix() {
        assertEquals(56f, menuRowHeight(glyph = true, trailing = RowTrailing.Chevron, line18 = 22f, line14 = 17f), 0f)
    }

    @Test
    fun rowWithACheckOrToggleIsFortySix() {
        assertEquals(46f, menuRowHeight(glyph = false, trailing = RowTrailing.Check, line18 = 22f, line14 = 17f), 0f)
        assertEquals(46f, menuRowHeight(glyph = false, trailing = RowTrailing.Toggle(true), line18 = 22f, line14 = 17f), 0f)
    }

    @Test
    fun plainRowGrowsByTheLargerLabelsLineHeight() {
        assertEquals(44f, menuRowHeight(glyph = false, trailing = RowTrailing.None, line18 = 22f, line14 = 17f), 0f)
        assertEquals(44f, menuRowHeight(glyph = false, trailing = RowTrailing.Value("Any"), line18 = 22f, line14 = 17f), 0f)
    }
}
