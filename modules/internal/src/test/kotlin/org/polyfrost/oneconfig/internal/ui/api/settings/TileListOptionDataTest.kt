package org.polyfrost.oneconfig.internal.ui.api.settings

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties

class TileListOptionDataTest {
    @Test
    fun readsListMetadataAndKeepsIdsAsGiven() {
        val property = Properties.simple(
            "swatches",
            "Swatches",
            null,
            arrayOf(" test:red ", "", "test:red", "blue"),
            Array<String>::class.java
        )
        property.addMetadata("maxEntries", 3)
        property.addMetadata("reorderable", false)
        val data = TileListOptionData(property)

        assertEquals(listOf("test:red", "blue"), data.ids())
        assertEquals(3, data.maxEntries)
        assertEquals(false, data.reorderable)

        data.setIds(listOf("test:green", "test:green", "test:blue"))
        assertArrayEquals(arrayOf("test:green", "test:blue"), property.get())
    }
}
