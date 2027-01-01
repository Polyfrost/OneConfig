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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.function.BiConsumer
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

    @Test
    fun backgroundSaveDoesNotWaitForTheDisk() {
        val backend = FileBackend(dir, RAW)
        val file = dir.resolve("slow.txt")
        val tree = rawTree("slow.txt", "first")
        backend.save(tree)

        synchronized(backend) {
            val saves = CompletableFuture.runAsync {
                for (value in listOf("second", "third")) {
                    tree.getProp("value")!!.setAs(value)
                    backend.saveInBackground(tree, saved)
                }
            }
            saves.get(10, TimeUnit.SECONDS)
            assertEquals("first", Files.readString(file))
        }

        backend.flushWrites()
        assertEquals("third", Files.readString(file))
    }

    @Test
    fun laterSaveReplacesOneStillWaitingInTheBackground() {
        val backend = FileBackend(dir, RAW)
        val tree = rawTree("order.txt", "background")
        synchronized(backend) {
            backend.saveInBackground(tree, saved)
            tree.getProp("value")!!.setAs("direct")
            backend.save(tree)
            backend.flushWrites()
            assertEquals("direct", Files.readString(dir.resolve("order.txt")))
        }
    }

    @Test
    fun deletedConfigIsNotWrittenBackByAWaitingSave() {
        val backend = FileBackend(dir, RAW)
        val tree = rawTree("gone.txt", "first")
        backend.save(tree)
        synchronized(backend) {
            backend.saveInBackground(tree, saved)
            assertTrue(backend.delete("gone.txt"))
        }
        backend.flushWrites()
        assertFalse(Files.exists(dir.resolve("gone.txt")))
    }

    @Test
    fun failedBackgroundSaveIsReported() {
        val backend = FileBackend(dir, RAW)
        Files.writeString(Files.createDirectory(dir.resolve("blocked.txt")).resolve("keep"), "")
        val failure = CompletableFuture<Exception?>()
        backend.saveInBackground(rawTree("blocked.txt", "value")) { saved, e ->
            assertFalse(saved)
            failure.complete(e)
        }
        assertNotNull(failure.get(10, TimeUnit.SECONDS))
    }

    @Test
    fun failedDeleteIsReportedToAWaitingSave() {
        val backend = FileBackend(dir, RAW)
        Files.writeString(Files.createDirectory(dir.resolve("blocked.txt")).resolve("keep"), "")
        val results = CopyOnWriteArrayList<Boolean>()
        synchronized(backend) {
            backend.saveInBackground(rawTree("blocked.txt", "value")) { saved, _ -> results.add(saved) }
            assertFalse(backend.delete("blocked.txt"))
        }
        assertEquals(listOf(false), results)
    }

    @Test
    fun registeringAndDeletingDoNotWaitForTheDisk() {
        val backend = FileBackend(dir, RAW)
        val old = dir.resolve("old.txt")
        backend.save(rawTree("old.txt", "value"))

        synchronized(backend) {
            CompletableFuture.runAsync {
                backend.registerInBackground(rawTree("new.txt", "value"))
                assertTrue(backend.deleteInBackground("old.txt"))
            }.get(10, TimeUnit.SECONDS)
            assertTrue(Files.exists(old))
            assertFalse(Files.exists(dir.resolve("new.txt")))
        }

        backend.flushWrites()
        assertFalse(Files.exists(old))
        assertEquals("value", Files.readString(dir.resolve("new.txt")))
    }

    @Test
    fun configAddedAgainAfterABackgroundDeleteStartsEmpty() {
        val backend = FileBackend(dir, RAW)
        backend.save(rawTree("again.txt", "old"))
        synchronized(backend) {
            backend.deleteInBackground("again.txt")
            assertEquals(Backend.RegistrationResult.NEW, backend.register(rawTree("again.txt", "new")).state)
        }
        backend.flushWrites()
        assertEquals("new", Files.readString(dir.resolve("again.txt")))
    }

    @Test
    fun everySaveIsReportedWhenALaterOneReplacesIt() {
        val backend = FileBackend(dir, RAW)
        val tree = rawTree("shared.txt", "value")
        val finished = AtomicInteger()
        synchronized(backend) {
            repeat(3) {
                backend.saveInBackground(tree) { saved, _ -> if (saved) finished.incrementAndGet() }
            }
            assertEquals(0, finished.get())
            backend.save(tree)
            assertEquals(3, finished.get())
        }
    }

    @Test
    fun listenersRunWithoutTheWriteLock() {
        val backend = FileBackend(dir, RAW)
        val tree = rawTree("listener.txt", "value")
        val held = CopyOnWriteArrayList<Boolean>()
        val writes = listOf({ backend.flushWrites() }, { backend.save(tree) }, { backend.delete("listener.txt") })
        for (write in writes) {
            backend.saveInBackground(tree) { _, _ -> held.add(Thread.holdsLock(backend)) }
            write()
        }
        backend.flushWrites()
        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10)
        while (held.size < 3 && System.nanoTime() < deadline) Thread.sleep(5)
        assertEquals(listOf(false, false, false), held)
    }

    @Test
    fun theLatestRawWriteLandsWithoutWaitingForTheDisk() {
        val backend = FileBackend(dir, RAW)
        synchronized(backend) {
            CompletableFuture.runAsync {
                backend.writeInBackground("mod-order", "first".toByteArray())
                backend.writeInBackground("mod-order", "second".toByteArray())
            }.get(10, TimeUnit.SECONDS)
            assertFalse(Files.exists(dir.resolve("mod-order")))
        }
        backend.flushWrites()
        assertEquals("second", Files.readString(dir.resolve("mod-order")))
    }

    @Test
    fun savesDuringShutdownAreWrittenBeforeTheyReturn() {
        val backend = FileBackend(dir, RAW)
        backend.writeDirectly()
        backend.saveInBackground(rawTree("late.txt", "value"), saved)
        assertEquals("value", Files.readString(dir.resolve("late.txt")))
        backend.deleteInBackground("late.txt")
        assertFalse(Files.exists(dir.resolve("late.txt")))
    }

    private fun rawTree(id: String, value: String): Tree = Tree.tree(id).also {
        it.put(Properties.simple("value", null, null, value, String::class.java))
    }

    private companion object {

        private val saved = BiConsumer<Boolean, Exception?> { saved, failure -> assertTrue(saved, failure?.toString()) }

        // stateless, so only the file writes race (the bundled NightConfig writers are not thread-safe)
        private val RAW = object : FileSerializer<String> {
            override fun getExtensions(): Array<String> = arrayOf(".txt")

            override fun serialize(config: Tree): String = config.getProp("value")?.get() as String

            override fun deserialize(src: String): Tree {
                throw UnsupportedOperationException()
            }
        }
    }
}
