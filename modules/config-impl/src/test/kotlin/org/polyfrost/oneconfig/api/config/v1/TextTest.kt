/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2024 Polyfrost.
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
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import org.polyfrost.oneconfig.api.config.v1.collect.impl.OneConfigCollector

class TextTest {
    @Test
    fun collectsSecureMetadata() {
        val tree = requireNotNull(OneConfigCollector().collect(SecureTextConfig()))

        val plain = requireNotNull(tree.getProp("plain")) { "the plain text option 'plain' should be collected" }
        assertEquals(false, plain.getMetadata<Any>("secure"))
        assertEquals(0, plain.getMetadata<Int>("secureShowLast"))
        assertNull(plain.getMetadata<Any>("secureShowChars"))

        val key = requireNotNull(tree.getProp("key")) { "the secure text option 'key' should be collected" }
        assertEquals(true, key.getMetadata<Any>("secure"))
        assertEquals(4, key.getMetadata<Int>("secureShowLast"))
        assertEquals("-", key.getMetadata<Any>("secureShowChars"))
    }

    @Test
    fun rejectsNegativeShowLast() {
        val exception = assertThrows(RuntimeException::class.java) { OneConfigCollector().collect(InvalidShowLastConfig()) }
        assertTrue(hasMessage(exception, "@Text field 'key' has a negative secureShowLast"))
    }

    // the options are read through reflection by the config system
    private class SecureTextConfig : Config("secure-text-test.json", "Secure Text Test", Category.OTHER) {
        @Text(title = "Plain") var plain = ""

        @Text(title = "Key", secure = true, secureShowLast = 4, secureShowChars = "-") var key = ""
    }

    // the options are read through reflection by the config system
    private class InvalidShowLastConfig : Config("invalid-secure-text-test.json", "Invalid Secure Text Test", Category.OTHER) {
        @Text(title = "Key", secure = true, secureShowLast = -1) var key = ""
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
