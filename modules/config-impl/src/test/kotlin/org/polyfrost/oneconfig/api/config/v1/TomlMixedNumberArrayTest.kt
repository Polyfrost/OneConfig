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

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import java.nio.charset.StandardCharsets
import java.nio.file.Files

class TomlMixedNumberArrayTest {
    class Holder {
        var values: LongArray = longArrayOf(0)
    }

    // TOML parses small integers as Integer and large ones as Long, so this array holds both
    @Test
    @Suppress("UNCHECKED_CAST") // NightConfigSerializer.ALL is declared with a wildcard type
    fun mixedMagnitudeLongArrayLoads() {
        val dir = Files.createTempDirectory("oc-toml-mixed")
        Files.write(dir.resolve("mixed.toml"), "values = [1, 3000000000]\n".toByteArray(StandardCharsets.UTF_8))

        val h = Holder()
        val code = Tree.tree("mixed.toml")
        code.put(Properties.field<Any?>("values", null, Holder::class.java.getDeclaredField("values"), h))
        FileBackend(dir, *NightConfigSerializer.ALL as Array<FileSerializer<String>>).register(code)

        assertArrayEquals(longArrayOf(1, 3000000000L), h.values)
    }
}
