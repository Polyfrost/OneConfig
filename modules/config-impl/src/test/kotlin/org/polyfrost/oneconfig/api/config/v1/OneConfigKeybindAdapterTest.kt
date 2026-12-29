package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.OneConfigKeybindAdapter
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.KeybindCodec

class OneConfigKeybindAdapterTest {
    private val adapter = OneConfigKeybindAdapter(TestCodec())

    @Test
    fun writesKeyNames() {
        val keybind = OneConfigKeybind(intArrayOf(4), null, 2.toByte(), 1L) { _ -> true }

        val serialized = adapter.serialize(keybind)

        assertEquals(listOf("key.keyboard.a"), serialized["keyCodes"])
        assertNull(serialized["mouseBtns"])
        assertEquals(2.toByte(), serialized["mods"])
        assertEquals(1L, serialized["durationNanos"])
    }

    @Test
    fun readsKeyNames() {
        val serialized = HashMap<String, Any>()
        serialized["keyCodes"] = listOf("key.keyboard.a")
        serialized["mouseBtns"] = listOf("key.mouse.left")

        val keybind = adapter.deserialize(serialized)

        assertArrayEquals(intArrayOf(4), keybind.keyCodes)
        assertArrayEquals(intArrayOf(1), keybind.mouseBtns)
        assertEquals(0.toByte(), keybind.mods)
        assertEquals(0L, keybind.durationNanos)
    }

    @Test
    fun migratesGlfwInputs() {
        val serialized = HashMap<String, Any>()
        serialized["keyCodes"] = listOf(65)
        serialized["mouseBtns"] = listOf(0)

        val keybind = adapter.deserialize(serialized)

        assertArrayEquals(intArrayOf(4), keybind.keyCodes)
        assertArrayEquals(intArrayOf(1), keybind.mouseBtns)
        assertEquals(0.toByte(), keybind.mods)
        assertEquals(0L, keybind.durationNanos)
    }

    @Test
    fun readsArraysAsWellAsLists() {
        val serialized = HashMap<String, Any>()
        serialized["keyCodes"] = intArrayOf(65) // numeric entries are still migrated from the legacy GLFW codes
        serialized["mouseBtns"] = arrayOf<Any>("key.mouse.left")

        val keybind = adapter.deserialize(serialized)

        assertArrayEquals(intArrayOf(4), keybind.keyCodes)
        assertArrayEquals(intArrayOf(1), keybind.mouseBtns)
    }

    @Test
    fun keepsUnsupportedInputsInactiveInsteadOfThrowing() {
        val serialized = HashMap<String, Any>()
        serialized["keyCodes"] = listOf("key.keyboard.a", "key.keyboard.nonsense", true)

        val keybind = adapter.deserialize(serialized)

        assertArrayEquals(intArrayOf(4), keybind.keyCodes)
        assertEquals(listOf("key.keyboard.nonsense", true), keybind.unresolvedKeyInputs)
    }

    @Test
    fun unsupportedInputsSurviveARoundTrip() {
        val serialized = HashMap<String, Any>()
        serialized["keyCodes"] = listOf("key.keyboard.a", "key.keyboard.nonsense")
        serialized["mouseBtns"] = listOf("key.mouse.9")

        val keybind = adapter.deserialize(serialized)
        val reserialized = adapter.serialize(keybind)

        assertEquals(listOf("key.keyboard.a", "key.keyboard.nonsense"), reserialized["keyCodes"])
        assertEquals(listOf("key.mouse.9"), reserialized["mouseBtns"])
    }

    @Test
    fun roundTripsRawCodesWithoutACodec() {
        val noCodec = OneConfigKeybindAdapter() // no KeybindCodec service on this classpath
        val keybind = OneConfigKeybind(intArrayOf(4), null, 0.toByte(), 0L) { _ -> true }

        val serialized = noCodec.serialize(keybind)

        assertEquals(listOf(4), serialized["keyCodes"])
        assertArrayEquals(intArrayOf(4), noCodec.deserialize(serialized).keyCodes)
    }

    @Test
    fun deserializesBindNotInScreen() {
        val serialized = HashMap<String, Any>()
        serialized["class"] = BindNotInScreen::class.java.name
        serialized["keyCodes"] = listOf("key.keyboard.a")

        assertInstanceOf(BindNotInScreen::class.java, adapter.deserialize(serialized))
    }

    private class TestCodec : KeybindCodec {
        override fun keyName(code: Int): String? = if (code == 4) "key.keyboard.a" else null

        override fun keyCode(name: String): Int? = if ("key.keyboard.a" == name) 4 else null

        override fun mouseName(button: Int): String? = if (button == 1) "key.mouse.left" else null

        override fun mouseButton(name: String): Int? = if ("key.mouse.left" == name) 1 else null

        override fun legacyKeyName(glfwCode: Int): String? = if (glfwCode == 65) "key.keyboard.a" else null

        override fun legacyMouseName(glfwButton: Int): String? = if (glfwButton == 0) "key.mouse.left" else null
    }
}
