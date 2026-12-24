package org.polyfrost.oneconfig.internal.ui.themes

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class UiScaleMigrationTest {
    private val exact1440p = 1.6564f
    private val grid1440p = 20f / 14f

    @Test
    fun `a custom scale keeps the size of the menu`() {
        assertEquals(140f, migratedUiScale(120f, exact1440p, grid1440p))
        assertEquals(95f, migratedUiScale(80f, exact1440p, grid1440p))
    }

    @Test
    fun `a custom scale waits for a window that changes it`() {
        assertNull(migratedUiScale(120f, 1.0179f, 1f))
        assertNull(migratedUiScale(120f, 0.5526f, 0.5526f))
        assertNull(migratedUiScale(122f, 1.0179f, 1f))
        assertNull(migratedUiScale(122f, 0.5526f, 0.5526f))
    }

    @Test
    fun `the result stays inside the slider`() {
        assertEquals(200f, migratedUiScale(190f, exact1440p, grid1440p))
    }
}
