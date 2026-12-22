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

package org.polyfrost.oneconfig.api.config.v1.backend.impl.file

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.stream.Collectors

class FileBackendTest {
    @TempDir var dir: Path = Path.of("")

    @Test
    fun concurrentSavesNeverTearTheFile() {
        val backend = FileBackend(dir, RAW)
        val file = dir.resolve("race.txt")
        val trees = ArrayList<Tree>()
        val whole = HashSet<String>()
        for (i in 1..4) {
            val tree = Tree.tree("race.txt")
            tree.put(Properties.simple("value", null, null, "x".repeat(i * 50_000), String::class.java))
            trees.add(tree)
            backend.save0(tree)
            whole.add(Files.readString(file))
        }

        val pool = Executors.newFixedThreadPool(trees.size)
        try {
            for (round in 0 until 50) {
                val saves = ArrayList<Future<*>>()
                for (tree in trees) saves.add(pool.submit { backend.save0(tree) })
                for (save in saves) save.get()
                assertTrue(whole.contains(Files.readString(file)), "round " + round + " left a torn file")
            }
        } finally {
            pool.shutdownNow()
        }

        if (dir.fileSystem.supportedFileAttributeViews().contains("posix")) {
            val plain = Files.write(dir.resolve("plain.txt"), ByteArray(0))
            assertEquals(Files.getPosixFilePermissions(plain), Files.getPosixFilePermissions(file))
        }
    }

    @Test
    fun corruptedFileIsKeptWhenItCannotBeMoved() {
        val broken = "{ \"flag\": "
        Files.writeString(dir.resolve("bad.json"), broken)
        // a non-empty directory in the way makes the usual move to bad.json.corrupted fail
        Files.writeString(Files.createDirectory(dir.resolve("bad.json.corrupted")).resolve("keep"), "")
        @Suppress("UNCHECKED_CAST") // ALL only holds string serializers
        val serializers = NightConfigSerializer.ALL as Array<FileSerializer<String>>
        val backend = FileBackend(dir, *serializers)
        val tree = Tree.tree("bad.json")
        tree.put(Properties.simple("flag", null, null, false))

        backend.register(tree)

        val backups = Files.list(dir).use { files ->
            files.filter { p -> Files.isRegularFile(p) && p.fileName.toString().startsWith("bad.json.corrupted") }
                    .collect(Collectors.toList<Path>())
        }
        assertEquals(1, backups.size, "the unreadable file must be backed up before the config is reset")
        assertEquals(broken, Files.readString(backups[0]))
    }

    private companion object {

        // stateless, so only the file writes race (the bundled NightConfig writers are not thread-safe)
        private val RAW = object : FileSerializer<String> {
            override val extensions: Array<String>
                get() = arrayOf(".txt")

            override fun serialize(config: Tree): String = config.getProp("value")?.get() as String

            override fun deserialize(src: String): Tree {
                throw UnsupportedOperationException()
            }
        }
    }
}
