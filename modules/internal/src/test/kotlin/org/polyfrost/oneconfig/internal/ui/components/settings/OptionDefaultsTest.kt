package org.polyfrost.oneconfig.internal.ui.components.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

class OptionDefaultsTest {
    private fun bind(vararg keys: Int, mods: Byte = KeyModifiers.NONE) = OneConfigKeybind(keys, null, mods, 0L) { true }

    private fun keybind(value: OneConfigKeybind, default: OneConfigKeybind?): Property<OneConfigKeybind> =
        Properties.simple("bind", null, null, value, OneConfigKeybind::class.java).also {
            if (default != null) it.addMetadata("default", default)
        }

    private fun number(id: String, value: Int, default: Int): Property<Int> =
        Properties.simple(id, null, null, value, Int::class.javaObjectType).also { it.addMetadata("default", default) }

    @Test
    fun aKeybindDiffersOnceItsKeysOrModifiersDo() {
        assertFalse(optionDiffersFromDefault(keybind(bind(65), bind(65))))
        assertTrue(optionDiffersFromDefault(keybind(bind(66), bind(65))))
        assertTrue(optionDiffersFromDefault(keybind(bind(65, mods = 1), bind(65))))
    }

    @Test
    fun aKeybindMatchesItsDefaultInAnyKeyOrder() {
        assertFalse(optionDiffersFromDefault(keybind(bind(66, 65), bind(65, 66))))
    }

    @Test
    fun anUnboundKeybindMatchesAnUnboundDefault() {
        val unbound = OneConfigKeybind(null, null, KeyModifiers.NONE, 0L) { true }
        assertFalse(optionDiffersFromDefault(keybind(unbound, bind())))
        assertTrue(optionDiffersFromDefault(keybind(unbound, bind(65))))
    }

    @Test
    fun aKeybindWithoutADefaultHasNothingToDifferFrom() {
        assertFalse(optionDiffersFromDefault(keybind(bind(65), null)))
    }

    @Test
    fun linkedOptionsAreFollowedOnceEvenInACycle() {
        val first = number("first", 1, 1)
        val second = number("second", 2, 1)
        first.addMetadata("resetWith", listOf(second))
        second.addMetadata("resetWith", listOf(first))

        assertEquals(setOf<Property<*>>(first, second), withLinkedOptions(first))
        assertTrue(withLinkedOptions(first).any(::optionDiffersFromDefault))
    }
}
