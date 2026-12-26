package org.polyfrost.oneconfig.internal.ui.components.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.ShareCodeResult
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.applyShareCode
import org.polyfrost.oneconfig.api.config.v1.toShareCode
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.MinecraftKeybindBridge
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

class RejectedShareCodeTest {
    @Test
    fun minecraftKeepsTheKeysWhenAnOptionRejectsImportedOnes() {
        val holder = Holder()
        val field = Holder::class.java.getDeclaredField("bind")
        val prop = Properties.field<OneConfigKeybind>("bind", null, field, holder)
        prop.addCallback { it.keyCodes?.contains(66) == true }
        val theirs = Holder().also { it.bind = keybind(66) }
        val code = Tree.tree("rejected_bind").put(Properties.field<OneConfigKeybind>("bind", null, field, theirs)).toShareCode("t:")
        KeybindManager.register(holder.bind)
        try {
            val result = Tree.tree("rejected_bind").put(prop).applyShareCode(code, "t:")

            assertEquals(ShareCodeResult.Success(emptyList(), listOf("bind")), result)
            assertEquals(listOf(65), holder.bind.keyCodes?.toList())
            assertEquals(listOf(65), Bridge.mapped)
        } finally {
            KeybindManager.unregister(holder.bind)
        }
    }

    class Holder {
        @JvmField var bind: OneConfigKeybind = keybind(65)
    }

    class Bridge : MinecraftKeybindBridge {
        override fun register(bind: OneConfigKeybind) {
            mapped = bind.keyCodes?.toList()
        }

        override fun unregister(bind: OneConfigKeybind) = Unit

        override fun sync(bind: OneConfigKeybind) = register(bind)

        companion object {
            var mapped: List<Int>? = null
        }
    }

    private companion object {
        fun keybind(key: Int) = OneConfigKeybind(intArrayOf(key), null, KeyModifiers.NONE, 0L) { true }
    }
}
