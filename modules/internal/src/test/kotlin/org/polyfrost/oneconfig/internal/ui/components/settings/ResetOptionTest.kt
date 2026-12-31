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
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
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
    fun aKeybindTheOptionRejectsIsNotUsed() {
        val key = option("key", bind(65), null)
        key.addCallback { it.keyCodes?.contains(66) == true }

        assertArrayEquals(intArrayOf(65), writeKeybind(key, intArrayOf(66), null, KeyModifiers.NONE)?.keyCodes)
        assertArrayEquals(intArrayOf(65), key.get()?.keyCodes)
        assertArrayEquals(intArrayOf(67), writeKeybind(key, intArrayOf(67), null, KeyModifiers.NONE)?.keyCodes)
        assertArrayEquals(intArrayOf(67), key.get()?.keyCodes)
    }

    @Test
    fun aKeybindAnAnnotatedOptionRejectsIsNotUsed() {
        val holder = BindHolder()
        val key = Properties.field<OneConfigKeybind>("key", null, BindHolder::class.java.getDeclaredField("bind"), holder)
        key.addCallback { true }

        assertArrayEquals(intArrayOf(65), writeKeybind(key, intArrayOf(66), null, KeyModifiers.NONE)?.keyCodes)
        assertArrayEquals(intArrayOf(65), holder.bind.keyCodes)

        KeybindManager.register(holder.bind)
        try {
            resetKeybind(key, null)
            assertTrue(KeybindManager.isRegistered(holder.bind))
        } finally {
            KeybindManager.unregister(holder.bind)
        }
    }

    class BindHolder {
        @JvmField var bind = OneConfigKeybind(intArrayOf(65), null, KeyModifiers.NONE, 0L) { true }
    }

    @Test
    fun aListTheOptionRejectsIsNotShown() {
        val list = option("list", listOf(1, 2), null)
        list.addCallback { 9 in it }
        val rows = listEntries({ list.get().orEmpty() }) { list.set(it) }

        rows.add(9)
        assertEquals(listOf(1, 2), rows.values)
        val ids = rows.entries.map { it.id }
        rows.update(ids[1], 9)
        assertEquals(listOf(1, 2), rows.values)
        assertEquals(ids, rows.entries.map { it.id })
        val required = option("required", listOf(1, 2), null).also { option -> option.addCallback { 1 !in it } }
        val kept = listEntries({ required.get().orEmpty() }) { required.set(it) }
        val before = kept.entries
        kept.remove(before[0].id)
        assertEquals(before, kept.entries)
        val sorted = option("sorted", listOf(1, 2, 3), null).also { option -> option.addCallback { it != it.sorted() } }
        val dragged = listEntries({ sorted.get().orEmpty() }) { sorted.set(it) }
        val unmoved = dragged.entries
        dragged.reorder(0, 1)
        dragged.reorder(1, 2)
        assertEquals(listOf(2, 3, 1), dragged.values)
        dragged.commitReorder()
        assertEquals(unmoved, dragged.entries)
        // a row can show a value in another way than it is stored
        var stored = listOf(2)
        val ranges = listEntries({ stored }) { values -> (values.single() > 5).also { if (!it) stored = values.map(Math::abs) } }
        val id = ranges.entries.single().id
        ranges.update(id, -3)
        ranges.update(id, 9)
        assertEquals(listOf(3), ranges.values)
        assertEquals(id, ranges.entries.single().id)
        rows.remove(ids[0])
        rows.add(1)
        rows.add(3)
        assertEquals(listOf(2, 1, 3), rows.values)
        assertEquals(listOf(2, 1, 3), list.get())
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
