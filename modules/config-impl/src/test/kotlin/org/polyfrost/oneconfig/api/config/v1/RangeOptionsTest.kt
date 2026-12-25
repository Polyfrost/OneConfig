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
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeNumber
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeNumberList
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeSlider
import org.polyfrost.oneconfig.api.config.v1.annotations.RangeSliderList
import org.polyfrost.oneconfig.api.config.v1.collect.impl.OneConfigCollector

class RangeOptionsTest {
    @Test
    fun collectsRangeMetadata() {
        val tree = requireNotNull(OneConfigCollector().collect(ValidRangeConfig()))

        val number = requireNotNull(tree.getProp("number"))
        assertEquals(Visualizer.RangeNumberVisualizer::class.java, number.getMetadata<Any>("visualizer"))
        assertEquals(1000000f, number.getMetadata<Any>("max") as Float)

        val sliders = requireNotNull(tree.getProp("sliders"))
        assertEquals(Visualizer.RangeSliderListVisualizer::class.java, sliders.getMetadata<Any>("visualizer"))
        assertEquals(5f, sliders.getMetadata<Any>("step") as Float)

        val numbers = requireNotNull(tree.getProp("numbers"))
        assertEquals(Visualizer.RangeNumberListVisualizer::class.java, numbers.getMetadata<Any>("visualizer"))
        assertEquals(4, numbers.getMetadata<Int>("maxEntries"))
    }

    @Test
    fun rejectsAnOddNumberOfRangeValues() {
        val exception = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(OddRangeListConfig()) }
        assertTrue(hasMessage(exception, "even count"))
    }

    @Test
    fun rejectsASingleRangeWithoutExactlyTwoValues() {
        val number = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(ShortRangeNumberConfig()) }
        assertTrue(hasMessage(number, "exactly a start and an end"))

        val slider = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(LongRangeSliderConfig()) }
        assertTrue(hasMessage(slider, "exactly a start and an end"))
    }

    @Test
    fun rejectsASliderListStepLargerThanItsRange() {
        val exception = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(BadStepConfig()) }
        assertTrue(hasMessage(exception, "larger than its range"))
    }

    @Test
    fun acceptsNaNBoundsThatAProviderFillsInLater() {
        assertNotNull(requireNotNull(OneConfigCollector().collect(PlaceholderBoundsConfig())).getProp("range"))
    }

    // the options are read through reflection by the config system
    private class ValidRangeConfig : Config("range-options-test.json", "Range Options Test", Category.OTHER) {
        @RangeNumber(title = "Number", max = 1000000f) var number: IntArray = intArrayOf(10, 20)

        @RangeSliderList(title = "Sliders", step = 5f) var sliders: FloatArray = floatArrayOf(0f, 25f, 50f, 75f)

        @RangeNumberList(title = "Numbers", maxEntries = 4) var numbers: List<Int> = ArrayList<Int>(listOf(1, 2))
    }

    // the options are read through reflection by the config system
    private class OddRangeListConfig : Config("odd-range-list-test.json", "Odd Range List Test", Category.OTHER) {
        @RangeNumberList(title = "Odd") var odd: IntArray = intArrayOf(1, 2, 3)
    }

    // the options are read through reflection by the config system
    private class ShortRangeNumberConfig : Config("short-range-number-test.json", "Short Range Number Test", Category.OTHER) {
        @RangeNumber(title = "Short") var shortRange: IntArray = intArrayOf(1)
    }

    // the options are read through reflection by the config system
    private class LongRangeSliderConfig : Config("long-range-slider-test.json", "Long Range Slider Test", Category.OTHER) {
        @RangeSlider(title = "Long") var longRange: FloatArray = floatArrayOf(1f, 2f, 3f)
    }

    // the options are read through reflection by the config system
    private class BadStepConfig : Config("bad-range-step-test.json", "Bad Range Step Test", Category.OTHER) {
        @RangeSliderList(title = "Bad", min = 0f, max = 1f, step = 5f) var bad: FloatArray = floatArrayOf()
    }

    // the options are read through reflection by the config system
    private class PlaceholderBoundsConfig : Config("placeholder-bounds-test.json", "Placeholder Bounds Test", Category.OTHER) {
        @RangeSlider(title = "Range", max = Float.NaN, step = 1f) var range: FloatArray = floatArrayOf(1f, 2f)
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
