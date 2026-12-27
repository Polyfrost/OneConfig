package org.polyfrost.oneconfig.internal.ui.components.effect

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.ui.v1.catalog.normalizeEffectId
import org.polyfrost.oneconfig.api.ui.v1.catalog.normalizeEffectIds
import org.polyfrost.oneconfig.internal.ui.api.settings.EffectListOptionData

class EffectIdTest {
    @Test
    fun namespacesBareIdsAndKeepsModdedOnes() {
        assertEquals("minecraft:speed", normalizeEffectId(" Speed "))
        assertEquals("minecraft:speed", normalizeEffectId("minecraft:speed"))
        assertEquals("example:rage", normalizeEffectId("example:rage"))
        assertEquals("", normalizeEffectId("  "))
    }

    @Test
    fun normalizesBlankDuplicateAndBareIdsWithoutReordering() {
        assertEquals(
            listOf("minecraft:speed", "example:rage"),
            normalizeEffectIds(listOf("speed", "", "minecraft:speed", "example:rage"))
        )
    }

    @Test
    fun optionDataNamespacesStoredIds() {
        val property = Properties.simple(
            "effects",
            "Effects",
            null,
            arrayOf("speed", "minecraft:speed", "example:rage"),
            Array<String>::class.java
        )
        val data = EffectListOptionData(property)

        assertEquals(listOf("minecraft:speed", "example:rage"), data.ids())

        data.setIds(listOf("night_vision", "minecraft:haste"))
        assertArrayEquals(arrayOf("minecraft:night_vision", "minecraft:haste"), property.get())
    }
}
