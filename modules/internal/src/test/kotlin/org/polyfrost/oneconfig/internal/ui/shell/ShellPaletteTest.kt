package org.polyfrost.oneconfig.internal.ui.shell

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShellPaletteTest {
    private val palette = ShellPalette()

    @Test
    fun staysOpenOnlyOnThePageItWasOpenedFor() {
        palette.showFor("zoom", "mods")
        repeat(2) { palette.onPageChanged("mods") }
        assertTrue(palette.open)
        assertEquals("zoom", palette.query)

        palette.onPageChanged("themes")
        assertFalse(palette.open)
        assertEquals("", palette.query)
    }

    @Test
    fun aSecondHandoffStartsOver() {
        palette.showFor("zoom", "mods")
        val first = palette.handoff
        palette.showFor("armor", "mods")
        assertTrue(palette.handoff != first)
        assertEquals("armor", palette.query)
    }

    @Test
    fun closingItForgetsTheText() {
        palette.showFor("zoom", "mods")
        palette.toggle()
        assertFalse(palette.open)
        palette.toggle()
        assertEquals("", palette.query)
        palette.onPageChanged("mods")
        assertFalse(palette.open)
    }
}
