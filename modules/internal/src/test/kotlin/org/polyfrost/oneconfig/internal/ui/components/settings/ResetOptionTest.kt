package org.polyfrost.oneconfig.internal.ui.components.settings

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.applyShareCode
import org.polyfrost.oneconfig.api.config.v1.toShareCode
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedProperty

class ResetOptionTest {
    private fun bind(vararg keys: Int) = OneConfigKeybind(keys, null, KeyModifiers.NONE, 0L) { true }

    private fun <T : Any> option(id: String, value: T, default: T?): Property<T> =
        Properties.simple(id, null, null, value, value.javaClass).also { if (default != null) it.addMetadata("default", default) }

    private fun changed(prop: Property<*>) = withLinkedOptions(prop).any(::optionDiffersFromDefault)

    @Test
    fun aKeybindResetsItsLinkedOptions() {
        val linked = option("linked", 2, 1)
        val key = option("key", bind(66), bind(65)).also { it.addMetadata("resetWith", listOf(linked)) }

        resetOption(key)

        assertArrayEquals(intArrayOf(65), key.get()?.keyCodes)
        assertEquals(1, linked.get())
        assertFalse(changed(key))
    }

    @Test
    fun aKeybindWithoutADefaultKeepsItsKeysWhenALinkedOptionResets() {
        val linked = option("linked", 2, 1)
        val key = option("key", bind(65), null).also { it.addMetadata("resetWith", listOf(linked)) }

        resetOption(key)

        assertArrayEquals(intArrayOf(65), key.get()?.keyCodes)
        assertEquals(1, linked.get())
    }

    @Test
    fun aSettingSharedByHudsResetsEachToItsOwnDefault() {
        val first = option("size", 5, 5)
        val second = option("size", 7, 10)
        val shared = SharedProperty("size", listOf(first, second)).proxy()
        assertTrue(changed(shared))

        resetOption(shared)

        assertEquals(5, first.get())
        assertEquals(10, second.get())
        assertFalse(changed(shared))
    }

    @Test
    fun aTextListResetsOnceAnEntryIsRemoved() {
        val list = option("names", arrayOf("Notch"), arrayOf("Notch", "Herobrine"))
        assertTrue(changed(list))

        resetOption(list)

        assertArrayEquals(arrayOf("Notch", "Herobrine"), list.get())
        assertFalse(changed(list))
    }

    class NullKeyHolder {
        @JvmField var key: OneConfigKeybind? = null
    }

    @Test
    fun aKeybindFieldWithoutAKeyByDefaultGoesBackToNull() {
        val holder = NullKeyHolder()
        val prop = Properties.field<OneConfigKeybind>("key", null, NullKeyHolder::class.java.getDeclaredField("key"), holder)
        val tree = Tree.tree("keys.json").put(prop)
        Config.captureDefaults(tree)
        val defaults = tree.toShareCode("test:")

        writeKeybind(prop, intArrayOf(65), null, KeyModifiers.NONE)
        assertTrue(changed(prop))
        resetOption(prop)
        assertNull(holder.key)
        assertFalse(changed(prop))

        writeKeybind(prop, intArrayOf(65), null, KeyModifiers.NONE)
        tree.applyShareCode(defaults, "test:")
        assertNull(holder.key)
    }
}
