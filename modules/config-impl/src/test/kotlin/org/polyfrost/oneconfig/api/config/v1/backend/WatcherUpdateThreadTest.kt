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

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.impl.FileBackend
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer
import org.polyfrost.oneconfig.api.platform.v1.ScreenPlatform
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.concurrent.BlockingQueue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.function.BooleanSupplier

class WatcherUpdateThreadTest {

    @TempDir var tempDir: Path = Path.of("")

    @BeforeEach
    @AfterEach
    fun clearTasks() {
        QueueScreenPlatform.TASKS.clear()
    }

    class QueueScreenPlatform : ScreenPlatform {

        @Synchronized
        override fun runOnUiThread(action: Runnable) {
            TASKS.add(action)
        }

        override fun viewportWidth(): Int = 0
        override fun viewportHeight(): Int = 0
        override fun windowWidth(): Int = 0
        override fun windowHeight(): Int = 0
        override fun guiWidth(): Int = 0
        override fun guiHeight(): Int = 0
        override fun display(screen: Any?, frames: Int) {}

        override fun <T> current(): T? = null

        companion object {
            val TASKS: BlockingQueue<Runnable> = LinkedBlockingQueue<Runnable>()
        }
    }

    // requestUpdate is only visible to subclasses
    @Suppress("UNCHECKED_CAST")
    private class OpenBackend(dir: Path) : FileBackend(dir, *NightConfigSerializer.ALL as Array<FileSerializer<String>>) {
        fun update(id: String) {
            requestUpdate(id)
        }
    }

    class Holder {
        var flag: Boolean = false
    }

    @Test
    @Suppress("UNCHECKED_CAST") // every NightConfig serializer writes strings
    fun requestUpdateAppliesOnUiThread() {
        val dir = tempDir
        val backend = OpenBackend(dir)
        val h = Holder()
        val tree = Tree.tree("watch.json")
        tree.put(Properties.field<Any?>("flag", null, Holder::class.java.getDeclaredField("flag"), h))
        backend.register(tree)

        val callbackThread = arrayOfNulls<Thread>(1)
        (tree.getProp("flag") as Property<Boolean>).addCallback { _ ->
            callbackThread[0] = Thread.currentThread()
            false
        }
        Files.write(dir.resolve("watch.json"), "{ \"flag\": true }".toByteArray(StandardCharsets.UTF_8))

        val watcher = Thread({ backend.update("watch.json") }, "OneConfig Config Watcher")
        watcher.start()
        watcher.join()

        assertFalse(h.flag, "value must not be applied on the watcher thread")
        assertNull(callbackThread[0])
        assertEquals(1, QueueScreenPlatform.TASKS.size)

        QueueScreenPlatform.TASKS.poll().run()
        assertTrue(h.flag)
        assertSame(Thread.currentThread(), callbackThread[0])
    }

    @Test
    @Suppress("UNCHECKED_CAST") // every NightConfig serializer writes strings
    fun closedWatcherCannotOverwriteReboundProfile() {
        val oldDir = Files.createDirectory(tempDir.resolve("old"))
        val newDir = Files.createDirectory(tempDir.resolve("new"))
        Files.writeString(oldDir.resolve("watch.json"), "{ \"flag\": false }")
        Files.writeString(newDir.resolve("watch.json"), "{ \"flag\": false }")
        val oldBackend = FileBackend(oldDir, *NightConfigSerializer.ALL as Array<FileSerializer<String>>)
        val newBackend = FileBackend(newDir, *NightConfigSerializer.ALL as Array<FileSerializer<String>>)
        val holder = Holder()
        val tree = Tree.tree("watch.json")
        tree.put(Properties.field<Any?>("flag", null, Holder::class.java.getDeclaredField("flag"), holder))
        oldBackend.register(tree)
        oldBackend.addWatcher()
        try {
            Files.writeString(oldDir.resolve("watch.json"), "{ \"flag\": true }")
            val staleUpdate = awaitTask()
            oldBackend.closeWatcher()
            newBackend.register(tree)
            // reopening must not make work from the previous watcher valid again
            oldBackend.addWatcher()
            staleUpdate.run()
            assertFalse(holder.flag, "closed watcher must not overwrite the new profile")

            Files.writeString(oldDir.resolve("watch.json"), "{ \"flag\": true }")
            // one write can fire several MODIFY events, so rejected tasks from the closed watcher may still be queued
            while (!holder.flag) awaitTask().run()
        } finally {
            oldBackend.closeWatcher()
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["tree", "id", "all"])
    @Suppress("UNCHECKED_CAST") // every NightConfig serializer writes strings
    fun newerSaveInvalidatesQueuedUpdate(saveMethod: String) {
        val file = tempDir.resolve("watch.json")
        Files.writeString(file, "{ \"flag\": false }")
        val backend = OpenBackend(tempDir)
        val tree = Tree.tree("watch.json")
        val flag = Properties.simple("flag", null, null, false)
        tree.put(flag)
        backend.register(tree)
        val callbacks: IntArray = intArrayOf(0)
        flag.addCallback { _ ->
            callbacks[0]++
            false
        }

        Files.writeString(file, "{ \"flag\": true }")
        backend.update("watch.json")
        val staleUpdate = awaitTask()
        when (saveMethod) {
            "tree" -> assertTrue(backend.save(tree))
            "id" -> assertTrue(backend.save("watch.json"))
            "all" -> backend.saveAll()
        }
        staleUpdate.run()
        assertFalse(flag.get() == true, "queued reload must not undo a newer local save")
        assertEquals(0, callbacks[0], "discarded reload must not fire callbacks")
        assertEquals(false, backend.load("watch.json")?.getProp("flag")?.get())

        Files.writeString(file, "{ \"flag\": true }")
        backend.update("watch.json")
        val other = Tree.tree("other.json")
        other.put(Properties.simple("flag", null, null, false))
        assertTrue(backend.save(other))
        awaitTask().run()
        assertEquals(true, flag.get())
        assertEquals(1, callbacks[0])
    }

    @Test
    @Suppress("UNCHECKED_CAST") // every NightConfig serializer writes strings
    fun closedWatcherCannotRestoreDeletedFile() {
        val file = tempDir.resolve("watch.json")
        Files.writeString(file, "{ \"flag\": false }")
        val backend = OpenBackend(tempDir)
        val tree = Tree.tree("watch.json")
        tree.put(Properties.simple("flag", null, null, false))
        backend.register(tree)
        backend.addWatcher()
        try {
            Files.delete(file)
            val staleSave = awaitTask()
            backend.closeWatcher()
            backend.addWatcher()
            staleSave.run()
            assertFalse(Files.exists(file), "closed watcher must not recreate a file after profile switch")
        } finally {
            backend.closeWatcher()
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = [false, true])
    fun externalEditAfterSaveIsApplied(renameSave: Boolean) {
        val file = tempDir.resolve("watch.json")
        Files.writeString(file, "{ \"flag\": false }")
        val backend = FileBackend(tempDir, NightConfigSerializer.JSON)
        val tree = Tree.tree("watch.json")
        val flag = Properties.simple("flag", null, null, false)
        tree.put(flag)
        backend.register(tree)
        backend.addWatcher()
        try {
            assertTrue(backend.save(tree))
            if (renameSave) {
                // like vim and VS Code
                val edited = Files.writeString(Files.createDirectory(tempDir.resolve("editor")).resolve("watch.json"), "{ \"flag\": true }")
                Files.move(edited, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } else {
                Files.writeString(file, "{ \"flag\": true }")
            }
            while (flag.get() != true) awaitTask().run()
        } finally {
            backend.closeWatcher()
        }
    }

    @Test
    @Suppress("UNCHECKED_CAST") // every NightConfig serializer writes strings
    fun watcherSkipsSubFoldersUiOnlyTreesAndUnchangedContent() {
        val watched = tempDir.resolve("watch.json")
        val sentinel = tempDir.resolve("sentinel.json")
        val modFolder = Files.createDirectory(tempDir.resolve("skyhanni"))
        Files.writeString(watched, "{ \"flag\": false }")
        Files.writeString(sentinel, "{ \"flag\": false }")
        val requested = LinkedBlockingQueue<String>()
        val backend = object : FileBackend(tempDir, *NightConfigSerializer.ALL as Array<FileSerializer<String>>) {
            override fun requestUpdate(id: String?, isActive: BooleanSupplier) {
                requested.add(id)
            }
        }
        for (id in arrayOf("watch.json", "sentinel.json")) {
            val tree = Tree.tree(id)
            tree.put(Properties.simple("flag", null, null, false))
            backend.register(tree)
        }
        val uiOnly = Tree.tree("skyhanni")
        uiOnly.addMetadata(Backend.UI_ONLY_METADATA, true)
        backend.register(uiOnly)

        backend.addWatcher()
        try {
            Files.writeString(modFolder.resolve("config.json"), "{ \"a\": 1 }")
            Files.writeString(watched, "{ \"flag\": true  }", StandardOpenOption.WRITE)
            assertEquals("watch.json", requested.poll(30, TimeUnit.SECONDS))

            Files.writeString(watched, "{ \"flag\": true  }", StandardOpenOption.WRITE)
            Files.writeString(modFolder.resolve("config.json"), "{ \"a\": 2 }")
            Files.writeString(sentinel, "{ \"flag\": true  }", StandardOpenOption.WRITE)
            assertEquals("sentinel.json", requested.poll(30, TimeUnit.SECONDS))
            assertNull(requested.poll(1, TimeUnit.SECONDS))
        } finally {
            backend.closeWatcher()
        }
    }

    private companion object {

        private fun awaitTask(): Runnable {
            val task = QueueScreenPlatform.TASKS.poll(10, TimeUnit.SECONDS)
            assertNotNull(task, "watcher must queue an update")
            return task
        }
    }
}
