package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.Accordion
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch

class SaveUpdatesDisplayTest {

    // the options are read through reflection by the config system
    class DirectlySetConfig : Config("save_updates_display_test.json", "Save Updates Display", Category.QOL) {

        @Accordion(title = "Nested")
        object Nested {
            @Switch(title = "Inner") @JvmField var inner: Boolean = true
        }

        init {
            hideIf("detail") { !shown }
            hideIf("Nested.inner") { !shown }
        }

        companion object {
            @Switch(title = "Shown") @JvmField var shown: Boolean = false
            @Switch(title = "Detail") @JvmField var detail: Boolean = true
        }
    }

    @Test
    fun savingUpdatesOptionsWhichDependOnDirectlySetFields() {
        val config = DirectlySetConfig()
        config.preload()
        config.initialize(false)
        assertDisplay(config, Property.Display.HIDDEN)

        DirectlySetConfig.shown = true
        config.save()
        assertDisplay(config, Property.Display.SHOWN)
    }

    private fun assertDisplay(config: Config, expected: Property.Display) {
        for (id in arrayOf("detail", "Nested.inner")) assertEquals(expected, config.getProperty(id).display, id)
    }
}
