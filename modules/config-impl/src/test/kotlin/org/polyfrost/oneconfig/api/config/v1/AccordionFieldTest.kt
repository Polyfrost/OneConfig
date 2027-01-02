package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.Accordion
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch

class AccordionFieldTest {

    class Settings {
        @Switch(title = "Inner") @JvmField var inner: Boolean = false
    }

    // the options are read through reflection by the config system
    class FieldConfig : Config("accordion_field_test.json", "Accordion Field", Category.QOL) {
        @Accordion(title = "Settings") @JvmField val settings = Settings()
    }

    @Test
    fun accordionFieldOptionsBindToTheFieldValue() {
        val config = FieldConfig()
        config.settings.inner = true
        config.preload()
        val inner = config.getProperty("settings.inner")
        assertEquals(true, inner.get())

        inner.setAs(false)
        assertEquals(false, config.settings.inner)
    }
}
