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

package org.polyfrost.oneconfig.internal.ui.keybind

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.MinecraftKeybindCodec
import org.polyfrost.oneconfig.internal.OneConfigConfig
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files

/**
 * Clears keybinds that would conflict with OneConfig's own open keybind
 *
 * Each keybind is considered once on the launch it is first seen and the considered identifiers are
 * remembered across launches so a mod installed later still gets cleared while a bind the user moved
 * onto OneConfig's key themselves is left alone
 *
 * A keybind missing from options.txt is considered again, as a launch without its mod rewrote the file
 * and reset it to its default
 *
 * Keybinds outside the vanilla keybind system are reported here by the owning mod's compat layer
 * through [isNew] and [save]
 */
object KeybindConflicts {
    private val LOGGER = LogManager.getLogger("OneConfig/Keybinds")
    private const val STATE_FILE = "keybind-conflicts.json"
    private const val CHECKED_KEYBINDS = "checkedKeybinds"

    private val stateProp: Property<*> by lazy(::load)
    private val checked: MutableSet<String> by lazy { storedKeybinds(stateProp.get()) }
    private var dirty = false
    private var savedKeybinds: Set<String> = emptySet()

    /**
     * The key OneConfig's open keybind occupies and which conflicting keybinds are cleared from
     *
     * [InputConstants.UNKNOWN] when the keybind is unbound or uses modifiers, mouse buttons or a
     * key combo, as those cannot clash with a plain single-key bind
     */
    @JvmStatic
    fun key(): InputConstants.Key {
        val keybind = OneConfigConfig.oneConfigKeybind
        if (keybind.mods != KeyModifiers.NONE) return InputConstants.UNKNOWN
        val keys = keybind.keyCodes
        val mouse = keybind.mouseBtns
        if (keys == null || keys.size != 1 || (mouse != null && mouse.isNotEmpty())) return InputConstants.UNKNOWN
        return MinecraftKeybindCodec.keysym(keys[0])
    }

    /**
     * Records `id` as checked and returns whether it had never been checked on a previous launch
     *
     * Identifiers outside the vanilla keybind system should be prefixed with the owning mod's id and
     * [save] must be called once done to persist them
     */
    @JvmStatic
    @Synchronized
    fun isNew(id: String): Boolean {
        if (!checked.add(id)) return false
        dirty = true
        return true
    }

    /**
     * Persists the identifiers recorded through [isNew]
     */
    @JvmStatic
    @Synchronized
    fun save() {
        if (!dirty) return
        dirty = false
        stateProp.setAs(checked.toTypedArray())
        ConfigManager.internal().saveInBackground(STATE_FILE)
    }

    /**
     * Records which keybinds options.txt holds a binding for, before anything rewrites it this launch
     */
    @JvmStatic
    fun readSavedKeybinds(optionsFile: File) {
        val saved = LinkedHashSet<String>()
        if (optionsFile.exists()) {
            try {
                // decoded leniently so one malformed line cannot hide every saved keybind
                String(Files.readAllBytes(optionsFile.toPath()), StandardCharsets.UTF_8).lines().forEach { line ->
                    val colon = line.indexOf(':')
                    if (line.startsWith("key_") && colon > 0) saved.add(line.substring(4, colon))
                }
            } catch (e: IOException) {
                LOGGER.warn("Failed to read saved keybinds from {}", optionsFile, e)
            }
        }
        savedKeybinds = saved
    }

    /**
     * Unbinds Minecraft keybinds that conflict with OneConfig's keybind
     */
    @JvmStatic
    fun unbindMinecraftKeybinds() {
        val key = key()
        if (key === InputConstants.UNKNOWN) return
        val keyName = key.name
        val unbound = ArrayList<String>()

        for (keyMapping in MinecraftKeybindProvider.managedMappings()) {
            if (!isNew(keyMapping.name) && savedKeybinds.contains(keyMapping.name)) continue
            if (keyName != keyMapping.saveString()) continue
            keyMapping.setKey(InputConstants.UNKNOWN)
            unbound.add(keyMapping.name)
        }

        if (unbound.isNotEmpty()) {
            KeyMapping.resetMapping()
            Minecraft.getInstance().options.save()
            LOGGER.info("Unbound {} Minecraft keybind(s) using {}: {}", unbound.size, keyName, unbound)
        }
        save()
    }

    private fun load(): Property<*> {
        val state = ConfigManager.internal().register(
            Tree.tree(STATE_FILE).put(
                Properties.simple(CHECKED_KEYBINDS, "Checked Keybinds",
                    "Keybinds which have already been checked against OneConfig's keybind.",
                    emptyArray<String>(), Array<String>::class.java)
            )
        ).get()
        return requireNotNull(state.getProp(CHECKED_KEYBINDS))
    }

    private fun storedKeybinds(stored: Any?): MutableSet<String> {
        val names = when (stored) {
            is Array<*> -> stored.asIterable()
            is Iterable<*> -> stored
            else -> emptyList()
        }
        return names.mapNotNullTo(LinkedHashSet()) { it?.toString() }
    }
}
