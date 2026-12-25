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
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.EffectList
import org.polyfrost.oneconfig.api.config.v1.collect.impl.OneConfigCollector

class EffectListTest {
    @Test
    fun collectsStringArrayAndListMetadata() {
        val tree = requireNotNull(OneConfigCollector().collect(ValidEffectListConfig()))

        val multiple = requireNotNull(tree.getProp("multiple"))
        assertEquals(Visualizer.EffectListVisualizer::class.java, multiple.getMetadata<Any>("visualizer"))
        assertEquals(0, multiple.getMetadata<Int>("maxEntries"))
        assertEquals("oneconfig.effectlist.add", multiple.getMetadata<Any>("addTextKey"))
        assertEquals(false, multiple.getMetadata<Any>("fullWidth"))

        val single = requireNotNull(tree.getProp("single"))
        assertEquals(1, single.getMetadata<Int>("maxEntries"))
        assertEquals(false, single.getMetadata<Any>("reorderable"))
        assertEquals(true, single.getMetadata<Any>("fullWidth"))
    }

    @Test
    fun rejectsAListWithTheWrongElementType() {
        val exception = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(InvalidElementConfig()) }
        assertTrue(hasMessage(exception, "@EffectList field 'invalid' must be a String[] or List<String>"))
    }

    @Test
    fun rejectsNegativeLimits() {
        val exception = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(InvalidLimitConfig()) }
        assertTrue(hasMessage(exception, "@EffectList field 'invalid' has a negative maxEntries"))
    }

    // the options are read through reflection by the config system
    private class ValidEffectListConfig : Config("effect-list-test.json", "Effect List Test", Category.OTHER) {
        @EffectList(title = "Effects") var multiple: Array<String> = arrayOf("minecraft:speed")

        @EffectList(title = "Effect", maxEntries = 1, reorderable = false, fullWidth = true) var single: List<String> = ArrayList<String>(listOf("minecraft:night_vision"))
    }

    // the options are read through reflection by the config system
    private class InvalidElementConfig : Config("invalid-effect-list-test.json", "Invalid Effect List Test", Category.OTHER) {
        @EffectList(title = "Invalid") var invalid = listOf(1)
    }

    // the options are read through reflection by the config system
    private class InvalidLimitConfig : Config("invalid-effect-limit-test.json", "Invalid Effect Limit Test", Category.OTHER) {
        @EffectList(title = "Invalid", maxEntries = -1) var invalid: Array<String> = arrayOf<String>()
    }

    private companion object {

        private fun hasMessage(throwable: Throwable, text: String): Boolean {
            var current: Throwable? = throwable
            while (current != null) {
                if (current.message != null && current.message.orEmpty().contains(text)) return true
                current = current.cause
            }
            return false
        }
    }
}
