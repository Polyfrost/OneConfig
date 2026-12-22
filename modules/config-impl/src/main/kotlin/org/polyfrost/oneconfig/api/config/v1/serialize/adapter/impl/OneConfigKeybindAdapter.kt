package org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl

import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.api.ui.v1.keybind.internal.KeybindCodec
import java.util.Arrays
import java.util.ServiceLoader
import java.lang.reflect.Array as ReflectArray

// adapters are looked up by their output's Class, which can only be the raw Map.class
@Suppress("UNCHECKED_CAST")
public class OneConfigKeybindAdapter : Adapter<OneConfigKeybind, Map<*, *>> {
    private val codec: KeybindCodec?

    public constructor() {
        this.codec = null
    }

    public constructor(codec: KeybindCodec) {
        this.codec = codec
    }

    override fun serialize(`in`: OneConfigKeybind): Map<String, Any> {
        val out = HashMap<String, Any>(4)
        val keys = merge(`in`.keyCodes?.let { encode(it, true) }, `in`.unresolvedKeyInputs)
        val mouse = merge(`in`.mouseBtns?.let { encode(it, false) }, `in`.unresolvedMouseInputs)
        if (keys != null) out["keyCodes"] = keys
        if (mouse != null) out["mouseBtns"] = mouse
        if (`in`.mods.toInt() != 0) out["mods"] = `in`.mods
        if (`in`.durationNanos != 0L) out["durationNanos"] = `in`.durationNanos
        return out
    }

    override fun deserialize(`in`: Map<*, *>): OneConfigKeybind {
        val droppedKeys = ArrayList<Any>()
        val droppedMouse = ArrayList<Any>()
        val keyCodes = decode(`in`["keyCodes"], true, droppedKeys)
        val mouseBtns = decode(`in`["mouseBtns"], false, droppedMouse)
        val mods = (`in`.getOrDefault("mods", 0) as Number).toByte()
        val durationNanos = (`in`.getOrDefault("durationNanos", 0L) as Number).toLong()
        val out = if (BindNotInScreen::class.java.name == `in`["class"]) {
            BindNotInScreen(keyCodes, mouseBtns, mods, durationNanos) { _ -> true }
        } else {
            OneConfigKeybind(keyCodes, mouseBtns, mods, durationNanos) { _ -> true }
        }
        if (droppedKeys.isNotEmpty()) out.unresolvedKeyInputs = droppedKeys
        if (droppedMouse.isNotEmpty()) out.unresolvedMouseInputs = droppedMouse
        return out
    }

    override val targetClass: Class<OneConfigKeybind>
        get() = OneConfigKeybind::class.java

    override val outputClass: Class<Map<*, *>>
        get() = Map::class.java

    private fun encode(values: IntArray, keyboard: Boolean): List<Any> {
        val codec = codec()
        val out = ArrayList<Any>(values.size)
        for (value in values) {
            if (codec == null) {
                out.add(value)
                continue
            }
            val name = if (keyboard) codec.keyName(value) else codec.mouseName(value)
            if (name != null) out.add(name)
            else LOGGER.warn("Cannot save unsupported {} input {}", if (keyboard) "keyboard" else "mouse", value)
        }
        return out
    }

    private fun decode(value: Any?, keyboard: Boolean, dropped: MutableList<Any>): IntArray? {
        val values = asList(value) ?: return null

        val codec = codec()
        val out = IntArray(values.size)
        var size = 0
        for (entry in values) {
            val code = toCode(entry, keyboard, codec)
            if (code != null) out[size++] = code
            else {
                LOGGER.warn("Unsupported {} input {} is inactive on this Minecraft version", if (keyboard) "keyboard" else "mouse", entry)
                if (entry != null) dropped.add(entry)
            }
        }

        if (size == out.size) return out
        return Arrays.copyOf(out, size)
    }

    private fun toCode(entry: Any?, keyboard: Boolean, codec: KeybindCodec?): Int? {
        if (entry is Number) {
            val legacy = entry.toInt()
            if (codec == null) return legacy
            val name = if (keyboard) codec.legacyKeyName(legacy) else codec.legacyMouseName(legacy)
            return if (name == null) null else (if (keyboard) codec.keyCode(name) else codec.mouseButton(name))
        }
        if (entry is String) {
            if (codec == null) return null
            return if (keyboard) codec.keyCode(entry) else codec.mouseButton(entry)
        }
        return null
    }

    private fun codec(): KeybindCodec? = codec ?: CodecService.INSTANCE

    private object CodecService {
        val INSTANCE: KeybindCodec? = load()

        private fun load(): KeybindCodec? {
            try {
                val it = ServiceLoader
                        .load(KeybindCodec::class.java, KeybindCodec::class.java.classLoader).iterator()
                if (it.hasNext()) return it.next()
            } catch (t: Throwable) {
                LOGGER.warn("Failed to load KeybindCodec; keybinds will be stored as raw platform codes", t)
                return null
            }
            LOGGER.warn("No KeybindCodec found; keybinds will be stored as raw platform codes")
            return null
        }
    }

    private companion object {
        private val LOGGER = LogManager.getLogger("OneConfig/Keybinds")

        private fun merge(encoded: List<Any>?, unresolved: List<*>?): List<Any?>? {
            if (unresolved.isNullOrEmpty()) return encoded
            val out = if (encoded == null) ArrayList<Any?>(unresolved.size) else ArrayList<Any?>(encoded)
            out.addAll(unresolved)
            return out
        }

        private fun asList(value: Any?): List<*>? {
            if (value == null) return null
            if (value is List<*>) return value
            if (value is Collection<*>) return ArrayList<Any?>(value)
            if (value.javaClass.isArray) {
                val len = ReflectArray.getLength(value)
                val out = ArrayList<Any?>(len)
                for (i in 0 until len) out.add(ReflectArray.get(value, i))
                return out
            }
            LOGGER.warn("Ignoring unsupported keybind value {}", value)
            return null
        }
    }
}
