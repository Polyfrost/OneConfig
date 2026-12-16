package org.polyfrost.oneconfig.internal.ui.components.settings

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

class WriteKeybindTest {
    private val left get() = Platform.compatibility().keys().mouseButtonLeft
    private val k = 75

    private fun bindProp(bind: OneConfigKeybind) =
        Properties.simple("socials", "Socials", null, bind, OneConfigKeybind::class.java)

    @Test
    fun plainLeftClickIsRefused() {
        val bind = OneConfigKeybind(intArrayOf(k), null, KeyModifiers.SHIFT, 0L) { true }
        val prop = bindProp(bind)
        val result = writeKeybind(prop, null, intArrayOf(left), KeyModifiers.NONE)
        assertSame(bind, result)
        assertSame(bind, prop.get())
        assertArrayEquals(intArrayOf(k), bind.keyCodes)
        assertNull(bind.mouseBtns)
        assertEquals(KeyModifiers.SHIFT, bind.mods)
    }

    @Test
    fun otherMouseButtonsAreWritten() {
        val bind = OneConfigKeybind(intArrayOf(k), null, KeyModifiers.SHIFT, 0L) { true }
        val prop = bindProp(bind)
        val result = writeKeybind(prop, null, intArrayOf(left + 1), KeyModifiers.NONE)!!
        assertNull(result.keyCodes)
        assertArrayEquals(intArrayOf(left + 1), result.mouseBtns)
    }

    @Test
    fun leftClickIsAllowedForBindsThatDoNotFireInScreens() {
        val bind = BindNotInScreen(intArrayOf(k), null, KeyModifiers.NONE, 0L) { true }
        val prop = bindProp(bind)
        val result = writeKeybind(prop, null, intArrayOf(left), KeyModifiers.NONE)!!
        assertArrayEquals(intArrayOf(left), result.mouseBtns)
    }

    @Test
    fun vanillaBindResetsToLeftClickDefault() {
        var stored: IntArray? = intArrayOf(k)
        var storedMouse: IntArray? = null
        val prop = Properties.functional(
            { BindNotInScreen(stored, storedMouse, KeyModifiers.NONE, 0L) { true } },
            { bind: OneConfigKeybind -> stored = bind.keyCodes; storedMouse = bind.mouseBtns },
            "minecraft.key.attack",
            "Attack",
            null,
            OneConfigKeybind::class.java,
        )
        prop.addMetadata("default", BindNotInScreen(null, intArrayOf(left), KeyModifiers.NONE, 0L) { true })
        resetKeybindOption(prop)
        assertNull(stored)
        assertArrayEquals(intArrayOf(left), storedMouse)
    }
}
