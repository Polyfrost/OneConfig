package org.polyfrost.oneconfig.internal.ui.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.internal.ui.api.MASTER_TOGGLE
import org.polyfrost.oneconfig.internal.ui.api.findMasterSwitch

class ModToggleSupportTest {

    @Test
    fun findsTheEnabledOptionAtTheRoot() {
        val enabled = bool("enabled", true)
        val tree = Tree.tree("toggle-plain.json").put(bool("showInInventory", true), enabled)

        assertSame(enabled, tree.findMasterSwitch())
    }

    @Test
    fun toleratesKotlinStyleAndDifferentlyCasedNames() {
        val kotlin = bool("isEnabled", false)
        assertSame(kotlin, Tree.tree("toggle-kotlin.json").put(kotlin).findMasterSwitch())

        val spaced = bool("mod_enabled", false)
        assertSame(spaced, Tree.tree("toggle-spaced.json").put(spaced).findMasterSwitch())
    }

    @Test
    fun ignoresFeatureSwitchesAndNonBooleans() {
        val feature = Tree.tree("animation").put(bool("enabled", true))
        val tree = Tree.tree("toggle-nested.json").put(
                feature,
                bool("enableSounds", true),
                bool("confirmEnabled", true),
                Properties.simple("enabled", "Enabled", null, "yes", String::class.java)
        )

        assertNull(tree.findMasterSwitch())
    }

    @Test
    fun aMarkedOptionWinsOverTheNameAndIsFoundWhenNested() {
        val marked = bool("active", true)
        marked.addMetadata(MASTER_TOGGLE, true)
        val tree = Tree.tree("toggle-marked.json").put(bool("enabled", true), Tree.tree("general").put(marked))

        assertSame(marked, tree.findMasterSwitch())
    }

    @Test
    fun theToggleWritesThroughToTheOption() {
        val enabled = bool("enabled", true)
        val toggle = PropertyModToggle(enabled)

        assertTrue(toggle.isEnabled())
        toggle.isEnabled = false
        assertFalse(toggle.isEnabled())
        assertEquals(false, enabled.get())
    }

    private companion object {
        private fun bool(id: String, value: Boolean): Property<Boolean> = Properties.simple(id, id, null, value, Boolean::class.javaObjectType)
    }
}
