package org.polyfrost.oneconfig.internal.ui.api.settings

import org.polyfrost.oneconfig.api.config.v1.MetaKeys
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.SliderBounds
import org.polyfrost.oneconfig.api.config.v1.TreeList
import org.polyfrost.oneconfig.api.config.v1.ValueFormatter
import org.polyfrost.oneconfig.api.config.v1.get
import org.polyfrost.oneconfig.api.ui.v1.catalog.normalizeEffectIds
import org.polyfrost.oneconfig.internal.ui.api.shown
import org.polyfrost.oneconfig.internal.ui.components.asRenderText
import org.polyfrost.oneconfig.internal.ui.components.localizedDescription
import org.polyfrost.oneconfig.internal.ui.components.localizedString
import org.polyfrost.oneconfig.internal.ui.components.localizedText
import org.polyfrost.oneconfig.internal.ui.components.picker.normalizeIds
import org.polyfrost.oneconfig.internal.ui.components.settings.formatSpinnerValue
import org.polyfrost.oneconfig.internal.ui.components.settings.toNumberType
import java.awt.Color
import java.util.function.Function
import java.util.function.Supplier
import kotlin.math.floor
import kotlin.math.roundToInt
import java.lang.reflect.Array as ReflectArray

sealed class OptionData(val prop: Property<*>) {
    val title: Any get() = localizedText(prop.getMetadata("titleKey"), prop.title ?: prop.id ?: "")
    val description: Any? get() = prop.localizedDescription()
    val icon: String? get() = prop.getMetadata<Any?>(MetaKeys.ICON.name) as? String
}

class BooleanOptionData(prop: Property<*>, val style: Style) : OptionData(prop) {
    enum class Style { Switch, Checkbox }

    // the option's value type is only known at runtime
    @Suppress("UNCHECKED_CAST")
    val boolProp: Property<Boolean> get() = prop as Property<Boolean>
}

class SliderOptionData(prop: Property<*>) : OptionData(prop) {
    val min: Float get() = prop.boundedMin(prop[MetaKeys.MIN]?.toFloat() ?: 0f)
    val max: Float get() = prop.boundedMax(prop[MetaKeys.MAX]?.toFloat() ?: 100f)
    val step: Float get() = prop[MetaKeys.STEP]?.toFloat() ?: 0f
    val format: ((Float) -> String)? get() = prop.valueFormat(prop.type)

    // the option's value type is only known at runtime
    @Suppress("UNCHECKED_CAST")
    val numProp: Property<Number> get() = prop as Property<Number>
}

/**
 * A start/end pair held in a single property as a two-element numeric array or list
 *
 * Both ends are written together in the container shape the property already holds so the backing field's
 * type is preserved
 *
 * [style] picks between a two-handle track with inputs beside it and the inputs alone
 */
class RangeOptionData(prop: Property<*>, val style: Style) : OptionData(prop) {
    enum class Style { Slider, Spinner }

    val min: Float get() = prop.boundedMin(prop[MetaKeys.MIN]?.toFloat() ?: 0f)
    val max: Float get() = prop.boundedMax(prop[MetaKeys.MAX]?.toFloat() ?: 100f)
    val step: Float get() = prop[MetaKeys.STEP]?.toFloat() ?: 0f
    val format: ((Float) -> String)? get() = prop.valueFormat(prop.type.componentType ?: Float::class.java)

    /**
     * The current `start to end` held within [min] and [max] or null when the property does not hold a
     * two-element numeric pair
     */
    fun read(): Pair<Float, Float>? {
        val values = prop.readNumbers() ?: return null
        if (values.size < 2) return null
        return values[0].withinBounds(min, max) to values[1].withinBounds(min, max)
    }

    fun write(start: Float, end: Float): Boolean = prop.writeNumbers(listOf(start, end))
}

/**
 * An ordered editable chain of numbers held in a single property as a numeric array or list
 *
 * [lockedLeading] entries at the front cannot be moved edited or removed
 *
 * Writes go through the property's setter so a backing config is free to normalize further
 */
class NumberChainOptionData(prop: Property<*>) : OptionData(prop) {
    val min: Float get() = prop[MetaKeys.MIN]?.toFloat() ?: 0f
    val max: Float get() = prop[MetaKeys.MAX]?.toFloat() ?: 100f
    val maxEntries: Int get() = prop.getMetadata("maxEntries") ?: Int.MAX_VALUE
    val lockedLeading: Int get() = prop.getMetadata("lockedLeading") ?: 0

    /** Drawn after the number while an entry is being edited and expected to already be part of [label] */
    val unit: String? get() = localizedString(prop.getMetadata("unitKey"), prop[MetaKeys.UNIT]).takeIf { it.isNotBlank() }

    /** Renders one entry as a chip label falling back to the bare number */
    fun label(value: Float): String {
        val labeller = prop.getMetadata<Function<Number, String>>("entryLabel")
            ?: return formatSpinnerValue(value)
        return runCatching { labeller.apply(value) }.getOrElse { formatSpinnerValue(value) }
    }

    /** The value "add" appends defaulting to [max] when the property does not supply one */
    fun nextValue(current: List<Float>): Float {
        val next = prop.getMetadata<Function<List<Number>, Number>>("nextValue") ?: return max
        return runCatching { next.apply(current).toFloat() }.getOrElse { max }
    }

    fun read(): List<Float> = prop.readNumbers() ?: emptyList()

    fun write(values: List<Float>): Boolean = prop.writeNumbers(values)
}

private fun Property<*>.boundedMin(annotated: Float): Float =
    getMetadata<Any>("bounds").let { if (it is SliderBounds) runCatching { it.min(annotated) }.getOrDefault(annotated) else annotated }

private fun Property<*>.boundedMax(annotated: Float): Float =
    getMetadata<Any>("bounds").let { if (it is SliderBounds) runCatching { it.max(annotated) }.getOrDefault(annotated) else annotated }

private fun Property<*>.valueFormat(type: Class<*>): ((Float) -> String)? {
    val formatter = getMetadata<Any>("formatter") as? ValueFormatter ?: return null
    return { value -> runCatching { formatter.format(value.toNumberType(type)) }.getOrElse { formatSpinnerValue(value) } }
}

private fun Property<*>.readNumbers(): List<Float>? = when (val value = get()) {
    is FloatArray -> value.toList()
    is DoubleArray -> value.map { it.toFloat() }
    is IntArray -> value.map { it.toFloat() }
    is LongArray -> value.map { it.toFloat() }
    is Array<*> -> value.map { (it as? Number)?.toFloat() ?: return null }
    is Iterable<*> -> value.map { (it as? Number)?.toFloat() ?: return null }
    else -> null
}

/** Writes [values] back in whatever container shape the property already holds */
// the option's value type is only known at runtime
@Suppress("UNCHECKED_CAST")
private fun Property<*>.writeNumbers(values: List<Float>): Boolean {
    val written: Any = when (val current = get()) {
        is FloatArray -> values.toFloatArray()
        is DoubleArray -> values.map { it.toDouble() }.toDoubleArray()
        is IntArray -> values.map { it.roundToInt() }.toIntArray()
        is LongArray -> values.map { it.roundedTo(Long::class.java) as Long }.toLongArray()
        is Array<*> -> {
            val component = current.javaClass.componentType
            ReflectArray.newInstance(component, values.size).also { array ->
                values.forEachIndexed { index, value -> ReflectArray.set(array, index, value.roundedTo(component)) }
            }
        }
        is List<*> -> {
            val component = (current.firstOrNull() ?: 0f).javaClass
            values.map { it.roundedTo(component) }
        }
        else -> return false
    }
    return (this as Property<Any>).set(written)
}

/**
 * A slider whose value may instead be inherited from a broader setting
 *
 * While inheriting the property holds [inheritSentinel] and the slider shows [inheritedValue] greyed out
 *
 * [inheritedValue] may be given as a `Supplier` so it tracks whatever it inherits from
 */
class InheritableSliderOptionData(prop: Property<*>) : OptionData(prop) {
    val min: Float get() = prop.boundedMin(prop[MetaKeys.MIN]?.toFloat() ?: 0f)
    val max: Float get() = prop.boundedMax(prop[MetaKeys.MAX]?.toFloat() ?: 100f)
    val step: Float get() = prop[MetaKeys.STEP]?.toFloat() ?: 0f
    val format: ((Float) -> String)? get() = prop.valueFormat(prop.type)
    val inheritLabel: String
        get() = localizedString(prop.getMetadata("inheritLabelKey"), prop.getMetadata<String>("inheritLabel"))
            .takeIf { it.isNotBlank() } ?: "Inherit"

    private val inheritSentinel: Any? get() = prop.getMetadata("inheritSentinel")

    val inheritedValue: Float
        get() = when (val inherited = prop.getMetadata<Any>("inheritedValue")) {
            is Number -> inherited.toFloat()
            is Supplier<*> -> (inherited.get() as? Number)?.toFloat() ?: min
            else -> min
        }

    val isInherited: Boolean
        get() {
            val value = prop.shown() ?: return true
            val sentinel = inheritSentinel ?: return false
            return value is Number && sentinel is Number && value.toDouble() == sentinel.toDouble()
        }

    /** The explicit value or what it inherits while unset */
    val shownValue: Float get() = if (isInherited) inheritedValue else (prop.shown() as? Number)?.toFloat() ?: inheritedValue

    // the option's value type is only known at runtime
    @Suppress("UNCHECKED_CAST")
    fun set(value: Float) = (prop as Property<Any>).set(value.toNumberType(prop.type))

    // the option's value type is only known at runtime
    @Suppress("UNCHECKED_CAST")
    fun inherit() = (prop as Property<Any?>).set(inheritSentinel?.let { (it as? Number)?.toFloat()?.toNumberType(prop.type) })
}

class NumberOptionData(prop: Property<*>) : OptionData(prop) {
    val min: Float get() = prop[MetaKeys.MIN]?.toFloat() ?: -10f
    val max: Float get() = prop[MetaKeys.MAX]?.toFloat() ?: 100f
    val step: Float get() = prop[MetaKeys.STEP]?.toFloat() ?: 0f
    val format: ((Float) -> String)? get() = prop.valueFormat(prop.type)
    val unit: String? get() = localizedString(prop.getMetadata("unitKey"), prop[MetaKeys.UNIT]).takeIf { it.isNotBlank() }
    val placeholder: String? get() = localizedString(prop.getMetadata("placeholderKey"), prop.getMetadata<String>("placeholder")).takeIf { it.isNotBlank() }

    // the option's value type is only known at runtime
    @Suppress("UNCHECKED_CAST")
    val numProp: Property<Number> get() = prop as Property<Number>
}

class TextOptionData(prop: Property<*>) : OptionData(prop) {
    val placeholder: String? get() = localizedString(prop.getMetadata("placeholderKey"), prop.getMetadata<String>("placeholder")).takeIf { it.isNotBlank() }
    val regex: String? get() = prop.getMetadata("regex")
    val multiline: Boolean get() = prop.getMetadata("multiline") ?: false
    val secure: Boolean get() = prop.getMetadata("secure") ?: false
    val secureShowLast: Int get() = prop.getMetadata("secureShowLast") ?: 0
    val secureShowChars: String get() = prop.getMetadata("secureShowChars") ?: ""

    // the option's value type is only known at runtime
    @Suppress("UNCHECKED_CAST")
    val strProp: Property<String> get() = prop as Property<String>
}

class TextListOptionData(prop: Property<*>) : ListOptionData(prop) {
    val placeholder: String? get() = localizedString(prop.getMetadata("placeholderKey"), prop.getMetadata<String>("placeholder")).takeIf { it.isNotBlank() }
    val regex: String? get() = prop.getMetadata<String>("regex")?.takeIf { it.isNotBlank() }

    fun strings(): List<String> = elements().map { it?.toString() ?: "" }
}

open class TileListOptionData(prop: Property<*>) : ListOptionData(prop) {
    fun ids(): List<String> = normalize(
        elements().mapNotNull { it as? String }
    )

    fun setIds(values: List<String>) = prop.setIdListElements(
        normalize(values)
    )

    protected open fun normalize(ids: Iterable<String>): List<String> = normalizeIds(ids)
}

class ItemListOptionData(prop: Property<*>) : TileListOptionData(prop)

class EffectListOptionData(prop: Property<*>) : TileListOptionData(prop) {
    override fun normalize(ids: Iterable<String>): List<String> = normalizeEffectIds(ids)
}

class FileOptionData(prop: Property<*>) : OptionData(prop) {
    val placeholder: String? get() = localizedString(prop.getMetadata("placeholderKey"), prop.getMetadata<String>("placeholder")).takeIf { it.isNotBlank() }
    val directory: Boolean get() = prop.getMetadata("directory") ?: false
    val filterName: String? get() = prop.getMetadata<String>("filterName")?.takeIf { it.isNotBlank() }

    val dialogTitle: String get() = title.asRenderText()

    val filterPatterns: Array<String> get() = prop.filterPatterns(directory)

    // the option's value type is only known at runtime
    @Suppress("UNCHECKED_CAST")
    val strProp: Property<String> get() = prop as Property<String>
}

sealed class ListOptionData(prop: Property<*>) : OptionData(prop) {
    val maxEntries: Int get() = prop.getMetadata<Int>("maxEntries") ?: 0
    val reorderable: Boolean get() = prop.getMetadata("reorderable") ?: true
    val addText: Any get() = localizedText(prop.getMetadata("addTextKey"), prop.getMetadata<String>("addText")?.takeIf { it.isNotBlank() } ?: "Add")

    val isList: Boolean get() = List::class.java.isAssignableFrom(prop.type)

    fun elements(): List<Any?> = prop.listElements()

    /** Returns whether the option rejected [values] */
    fun setElements(values: List<Any?>): Boolean = prop.setListElements(values)
}

class FileListOptionData(prop: Property<*>) : ListOptionData(prop) {
    val placeholder: String? get() = localizedString(prop.getMetadata("placeholderKey"), prop.getMetadata<String>("placeholder")).takeIf { it.isNotBlank() }
    val directory: Boolean get() = prop.getMetadata("directory") ?: false
    val filterName: String? get() = prop.getMetadata<String>("filterName")?.takeIf { it.isNotBlank() }

    val dialogTitle: String get() = title.asRenderText()

    val filterPatterns: Array<String> get() = prop.filterPatterns(directory)

    fun strings(): List<String> = elements().map { it?.toString() ?: "" }
}

class ColorListOptionData(prop: Property<*>) : ListOptionData(prop) {
    val alpha: Boolean get() = prop.getMetadata<Any>("noAlpha") == null

    fun argb(): List<Int> = elements().map {
        when (it) {
            is Number -> it.toInt()
            is Color -> it.rgb
            else -> -1
        }
    }

    fun hasDefaultList(): Boolean = prop.getMetadata<Any?>("default") != null

    fun defaultArgbAt(index: Int): Int? {
        val element = when (val def = prop.getMetadata<Any?>("default")) {
            is List<*> -> def.getOrNull(index)
            is Array<*> -> def.getOrNull(index)
            is IntArray -> def.getOrNull(index)
            else -> null
        }
        return when (element) {
            is Number -> element.toInt()
            is Color -> element.rgb
            else -> null
        }
    }

    fun setArgb(values: List<Int>): Boolean {
        val component = if (prop.type.isArray) prop.type.componentType else Int::class.javaObjectType
        return setElements(
            if (component == Color::class.java) values.map { Color(it, true) } else values
        )
    }
}

class NumberListOptionData(prop: Property<*>, val style: Style) : ListOptionData(prop) {
    enum class Style { Slider, Spinner }

    val min: Float get() = prop.boundedMin(prop[MetaKeys.MIN]?.toFloat() ?: 0f)
    val max: Float get() = prop.boundedMax(prop[MetaKeys.MAX]?.toFloat() ?: 100f)
    val step: Float get() = prop[MetaKeys.STEP]?.toFloat() ?: 0f

    val elementType: Class<*> get() = numericElementType(min, max, step)

    val format: ((Float) -> String)? get() = prop.valueFormat(elementType)

    fun floats(): List<Float> = elements().map { (it as? Number)?.toFloat() ?: min }
}

/**
 * A user-editable list of start/end pairs held flat in a single numeric array or list
 *
 * Each range takes two consecutive values so `[0, 10, 20, 30]` reads as 0-10 and 20-30
 */
class RangeListOptionData(prop: Property<*>, val style: RangeOptionData.Style) : ListOptionData(prop) {
    val min: Float get() = prop.boundedMin(prop[MetaKeys.MIN]?.toFloat() ?: 0f)
    val max: Float get() = prop.boundedMax(prop[MetaKeys.MAX]?.toFloat() ?: 100f)
    val step: Float get() = prop[MetaKeys.STEP]?.toFloat() ?: 0f

    val elementType: Class<*> get() = numericElementType(min, max, step)

    val format: ((Float) -> String)? get() = prop.valueFormat(elementType)

    /** Pairs up the stored values held within [min] and [max] ending a trailing start that has no end at [max] */
    fun ranges(): List<Pair<Float, Float>> {
        val min = min
        val max = max
        return elements().map { ((it as? Number)?.toFloat() ?: min).withinBounds(min, max) }
            .chunked(2) { it[0] to it.getOrElse(1) { max } }
    }

    fun setRanges(ranges: List<Pair<Float, Float>>): Boolean {
        val type = elementType
        return setElements(ranges.flatMap { (start, end) -> listOf(start.roundedTo(type), end.roundedTo(type)) })
    }
}

/** Clamps without throwing when a misconfigured option has [min] above [max] */
private fun Float.withinBounds(min: Float, max: Float): Float = coerceAtLeast(min).coerceAtMost(max)

/** Converts to [type] rounding half up for whole number types the same as [roundToInt] does */
private fun Float.roundedTo(type: Class<*>): Number {
    val whole = when (type) {
        Int::class.java, Int::class.javaObjectType, Long::class.java, Long::class.javaObjectType,
        Short::class.java, Short::class.javaObjectType, Byte::class.java, Byte::class.javaObjectType -> true
        else -> false
    }
    return (if (whole) floor(this + 0.5f) else this).toNumberType(type)
}

/** The element type of a numeric list falling back to a guess from the bounds while it is an empty list */
private fun ListOptionData.numericElementType(min: Float, max: Float, step: Float): Class<*> {
    if (prop.type.isArray) return prop.type.componentType
    elements().firstOrNull { it is Number }?.let { return it.javaClass }
    val whole = min == min.toInt().toFloat() && max == max.toInt().toFloat() &&
            step == step.toInt().toFloat()
    return if (whole) Int::class.javaObjectType else Double::class.javaObjectType
}

class DropdownOptionData(prop: Property<*>) : OptionData(prop) {
    val options: List<Any>? get() = prop.optionLabels()
    val optionValues: List<Any>? get() = prop.optionValues()
    val isEnum: Boolean get() = prop.type.isEnum || prop.type.superclass?.isEnum == true
}

class RadioButtonOptionData(prop: Property<*>) : OptionData(prop) {
    val options: List<Any>? get() = prop.optionLabels()
    val isEnum: Boolean get() = prop.type.isEnum || prop.type.superclass?.isEnum == true
}

class ColorOptionData(prop: Property<*>) : OptionData(prop) {
    val alpha = prop.getMetadata<Any>("noAlpha") == null
    val gradient = prop.getMetadata<Any>("gradient") != null

    val swatch = prop.getMetadata<Any>("swatch").let { it != null && it != false }
}

class KeybindOptionData(prop: Property<*>) : OptionData(prop)

class ButtonOptionData(prop: Property<*>) : OptionData(prop) {
    val buttonText: Any? get() = localizedText(prop.getMetadata<Any?>("textKey")?.asRenderText(), prop.getMetadata<Any?>("text")?.asRenderText())
    val confirmText: Any? get() = prop.getMetadata<Any?>("confirmText")?.asRenderText()?.let { localizedText(null, it) }
    val runnable: Runnable? get() = prop.getMetadata("runnable") ?: prop.getAs()
}

class InfoOptionData(prop: Property<*>) : OptionData(prop) {
    enum class Type { Info, Success, Warning, Error }

    /** Whether a real title was set rather than the default placeholder */
    private val hasTitle: Boolean
        get() = !prop.getMetadata<String>("titleKey").isNullOrBlank() ||
                (prop.title != null && prop.title != "polyui.info")

    private val descriptionParts: Pair<String?, String?>
        get() {
            val lines = description?.asRenderText()?.lines() ?: return null to null
            return lines.firstOrNull()?.takeIf { it.isNotBlank() } to
                    lines.drop(1).joinToString("\n").takeIf { it.isNotBlank() }
        }

    /** The bold heading shown beside the icon falling back to the description when no title was set */
    val heading: Any get() = if (hasTitle) title else (descriptionParts.first ?: title)

    /** The secondary line shown below the heading or null when no title was set */
    val body: Any? get() = if (hasTitle) description?.asRenderText() else descriptionParts.second

    @Deprecated("Use heading/body", ReplaceWith("heading"))
    val message: Any get() = description ?: title

    val type: Type
        get() = when (prop.getMetadata<Any>("type")?.toString()?.lowercase()) {
            "success" -> Type.Success
            "warning" -> Type.Warning
            "error", "danger" -> Type.Error
            else -> Type.Info
        }
}

class TreeListOptionData(prop: Property<*>) : OptionData(prop) {
    // metadata is stored untyped, and the caller names the type it stored
    @Suppress("UNCHECKED_CAST")
    val list: TreeList<Any?> = TreeList.of(prop) as TreeList<Any?>
    val addText: Any get() = localizedText(prop.getMetadata("addTextKey"), prop.getMetadata<String>("addText")?.takeIf { it.isNotBlank() } ?: "Add")
}

class DraggableListOptionData(prop: Property<*>) : OptionData(prop) {
    val options: Array<String>? get() = prop.getMetadata<Array<String>>("options")?.takeIf { it.isNotEmpty() }
    val optionLabels: Map<String, Any> get() = prop.optionLabelMap()
    val checkable: Boolean get() = prop.getMetadata("checkable") ?: false
}

class MultiSelectDropdownOptionData(prop: Property<*>) : OptionData(prop) {
    val options: Array<String>? get() = prop.getMetadata<Array<String>>("options")?.takeIf { it.isNotEmpty() }
    val optionLabels: List<Any>? get() = prop.optionLabels()
    val checkable: Boolean get() = prop.getMetadata("checkable") ?: true
}

private fun Property<*>.filterPatterns(directory: Boolean): Array<String> {
    if (directory) return emptyArray()
    val raw = getMetadata<Array<String>>("types") ?: return emptyArray()
    return raw.mapNotNull { it.trim().takeIf(String::isNotEmpty)?.toFilterPattern() }.toTypedArray()
}

private fun String.toFilterPattern(): String = when {
    startsWith("*.") -> this
    this == "*" -> this
    startsWith(".") -> "*$this"
    else -> "*.$this"
}

private fun Property<*>.listElements(): List<Any?> {
    val value = get() ?: return emptyList()
    return when {
        value.javaClass.isArray -> List(ReflectArray.getLength(value)) { ReflectArray.get(value, it) }
        value is Iterable<*> -> value.toList()
        else -> emptyList()
    }
}

// the option's value type is only known at runtime
@Suppress("UNCHECKED_CAST")
private fun Property<*>.setListElements(values: List<Any?>): Boolean {
    val prop = this as Property<Any>
    if (!type.isArray) {
        return prop.set(ArrayList(values))
    }
    val component = type.componentType
    val array = ReflectArray.newInstance(component, values.size)
    values.forEachIndexed { index, value ->
        ReflectArray.set(array, index, if (value is Number) value.toComponentType(component) else value)
    }
    return prop.set(array)
}

// the option's value type is only known at runtime
@Suppress("UNCHECKED_CAST")
private fun Property<*>.setIdListElements(values: List<String>): Boolean {
    if (type.isArray) {
        return (this as Property<Any>).set(values.toTypedArray())
    }

    val replacement = ArrayList(values)
    if (type.isInstance(replacement)) {
        return (this as Property<Any>).set(replacement)
    }

    val candidates = listOfNotNull(get()?.javaClass, type).distinct()
    for (candidate in candidates) {
        if (!type.isAssignableFrom(candidate)) continue

        runCatching {
            candidate.getConstructor(Collection::class.java).newInstance(values)
        }.getOrNull()?.let { instance ->
            if (instance is List<*>) {
                return (this as Property<Any>).set(instance)
            }
        }

        runCatching {
            candidate.getConstructor().newInstance()
        }.getOrNull()?.let { instance ->
            if (instance is MutableList<*>) {
                (instance as MutableList<Any?>).addAll(values)
                return (this as Property<Any>).set(instance)
            }
        }
    }

    throw IllegalArgumentException("List property type ${type.name} cannot be replaced with an editable list")
}

private fun Number.toComponentType(component: Class<*>): Any = when (component) {
    Int::class.java, Int::class.javaObjectType -> toInt()
    Long::class.java, Long::class.javaObjectType -> toLong()
    Double::class.java, Double::class.javaObjectType -> toDouble()
    Float::class.java, Float::class.javaObjectType -> toFloat()
    Short::class.java, Short::class.javaObjectType -> toShort()
    Byte::class.java, Byte::class.javaObjectType -> toByte()
    else -> this
}

private fun Property<*>.optionLabels(): List<Any>? {
    // explicit display labels win over ones derived from raw option values and are positionally aligned
    // with "options"
    getMetadata<Any>(MetaKeys.LABELS.name).optionList().takeIf { it.isNotEmpty() }?.let { return it }

    val keys = getMetadata<Any>("optionsKey").optionList().map { it.toString() }
    return getMetadata<Any>("options").optionList()
        .mapIndexed { index, option -> localizedText(keys.getOrNull(index), option) }
        .takeIf { it.isNotEmpty() }
}

private fun Property<*>.optionValues(): List<Any>? = getMetadata<Any>("optionValues").optionList().takeIf { it.isNotEmpty() }

private fun Property<*>.optionLabelMap(): Map<String, Any> {
    val options = getMetadata<Any>(MetaKeys.OPTIONS.name).optionList().map { it.toString() }
    val labels = optionLabels() ?: return emptyMap()
    return options.zip(labels).toMap()
}

private fun Any?.optionList(): List<Any> {
    val raw = this ?: return emptyList()
    return when {
        raw is Iterable<*> -> raw.map { it ?: "" }
        raw.javaClass.isArray -> List(ReflectArray.getLength(raw)) { index ->
            ReflectArray.get(raw, index) ?: ""
        }
        else -> emptyList()
    }
}
