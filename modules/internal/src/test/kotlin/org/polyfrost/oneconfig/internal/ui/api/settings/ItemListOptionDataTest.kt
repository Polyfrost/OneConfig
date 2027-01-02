package org.polyfrost.oneconfig.internal.ui.api.settings

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import java.util.LinkedList

class ItemListOptionDataTest {
    @Test
    fun normalizesAndPreservesArrayStorage() {
        val property = Properties.simple(
                "items",
                "Items",
                null,
                arrayOf(" minecraft:diamond ", "", "minecraft:diamond", "example:missing"),
                Array<String>::class.java
        )
        val data = ItemListOptionData(property)

        assertEquals(listOf("minecraft:diamond", "example:missing"), data.ids())

        data.setIds(listOf("minecraft:apple", "minecraft:ender_pearl"))
        assertArrayEquals(arrayOf("minecraft:apple", "minecraft:ender_pearl"), property.get())
    }

    @Test
    @Suppress("UNCHECKED_CAST") // Properties.simple types a list option by its runtime class
    fun normalizesAndPreservesListStorage() {
        val property = Properties.simple(
                "items",
                "Items",
                null,
                ArrayList<String>(listOf("minecraft:apple")),
                List::class.java
        ) as Property<*>
        val data = ItemListOptionData(property)

        data.setIds(listOf(" minecraft:diamond ", "minecraft:diamond", "example:missing"))

        assertInstanceOf(List::class.java, property.get())
        assertEquals(listOf("minecraft:diamond", "example:missing"), property.get())
    }

    @Test
    fun preservesAConcreteListFieldType() {
        val holder = ConcreteListHolder()
        val property = Properties.field<Any?>(
                null,
                null,
                ConcreteListHolder::class.java.getDeclaredField("items"),
                holder
        )
        val data = ItemListOptionData(property)

        data.setIds(listOf("minecraft:diamond", "minecraft:apple"))

        assertInstanceOf(LinkedList::class.java, holder.items)
        assertEquals(listOf("minecraft:diamond", "minecraft:apple"), holder.items)
    }

    private class ConcreteListHolder {
        // the test needs a list type the option has to convert
         var items = LinkedList<String>(listOf("minecraft:stone"))
    }
}
