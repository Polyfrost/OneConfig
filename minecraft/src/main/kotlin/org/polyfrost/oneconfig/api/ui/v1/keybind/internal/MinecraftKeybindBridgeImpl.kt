package org.polyfrost.oneconfig.api.ui.v1.keybind.internal

import com.mojang.blaze3d.platform.InputConstants
import java.util.Collections
import java.util.IdentityHashMap
import java.util.TreeSet
import kotlin.experimental.or
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.MinecraftKeybindBridge
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind

//? if >= 1.21.11 {
import net.minecraft.resources.Identifier
//?}

//? if >= 1.21.10 {
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

//?}

//? if = 1.8.9 {
/*import org.polyfrost.oneconfig.internal.legacy.KeyCodes
*///?}

/**
 * Mirrors [OneConfigKeybind]s into Minecraft's native Controls menu
 */
@OptIn(ExperimentalOneConfigUiApi::class) // OneConfig implements this API itself
class MinecraftKeybindBridgeImpl : MinecraftKeybindBridge {

    //? if >=1.21.10 {
    private val categories = HashMap<String, KeyMapping.Category>()
    private val usedPaths = HashSet<String>()

    private fun categoryFor(name: String?): KeyMapping.Category {
        val label = if (name.isNullOrBlank()) "OneConfig" else name
        return categories.getOrPut(label) {
            val id = Identifier.fromNamespaceAndPath("oneconfig", uniquePath(label))
            CATEGORY_LABELS[id] = label
            KeyMapping.Category.register(id)
        }
    }

    private fun uniquePath(name: String): String {
        var base = name.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9/._-]"), "_")
        if (base.isEmpty()) base = "keybinds"
        var path = base
        var i = 2
        while (!usedPaths.add(path)) {
            path = base + "_" + i
            i++
        }
        return path
    }
    //?} else {
    /*private fun categoryFor(name: String?): String {
        val label = if (name.isNullOrBlank()) "OneConfig" else name
        //? if > 1.8.9 {
        val order = KeyMapping.CATEGORY_SORT_ORDER
        if (!order.containsKey(label)) order[label] = order.size
        //?} else
        //KeyMapping.getCategories().add(label)
        return label
    }
    *///?}

    private val mappings = LinkedHashMap<OneConfigKeybind, KeyMapping>()
    private val reverse = LinkedHashMap<KeyMapping, OneConfigKeybind>()
    private val spliced = Collections.newSetFromMap(IdentityHashMap<KeyMapping, Boolean>())

    init {
        instance = this
        EventManager.register(ScreenOpenEvent::class.java) { _ -> reconcile() }
    }

    @Synchronized
    override fun register(bind: OneConfigKeybind) {
        val name = bind.name
        if (name == null || !bind.mirrorToVanilla) return
        val existing = mappings[bind]
        if (existing != null) {
            applyKeyTo(existing, bind)
            return
        }
        val id = identity(bind)
        mappings.entries.removeIf { (other, mapping) ->
            val same = identity(other) == id
            if (same) reverse.remove(mapping)
            same
        }
        val defKey = keyFor(bind.defaultKeybind ?: bind)
        val mapping = detached(name, defKey) {
            //? if > 1.8.9 {
            KeyMapping(name, defKey.type, defKey.value, categoryFor(bind.category))
            //?} else
            //KeyMapping(name, KeyCodes.toLegacy(defKey), categoryFor(bind.category))
        }
        applyKeyTo(mapping, bind)
        mappings[bind] = mapping
        reverse[mapping] = bind
        syncOptionsArray()
    }

    @Synchronized
    private fun syncOptionsArray() {
        val mc = Minecraft.getInstance()
        if (mc == null || mc.options == null) return
        val current = mc.options.keyMappings ?: return
        val rebuilt = ArrayList<KeyMapping>(current.size + mappings.size)
        for (km in current) {
            if (!spliced.contains(km)) rebuilt.add(km)
        }
        rebuilt.addAll(mappings.values)
        spliced.clear()
        spliced.addAll(mappings.values)
        mc.options.keyMappings = rebuilt.toTypedArray()
    }

    @Synchronized
    override fun unregister(bind: OneConfigKeybind) {
        val mapping = mappings.remove(bind)
        if (mapping != null) reverse.remove(mapping)
        syncOptionsArray()
    }

    @Synchronized
    override fun sync(bind: OneConfigKeybind) {
        val mapping = mappings[bind]
        if (mapping != null) applyKeyTo(mapping, bind)
    }

    @Synchronized
    fun entries(): Array<KeyMapping> = mappings.values.toTypedArray()

    @Synchronized
    fun bindFor(mapping: KeyMapping): OneConfigKeybind? = reverse[mapping]

    @Volatile var activeRebind: KeyMapping? = null

    @Synchronized
    fun isComboMapping(mapping: KeyMapping): Boolean {
        val bind = reverse[mapping]
        return bind != null && comboLabel(bind, Component.empty()) != null
    }

    @Synchronized
    fun comboTextFor(mapping: KeyMapping): Component? {
        val bind = reverse[mapping]
        if (bind == null || comboLabel(bind, Component.empty()) == null) return null
        return Component.literal(fullComboText(bind.keyCodes, bind.mouseBtns, bind.mods))
    }

    // key mappings compare by identity
    @Synchronized
    fun menuConflict(self: KeyMapping, other: KeyMapping): Boolean {
        if (self === other) return false
        val a = combo(self)
        val b = combo(other)
        return a != null && b != null && a.contentEquals(b)
    }

    // InputConstants.UNKNOWN is a shared sentinel
    private fun combo(mapping: KeyMapping): LongArray? {
        val set = TreeSet<Long>()
        val bind = reverse[mapping]
        if (bind != null) {
            val keys = bind.keyCodes
            val mouse = bind.mouseBtns
            if ((keys == null || keys.isEmpty()) && (mouse == null || mouse.isEmpty())) return null
            keys?.forEach { set.add(it.toLong()) }
            mouse?.forEach { set.add(MOUSE_TAG or it.toLong()) }
            set.add(MODS_TAG or (bind.mods.toLong() and 0xFFL))
        } else {
            //? if > 1.8.9 {
            val key = mapping.key
            //?} else
            //val key = KeyCodes.fromLegacy(mapping.keyCode)
            val v = key.value
            if (key === InputConstants.UNKNOWN) return null
            set.add(if (key.type == InputConstants.Type.MOUSE) (MOUSE_TAG or v.toLong()) else v.toLong())
            set.add(MODS_TAG)
        }
        return set.toLongArray()
    }

    private var previewMapping: KeyMapping? = null
    private var previewText: String? = null
    private var splitMods = KeyModifiers.NONE

    @Synchronized
    fun menuRebind(mapping: KeyMapping, rawKeys: IntArray?, mouse: IntArray?, persist: Boolean): Boolean {
        val bind = reverse[mapping] ?: return false
        val keys = splitKeys(rawKeys ?: intArrayOf(), mouse != null && mouse.isNotEmpty())
        bind.keyCodes = keys
        bind.mouseBtns = mouse
        bind.mods = splitMods
        applyKeyTo(mapping, bind)
        if (persist) KeybindManager.notifyMenuEdit(bind)
        return true
    }

    @Synchronized
    fun setPreview(mapping: KeyMapping, rawKeys: IntArray?, mouse: IntArray?) {
        if (reverse[mapping] == null) return
        val keys = splitKeys(rawKeys ?: intArrayOf(), mouse != null && mouse.isNotEmpty())
        previewMapping = mapping
        previewText = fullComboText(keys, mouse, splitMods)
    }

    @Synchronized
    fun clearPreview() {
        previewMapping = null
        previewText = null
    }

    // key mappings compare by identity
    @Synchronized
    fun previewFor(mapping: KeyMapping): Component? = if (mapping === previewMapping) previewText?.let(Component::literal) else null

    private fun splitKeys(rawKeys: IntArray, haveMouse: Boolean): IntArray? {
        var mods = KeyModifiers.NONE
        val keys = ArrayList<Int>()
        for (k in rawKeys) {
            val bit = KeyModifiers.forRecording(k)
            if (bit != KeyModifiers.NONE) mods = mods or bit
            else keys.add(k)
        }
        var keyArr = if (keys.isEmpty()) null else keys.toIntArray()
        if (keyArr == null && !haveMouse && rawKeys.isNotEmpty()) {
            keyArr = rawKeys.clone()
            mods = KeyModifiers.NONE
        }
        splitMods = mods
        return keyArr
    }

    @Synchronized
    fun menuUnbind(mapping: KeyMapping): Boolean {
        val bind = reverse[mapping] ?: return false
        bind.keyCodes = null
        bind.mouseBtns = null
        bind.mods = KeyModifiers.NONE
        setKey(mapping, InputConstants.UNKNOWN)
        KeybindManager.notifyMenuEdit(bind)
        return true
    }

    @Synchronized
    fun menuReset(mapping: KeyMapping): Boolean {
        val bind = reverse[mapping] ?: return false
        val def = bind.defaultKeybind ?: return false
        bind.keyCodes = def.keyCodes?.clone()
        bind.mouseBtns = def.mouseBtns?.clone()
        bind.mods = def.mods
        applyKeyTo(mapping, bind)
        KeybindManager.notifyMenuEdit(bind)
        return true
    }

    private var internalSetKey = false

    val isInternalSetKey: Boolean
        get() = internalSetKey

    private fun setKey(mapping: KeyMapping, key: InputConstants.Key) {
        internalSetKey = true
        try {
            mapping.setKey(key)
            //? if = 1.8.9
            //KeyMapping.resetMapping()
        } finally {
            internalSetKey = false
        }
    }

    private fun applyKeyTo(mapping: KeyMapping, bind: OneConfigKeybind) {
        setKey(mapping, keyFor(bind))
    }

    // InputConstants.UNKNOWN is a shared sentinel
    fun reconcile() {
        syncOptionsArray()
        val pending = ArrayList<Runnable>()
        synchronized(this) {
            for ((bind, mapping) in mappings) {
                //? if > 1.8.9 {
                val actual = mapping.key
                //?} else
                //val actual = KeyCodes.fromLegacy(mapping.keyCode)
                val actualValue = actual.value
                val actualMouse = actual.type == InputConstants.Type.MOUSE

                if (actualValue == bind.boundCode && actualMouse == bind.isMousePrimary) continue

                if (actual === InputConstants.UNKNOWN) {
                    if (bind.isBound) pending.add(Runnable { KeybindManager.rebindFromMinecraft(bind, null, null, KeyModifiers.NONE) })
                    continue
                }

                val def = bind.defaultKeybind
                if (def != null && actualValue == def.boundCode && actualMouse == def.isMousePrimary) {
                    pending.add(Runnable { KeybindManager.rebindFromMinecraft(bind, def.keyCodes, def.mouseBtns, def.mods) })
                    continue
                }

                val keys = if (!actualMouse && actualValue >= 0) intArrayOf(actualValue) else null
                val mouse = if (actualMouse) intArrayOf(actualValue) else null
                pending.add(Runnable { KeybindManager.rebindFromMinecraft(bind, keys, mouse, KeyModifiers.NONE) })
            }
        }
        for (r in pending) r.run()
    }

    companion object {
        private val LOGGER = LogManager.getLogger("OneConfig/Keybinds")

        @Volatile private var instance: MinecraftKeybindBridgeImpl? = null

        //? if >=1.21.10 {
        private val CATEGORY_LABELS = ConcurrentHashMap<Identifier, String>()

        @JvmStatic
        fun categoryLabel(id: Identifier): String? = CATEGORY_LABELS[id]
        //?}

        @JvmStatic
        fun instance(): MinecraftKeybindBridgeImpl? = instance

        // MAP's value type differs by version, so the registries are untyped, and 1.8.9 needs no default key
        @Suppress("UNCHECKED_CAST", "UNUSED_PARAMETER")
        private fun detached(name: String, defaultKey: InputConstants.Key, constructor: () -> KeyMapping): KeyMapping {
            //? if > 1.8.9 {
            val all: MutableMap<Any, Any>
            val map: MutableMap<Any, Any>
            val priorNamed: Any?
            val priorBound: Any?
            try {
                all = KeyMapping.ALL as MutableMap<Any, Any>
                map = KeyMapping.MAP as MutableMap<Any, Any>
                priorNamed = all[name]
                priorBound = map[defaultKey]
            } catch (t: Throwable) {
                LOGGER.warn("Cannot reach Minecraft's keybind registries; OneConfig keybinds may shadow Minecraft ones", t)
                return constructor()
            }

            val mapping = constructor()
            try {
                if (all[name] === mapping) {
                    if (priorNamed != null) all[name] = priorNamed
                    else all.remove(name)
                }
                val bound = map[defaultKey]
                if (bound === mapping) {
                    if (priorBound != null) map[defaultKey] = priorBound
                    else map.remove(defaultKey)
                } else if (bound is MutableList<*>) {
                    bound.remove(mapping)
                    if (bound.isEmpty()) map.remove(defaultKey)
                }
            } catch (t: Throwable) {
                LOGGER.warn("Failed to detach the mirror of '{}' from Minecraft's keybind registries", name, t)
            }
            return mapping
            //?} else {
            /*val all: MutableList<KeyMapping>
            try {
                all = KeyMapping.ALL
            } catch (t: Throwable) {
                LOGGER.warn("Cannot reach Minecraft's keybind registries; OneConfig keybinds may shadow Minecraft ones", t)
                return constructor()
            }
            val mapping = constructor()
            try {
                all.remove(mapping)
                KeyMapping.resetMapping()
            } catch (t: Throwable) {
                LOGGER.warn("Failed to detach the mirror of '{}' from Minecraft's keybind registries", name, t)
            }
            return mapping
            *///?}
        }

        private fun identity(bind: OneConfigKeybind): String = "${bind.category}\u0000${bind.name}"

        private const val MOUSE_TAG = 1L shl 40
        private const val MODS_TAG = 2L shl 40

        @JvmStatic
        fun fullComboText(keys: IntArray?, mouse: IntArray?, mods: Byte): String {
            val parts = ArrayList<String>()
            if (KeyModifiers.has(mods, KeyModifiers.CTRL)) parts.add(KeyModifiers.controlName(mods))
            if (KeyModifiers.has(mods, KeyModifiers.SHIFT)) parts.add("Shift")
            if (KeyModifiers.has(mods, KeyModifiers.ALT)) parts.add("Alt")
            if (KeyModifiers.has(mods, KeyModifiers.META)) parts.add("Meta")
            keys?.forEach { parts.add(MinecraftKeybindCodec.keysym(it).displayName.string) }
            mouse?.forEach { parts.add(Platform.compatibility().keys().mouseName(it)) }
            return if (parts.isEmpty()) "None" else parts.joinToString(" + ")
        }

        private fun keyFor(bind: OneConfigKeybind): InputConstants.Key {
            if (!bind.isBound) return InputConstants.UNKNOWN

            return if (bind.isMousePrimary) {
                MinecraftKeybindCodec.mouse(bind.boundCode)
            } else {
                MinecraftKeybindCodec.keysym(bind.boundCode)
            }
        }

        @JvmStatic
        fun comboLabel(bind: OneConfigKeybind, base: Component): Component? {
            val prefix = StringBuilder()
            val mods = bind.mods
            if (KeyModifiers.has(mods, KeyModifiers.CTRL)) prefix.append(KeyModifiers.controlName(mods)).append(" + ")
            if (KeyModifiers.has(mods, KeyModifiers.SHIFT)) prefix.append("Shift + ")
            if (KeyModifiers.has(mods, KeyModifiers.ALT)) prefix.append("Alt + ")
            if (KeyModifiers.has(mods, KeyModifiers.META)) prefix.append("Meta + ")

            val keys = bind.keyCodes
            val mouse = bind.mouseBtns
            val keysPrimary = keys != null && keys.isNotEmpty()

            val extra = ArrayList<String>()
            if (keys != null) {
                for (i in (if (keysPrimary) 1 else 0) until keys.size) {
                    extra.add(MinecraftKeybindCodec.keysym(keys[i]).displayName.string)
                }
            }
            if (mouse != null) {
                for (i in (if (keysPrimary) 0 else 1) until mouse.size) {
                    extra.add(Platform.compatibility().keys().mouseName(mouse[i]))
                }
            }

            if (prefix.isEmpty() && extra.isEmpty()) return null
            val suffix = if (extra.isEmpty()) "" else extra.joinToString(" + ", prefix = " + ")
            return Component.literal(prefix.toString() + base.string + suffix)
        }
    }
}
