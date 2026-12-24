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

package org.polyfrost.oneconfig.api.config.v1.serialize.impl

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.Future

class NightConfigConcurrencyTest {

    @Test
    fun yaml() {
        stress(NightConfigSerializer.YAML)
    }

    @Test
    fun toml() {
        stress(NightConfigSerializer.TOML)
    }

    @Test
    fun json() {
        stress(NightConfigSerializer.JSON)
    }

    private companion object {
        private const val THREADS = 4
        private const val ITERATIONS = 500

        private fun stress(serializer: FileSerializer<String>) {
            val start = CountDownLatch(1)
            val pool = Executors.newFixedThreadPool(THREADS)
            try {
                val futures = ArrayList<Future<*>>()
                for (i in 0 until THREADS) {
                    // distinct data per thread so results leaking between threads are caught
                    val id = i
                    val tree = Tree.tree().put(
                            Properties.simple("enabled", null, null, true),
                            Properties.simple("lines", null, null, listOf("a", "b", "line" + id)),
                            Tree.tree("position").put(
                                    Properties.simple("x", null, null, 10),
                                    Tree.tree("inner").put(Properties.simple("y", null, null, id))
                            )
                    )
                    val expected = serializer.serialize(tree)
                    futures.add(pool.submit {
                        start.await()
                        for (_ in 0 until ITERATIONS) {
                            assertEquals(expected, serializer.serialize(tree))
                            val parsed = serializer.deserialize(expected)
                            assertEquals(id, (parsed.getChild("position")?.getChild("inner")?.getProp("y")?.get() as Number).toInt())
                            assertEquals(listOf("a", "b", "line" + id), parsed.getProp("lines")?.get())
                        }
                    })
                }
                start.countDown()
                for (f in futures) f.get()
            } finally {
                pool.shutdownNow()
            }
        }
    }
}
