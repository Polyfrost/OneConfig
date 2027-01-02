@file:JvmName("ShareCodes")

package org.polyfrost.oneconfig.api.config.v1

import com.electronwill.nightconfig.core.Config
import com.electronwill.nightconfig.core.NullObject
import com.electronwill.nightconfig.core.UnmodifiableConfig
import com.electronwill.nightconfig.json.JsonFormat
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NonFiniteNumbers
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.OptionWidgets
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindManager
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.utils.v1.WrappingUtils
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import java.lang.reflect.Array as JArray

@ApiStatus.Experimental
public sealed class ShareCodeResult {
    public val isSuccess: Boolean get() = this is Success

    public data class Success(public val applied: List<String>, public val skipped: List<String>) : ShareCodeResult()

    public data object WrongPrefix : ShareCodeResult()

    public data class Corrupt(public val cause: Throwable) : ShareCodeResult()
}

@ApiStatus.Experimental
@JvmOverloads
public fun Tree.toShareCode(prefix: String, include: (Property<*>) -> Boolean = { true }): String {
    val json = encodeTree(this, include) ?: Config.inMemoryUniversal()
    val text = JsonFormat.minimalInstance().createWriter().writeToString(json)
    val bytes = ByteArrayOutputStream()
    GZIPOutputStream(bytes).use { it.write(text.toByteArray(Charsets.UTF_8)) }
    return prefix + Base64.getEncoder().encodeToString(bytes.toByteArray())
}

@ApiStatus.Experimental
@JvmOverloads
public fun Tree.applyShareCode(code: String, prefix: String, include: (Property<*>) -> Boolean = { true }): ShareCodeResult {
    val trimmed = code.trim()
    if (!trimmed.startsWith(prefix)) return ShareCodeResult.WrongPrefix
    val data = try {
        readPayload(trimmed.substring(prefix.length))
    } catch (e: Exception) {
        return ShareCodeResult.Corrupt(e)
    }
    val applied = ArrayList<String>()
    val skipped = ArrayList<String>()
    applyTree(this, data, "", include, applied, skipped)
    return ShareCodeResult.Success(applied, skipped)
}

private const val MAX_PAYLOAD_BYTES = 4 shl 20
private const val MAX_CODE_CHARS = 8 shl 20

private fun encodeTree(tree: Tree, include: (Property<*>) -> Boolean): Config? {
    val out = Config.inMemoryUniversal()
    tree.onAll { key, node ->
        val value = when (node) {
            is Tree -> encodeTree(node, include)
            is Property<*> -> if (isButton(node) || node.isStoredOnly || node.holdsSecure || !include(node)) null else exportValue(node)
            else -> null
        }
        if (value != null) out.add(listOf(key), value)
    }
    return if (out.isEmpty) null else out
}

internal fun isButton(prop: Property<*>): Boolean =
    prop.type == Void.TYPE || prop.type == Void::class.java || Runnable::class.java.isAssignableFrom(prop.type)

private fun exportValue(prop: Property<*>): Any? {
    val value = prop.get() ?: return if (prop.type.isPrimitive || prop.unappliedStoredValue != null) null else NullObject.NULL_OBJECT
    return encodeValue(prop, value)
}

private fun encodeValue(prop: Property<*>, value: Any): Any? = runCatching {
    val list = TreeList.of(prop)
    when {
        list != null -> toJsonValue(prop.withoutUndeclared(list.encode(value)))
        value is Enum<*> -> value.name
        value is Char -> value.toString()
        WrappingUtils.isSimpleObject(value) -> value
        else -> {
            val adapter = adapterFor(value.javaClass)
            if (adapter != null && value.javaClass == WrappingUtils.getWrapped(prop.type)) {
                toJsonValue(adapter.serialize(value))
            } else {
                toJsonValue(ObjectSerializer.INSTANCE.serialize(value, true))
            }
        }
    }
}.getOrNull()?.takeIf(NonFiniteNumbers::removeFrom)

internal fun toJsonValue(value: Any?): Any? = when (value) {
    null -> null
    is Map<*, *> -> Config.inMemoryUniversal().also { config ->
        for ((key, item) in value) config.add(listOf(key.toString()), toJsonValue(item) ?: NullObject.NULL_OBJECT)
    }
    is Collection<*> -> value.map(::toJsonValue)
    is Enum<*> -> value.name
    is Char -> value.toString()
    is Number, is Boolean, is CharSequence -> value
    else -> if (value.javaClass.isArray) List(JArray.getLength(value)) { toJsonValue(JArray.get(value, it)) } else null
}

internal fun toPlain(raw: Any?): Any? = when {
    raw == null || raw === NullObject.NULL_OBJECT -> null
    raw is UnmodifiableConfig -> LinkedHashMap<String, Any?>().also { map ->
        for (entry in raw.entrySet()) map[entry.key] = toPlain(entry.getRawValue<Any?>())
    }
    raw is List<*> -> raw.map(::toPlain)
    else -> raw
}

private fun readPayload(body: String): UnmodifiableConfig {
    if (body.length > MAX_CODE_CHARS) throw IOException("share code is longer than $MAX_CODE_CHARS characters")
    val bytes = Base64.getDecoder().decode(body.filterNot(Char::isWhitespace))
    val text = GZIPInputStream(ByteArrayInputStream(bytes)).use { readCapped(it) }.toString(Charsets.UTF_8)
    return JsonFormat.minimalInstance().createParser().parse(text)
}

private fun readCapped(input: InputStream): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        out.write(buffer, 0, read)
        if (out.size() > MAX_PAYLOAD_BYTES) throw IOException("share code payload is larger than $MAX_PAYLOAD_BYTES bytes")
    }
    return out.toByteArray()
}

@OptIn(ExperimentalOneConfigUiApi::class)
private fun applyTree(
    target: Tree,
    data: UnmodifiableConfig,
    path: String,
    include: (Property<*>) -> Boolean,
    applied: MutableList<String>,
    skipped: MutableList<String>,
) {
    for (entry in data.entrySet()) {
        val key = entry.key
        val raw = entry.getRawValue<Any?>()
        val full = if (path.isEmpty()) key else "$path.$key"
        when (val node = target.get(key)) {
            is Tree -> if (raw is UnmodifiableConfig) applyTree(node, raw, full, include, applied, skipped) else skipped.add(full)
            is Property<*> -> if (!isButton(node) && !node.holdsSecure && include(node) && applyValue(node, raw)) {
                applied.add(full)
                OptionWidgets.refresh(node)
            } else skipped.add(full)
            else -> skipped.add(full)
        }
    }
}

// the option's value type is only known at runtime
@Suppress("UNCHECKED_CAST")
private fun applyValue(prop: Property<*>, raw: Any?): Boolean = try {
    val current = prop.get()
    val plain = toPlain(raw)
    val value = if (plain is List<*> && TreeList.of(prop) != null) plain else decodeAs(WrappingUtils.getWrapped(prop.type), plain, current)
    when {
        plain == null -> applyNull(prop as Property<Any?>, current)
        value == null -> false
        value is OneConfigKeybind && current is OneConfigKeybind -> applyKeybind(prop as Property<Any?>, current, value)
        else -> !(prop as Property<Any?>).set(clampToRange(prop, value))
    }
} catch (ignored: Exception) {
    false
}

private fun clampToRange(prop: Property<*>, value: Any): Any {
    if (value !is Number) return value
    val min = prop[MetaKeys.MIN]?.toDouble() ?: Double.NEGATIVE_INFINITY
    val max = prop[MetaKeys.MAX]?.toDouble() ?: Double.POSITIVE_INFINITY
    val raw = value.toDouble()
    if (min > max || raw.isNaN() || raw in min..max) return value
    val clamped = raw.coerceIn(min, max)
    return when (value) {
        is Int -> clamped.toInt()
        is Long -> clamped.toLong()
        is Short -> clamped.toInt().toShort()
        is Byte -> clamped.toInt().toByte()
        is Float -> clamped.toFloat()
        else -> clamped
    }
}

private fun applyNull(prop: Property<Any?>, current: Any?): Boolean {
    if (prop.type.isPrimitive) return false
    if (prop.set(null)) return false
    if (current is OneConfigKeybind) KeybindManager.unregister(current)
    return true
}

private fun applyKeybind(prop: Property<Any?>, current: OneConfigKeybind, imported: OneConfigKeybind): Boolean {
    val next = current.copyWith(imported.keyCodes, imported.mouseBtns, imported.mods)
    next.durationNanos = imported.durationNanos
    if (prop.set(next)) {
        // Minecraft's mapping already got the rejected keys
        KeybindManager.refreshMinecraftBinding(current)
        return false
    }
    val applied = prop.get() as? OneConfigKeybind ?: next
    applied.mergeOverwrite(imported)
    KeybindManager.replace(current, applied)
    return true
}

private fun decodeAs(target: Class<*>, plain: Any?, current: Any?): Any? {
    if (plain == null) return null
    if (plain is Map<*, *> && Map::class.java.isAssignableFrom(target)) return decodeMap(target, plain, current)
    classTagged(plain)?.let { return deserializeTagged(target, it, taggedClass(it)) }
    if (Enum::class.java.isAssignableFrom(target)) return enumConstant(target, plain)
    if (plain is List<*> && (target.isArray || Collection::class.java.isAssignableFrom(target))) {
        val element = target.componentType?.let(WrappingUtils::getWrapped) ?: elementClass(current)
        require(element != Any::class.java || plain.none { it is Number } || hasElements(current)) {
            "cannot tell the number type of an empty ${target.name}"
        }
        val items = plain.map { decodeElement(element, it) }
        return when {
            target.isArray -> WrappingUtils.richCast(items, target)
            target.isInstance(ArrayList<Any?>()) -> ArrayList(items)
            target.isInstance(LinkedHashSet<Any?>()) -> LinkedHashSet(items)
            else -> throw IllegalArgumentException("cannot build a ${target.name} from a share code")
        }
    }
    if (target.isInstance(plain)) return plain
    asChar(target, plain)?.let { return it }
    adapterFor(target)?.let { return it.deserialize(WrappingUtils.richCast(plain, it.getOutputClass())) }
    return WrappingUtils.richCast(plain, target).takeIf { target.isInstance(it) }
        ?: throw IllegalArgumentException("cannot read ${plain.javaClass.name} as ${target.name}")
}

private fun decodeMap(target: Class<*>, plain: Map<*, *>, current: Any?): Map<Any?, Any?> {
    val existing = current as? Map<*, *>
    val keyType = elementClass(existing?.keys)
    require(keyType == String::class.java || keyType == Any::class.java) { "cannot read the keys of a ${target.name} from a share code" }
    val valueType = elementClass(existing?.values)
    val out = LinkedHashMap<Any?, Any?>()
    for ((key, item) in plain) out[key] = decodeElement(valueType, item)
    require(target.isInstance(out)) { "cannot build a ${target.name} from a share code" }
    return out
}

private fun decodeElement(element: Class<*>, item: Any?): Any? {
    if (item == null) return null
    if (item is Map<*, *> && Map::class.java.isAssignableFrom(element)) return decodeMap(element, item, null)
    classTagged(item)?.let { tagged ->
        val cls = if (element == Any::class.java) runCatching { taggedClass(tagged) }.getOrNull() else taggedClass(tagged)
        if (cls != null) return deserializeTagged(element, tagged, cls)
    }
    if (Enum::class.java.isAssignableFrom(element)) return enumConstant(element, item)
    if (element.isInstance(item) || element == Any::class.java) return item
    asChar(element, item)?.let { return it }
    adapterFor(element)?.let { return it.deserialize(WrappingUtils.richCast(item, it.getOutputClass())) }
    return WrappingUtils.richCast(item, element)
}

// adapters are keyed by their target class, so the one found fits the type
@Suppress("UNCHECKED_CAST")
private fun adapterFor(type: Class<*>): Adapter<Any?, Any?>? =
    ObjectSerializer.INSTANCE.getAdapter(type as Class<Any?>) as Adapter<Any?, Any?>?

// serialized config data is untyped
@Suppress("UNCHECKED_CAST")
private fun classTagged(plain: Any): Map<String, Any?>? =
    (plain as? Map<String, Any?>)?.takeIf { it["class"] is String }

private fun taggedClass(map: Map<String, Any?>): Class<*> {
    val name = map["class"] as String
    return ObjectSerializer.runningClass.apply(name) ?: throw ClassNotFoundException(name)
}

private fun deserializeTagged(target: Class<*>, map: Map<String, Any?>, cls: Class<*>): Any {
    val allowed = if (target == Any::class.java) cls.isEnum || adapterFor(cls)?.getTargetClass() == cls else target.isAssignableFrom(cls)
    require(allowed) { "${cls.name} is not a ${target.name}" }
    // as the class that was checked, which looking its name up again might not give
    return ObjectSerializer.INSTANCE.deserializeAs(map, cls)
}

private fun enumConstant(type: Class<*>, value: Any): Any {
    val constants = (if (type.isEnum) type else type.superclass).enumConstants
        ?: throw IllegalArgumentException("${type.name} has no constants")
    return when (value) {
        is Number -> constants.getOrNull(value.toInt())
        is String -> constants.firstOrNull { (it as Enum<*>).name == value }
            ?: constants.firstOrNull { (it as Enum<*>).name.equals(value, ignoreCase = true) }
        else -> null
    } ?: throw IllegalArgumentException("$value is not a constant of ${type.name}")
}

private fun asChar(target: Class<*>, value: Any): Char? =
    if (WrappingUtils.getWrapped(target) == Char::class.javaObjectType && value is String && value.length == 1) value[0] else null

private fun hasElements(current: Any?): Boolean = when (current) {
    is Iterable<*> -> current.any { it != null }
    is Array<*> -> current.any { it != null }
    else -> false
}

private fun elementClass(current: Any?): Class<*> {
    val items: Iterable<*> = when (current) {
        is Iterable<*> -> current
        is Array<*> -> current.asIterable()
        else -> return Any::class.java
    }
    val classes = items.mapNotNull { it?.javaClass }.distinct()
    return classes.singleOrNull() ?: Any::class.java
}
