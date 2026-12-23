package org.polyfrost.oneconfig.internal.ui.keybind

import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.internal.AtomicFiles
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl.OneConfigKeybindAdapter
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.slf4j.LoggerFactory
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicBoolean
import java.util.function.Predicate

object ProfileKeybinds {
    private val LOGGER = LoggerFactory.getLogger("OneConfig/ProfileKeybinds")
    private const val FILE_NAME = "profile-keybinds"

    private val adapter = OneConfigKeybindAdapter()

    private val props = LinkedHashMap<String, Property<OneConfigKeybind>>()
    private val switching = AtomicBoolean()
    private var initialized = false

    private val listener = object : ConfigManager.ProfileChangeListener {
        override fun onProfileChanged(newProfile: String) {}

        override fun onProfileRenamed(oldProfile: String, newProfile: String) = rename(oldProfile, newProfile)

        override fun onProfileDeleted(profile: String) = remove(profile)
    }

    private fun file(): Path = ConfigManager.internal().folder.resolve(FILE_NAME)

    @JvmStatic
    @Synchronized
    fun init() {
        if (initialized) return
        initialized = true
        try {
            val path = file()
            if (Files.exists(path)) {
                val existing = ConfigManager.profiles().toSet()
                var migrate = false
                Files.readAllLines(path, StandardCharsets.UTF_8).forEach { line ->
                    val parts = line.split('\t', limit = 4)
                    if (parts.size < 4) return@forEach
                    val profile = parts[3]
                    val mods = parts[0].toByteOrNull() ?: return@forEach
                    if (profile !in existing) return@forEach
                    val keys = parseInputs(parts[1])
                    val mouse = parseInputs(parts[2])
                    val read = if ((keys + mouse).all { it.toIntOrNull() != null }) {
                        // raw codes from the old format, migrated to names on load
                        migrate = true
                        OneConfigKeybind(keys.map(String::toInt).toIntArray(), mouse.map(String::toInt).toIntArray(), mods, 0L) { true }
                    } else {
                        adapter.deserialize(mapOf("keyCodes" to keys, "mouseBtns" to mouse, "mods" to mods))
                    }
                    props[profile] = create(profile, read)
                }
                if (migrate) persist()
            }
        } catch (e: Exception) {
            LOGGER.error("Failed to load profile keybinds", e)
        }
        ConfigManager.addProfileChangeListener(listener)
    }

    @Synchronized
    fun property(profile: String): Property<OneConfigKeybind> {
        init()
        return props.getOrPut(profile) { create(profile, null) }
    }

    private fun parseInputs(raw: String): List<String> = raw.split(',').filter { it.isNotEmpty() }

    private fun joinInputs(inputs: Any?): String = (inputs as List<*>?).orEmpty().joinToString(",")

    private fun create(profile: String, from: OneConfigKeybind?): Property<OneConfigKeybind> {
        val bind = BindNotInScreen(from?.keyCodes, from?.mouseBtns, from?.mods ?: 0, 0L) { pressed ->
            if (pressed) switchTo(profile)
            true
        }
        bind.unresolvedKeyInputs = from?.unresolvedKeyInputs
        bind.unresolvedMouseInputs = from?.unresolvedMouseInputs
        KeybindManager.register(bind)
        val prop = Properties.simple<OneConfigKeybind>("profile:$profile", profile, null, bind, OneConfigKeybind::class.java)
        prop.addCallback(Predicate<OneConfigKeybind> {
            persist()
            false
        })
        return prop
    }

    @Synchronized
    private fun rename(oldProfile: String, newProfile: String) {
        val old = props.remove(oldProfile) ?: return
        val bind = old.get() ?: return
        KeybindManager.unregister(bind)
        props[newProfile] = create(newProfile, bind)
        persist()
    }

    @Synchronized
    private fun remove(profile: String) {
        val old = props.remove(profile) ?: return
        old.get()?.let { KeybindManager.unregister(it) }
        persist()
    }

    @Synchronized
    private fun persist() {
        try {
            val lines = props.mapNotNull { (profile, prop) ->
                val bind = prop.get()
                if (bind == null || !bind.isBound && !bind.hasUnresolvedInputs) return@mapNotNull null
                val saved = adapter.serialize(bind)
                "${bind.mods}\t${joinInputs(saved["keyCodes"])}\t${joinInputs(saved["mouseBtns"])}\t$profile"
            }
            val path = file()
            Files.createDirectories(path.parent)
            AtomicFiles.write(path, lines.joinToString("\n").toByteArray(StandardCharsets.UTF_8))
        } catch (e: Exception) {
            LOGGER.error("Failed to persist profile keybinds", e)
        }
    }

    private fun switchTo(profile: String) {
        if (ConfigManager.activeProfile() == profile) return
        if (!switching.compareAndSet(false, true)) return
        val thread = Thread({
            try {
                ConfigManager.openProfile(profile)
                if (OneConfigConfig.profileSwitchToast) {
                    val name = profile.ifEmpty { translated("oneconfig.profiles.default", "Default") }
                    Notifications.info(
                        translated("oneconfig.profiles.switched.title", "Profile switched"),
                        translated("oneconfig.profiles.switched.text", "Now using {name}.", "name" to name),
                    )
                }
            } catch (t: Throwable) {
                LOGGER.error("Failed to switch to profile {}", profile, t)
                Notifications.error(translated("oneconfig.profiles.switch_failed", "Could not switch profile"), t.message ?: t::class.java.simpleName)
            } finally {
                switching.set(false)
            }
        }, "OneConfig Profile Keybind")
        thread.isDaemon = true
        thread.start()
    }
}
