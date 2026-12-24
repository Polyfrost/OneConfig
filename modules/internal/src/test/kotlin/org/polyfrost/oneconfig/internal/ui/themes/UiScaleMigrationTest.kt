package org.polyfrost.oneconfig.internal.ui.themes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class UiScaleMigrationTest {
    private val exact1440p = 1.6564f
    private val grid1440p = 20f / 14f

    @Test
    fun `a custom scale keeps the size of the menu`() {
        assertEquals(140f, migratedUiScale(120f, exact1440p, grid1440p, usedExactFit = true))
        assertEquals(95f, migratedUiScale(80f, exact1440p, grid1440p, usedExactFit = true))
    }

    @Test
    fun `the default scale is kept`() {
        assertEquals(100f, migratedUiScale(100f, exact1440p, grid1440p, usedExactFit = true))
    }

    @Test
    fun `a custom scale waits for a window that changes it`() {
        assertNull(migratedUiScale(120f, 1.0179f, 1f, usedExactFit = true))
        assertNull(migratedUiScale(120f, 0.5526f, 0.5526f, usedExactFit = true))
        assertEquals(100f, migratedUiScale(100f, 0.5526f, 0.5526f, usedExactFit = true))
    }

    @Test
    fun `a scale that was already on the grid is kept`() {
        assertEquals(120f, migratedUiScale(120f, exact1440p, grid1440p, usedExactFit = false))
    }

    @Test
    fun `the result stays inside the slider`() {
        assertEquals(200f, migratedUiScale(190f, exact1440p, grid1440p, usedExactFit = true))
    }
}
