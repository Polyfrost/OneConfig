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
 */

package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider
import org.polyfrost.oneconfig.api.config.v1.collect.impl.OneConfigCollector

class ValueFormatterTest {
    @Test
    fun collectsAnnotationFormatters() {
        val tree = requireNotNull(OneConfigCollector().collect(FormatterConfig()))

        val formatter = requireNotNull(tree.getProp("formatted")?.getMetadata<ValueFormatter>("formatter"))
        assertEquals("5%", formatter.format(5))
        assertNull(tree.getProp("plain")?.getMetadata<Any>("formatter"))
    }

    class Percent : ValueFormatter {
        override fun format(value: Number): String = value.toString() + "%"
    }

    // the options are read through reflection by the config system
    private class FormatterConfig : Config("value-formatter-test.json", "Value Formatter Test", Category.OTHER) {
        @Slider(title = "Formatted", formatter = Percent::class) var formatted = 5

        @Slider(title = "Plain") var plain = 5
    }
}
