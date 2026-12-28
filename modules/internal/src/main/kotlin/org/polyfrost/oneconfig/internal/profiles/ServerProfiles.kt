package org.polyfrost.oneconfig.internal.profiles

import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.internal.AtomicFiles
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.slf4j.LoggerFactory
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

object ServerProfiles {
    private val LOGGER = LoggerFactory.getLogger("OneConfig/ServerProfiles")
    private const val FILE_NAME = "profile-servers"
    private const val RESTORE_FILE_NAME = "profile-servers-restore"

    private var servers: LinkedHashMap<String, String>? = null
    private var initialized = false

    @Volatile
    private var executor: ExecutorService? = null

    private val switcher = ServerProfileSwitcher(object : ProfileOps {
        override fun activeProfile(): String = ConfigManager.activeProfile()

        override fun exists(profile: String): Boolean = profile.isEmpty() || try {
            Files.isDirectory(ConfigManager.profileDir(profile))
        } catch (_: IllegalArgumentException) {
            false
        }

        override fun open(profile: String) = ConfigManager.openProfile(profile)
    }, object : RestoreStore {
        override fun load(): PendingRestore? = try {
            PendingRestore.decode(String(Files.readAllBytes(restoreFile()), StandardCharsets.UTF_8))
        } catch (e: Exception) {
            LOGGER.error("Failed to read the pending server profile restore", e)
            null
        }

        override fun save(pending: PendingRestore) {
            try {
                val path = restoreFile()
                Files.createDirectories(path.parent)
                AtomicFiles.write(path, pending.encode().toByteArray(StandardCharsets.UTF_8))
            } catch (e: Exception) {
                LOGGER.error("Failed to save the pending server profile restore", e)
            }
        }

        override fun clear() {
            try {
                Files.deleteIfExists(restoreFile())
            } catch (e: Exception) {
                LOGGER.error("Failed to clear the pending server profile restore", e)
            }
        }
    })

    @Volatile
    private var shuttingDown = false

    private val listener = object : ConfigManager.ProfileChangeListener {
        override fun onProfileChanged(newProfile: String) {}

        override fun onProfileRenamed(oldProfile: String, newProfile: String) {
            reassign(oldProfile, newProfile)
            runInOrder { switcher.onRenamed(oldProfile, newProfile) }
        }

        override fun onProfileDeleted(profile: String) {
            reassign(profile, null)
            runInOrder { switcher.onDeleted(profile) }
        }
    }

    @JvmStatic
    @Synchronized
    fun init() {
        if (initialized) return
        initialized = true
        ConfigManager.addProfileChangeListener(listener)
        if (Files.exists(restoreFile())) {
            runInOrder(create = true) {
                val restored = switcher.resume() ?: return@runInOrder
                notifySwitched(restored)
            }
        }
    }

    @JvmStatic
    fun onShutdown() {
        shuttingDown = true
    }

    private fun file(): Path = ConfigManager.internal().folder.resolve(FILE_NAME)

    private fun restoreFile(): Path = ConfigManager.internal().folder.resolve(RESTORE_FILE_NAME)

    @Synchronized
    private fun loaded(rethrow: Boolean = false): LinkedHashMap<String, String> {
        servers?.let { return it }
        val out = LinkedHashMap<String, String>()
        try {
            val path = file()
            if (Files.exists(path)) {
                Files.readAllLines(path, StandardCharsets.UTF_8).forEach { line ->
                    val parts = line.split('\t', limit = 2)
                    if (parts.size < 2) return@forEach
                    val server = ServerProfileRules.normalize(parts[0]) ?: return@forEach
                    out[server] = parts[1]
                }
            }
        } catch (e: Exception) {
            LOGGER.error("Failed to load profile servers", e)
            if (rethrow) throw e
            return out
        }
        servers = out
        return out
    }

    @JvmStatic
    @Synchronized
    fun servers(profile: String): List<String> = loaded().filterValues { it == profile }.keys.toList()

    @JvmStatic
    @Synchronized
    fun setServers(profile: String, entries: List<String>) {
        val normalized = entries.filter { it.isNotBlank() }.map {
            ServerProfileRules.normalize(it) ?: throw IllegalArgumentException(
                translated("oneconfig.profiles.servers.invalid", "\"%s\" is not a server address", it.trim())
            )
        }
        val map = LinkedHashMap(loaded(rethrow = true))
        map.values.removeAll { it == profile }
        normalized.forEach { map[it] = profile }
        persist(map, rethrow = true)
    }

    @Synchronized
    private fun reassign(profile: String, newProfile: String?) {
        val map = LinkedHashMap(loaded())
        if (profile !in map.values) return
        if (newProfile == null) map.values.removeAll { it == profile }
        else map.replaceAll { _, value -> if (value == profile) newProfile else value }
        servers = map
        persist(map)
    }

    private fun persist(map: LinkedHashMap<String, String>, rethrow: Boolean = false) {
        try {
            val lines = map.map { (server, profile) -> "$server\t$profile" }
            val path = file()
            Files.createDirectories(path.parent)
            AtomicFiles.write(path, lines.joinToString("\n").toByteArray(StandardCharsets.UTF_8))
            servers = map
        } catch (e: Exception) {
            LOGGER.error("Failed to persist profile servers", e)
            if (rethrow) throw e
        }
    }

    @JvmStatic
    fun onJoin(address: String?) {
        if (address.isNullOrBlank()) return
        val snapshot = synchronized(this) { LinkedHashMap(loaded()) }
        runInOrder(create = true) {
            val opened = switcher.onJoin(address, snapshot) ?: return@runInOrder
            notifySwitched(opened)
        }
    }

    @JvmStatic
    fun onLeave() {
        runInOrder {
            val restored = switcher.onLeave() ?: return@runInOrder
            notifySwitched(restored)
        }
    }

    private fun runInOrder(create: Boolean = false, action: () -> Unit) {
        val running = executor ?: if (create) startExecutor() else return
        running.execute {
            if (shuttingDown) return@execute
            try {
                action()
            } catch (t: Throwable) {
                LOGGER.error("Failed to switch the server profile", t)
                Notifications.error(
                    translated("oneconfig.profiles.switch_failed", "Could not switch profile"),
                    t.message ?: t::class.java.simpleName,
                )
            }
        }
    }

    @Synchronized
    private fun startExecutor(): ExecutorService = executor ?: Executors.newSingleThreadExecutor { task ->
        Thread(task, "OneConfig Server Profiles").apply { isDaemon = true }
    }.also { executor = it }

    private fun notifySwitched(profile: String) {
        if (!OneConfigConfig.profileSwitchToast) return
        val name = profile.ifEmpty { translated("oneconfig.profiles.default", "Default") }
        Notifications.info(
            translated("oneconfig.profiles.switched.title", "Profile switched"),
            translated("oneconfig.profiles.switched.text", "Now using %s.", name),
        )
    }
}
