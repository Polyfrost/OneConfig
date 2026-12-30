package org.polyfrost.oneconfig.internal.ui.api.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties

class DropdownOptionDataTest {
    @Test
    fun blankLabelsKeepTheirPositionAlongsideValues() {
        val property = Properties.simple("preset", "Preset", null, "a", String::class.java)
        property.addMetadata("options", listOf("Red", "", "Blue", "Label Off"))
        property.addMetadata("optionValues", listOf("a", "b", "c", "off"))
        val data = DropdownOptionData(property)

        assertEquals(listOf("Red", "", "Blue", "Label Off"), data.options)
        assertEquals(listOf("a", "b", "c", "off"), data.optionValues)
    }
}
