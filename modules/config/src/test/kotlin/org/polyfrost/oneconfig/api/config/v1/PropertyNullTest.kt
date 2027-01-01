package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import java.awt.Point

class PropertyNullTest {
    class Holder {
        @JvmField var array: IntArray? = intArrayOf(1, 2)
        @JvmField var list: MutableList<String>? = arrayListOf("a")
        @JvmField var map: MutableMap<String, Int>? = hashMapOf("a" to 1)
        @JvmField var custom: Point? = Point(1, 1)
    }

    private val holder = Holder()

    private fun option(name: String): Property<Any> =
        Properties.field(name, null, Holder::class.java.getDeclaredField(name), holder)

    @Test
    fun aMutableValueCanBeSetToNull() {
        for (name in listOf("array", "list", "map", "custom")) {
            val prop = option(name)
            prop.setAsReferential(null)
            assertNull(prop.get(), name)
        }
    }

    @Test
    fun rejectingNullKeepsTheObject() {
        val before = holder.array
        val prop = option("array")
        prop.addCallback { _ -> true }
        prop.setAsReferential(null)
        assertSame(before, holder.array)
        assertArrayEquals(intArrayOf(1, 2), holder.array)
    }
}
