package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import java.util.Arrays
import java.util.Collections

class CopyDefaultTest {
    @Test
    fun copiesLists() {
        val original = ArrayList<String>(Arrays.asList("one", "two"))
        // copyDefault returns Object for any container
        @Suppress("UNCHECKED_CAST") val copy = Config.copyDefault(List::class.java, original) as List<String>
        assertNotSame(original, copy)
        assertEquals(original, copy)
        original.clear()
        original.add("edited")
        assertEquals(Arrays.asList("one", "two"), copy)
    }

    @Test
    fun copiesArrays() {
        val original: Array<String> = arrayOf("one", "two")
        val copy = assertInstanceOf(Array<String>::class.java, Config.copyDefault(Array<String>::class.java, original))
        assertNotSame(original, copy)
        assertEquals(Array<String>::class.java, copy.javaClass)
        original[0] = "edited"
        assertEquals("one", copy[0])
    }

    @Test
    fun copiesPrimitiveArrays() {
        val original: IntArray = intArrayOf(1, 2)
        val copy = Config.copyDefault(IntArray::class.java, original) as IntArray
        assertNotSame(original, copy)
        original[0] = 9
        assertEquals(1, copy[0])
    }

    @Test
    fun copiesMaps() {
        val original = LinkedHashMap<String, String>()
        original["a"] = "1"
        val copy = Config.copyDefault(Map::class.java, original) as Map<*, *>
        assertNotSame(original, copy)
        original.clear()
        assertEquals(1, copy.size)
    }

    @Test
    fun copiesUnmodifiableCollectionsToAWritableOne() {
        val original = Collections.unmodifiableList(ArrayList<String>(Arrays.asList("one")))
        // copyDefault returns Object for any container
        @Suppress("UNCHECKED_CAST") val copy = Config.copyDefault(List::class.java, original) as List<String>
        assertNotSame(original, copy)
        assertEquals(original, copy)
    }

    @Test
    @Suppress("UNCHECKED_CAST") // a copy has the type of what it was made from
    fun copiesEntriesInsideContainers() {
        val inner = ArrayList<String>(Arrays.asList("one"))
        val original = ArrayList<List<String>>(Collections.singletonList(inner))
        val copy = Config.copyDefault(List::class.java, original) as List<List<String>>
        assertNotSame(inner, copy[0])
        inner.add("edited")
        assertEquals(Collections.singletonList("one"), copy[0])
    }

    @Test
    @Suppress("UNCHECKED_CAST") // a copy has the type of what it was made from
    fun copiesValuesInsideMaps() {
        val inner = ArrayList<String>(Arrays.asList("one"))
        val original = LinkedHashMap<String, List<String>>()
        original["a"] = inner
        val copy = Config.copyDefault(Map::class.java, original) as Map<String, List<String>>
        assertNotSame(inner, copy["a"])
        inner.add("edited")
        assertEquals(Collections.singletonList("one"), copy["a"])
    }

    @Test
    fun copiesEntriesInsideObjectArrays() {
        val inner: Array<String> = arrayOf("one")
        val original: Array<Array<String>> = arrayOf(inner)
        val copy = assertInstanceOf(Array<Array<String>>::class.java, Config.copyDefault(Array<Array<String>>::class.java, original))
        assertNotSame(inner, copy[0])
        inner[0] = "edited"
        assertEquals("one", copy[0][0])
    }

    @Test
    fun leavesSimpleValuesAlone() {
        val value = "one"
        assertSame(value, Config.copyDefault(String::class.java, value))
    }
}
