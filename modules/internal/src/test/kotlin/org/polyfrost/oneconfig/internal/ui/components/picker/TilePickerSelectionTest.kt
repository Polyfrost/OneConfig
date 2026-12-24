package org.polyfrost.oneconfig.internal.ui.components.picker

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.ui.v1.components.PickerEntry
import org.polyfrost.oneconfig.api.ui.v1.components.toggleEntry
import org.polyfrost.oneconfig.internal.ui.components.picker.canSelect
import org.polyfrost.oneconfig.internal.ui.components.picker.filterEntries
import org.polyfrost.oneconfig.internal.ui.components.picker.fittedGridHeight

class TilePickerSelectionTest {
    private class Tag(override val id: String, override val displayName: String) : PickerEntry

    private val tags = listOf(
        Tag("example:red_tag", "Crimson Tag"),
        Tag("example:blue_tag", "Azure Tag"),
        Tag("other:green_tag", "Leaf Tag")
    )

    @Test
    fun searchesAnyEntryTypeByNameAndIdTerms() {
        assertEquals(listOf(tags[1]), filterEntries(tags, "azure"))
        assertEquals(listOf(tags[2]), filterEntries(tags, "other tag"))
        assertEquals(tags, filterEntries(tags, "  "))
    }

    @Test
    fun togglesAndHonorsSingleAndMultipleLimits() {
        assertEquals(listOf("example:blue_tag"), toggleEntry(listOf("example:red_tag"), "example:blue_tag", 1))
        assertEquals(emptyList<String>(), toggleEntry(listOf("example:red_tag"), "example:red_tag", 1))
        assertEquals(
            listOf("example:red_tag"),
            toggleEntry(listOf("example:red_tag", "example:blue_tag"), "example:blue_tag", 2)
        )
        assertEquals(
            listOf("example:red_tag", "example:blue_tag"),
            toggleEntry(listOf("example:red_tag", "example:blue_tag"), "other:green_tag", 2)
        )
        assertEquals(emptyList<String>(), toggleEntry(listOf("example:red_tag", "example:red_tag"), "example:red_tag", 0))
        assertEquals(emptyList<String>(), toggleEntry(listOf(" example:red_tag ", ""), "example:red_tag", 0))
        assertEquals(
            listOf("example:red_tag", "example:blue_tag"),
            toggleEntry(listOf(" example:red_tag ", "", " "), "example:blue_tag", 2)
        )
        assertEquals(listOf("example:red_tag"), toggleEntry(listOf("example:red_tag"), " ", 1))
        assertEquals(emptyList<String>(), toggleEntry(listOf("example:red_tag"), " example:red_tag ", 0))
    }

    @Test
    fun keepsSelectedEntriesClickableWhenFull() {
        val full = listOf("example:red_tag", "example:blue_tag")
        assertTrue(canSelect(full, "example:red_tag", 2))
        assertFalse(canSelect(full, "other:green_tag", 2))
        assertTrue(canSelect(full, "other:green_tag", 0))
    }

    @Test
    fun fitsGridHeightToTheEntriesUpToTheCap() {
        val width = 218 + 12 * 2
        assertEquals(50, fittedGridHeight(3, width, 44, 6, 12, 300))
        assertEquals(50 * 2 + 6, fittedGridHeight(5, width, 44, 6, 12, 300))
        assertEquals(300, fittedGridHeight(100, width, 44, 6, 12, 300))
        assertEquals(0, fittedGridHeight(0, width, 44, 6, 12, 300))
        assertEquals(51 * 2 + 6, fittedGridHeight(5, width + 1, 44, 6, 12, 300))
        assertEquals(26 * 2 + 6, fittedGridHeight(2, 50, 44, 6, 12, 300))
    }
}
