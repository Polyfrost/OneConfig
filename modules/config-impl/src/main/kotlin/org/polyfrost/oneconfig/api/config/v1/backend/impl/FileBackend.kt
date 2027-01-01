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

package org.polyfrost.oneconfig.api.config.v1.backend.impl

import org.jetbrains.annotations.ApiStatus
import org.jetbrains.annotations.UnmodifiableView
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import org.polyfrost.oneconfig.api.config.v1.exceptions.SerializationException
import org.polyfrost.oneconfig.api.config.v1.internal.AtomicFiles
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.FileSerializer
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.utils.v1.Multithreading
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.ClosedWatchServiceException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardWatchEventKinds
import java.nio.file.WatchService
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.util.concurrent.ConcurrentHashMap
import java.util.function.BiConsumer

public open class FileBackend public constructor(
    @JvmField public val folder: Path,
    vararg serializers: FileSerializer<String>,
) : Backend() {
    private val byExtension = HashMap<String, FileSerializer<String>>(4)
    @Volatile private var watcherService: WatchService? = null
    private val selfEvents = ConcurrentHashMap.newKeySet<String>()
    private val knownContent = ConcurrentHashMap<String, ByteArray>()

    private val pendingWrites = LinkedHashMap<String, PendingWrite>()
    private var writerQueued = false
    private var writing: String? = null
    @Volatile private var writesDirectly = false

    init {
        for (s in serializers) {
            addSerializer(s)
        }
        mkdirs(folder)
    }

    // a newer watcher replaces this one, which identity tells apart
    @Throws(IOException::class)
    @Synchronized
    public open fun addWatcher(): FileBackend {
        if (watcherService != null) return this
        val service = folder.fileSystem.newWatchService()
        // saves replace files by rename, which is reported as ENTRY_CREATE rather than ENTRY_MODIFY
        folder.register(service, StandardWatchEventKinds.ENTRY_CREATE, StandardWatchEventKinds.ENTRY_MODIFY, StandardWatchEventKinds.ENTRY_DELETE)
        knownContent.clear()
        watcherService = service

        val t = Thread {
            var i = 0
            while (watcherService === service) {
                try {
                    val key = service.take()
                    for (event in key.pollEvents()) {
                        if (watcherService !== service) break
                        if (event.kind() === StandardWatchEventKinds.OVERFLOW) {
                            continue
                        }
                        val p = event.context() as Path
                        val id = p.toString()
                        val deleted = event.kind() === StandardWatchEventKinds.ENTRY_DELETE
                        // Windows may report the target of a replacing rename as deleted; keep the mark for its create event
                        if (deleted && Files.exists(folder.resolve(id))) continue
                        if (selfEvents.remove(id)) {
                            LOGGER.debug("Dodged self-created event for {}!", id)
                            continue
                        }
                        if (!exists(id)) continue

                        if (deleted) {
                            LOGGER.info("config {} deleted? saving", id)
                            Platform.screen().runOnUiThread {
                                val tree = trees.find { it.id == id }
                                if (watcherService === service && tree != null && !Files.exists(folder.resolve(id))) saveInBackground(tree) { _, _ -> }
                            }
                        } else if (isExternalChange(id)) {
                            LOGGER.info("config {} modified externally, reloading", id)
                            requestUpdate(id) { watcherService === service }
                        }
                    }
                    if (watcherService !== service) break
                    if (!key.reset()) {
                        LOGGER.error("file watcher is invalid; disabled!")
                        break
                    }
                } catch (_: ClosedWatchServiceException) {
                    break
                } catch (e: Exception) {
                    i++
                    LOGGER.error("error with config file watcher (error no. {})", i, e)
                    if (i > 10) {
                        LOGGER.error("Too many errors, shutting down file watcher!")
                        break
                    }
                }
            }
            synchronized(this@FileBackend) {
                if (watcherService === service) watcherService = null
            }
            try {
                service.close()
            } catch (e: IOException) {
                LOGGER.error("Failed to close file watcher service", e)
            }
        }
        t.name = "OneConfig Config Watcher"
        t.isDaemon = true
        t.start()
        LOGGER.info("installed watcher to ./{}", folder)
        return this
    }

    @Synchronized
    private fun isExternalChange(id: String): Boolean {
        if (!canUpdate(id)) return false
        val p = folder.resolve(id)
        if (!Files.isRegularFile(p)) return false
        val digest: ByteArray
        try {
            digest = digest(Files.readAllBytes(p))
        } catch (_: IOException) {
            return true
        }
        val known = knownContent.put(id, digest)
        if (known != null && MessageDigest.isEqual(known, digest)) {
            LOGGER.debug("config {} modified but content is unchanged, skipping reload", id)
            return false
        }
        return true
    }

    public open fun hasWatcher(): Boolean = watcherService != null

    @Synchronized
    public open fun closeWatcher() {
        val service = watcherService
        watcherService = null
        if (service == null) return
        try {
            service.close()
        } catch (e: IOException) {
            LOGGER.error("Failed to close file watcher service", e)
        }
    }

    public open fun dodge(fileName: String?) {
        if (fileName != null) selfEvents.add(fileName)
    }

    @Throws(Exception::class)
    public open fun load0(p: Path, id: String): Tree? {
        if (!Files.exists(p)) return null
        val serializer = getSerializer(p)
        if (serializer == null) {
            LOGGER.error("No serializer found for loading file {}", p)
            return null
        }
        val src = read(p)
        if (src.trim { it <= ' ' }.isEmpty()) {
            LOGGER.warn("read empty contents for config ID {}, skipping update (not marking corrupted)", id)
            return null
        }
        try {
            return serializer.deserialize(src)
        } catch (e: Exception) {
            LOGGER.error("Failed to load config ID {}, marking file as corrupted, config will be reset!", id, e)
            var backup = p.resolveSibling(p.fileName.toString() + ".corrupted")
            try {
                Files.move(p, backup, StandardCopyOption.REPLACE_EXISTING)
            } catch (moveFailure: IOException) {
                // the reset saves defaults over p, so a backup must exist somewhere first
                LOGGER.error("Failed to move corrupted config {}, copying it instead", id, moveFailure)
                backup = folder.resolve(id + ".corrupted." + System.currentTimeMillis())
                Files.copy(p, backup)
            }
            try {
                Notifications.error(id + ": config could not be read",
                        "The settings saved in this file could not be loaded. A backup was saved as " + backup.fileName + ".")
            } catch (t: Throwable) {
                LOGGER.error("failed to notify about the corrupted config {}", id, t)
            }
            return null
        }
    }

    @Throws(Exception::class)
    override fun load0(id: String): Tree? {
        awaitWrite(id)
        return load0(folder.resolve(id), id)
    }

    public override fun save0(tree: Tree): Boolean {
        val id = tree.id ?: throw NullPointerException("tree has no ID")
        val p = folder.resolve(id)
        val serializer = getSerializer(p)
        if (serializer == null) {
            LOGGER.error("No serializer found for saving file {}", p)
            return false
        }
        // saves come from both the game thread and a worker; serializing and writing under one lock keeps them
        // from sharing the .tmp file and makes the last save the one that lands on disk
        var replaced: PendingWrite? = null
        try {
            synchronized(this) {
                val data = synchronized(pendingWrites) {
                    serializer.serialize(tree).toByteArray(CHARSET).also {
                        replaced = pendingWrites.remove(id)
                        writing = id
                    }
                }
                try {
                    store(id, data)
                } finally {
                    synchronized(pendingWrites) { writing = null }
                }
            }
        } catch (e: Exception) {
            finish(replaced, e)
            throw e
        }
        finish(replaced, null)
        return true
    }

    @ApiStatus.Internal
    override fun saveInBackground0(tree: Tree, onFinished: BiConsumer<Boolean, Exception?>): Boolean {
        val id = tree.id ?: throw NullPointerException("tree has no ID")
        val p = folder.resolve(id)
        val serializer = getSerializer(p)
        if (serializer == null) {
            LOGGER.error("No serializer found for saving file {}", p)
            return false
        }
        synchronized(pendingWrites) {
            enqueue(id, serializer.serialize(tree).toByteArray(CHARSET), onFinished)
        }
        if (writesDirectly) flushWrites()
        return true
    }

    @ApiStatus.Internal
    override fun deleteInBackground0(tree: Tree): Boolean {
        val id = tree.id ?: throw NullPointerException("tree has no ID")
        synchronized(pendingWrites) { enqueue(id, null, null) }
        if (writesDirectly) flushWrites()
        return true
    }

    @ApiStatus.Internal
    public fun writeInBackground(id: String, data: ByteArray) {
        synchronized(pendingWrites) { enqueue(id, data, null) }
        if (writesDirectly) flushWrites()
    }

    private fun enqueue(id: String, data: ByteArray?, onFinished: BiConsumer<Boolean, Exception?>?) {
        val waiting = pendingWrites[id]?.listeners.orEmpty()
        pendingWrites[id] = PendingWrite(data, if (onFinished == null) waiting else waiting + onFinished)
        if (writerQueued || writesDirectly) return
        Multithreading.submit(Runnable {
            synchronized(pendingWrites) { writerQueued = false }
            flushWrites()
        })
        writerQueued = true
    }

    @ApiStatus.Internal
    public fun writeDirectly() {
        writesDirectly = true
        flushWrites()
    }

    @ApiStatus.Internal
    public fun flushWrites() {
        do { val more = writeNext() } while (more)
    }

    private fun writeNext(): Boolean {
        val finished: PendingWrite
        var failure: Exception? = null
        synchronized(this) {
            val (id, write) = synchronized(pendingWrites) {
                val entries = pendingWrites.entries.iterator()
                if (!entries.hasNext()) return false
                entries.next().toPair().also {
                    entries.remove()
                    writing = it.first
                }
            }
            finished = write
            try {
                if (write.data != null) store(id, write.data) else remove(id)
            } catch (e: Exception) {
                LOGGER.error("error {} tree with ID {}!", if (write.data != null) "saving" else "deleting", id, e)
                failure = e
            } finally {
                synchronized(pendingWrites) { writing = null }
            }
        }
        finish(finished, failure)
        return true
    }

    private fun awaitWrite(id: String) {
        if (synchronized(pendingWrites) { id in pendingWrites || writing == id }) flushWrites()
    }

    private fun store(id: String, data: ByteArray) {
        val p = folder.resolve(id)
        val name = p.fileName.toString()
        // marked first so the watcher can't see the rename before the mark exists
        dodge(name)
        try {
            write(p, data)
        } catch (e: RuntimeException) {
            selfEvents.remove(name)
            throw e
        }
        knownContent[id] = digest(data)
    }

    @Throws(Exception::class)
    override fun delete0(tree: Tree): Boolean {
        val id = tree.id ?: throw NullPointerException("tree has no ID")
        var replaced: PendingWrite? = null
        val removed = try {
            synchronized(this) {
                replaced = synchronized(pendingWrites) { pendingWrites.remove(id) }
                remove(id)
            }
        } catch (e: Exception) {
            finish(replaced, e)
            throw e
        }
        finish(replaced, null)
        return removed
    }

    private fun remove(id: String): Boolean {
        val p = folder.resolve(id)
        if (!Files.exists(p)) return false
        Files.delete(p)
        knownContent.remove(id)
        return true
    }

    /**
     * Gather all files in this directory and make trees of them where possible
     */
    public open fun gatherAll(): Collection<Tree> = gatherAll(null)

    /**
     * Inspect all files in this directory (and optionally the given directory) and make trees of them where possible
     */
    public open fun gatherAll(sub: String?): Collection<Tree> {
        flushWrites()
        val out = ArrayList<Tree>()
        try {
            Files.newDirectoryStream(mkdirs(if (sub != null) folder.resolve(sub) else folder)).use { stream ->
                for (p in stream) {
                    if (!Files.isRegularFile(p) || p.toString().contains(".corrupted")) continue
                    val serializer = getSerializer(p) ?: continue
                    try {
                        val t = serializer.deserialize(read(p))
                        var id = folder.relativize(p).toString()
                        val separator = p.fileSystem.separator
                        if ("/" != separator) id = id.replace(separator, "/")
                        t.setID(id)
                        out.add(t)
                    } catch (e: Exception) {
                        LOGGER.error("didn't gather tree from {}: {}", p, e.message)
                    }
                }
            }
        } catch (e: IOException) {
            LOGGER.error("Failed to gather all configs", e)
        }
        out.trimToSize()
        return out
    }

    public open val serializers: @UnmodifiableView Collection<FileSerializer<String>>
        get() = byExtension.values

    public open fun addSerializer(serializer: FileSerializer<String>) {
        for (ext in serializer.getExtensions()) {
            val out = byExtension.putIfAbsent(ext, serializer)
            if (out != null) LOGGER.warn("Serializer already registered for extension {}", ext)
        }
    }

    override fun corrupt0(t: Tree): Boolean {
        val p = folder.resolve(t.id.toString())
        flushWrites()
        try {
            Files.move(p, folder.resolve(t.id + ".corrupted"), StandardCopyOption.REPLACE_EXISTING)
            return true
        } catch (e: IOException) {
            LOGGER.error("Failed to mark config {} as corrupted", t.id, e)
            return false
        }
    }

    protected open fun getSerializer(p: Path): FileSerializer<String>? {
        val path = p.toString()
        val i = path.lastIndexOf('.')
        if (i == -1) {
            return byExtension[".yml"]
        }
        return byExtension[path.substring(i)]
    }

    private fun finish(write: PendingWrite?, failure: Exception?) {
        for (listener in write?.listeners.orEmpty()) {
            try {
                listener.accept(failure == null, failure)
            } catch (t: Throwable) {
                LOGGER.error("Config save listener failed", t)
            }
        }
    }

    private class PendingWrite(val data: ByteArray?, val listeners: List<BiConsumer<Boolean, Exception?>>)

    public companion object {
        private val CHARSET = StandardCharsets.UTF_8

        @JvmStatic
        protected fun mkdirs(p: Path): Path {
            try {
                return Files.createDirectories(p)
            } catch (e: IOException) {
                throw SerializationException("Failed to create directory", e)
            }
        }

        @JvmStatic
        protected fun read(p: Path): String {
            try {
                return String(Files.readAllBytes(p), CHARSET)
            } catch (e: Exception) {
                throw SerializationException("Failed to read file", e)
            }
        }

        @JvmStatic
        protected fun write(p: Path, s: String) {
            write(p, s.toByteArray(CHARSET))
        }

        private fun write(p: Path, data: ByteArray) {
            try {
                Files.createDirectories(p.parent)
                AtomicFiles.write(p, data)
            } catch (e: Exception) {
                throw SerializationException("Failed to write file", e)
            }
        }

        private fun digest(data: ByteArray): ByteArray {
            try {
                return MessageDigest.getInstance("SHA-256").digest(data)
            } catch (e: NoSuchAlgorithmException) {
                throw IllegalStateException(e)
            }
        }
    }
}
