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

package org.polyfrost.oneconfig.api.config.v1.collect.impl

import java.io.DataInputStream
import java.io.IOException
import java.util.Arrays
import java.util.Comparator
import java.util.IdentityHashMap

/**
 * Orders classes by their first source line, as reflection returns inner classes in reverse declaration order
 */
internal object DeclarationOrder {

    @JvmStatic
    internal fun sort(classes: Array<Class<*>>): Array<Class<*>> {
        val lines = IdentityHashMap<Class<*>, Int>()
        for (cls in classes) lines[cls] = firstLine(cls)
        val sorted = classes.clone()
        Arrays.sort(sorted, Comparator.comparingInt { lines.getValue(it) })
        return sorted
    }

    private fun firstLine(cls: Class<*>): Int {
        val loader = cls.classLoader ?: return Int.MAX_VALUE
        try {
            loader.getResourceAsStream(cls.name.replace('.', '/') + ".class").use { `in` ->
                return if (`in` == null) Int.MAX_VALUE else firstLine(DataInputStream(`in`))
            }
        } catch (_: IOException) {
            return Int.MAX_VALUE
        }
    }

    @Throws(IOException::class)
    private fun firstLine(`in`: DataInputStream): Int {
        `in`.skipBytes(8)
        val utf8 = arrayOfNulls<String>(`in`.readUnsignedShort())
        var i = 1
        while (i < utf8.size) {
            val tag = `in`.readUnsignedByte()
            when (tag) {
                1 -> utf8[i] = `in`.readUTF()
                3, 4, 9, 10, 11, 12, 17, 18 -> `in`.skipBytes(4)
                5, 6 -> {
                    `in`.skipBytes(8)
                    i++
                }
                7, 8, 16, 19, 20 -> `in`.skipBytes(2)
                15 -> `in`.skipBytes(3)
                else -> throw IOException("Unknown constant pool tag " + tag)
            }
            i++
        }
        `in`.skipBytes(6)
        `in`.skipBytes(`in`.readUnsignedShort() * 2)
        var line = Int.MAX_VALUE
        for (member in 0 until 2) {
            var count = `in`.readUnsignedShort()
            while (count > 0) {
                `in`.skipBytes(6)
                var attrs = `in`.readUnsignedShort()
                while (attrs > 0) {
                    val name = utf8[`in`.readUnsignedShort()]
                    val length = `in`.readInt()
                    if (member == 1 && "Code" == name) line = Math.min(line, codeLine(`in`, utf8))
                    else `in`.skipBytes(length)
                    attrs--
                }
                count--
            }
        }
        return line
    }

    @Throws(IOException::class)
    private fun codeLine(`in`: DataInputStream, utf8: Array<String?>): Int {
        `in`.skipBytes(4)
        `in`.skipBytes(`in`.readInt())
        `in`.skipBytes(`in`.readUnsignedShort() * 8)
        var line = Int.MAX_VALUE
        repeat(`in`.readUnsignedShort()) {
            val name = utf8[`in`.readUnsignedShort()]
            val length = `in`.readInt()
            if ("LineNumberTable" != name) {
                `in`.skipBytes(length)
                return@repeat
            }
            var entries = `in`.readUnsignedShort()
            while (entries > 0) {
                `in`.skipBytes(2)
                line = Math.min(line, `in`.readUnsignedShort())
                entries--
            }
        }
        return line
    }
}
