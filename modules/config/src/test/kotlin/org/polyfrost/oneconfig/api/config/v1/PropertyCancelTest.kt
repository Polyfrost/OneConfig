package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PropertyCancelTest {
    class Size(@JvmField var width: Int, @JvmField var tags: List<String>)

    class Holder {
        @JvmField var numbers: IntArray = intArrayOf(1, 2)
        @JvmField var list: MutableList<String> = arrayListOf("a")
        @JvmField var fixed: List<String> = listOf("a", "b")
        @JvmField var map: MutableMap<String, Int> = hashMapOf("a" to 1)
        @JvmField var size: Size = Size(1, listOf("a"))
        @JvmField var none: IntArray? = null

        companion object {
            @JvmField val FINAL: MutableList<String> = arrayListOf("a")
        }
    }

    private val holder = Holder()

    private fun <T : Any> reject(name: String, value: T) {
        val field = Holder::class.java.getDeclaredField(name)
        val prop = Properties.field<T>(name, null, field, holder)
        val before = field.get(holder)
        prop.addCallback { true }
        assertTrue(prop.setReferential(value))
        assertSame(before, field.get(holder))
    }

    // these are written into the object the field holds, as mods can keep a reference to it
    @Test
    fun aRejectedValueDoesNotStayInTheFieldsObject() {
        reject("numbers", intArrayOf(3, 4))
        assertArrayEquals(intArrayOf(1, 2), holder.numbers)
        reject("numbers", intArrayOf(3, 4, 5))
        assertArrayEquals(intArrayOf(1, 2), holder.numbers)
        reject("list", arrayListOf("a", "b"))
        assertEquals(listOf("a"), holder.list)
        reject("fixed", listOf("c", "d"))
        assertEquals(listOf("a", "b"), holder.fixed)
        reject("map", hashMapOf("b" to 2))
        assertEquals(mapOf("a" to 1), holder.map)
        reject("size", Size(2, listOf("b")))
        assertEquals(1, holder.size.width)
        assertEquals(listOf("a"), holder.size.tags)
        reject("none", intArrayOf(1))
        reject("FINAL", arrayListOf("b"))
        assertEquals(listOf("a"), Holder.FINAL)
    }
}
