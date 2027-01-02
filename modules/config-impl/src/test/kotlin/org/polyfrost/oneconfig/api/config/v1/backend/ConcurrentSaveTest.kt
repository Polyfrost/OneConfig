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

package org.polyfrost.oneconfig.api.config.v1.backend

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicInteger

class ConcurrentSaveTest {

    @TempDir var tempDir: Path = Path.of("")

    class Holder {
        @Volatile var value: Int = 0
    }

    // closing the OneConfig screen saves on a worker while the game thread may be saving the same trees
    @Test
    @Suppress("UNCHECKED_CAST") // NightConfigSerializer.ALL holds only string serializers
    fun concurrentSavesNeitherFailNorLeaveAnOlderValue() {
        val backend = FileBackend(tempDir, *NightConfigSerializer.ALL as Array<FileSerializer<String>>)
        val holder = Holder()
        val tree = Tree.tree("race.json")
        tree.put(Properties.field<Any?>("value", null, Holder::class.java.getDeclaredField("value"), holder))
        backend.register(tree)

        val counter = AtomicInteger()
        val failures = AtomicInteger()
        val writer = Runnable {
            for (_ in 0 until ROUNDS) {
                holder.value = counter.incrementAndGet()
                if (!backend.save(tree)) failures.incrementAndGet()
            }
        }
        val a = Thread(writer)
        val b = Thread(writer)
        a.start()
        b.start()
        a.join()
        b.join()

        assertEquals(0, failures.get(), "no save may fail because another one moved its temporary file")
        val reloaded = Holder()
        val check = Tree.tree("race.json")
        check.put(Properties.field<Any?>("value", null, Holder::class.java.getDeclaredField("value"), reloaded))
        FileBackend(tempDir, *NightConfigSerializer.ALL as Array<FileSerializer<String>>).register(check)
        assertEquals(holder.value, reloaded.value, "the file must hold the value of the last save")
    }

    private companion object {
        private const val ROUNDS = 2000
    }
}
