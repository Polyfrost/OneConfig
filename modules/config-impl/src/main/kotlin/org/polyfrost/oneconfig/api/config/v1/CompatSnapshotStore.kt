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

import com.electronwill.nightconfig.core.AbstractConfig
import com.electronwill.nightconfig.core.Config
import com.electronwill.nightconfig.core.ConfigFormat
import com.electronwill.nightconfig.core.InMemoryFormat
import com.electronwill.nightconfig.core.io.ConfigParser
import com.electronwill.nightconfig.core.io.ConfigWriter
import com.electronwill.nightconfig.core.io.ParsingMode
import com.electronwill.nightconfig.json.JsonFormat
import com.electronwill.nightconfig.json.JsonParser
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.config.v1.internal.AtomicFiles
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.TreeMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.function.Supplier
import java.lang.reflect.Array as ReflectArray

@ApiStatus.Internal
public class CompatSnapshotStore {

    private val fileName: String
    private val writer = JsonFormat.fancyInstance().createWriter()
    private val parser = createBackedParser()

    private val baseline: CompatSnapshotStore?

    public constructor() : this(FILE_NAME)

    public constructor(fileName: String) : this(fileName, null)

    internal constructor(fileName: String, baseline: CompatSnapshotStore?) {
        this.fileName = fileName
        this.baseline = baseline
        FILE_NAMES.add(fileName)
    }

    private val cache = ConcurrentHashMap<String, MutableMap<String, MutableMap<String, Any>>>()
    private val loadFailures = ConcurrentHashMap<String, IllegalStateException>()

    private val flusher = Executors.newSingleThreadScheduledExecutor { r ->
        val t = Thread(r, "OneConfig-CompatSnapshots")
        t.isDaemon = true
        t
    }
    private val pendingFlush = ConcurrentHashMap<String, ScheduledFuture<*>>()

    private val writeLock = Any()
    private var renders = 0L
    private val lastRenderWritten = HashMap<String, Long>()

    @Synchronized
    public fun load(profile: String): MutableMap<String, MutableMap<String, Any>> {
        val previousFailure = loadFailures[profile]
        if (previousFailure != null) throw poisoned(profile, previousFailure)
        var snapshot: MutableMap<String, MutableMap<String, Any>>? = cache[profile]
        if (snapshot != null) return snapshot
        try {
            snapshot = readFromDisk(profile)
        } catch (failure: IllegalStateException) {
            snapshot = quarantine(profile, failure)
            if (snapshot == null) {
                loadFailures[profile] = failure
                throw failure
            }
        }
        cache[profile] = snapshot
        return snapshot
    }

    /** Reads the snapshot without keeping it, as a kept one is written over the file later */
    @Synchronized
    internal fun peek(profile: String): Map<String, Map<String, Any>> = cache[profile] ?: readFromDisk(profile)

    private fun quarantine(profile: String, failure: IllegalStateException): MutableMap<String, MutableMap<String, Any>>? {
        if (failure !is MalformedSnapshotException) return null
        val file = ConfigManager.profileDir(profile).resolve(fileName)
        val corrupt = nextFreeName(file.resolveSibling(fileName + ".corrupt"))
        try {
            Files.move(file, corrupt, StandardCopyOption.REPLACE_EXISTING)
        }  catch (moveFailure: IOException) {
            failure.addSuppressed(moveFailure)
            return null
        } catch (moveFailure: RuntimeException) {
            failure.addSuppressed(moveFailure)
            return null
        }
        ConfigManager.LOGGER.error(
                "Compat snapshot for profile '{}' is unreadable; moved it to {} and started a new one",
                profile, corrupt, failure
        )
        return ConcurrentHashMap<String, MutableMap<String, Any>>()
    }

    @Synchronized
    public fun getValue(profile: String, treeId: String, key: String): Any? {
        val tree = load(profile)[treeId]
        return if (tree == null) null else tree[key]
    }

    @Synchronized
    public fun hasLoadFailure(profile: String): Boolean {
        if (loadFailures.containsKey(profile)) return true
        if (cache.containsKey(profile)) return false
        try {
            readFromDisk(profile)
            return false
        } catch (failure: IllegalStateException) {
            if (quarantine(profile, failure) != null) return false
            loadFailures[profile] = failure
            return true
        }
    }

    @Synchronized
    public fun putValue(profile: String, treeId: String, key: String, serialized: Any) {
        putValue(profile, treeId, key, serialized, true)
    }

    @Synchronized
    internal fun putValueWithoutScheduling(profile: String, treeId: String, key: String, serialized: Any) {
        putValue(profile, treeId, key, serialized, false)
    }

    private fun putValue(profile: String, treeId: String, key: String, serialized: Any, schedule: Boolean) {
        load(profile).computeIfAbsent(treeId) { _ -> ConcurrentHashMap<String, Any>() }[key] = serialized
        if (schedule) scheduleFlush(profile)
    }

    @Synchronized
    internal fun scheduleFlush(profile: String) {
        if (pendingFlush.containsKey(profile)) return
        val scheduled = AtomicReference<ScheduledFuture<*>?>()
        val next = flusher.schedule(
                { flushScheduled(profile, scheduled.get()) }, 200, TimeUnit.MILLISECONDS
        )
        scheduled.set(next)
        pendingFlush[profile] = next
    }

    private fun flushScheduled(profile: String, expected: ScheduledFuture<*>?) {
        if (expected == null || !pendingFlush.remove(profile, expected)) return
        try {
            val renderedBaseline = renderBaseline()
            val rendered = render(profile, false) ?: return
            write(rendered)
            if (renderedBaseline != null) baseline?.write(renderedBaseline)
        } catch (e: Exception) {
            ConfigManager.LOGGER.error("Failed to write compat snapshot for profile '{}'", profile, e)
        }
    }

    private fun renderBaseline(): Rendered? = try {
        baseline?.render(BASELINE_BUCKET, false)
    } catch (e: Exception) {
        // the snapshot is the only copy of the changed values, so it is written even without its baseline
        ConfigManager.LOGGER.error("Failed to write the compat baseline", e)
        null
    }

    @Synchronized
    public fun flush(profile: String) {
        try {
            flushInternal(profile, false)
        } catch (e: Exception) {
            ConfigManager.LOGGER.error("Failed to write compat snapshot for profile '{}'", profile, e)
        }
    }

    /**
     * Flushes a snapshot for a profile lifecycle operation, propagating any failure to the caller.
     * Unlike [flush], a missing named profile directory is an error rather than a
     * silently ignored delayed write.
     */
    @Throws(IOException::class)
    @Synchronized
    public fun flushOrThrow(profile: String) {
        flushInternal(profile, true)
    }

    @Throws(IOException::class)
    private fun flushInternal(profile: String, requireProfileDirectory: Boolean) {
        cancelPending(profile)
        write(render(profile, requireProfileDirectory) ?: return)
    }

    @Throws(IOException::class)
    private fun write(rendered: Rendered) {
        synchronized(writeLock) {
            val last = lastRenderWritten[rendered.profile]
            if (last != null && last >= rendered.order) return
            AtomicFiles.writeIfChanged(rendered.file, rendered.bytes)
            lastRenderWritten[rendered.profile] = rendered.order
        }
    }

    private fun dropRendered(profile: String) {
        val order = ++renders
        synchronized(writeLock) { lastRenderWritten[profile] = order }
    }

    @Throws(IOException::class)
    @Synchronized
    private fun render(profile: String, requireProfileDirectory: Boolean): Rendered? {
        val loadFailure = loadFailures[profile]
        if (loadFailure != null) throw poisoned(profile, loadFailure)
        val snapshot = cache[profile] ?: return null
        val profileDir = ConfigManager.profileDir(profile)
        // A delayed flush must not recreate a profile that was just renamed or deleted.
        if (profile.isNotEmpty() && !Files.isDirectory(profileDir)) {
            if (requireProfileDirectory) throw NoSuchFileException(profileDir.toString())
            return null
        }
        val file = profileDir.resolve(fileName)
        // Named profile directories are lifecycle-managed by ConfigManager. Recreating one here
        // after a concurrent rename/delete would resurrect a profile from a delayed flush.
        if (profile.isEmpty()) Files.createDirectories(file.parent)
        val bytes: ByteArray
        try {
            bytes = encode(snapshot)
        } catch (failure: Exception) {
            throw IOException("Failed to serialize compat snapshot for profile '" + profile + "'", failure)
        }
        return Rendered(profile, file, bytes, ++renders)
    }

    @Synchronized
    internal fun encode(snapshot: Map<String, *>): ByteArray = writer.writeToString(toConfig(snapshot)).toByteArray(StandardCharsets.UTF_8)

    @Throws(IOException::class)
    @Synchronized
    public fun renameProfile(oldProfile: String, newProfile: String) {
        cancelPending(oldProfile)
        cancelPending(newProfile)
        dropRendered(oldProfile)
        dropRendered(newProfile)
        val loadFailure = loadFailures.remove(oldProfile)
        loadFailures.remove(newProfile)
        val snapshot = cache.remove(oldProfile)
        val updates = cache.remove(newProfile)
        if (loadFailure != null) {
            // The filesystem rename moved the unreadable source file. Keep the destination poisoned
            // rather than allowing an unrelated update under its new identity to overwrite it.
            loadFailures[newProfile] = loadFailure
            return
        }
        if (snapshot == null) {
            if (updates != null) {
                cache[newProfile] = updates
                flushOrThrow(newProfile)
            }
            return
        }
        if (updates != null) {
            for (entry in updates.entries) {
                snapshot.computeIfAbsent(entry.key) { _ -> ConcurrentHashMap<String, Any>() }
                        .putAll(entry.value)
            }
        }
        cache[newProfile] = snapshot
        flushOrThrow(newProfile)
    }

    @Synchronized
    public fun deleteProfile(profile: String) {
        cancelPending(profile)
        dropRendered(profile)
        cache.remove(profile)
        loadFailures.remove(profile)
    }

    private fun cancelPending(profile: String) {
        val pending = pendingFlush.remove(profile)
        pending?.cancel(false)
    }

    // serialized config data is untyped
    @Suppress("UNCHECKED_CAST")
    private fun readFromDisk(profile: String): MutableMap<String, MutableMap<String, Any>> {
        val out = ConcurrentHashMap<String, MutableMap<String, Any>>()
        val file = ConfigManager.profileDir(profile).resolve(fileName)
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) return out
        check(Files.isRegularFile(file)) { "Compat snapshot is not a regular file: " + file }
        val text: String
        try {
            text = String(Files.readAllBytes(file), StandardCharsets.UTF_8)
        } catch (failure: Exception) {
            throw IllegalStateException("Failed to read compat snapshot for profile '" + profile + "'", failure)
        }
        try {
            if (text.trim { it <= ' ' }.isEmpty()) return out
            val cfg = BackedConfig(HashMap<String, Any?>())
            parser.parse(text, cfg, ParsingMode.MERGE)
            val root = fromConfig(cfg)
            for (e in root.entries) {
                if (e.value !is Map<*, *>) {
                    throw IOException("Snapshot namespace '" + e.key + "' is not an object")
                }
                val tree = ConcurrentHashMap<String, Any>()
                tree.putAll(e.value as Map<String, Any>)
                out[e.key] = tree
            }
        } catch (failure: Exception) {
            throw MalformedSnapshotException(
                    "Failed to parse compat snapshot for profile '" + profile + "'", failure
            )
        }
        return out
    }

    private class Rendered(val profile: String, val file: Path, val bytes: ByteArray, val order: Long)

    private class MalformedSnapshotException(message: String, cause: Throwable) : IllegalStateException(message, cause) {

        companion object {
            private const val serialVersionUID = 1L
        }
    }

    private class BackedConfig(map: MutableMap<String, Any?>) : AbstractConfig(map) {

        @Suppress("UNCHECKED_CAST") // the caller names the type it stored under this path
        override fun <T> set(path: List<String>, value: Any): T {
            val key = if (path.size == 1) path[0] else path.joinToString(".")
            return valueMap().put(key, value) as T
        }

        override fun clone(): BackedConfig = BackedConfig(HashMap<String, Any?>(valueMap()))

        override fun createSubConfig(): Config = BackedConfig(HashMap<String, Any?>())

        override fun configFormat(): ConfigFormat<*> = InMemoryFormat.withUniversalSupport()
    }

    private class BackedFormat : ConfigFormat<Config> {

        override fun createWriter(): ConfigWriter = JsonFormat.fancyInstance().createWriter()

        override fun createParser(): ConfigParser<Config> = JsonFormat.fancyInstance().createParser()

        override fun createConfig(mapCreator: Supplier<MutableMap<String, Any?>>): Config = BackedConfig(mapCreator.get())

        override fun supportsComments(): Boolean = false

        override fun supportsType(type: Class<*>): Boolean = true

        companion object {
            @JvmField val INSTANCE: BackedFormat = BackedFormat()
        }
    }

    public companion object {
        internal const val FILE_NAME: String = "compat-snapshots.json"
        internal const val BASELINE_BUCKET: String = ""
        internal const val BASELINE_FILE_NAME: String = "compat-baseline.json"
        internal const val MAX_QUARANTINED: Int = 3
        @JvmField internal val FILE_NAMES: MutableSet<String> = ConcurrentHashMap.newKeySet()

        private fun poisoned(profile: String, cause: IllegalStateException): IllegalStateException = IllegalStateException("Compat snapshot for profile '" + profile + "' is unreadable", cause)

        private fun nextFreeName(preferred: Path): Path {
            var candidate = preferred
            var i = 2
            while (i <= MAX_QUARANTINED && Files.exists(candidate, LinkOption.NOFOLLOW_LINKS)) {
                candidate = preferred.resolveSibling(preferred.fileName.toString() + "." + i)
                i++
            }
            return candidate
        }

        private fun toConfig(map: Map<String, *>): Config {
            val backing = TreeMap<String, Any?>()
            for (e in map.entries) {
                backing[e.key] = toStorable(e.value)
            }
            return BackedConfig(backing)
        }

        // serialized config data is untyped
        @Suppress("UNCHECKED_CAST")
        private fun toStorable(value: Any?): Any? {
            if (value is Map<*, *>) return toConfig(value as Map<String, Any>)
            if (value is List<*>) {
                val `in` = value
                val out = ArrayList<Any?>(`in`.size)
                for (o in `in`) out.add(toStorable(o))
                return out
            }
            if (value != null && value.javaClass.isArray) {
                val len = ReflectArray.getLength(value)
                val out = ArrayList<Any?>(len)
                for (i in 0 until len) out.add(toStorable(ReflectArray.get(value, i)))
                return out
            }
            return value
        }

        private fun fromConfig(cfg: Config): Map<String, Any?> {
            val out = HashMap<String, Any?>()
            for (e in cfg.entrySet()) {
                out[e.key] = fromStorable(e.getRawValue<Any>())
            }
            return out
        }

        // serialized config data is untyped
        @Suppress("UNCHECKED_CAST")
        private fun fromStorable(value: Any?): Any? {
            if (value is Config) return fromConfig(value)
            if (value is List<*>) {
                val `in` = value
                val out = ArrayList<Any?>(`in`.size)
                for (o in `in`) out.add(fromStorable(o))
                return out
            }
            return value
        }

        private fun createBackedParser(): ConfigParser<*> {
            try {
                val ctor = JsonParser::class.java.getDeclaredConstructor(ConfigFormat::class.java)
                ctor.isAccessible = true
                return ctor.newInstance(BackedFormat.INSTANCE)
            } catch (t: Throwable) {
                ConfigManager.LOGGER.warn("Could not build dot-safe compat-snapshot parser; falling back to default", t)
                return JsonFormat.fancyInstance().createParser()
            }
        }
    }
}
