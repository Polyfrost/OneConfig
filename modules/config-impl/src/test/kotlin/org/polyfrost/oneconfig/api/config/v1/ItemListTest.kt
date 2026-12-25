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
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.ItemList
import org.polyfrost.oneconfig.api.config.v1.collect.impl.OneConfigCollector

class ItemListTest {
    @Test
    fun collectsStringArrayAndListMetadata() {
        val tree = requireNotNull(OneConfigCollector().collect(ValidItemListConfig()))

        val multiple = requireNotNull(tree.getProp("multiple"))
        assertEquals(Visualizer.ItemListVisualizer::class.java, multiple.getMetadata<Any>("visualizer"))
        assertEquals(0, multiple.getMetadata<Int>("maxEntries"))
        assertEquals("oneconfig.itemlist.add", multiple.getMetadata<Any>("addTextKey"))
        assertEquals(false, multiple.getMetadata<Any>("fullWidth"))

        val single = requireNotNull(tree.getProp("single"))
        assertEquals(1, single.getMetadata<Int>("maxEntries"))
        assertEquals(false, single.getMetadata<Any>("reorderable"))
        assertEquals(true, single.getMetadata<Any>("fullWidth"))
    }

    @Test
    fun rejectsAListWithTheWrongElementType() {
        val exception = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(InvalidElementConfig()) }
        assertTrue(hasMessage(exception, "String[] or List<String>"))
    }

    @Test
    fun rejectsARawListWithoutAnElementType() {
        val exception = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(RawListConfig()) }
        assertTrue(hasMessage(exception, "String[] or List<String>"))
    }

    @Test
    fun rejectsNegativeLimits() {
        val exception = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(InvalidLimitConfig()) }
        assertTrue(hasMessage(exception, "negative maxEntries"))
    }

    // the options are read through reflection by the config system
    private class ValidItemListConfig : Config("item-list-test.json", "Item List Test", Category.OTHER) {
        @ItemList(title = "Items") var multiple: Array<String> = arrayOf("minecraft:diamond")

        @ItemList(title = "Item", maxEntries = 1, reorderable = false, fullWidth = true) var single: List<String> = ArrayList<String>(listOf("minecraft:apple"))
    }

    // the options are read through reflection by the config system
    private class InvalidElementConfig : Config("invalid-item-list-test.json", "Invalid Item List Test", Category.OTHER) {
        @ItemList(title = "Invalid") var invalid = listOf(1)
    }

    // the options are read through reflection by the config system, and a raw list is the case under test

    private class RawListConfig : Config("raw-item-list-test.json", "Raw Item List Test", Category.OTHER) {
        @ItemList(title = "Invalid") var invalid: List<*> = ArrayList<Any?>()
    }

    // the options are read through reflection by the config system
    private class InvalidLimitConfig : Config("invalid-item-limit-test.json", "Invalid Item Limit Test", Category.OTHER) {
        @ItemList(title = "Invalid", maxEntries = -1) var invalid: Array<String> = arrayOf<String>()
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
