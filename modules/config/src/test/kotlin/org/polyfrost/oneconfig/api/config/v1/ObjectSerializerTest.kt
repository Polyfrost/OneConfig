/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.exceptions.SerializationException
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter
import java.awt.Color
import java.awt.Dimension
import java.util.Arrays
import java.util.function.Function

class ObjectSerializerTest {
    private val objectSerializer = ObjectSerializer.INSTANCE

    @Test
    fun testSerializePrimitives() {
        val intTest = objectSerializer.serialize(42, false, false)
        assertInstanceOf(Int::class.javaObjectType, intTest)
        assertEquals(42, intTest)

        val longTest = objectSerializer.serialize(42L, false, false)
        assertInstanceOf(Long::class.javaObjectType, longTest)
        assertEquals(42L, longTest)

        val floatTest = objectSerializer.serialize(42.69f, false, false)
        assertInstanceOf(Float::class.javaObjectType, floatTest)
        assertEquals(42.69f, floatTest)

        val doubleTest = objectSerializer.serialize(42.69, false, false)
        assertInstanceOf(Double::class.javaObjectType, doubleTest)
        assertEquals(42.69, doubleTest)

        val booleanTest = objectSerializer.serialize(true, false, false)
        assertInstanceOf(Boolean::class.javaObjectType, booleanTest)
        assertEquals(true, booleanTest)

        val stringTest = objectSerializer.serialize("test", false, false)
        assertInstanceOf(String::class.java, stringTest)
        assertEquals("test", stringTest)
    }

    @Test
    fun dontSerializeBullshit() {
        assertNull(ObjectSerializer.INSTANCE.serialize(Runnable { System.out.println("I'm a runnable!") }, true, true))

    }

    @Test
    fun testSerializePrimitiveArrays() {
        val pArray = intArrayOf(1, 2, 3, 4, 5)
        // boxed on purpose
        @Suppress("ArrayPrimitive")
        val array = arrayOf<Int>(1, 2, 3, 4, 5)

        val actuallyFuckingWorks = objectSerializer.serialize(array, false, false)
        assertInstanceOf(Array<Int>::class.java, actuallyFuckingWorks)
        assertArrayEquals(array, actuallyFuckingWorks as Array<*>)

        val canDoPrimitivesNoBoxing = objectSerializer.serialize(pArray, false, false)
        assertInstanceOf(IntArray::class.java, canDoPrimitivesNoBoxing)
        assertArrayEquals(pArray, canDoPrimitivesNoBoxing as IntArray)

        val getBoxPrimitives = objectSerializer.serialize(pArray, false, true)
        assertInstanceOf(Array<Int>::class.java, getBoxPrimitives)
        assertArrayEquals(array, getBoxPrimitives as Array<*>)

        val settingBoxOnAlreadyBoxedDoesNothing = objectSerializer.serialize(array, false, true)
        assertInstanceOf(Array<Int>::class.java, settingBoxOnAlreadyBoxedDoesNothing)
        assertArrayEquals(array, settingBoxOnAlreadyBoxedDoesNothing as Array<*>)

        val willMakeAListEvenIfBoxIsFalse = objectSerializer.serialize(array, true, false)
        assertInstanceOf(List::class.java, willMakeAListEvenIfBoxIsFalse)
        assertEquals(array.asList(), willMakeAListEvenIfBoxIsFalse)
    }

    @Test
    @Suppress("UNCHECKED_CAST") // the assertions above each cast establish that it is a map
    fun testColor() {
        val color = Color(20, 55, 3, 100)
        val colorTest = objectSerializer.serialize(color, false)
        assertInstanceOf(HashMap::class.java, colorTest)
        assertTrue((colorTest as HashMap<*, *>).containsKey("value"))
        assertInstanceOf(IntArray::class.java, colorTest["value"])
        assertTrue(colorTest.containsKey("class"))
        assertInstanceOf(String::class.java, (colorTest as Map<*, *>)["class"])
        assertEquals("java.awt.Color", colorTest["class"])
        assertArrayEquals(intArrayOf(20, 55, 3, 100), colorTest["value"] as IntArray)

        val deserializedColor = objectSerializer.deserialize(colorTest as Map<String, Any>)
        assertInstanceOf(Color::class.java, deserializedColor)
        assertEquals(color, deserializedColor)
    }

    // custom object with no registered adapter
    @Test
    @Suppress("UNCHECKED_CAST") // the assertions above each cast establish that it is a map
    fun testObject() {
        val dimension = Dimension(10, 20)
        val dimensionTest = objectSerializer.serialize(dimension, false, false)
        assertInstanceOf(HashMap::class.java, dimensionTest)
        assertTrue((dimensionTest as HashMap<*, *>).containsKey("class"))
        assertInstanceOf(String::class.java, (dimensionTest as Map<*, *>)["class"])
        assertEquals("java.awt.Dimension", dimensionTest["class"])
        assertTrue(dimensionTest.containsKey("width"))
        assertInstanceOf(Int::class.javaObjectType, dimensionTest["width"])
        assertEquals(10, dimensionTest["width"])
        assertTrue(dimensionTest.containsKey("height"))
        assertInstanceOf(Int::class.javaObjectType, dimensionTest["height"])
        assertEquals(20, dimensionTest["height"])

        // without the declared type the stored class name alone must not decide what gets built
        assertSame(dimensionTest, objectSerializer.deserialize(dimensionTest as Map<String, Any>))
        assertThrows(SerializationException::class.java) { objectSerializer.deserialize(dimensionTest, Color::class.java) }
        assertThrows(SerializationException::class.java) { objectSerializer.deserialize(dimensionTest, Any::class.java) }

        val deserializedDimension = objectSerializer.deserialize(dimensionTest, Dimension::class.java)
        assertInstanceOf(Dimension::class.java, deserializedDimension)
        assertEquals(dimension, deserializedDimension)
    }

    @Test
    fun testSerializePrimitiveMap() {
        val map = HashMap<String, Int>()
        map["test1"] = 1
        map["test2"] = 2
        map["test3"] = 3
        val mapTest = objectSerializer.serialize(map, true, false)
        assertInstanceOf(Map::class.java, mapTest)
        assertEquals(map, mapTest)
    }

    @Test
    fun testMapSerialization() {
        val map = HashMap<String, Any>()
        map["dimension"] = Dimension(10, 20)
        map["color"] = Color(20, 30, 40, 50)
        val mapTest = objectSerializer.serialize(map, true, false)
        assertInstanceOf(Map::class.java, mapTest)

        assertTrue((mapTest as Map<*, *>).containsKey("dimension"))
        val mapDimension = mapTest["dimension"]
        assertInstanceOf(Map::class.java, mapDimension)
        assertTrue((mapDimension as Map<*, *>).containsKey("class"))
        assertInstanceOf(String::class.java, mapDimension["class"])
        assertEquals("java.awt.Dimension", mapDimension["class"])
        assertTrue(mapDimension.containsKey("width"))
        assertInstanceOf(Int::class.javaObjectType, mapDimension["width"])
        assertEquals(10, mapDimension["width"])
        assertTrue(mapDimension.containsKey("height"))
        assertInstanceOf(Int::class.javaObjectType, mapDimension["height"])
        assertEquals(20, mapDimension["height"])

        assertTrue(mapTest.containsKey("color"))
        val mapColor = mapTest["color"]
        assertInstanceOf(Map::class.java, mapColor)
        assertTrue((mapColor as Map<*, *>).containsKey("class"))
        assertInstanceOf(String::class.java, mapColor["class"])
        assertEquals("java.awt.Color", mapColor["class"])
        assertTrue(mapColor.containsKey("value"))
        assertInstanceOf(IntArray::class.java, mapColor["value"])
        assertArrayEquals(intArrayOf(20, 30, 40, 50), mapColor["value"] as IntArray)
    }

    @Test
    @Suppress("UNCHECKED_CAST") // the assertions above each cast establish that it is a map
    fun testEnum() {
        val enumTest = objectSerializer.serialize(TestEnum.TEST1, false, false)
        assertInstanceOf(HashMap::class.java, enumTest)
        assertTrue((enumTest as HashMap<*, *>).containsKey("value"))
        assertInstanceOf(String::class.java, enumTest["value"])
        assertEquals("TEST1", enumTest["value"])
        assertTrue(enumTest.containsKey("class"))
        assertEquals(TestEnum::class.java.name, enumTest["class"])

        val deserializedEnum = objectSerializer.deserialize(enumTest as Map<String, Any>)
        assertInstanceOf(TestEnum::class.java, deserializedEnum)
        assertEquals(TestEnum.TEST1, deserializedEnum)
    }

    @Test
    @Suppress("UNCHECKED_CAST") // the assertions above each cast establish that it is a map
    fun testEnumWithBody() {
        val test = objectSerializer.serialize(BodyEnum.WITH_BODY, false, false)
        assertInstanceOf(HashMap::class.java, test)
        assertEquals(BodyEnum::class.java.name, (test as HashMap<*, *>)["class"])
        assertEquals("WITH_BODY", test["value"])
        assertEquals(BodyEnum.WITH_BODY, objectSerializer.deserialize(test as Map<String, Any>))
        // the type of an option whose class is taken from its first value
        assertEquals(BodyEnum.WITH_BODY, objectSerializer.deserialize(test, BodyEnum.WITH_BODY.javaClass))
    }

    @Test
    fun testNull() {
        val nullTest = objectSerializer.serialize(null, false, false)
        assertNull(nullTest)

        val deserializedNull = objectSerializer.deserialize(null)
        assertNull(deserializedNull)
    }

    @Test
    fun testOverwriteList() {
        val self = ArrayList<String?>(listOf("a", "b"))
        val input = ArrayList<String?>(listOf("c", "d", "e"))

        assertSame(self, ObjectSerializer.overwrite(self, input))
        assertEquals(input, self)
        assertFalse(self.contains(null))

        ObjectSerializer.overwrite(self, ArrayList<String?>(listOf("f")))
        assertEquals(listOf("f"), self)
    }

    private class ReadOnlyList(private val items: List<String>) : AbstractList<String>() {
        override val size: Int get() = items.size

        override fun get(index: Int): String = items[index]
    }

    private class ReadOnlyMap(override val entries: Set<Map.Entry<String, String>>) : AbstractMap<String, String>()

    @Test
    fun testOverwriteReadOnlyKotlinCollections() {
        assertThrows(SerializationException::class.java) { ObjectSerializer.overwrite(ReadOnlyList(listOf("a")), ReadOnlyList(listOf("b"))) }
        assertThrows(SerializationException::class.java) { ObjectSerializer.overwrite(ReadOnlyMap(mapOf("a" to "1").entries), ReadOnlyMap(mapOf("b" to "2").entries)) }
    }

    @Test
    fun testOverwriteMap() {
        val self = HashMap<String, String>()
        self["a"] = "1"
        val input = HashMap<String, String>()
        input["b"] = "2"
        input["c"] = "3"

        assertSame(self, ObjectSerializer.overwrite(self, input))
        assertEquals(input, self)
    }

    @Test
    fun testSerializeComplexCollectionFirstElement() {
        val `in` = Arrays.asList(Dimension(1, 2), Dimension(3, 4))

        val asArray = objectSerializer.serialize(`in`, false, false) as Array<*>
        for (element in asArray) {
            assertInstanceOf(Map::class.java, element, "every element must be serialized, not just the tail")
        }
        assertEquals("java.awt.Dimension", (asArray[0] as Map<*, *>)["class"])

        val asList = objectSerializer.serialize(`in`, true, false) as List<*>
        for (element in asList) {
            assertInstanceOf(Map::class.java, element, "every element must be serialized, not just the tail")
        }
        assertEquals("java.awt.Dimension", (asList[0] as Map<*, *>)["class"])
    }

    @Test
    fun testDontSerializeLambdas() {
        assertNull(objectSerializer.serialize(ObjectSerializerTest.TestCallback { "hi" }, false, false))
    }

    fun interface TestCallback {
        fun call(): String
    }

    enum class TestEnum {
        TEST1
    }

    enum class BodyEnum {
        WITH_BODY {
            override fun describe(): String = "body"
        };

        abstract fun describe(): String
    }

    class Tinted(val tint: Int) : Color(0) {
        companion object {
            init {
                ObjectSerializer.INSTANCE.registerTypeAdapter(TintedAdapter())
            }
        }
    }

    private class TintedAdapter : Adapter<Tinted, Int>() {
        override fun deserialize(`in`: Int): Tinted = Tinted(`in`)
        override fun serialize(`in`: Tinted): Int = `in`.tint
        override fun getTargetClass(): Class<Tinted> = Tinted::class.java
        override fun getOutputClass(): Class<Int> = Int::class.javaObjectType
    }

    @Test
    fun aSubclassMayRegisterItsOwnAdapterWhenItIsInitialized() {
        val saved = mapOf<String, Any>("class" to Tinted::class.java.name, "value" to 7)
        assertEquals(7, (objectSerializer.deserialize(saved, Color::class.java) as Tinted).tint)
    }

    class PlainShade : Color(0)

    @Test
    fun anAdapterOfAParentClassCannotStandInForTheTypeItself() {
        val saved = mapOf<String, Any>("class" to PlainShade::class.java.name, "value" to intArrayOf(1, 2, 3, 4))
        assertThrows(SerializationException::class.java) { objectSerializer.deserialize(saved, PlainShade::class.java) }
        assertEquals(Color(1, 2, 3, 4), objectSerializer.deserialize(saved, Color::class.java))
    }

    // as Hotwire does for the classes of a mod it runs as a copy, which are gone after a restart
    @Test
    @Suppress("UNCHECKED_CAST") // the assertions above each cast establish that it is a map
    fun classesAreSavedUnderTheNamesTheyAreFoundByLater() {
        val savedName = ObjectSerializer.savedName
        val runningClass = ObjectSerializer.runningClass
        ObjectSerializer.savedName = Function { type -> if (type === Renamed::class.java) {
            "own.Renamed"
        } else if (type === RenamedMode::class.java) "own.RenamedMode" else savedName.apply(type) }
        ObjectSerializer.runningClass = Function { name -> if (name == "own.Renamed") {
            Renamed::class.java
        } else if (name == "own.RenamedMode") RenamedMode::class.java else runningClass.apply(name) }
        try {
            val `in` = Renamed()
            `in`.mode = RenamedMode.FAST

            val saved = objectSerializer.serialize(`in`, false, false) as Map<String, Any>

            assertEquals("own.Renamed", saved["class"])
            assertEquals("own.RenamedMode", (saved["mode"] as Map<String, Any>)["class"])
            assertEquals(RenamedMode.FAST, (objectSerializer.deserialize(saved, Renamed::class.java) as Renamed).mode)
        } finally {
            ObjectSerializer.savedName = savedName
            ObjectSerializer.runningClass = runningClass
        }
    }

    private enum class RenamedMode {
        SLOW,
        // with a body, so it has a class of its own
        @Suppress("EmptyClassBlock")
        FAST {}
    }

    private class Renamed {
        var mode: RenamedMode = RenamedMode.SLOW
    }
}
