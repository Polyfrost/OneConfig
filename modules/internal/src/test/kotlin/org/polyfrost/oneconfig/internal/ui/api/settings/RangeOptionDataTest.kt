package org.polyfrost.oneconfig.internal.ui.api.settings

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import kotlin.Pair

class RangeOptionDataTest {
    @Test
    fun readClampsAPairStoredOutsideTheBounds() {
        val property = bounded(Properties.simple("range", "Range", null, intArrayOf(-5, 500), IntArray::class.java))
        val data = RangeOptionData(property, RangeOptionData.Style.Spinner)

        assertEquals(Pair<Float, Float>(0f, 100f), data.read())
    }

    @Test
    fun rangesClampValuesStoredOutsideTheBounds() {
        val property = bounded(Properties.simple("ranges", "Ranges", null, intArrayOf(-5, 10, 50, 500), IntArray::class.java))
        val data = RangeListOptionData(property, RangeOptionData.Style.Spinner)

        assertEquals(listOf(Pair<Float, Float>(0f, 10f), Pair<Float, Float>(50f, 100f)), data.ranges())
    }

    @Test
    fun singleRangesAndRangeListsRoundWholeNumbersTheSameWay() {
        val single = bounded(Properties.simple("range", "Range", null, intArrayOf(0, 0), IntArray::class.java))
        RangeOptionData(single, RangeOptionData.Style.Spinner).write(10.7f, 20.5f)

        val list = bounded(Properties.simple("ranges", "Ranges", null, IntArray(0), IntArray::class.java))
        RangeListOptionData(list, RangeOptionData.Style.Spinner).setRanges(listOf(Pair<Float, Float>(10.7f, 20.5f)))

        assertArrayEquals(intArrayOf(11, 21), single.get())
        assertArrayEquals(intArrayOf(11, 21), list.get())
    }

    @Test
    @Suppress("UNCHECKED_CAST") // Properties.simple types a list option by its runtime class
    fun boxedAndLongStorageRoundsRatherThanTruncates() {
        val boxed = bounded(Properties.simple("boxed", "Boxed", null, ArrayList<Int>(listOf(0, 0)), List::class.java) as Property<*>)
        RangeOptionData(boxed, RangeOptionData.Style.Spinner).write(10.7f, 20.2f)

        val longs = bounded(Properties.simple("longs", "Longs", null, longArrayOf(0, 0), LongArray::class.java))
        RangeOptionData(longs, RangeOptionData.Style.Spinner).write(10.7f, 20.2f)

        assertEquals(listOf(11, 20), boxed.get())
        assertArrayEquals(longArrayOf(11, 20), longs.get())
    }

    private companion object {

        private fun <T> bounded(property: Property<T>): Property<T> {
            property.addMetadata("min", 0f)
            property.addMetadata("max", 100f)
            return property
        }
    }
}
