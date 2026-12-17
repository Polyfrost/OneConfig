//? if midnightlib_compat {
package org.polyfrost.oneconfig.internal.compat

import java.lang.reflect.Field
import java.util.Locale
import java.util.function.Supplier
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.AbstractSelectionList
import net.minecraft.client.gui.components.AbstractSliderButton
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.config.v1.dsl.category
import org.polyfrost.oneconfig.api.config.v1.dsl.noCache
import org.polyfrost.oneconfig.api.config.v1.dsl.saveFunction
import org.polyfrost.oneconfig.api.config.v1.dsl.subcategory
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.compat.CompatIds.componentKey
import org.polyfrost.oneconfig.internal.compat.CompatIds.idPart
import org.polyfrost.oneconfig.internal.compat.CompatIds.uniqueId
//? if < 1.21.11
//import org.polyfrost.oneconfig.internal.mixin.compat.midnightlib.SliderButtonAccessor

//? if >= 1.20.1 {
import net.minecraft.resources.Identifier
//?}

object MidnightLibCompat {

    private val LOGGER = LogManager.getLogger("OneConfig/MidnightLib-Compat")

    private const val MIDNIGHT_CONFIG = "eu.midnightdust.lib.config.MidnightConfig"
    private const val ENTRY_ANNOTATION = "$MIDNIGHT_CONFIG\$Entry"
    private const val COMMENT_ANNOTATION = "$MIDNIGHT_CONFIG\$Comment"
    private const val CONFIG_SCREEN = "eu.midnightdust.lib.config.MidnightConfigScreen"
    private const val CONFIG_LIST_WIDGET = "eu.midnightdust.lib.config.MidnightConfigListWidget"

    private class Pending(
        val property: Property<*>,
        val conditions: List<Any>,
    )

    @JvmStatic
    fun onInit(modid: String, config: Class<*>) {
        if (CompatLoader.skipExtraction(modid, config) { onInit(modid, config) }) return
        CompatLoader.requireTranslations {
            runCatching {
                parseConfig(modid, config)?.let(CompatSnapshots::register)
            }.onFailure {
                LOGGER.warn("Failed to parse MidnightLib config for {}", modid, it)
            }
        }
    }

    private fun parseConfig(modid: String, config: Class<*>): Tree? {
        val entriesField = findField(config, "entries")?.apply { isAccessible = true } ?: return null
        val entries = entriesField.get(null)?.let {
            (it as? Map<*, *>)?.values ?: it as? Collection<*>
        } ?: return null

        val mod = ModInfo.loadedMods.firstOrNull { it.id == modid }

        val tree = Tree.tree()
        tree.id = modid
        tree.title = mod?.name?.takeIf { it.isNotBlank() }
            ?: translateOrNull("$modid.midnightconfig.title")
            ?: modid
        tree.noCache = true
        val write = findWriteMethod(config)
        if (write != null) tree.saveFunction = Runnable { runCatching { write.invoke(null, modid) } }
        mod?.extractIconFile()?.let { tree.addMetadata("icon_path", it) }
        CompatLoader.originalScreenOpener(modid)?.let { tree.addMetadata(CompatLoader.OPEN_ORIGINAL_SCREEN, it) }

        val subcategoryByCategory = HashMap<String, String>()
        val propertyByField = HashMap<String, Property<*>>()
        val pending = ArrayList<Pending>()
        // raw untranslated category ids which are also the tab ids passed to onTabInit
        val rawCategories = LinkedHashSet<String>()
        val usedIds = HashSet<String>()

        for (entry in entries) {
            if (entry == null) continue
            runCatching {
                if ((readString(entry, "modid") ?: readString(entry, "id")) != modid) return@runCatching

                val field = (readField(entry, "field")?.get(entry) as? Field)?.apply { isAccessible = true }
                    ?: return@runCatching

                val comment = readAnnotation(field, entry, "comment", COMMENT_ANNOTATION)
                if (comment != null) {
                    rawCategories += rawCategoryOf(readAnnotationString(comment, "category"))
                    val category = categoryOf(modid, readAnnotationString(comment, "category"))
                    subcategoryByCategory[category] = commentLabel(modid, entry, field.name, comment)
                    return@runCatching
                }

                val entryAnnotation = readAnnotation(field, entry, "entry", ENTRY_ANNOTATION)
                    ?: return@runCatching
                rawCategories += rawCategoryOf(readAnnotationString(entryAnnotation, "category"))

                val property = parseEntry(entry, modid, field, entryAnnotation, subcategoryByCategory, usedIds)
                    ?: return@runCatching
                tree.put(property)
                propertyByField[field.name] = property
                pending += Pending(property, readConditions(entry))
            }.onFailure { LOGGER.warn("Failed to parse MidnightLib entry", it) }
        }

        wireConditions(pending, propertyByField)

        val custom = parseCustomEntries(modid, config, tree, rawCategories, usedIds)

        return if (pending.isNotEmpty() || custom > 0) tree else null
    }

    private fun parseCustomEntries(
        modid: String,
        config: Class<*>,
        tree: Tree,
        rawCategories: Set<String>,
        usedIds: MutableSet<String>,
    ): Int {
        val instance = configInstance(config, modid) ?: return 0
        val onTabInit = instance.javaClass.methods.firstOrNull { it.name == "onTabInit" && it.parameterCount == 3 }
            ?: return 0
        if (onTabInit.declaringClass.name == MIDNIGHT_CONFIG) return 0

        val loader = config.classLoader
        val screenClass = runCatching { Class.forName(CONFIG_SCREEN, false, loader) }.getOrNull() ?: return 0
        val listClass = runCatching { Class.forName(CONFIG_LIST_WIDGET, false, loader) }.getOrNull() ?: return 0
        val screenCtor = screenClass.constructors.firstOrNull { it.parameterCount == 2 } ?: return 0
        val listCtor = listClass.constructors.firstOrNull { it.parameterCount == 5 } ?: return 0

        val seen = HashSet<String>()
        var added = 0

        for (rawCategory in rawCategories.ifEmpty { setOf("default") }) {
            runCatching {
                val screen = screenCtor.newInstance(null, modid)
                val list = listCtor.newInstance(Minecraft.getInstance(), 0, 0, 0, 0)
                onTabInit.invoke(instance, rawCategory, list, screen)

                val category = categoryOf(modid, rawCategory)
                var subcategory: String? = null

                for (row in (list as AbstractSelectionList<*>).children()) {
                    val titleComponent = readField(row, "text")?.get(row) as? Component
                    val title = titleComponent?.string?.takeIf { it.isNotBlank() }
                    val widgets = (readField(row, "buttons")?.get(row) as? List<*>).orEmpty()

                    if (widgets.isEmpty()) {
                        title?.let { subcategory = it }
                        continue
                    }
                    if (title == null || !seen.add(title)) continue

                    val path = "${idPart(rawCategory, "general")}/${idPart(componentKey(titleComponent) ?: title, "widget")}"
                    val property = widgets.filterIsInstance<AbstractWidget>()
                        .firstNotNullOfOrNull { widgetProperty(it, title, uniqueId(usedIds, path)) } ?: continue
                    property.category = category
                    property.subcategory = subcategory ?: category
                    tree.put(property)
                    added++
                }
            }.onFailure { LOGGER.warn("Failed to parse custom MidnightLib widgets for {}", modid, it) }
        }

        return added
    }

    private fun widgetProperty(widget: AbstractWidget, title: String, id: String): Property<*>? {
        return when (widget) {
            is AbstractSliderButton -> {
                val property = Properties.functional(
                    getter = { (widget.value * 100.0).toFloat() },
                    //? if >= 1.21.11 {
                    setter = { v: Float -> runCatching { widget.setValue(v / 100.0) } },
                    //?} else
                    //setter = { v: Float -> runCatching { (widget as SliderButtonAccessor).`oneconfig$setValue`(v / 100.0) } },
                    id = id,
                    name = title,
                    type = Float::class.javaObjectType,
                )
                property.addMetadata("visualizer", Visualizer.SliderVisualizer::class.java)
                property.addMetadata("min", 0f)
                property.addMetadata("max", 100f)
                property.addMetadata("step", 1f)
                property
            }

            is EditBox -> {
                val property = Properties.functional(
                    getter = { widget.value },
                    setter = { v: String -> runCatching { widget.value = v } },
                    id = id,
                    name = title,
                    description = null,
                    type = String::class.java,
                )
                property.addMetadata("visualizer", Visualizer.TextVisualizer::class.java)
                property
            }

            else -> null
        }
    }

    private fun configInstance(config: Class<*>, modid: String): Any? = runCatching {
        val instances = findField(config, "configInstances")?.apply { isAccessible = true }?.get(null) as? Map<*, *>
        instances?.get(modid)
    }.getOrNull()

    private fun rawCategoryOf(raw: String?): String = raw?.takeIf { it.isNotBlank() } ?: "default"

    // one branch per option type of the mod's config library
    @Suppress("CyclomaticComplexMethod", "LongMethod")
    private fun parseEntry(
        entry: Any,
        modid: String,
        field: Field,
        entryAnnotation: Any,
        subcategoryByCategory: Map<String, String>,
        usedIds: MutableSet<String>,
    ): Property<*>? {
        val currentValue = runCatching { field.get(null) }.getOrNull()

        val isColor = readAnnotationBoolean(entryAnnotation, "isColor")
        val isSlider = readAnnotationBoolean(entryAnnotation, "isSlider")
        val isNumber = currentValue is Int || currentValue is Long || currentValue is Float || currentValue is Double
        val idMode = readAnnotationDouble(entryAnnotation, "idMode")?.toInt() ?: -1
        val selectionMode = readAnnotationDouble(entryAnnotation, "selectionMode")?.toInt() ?: -1

        val fieldName = field.name
        // MidnightLib renders Component.translatable(EntryInfo.translationKey) which is @Entry#name when set
        // and "<modid>.midnightconfig.<fieldName>" otherwise
        val translationKey = translationKeyOf(entry, entryAnnotation, "$modid.midnightconfig.$fieldName")
        val name = labelOf(translationKey) ?: prettify(fieldName)
        val description = translateOrNull("$translationKey.tooltip")
        // field names are unique within the config class so no category prefix
        val id = uniqueId(usedIds, idPart(fieldName, "entry"))

        val property: Property<*>
        val visualizer: Class<out Visualizer>
        val extraMetadata = HashMap<String, Any>()
        var defaultValue = readField(entry, "defaultValue")?.let { runCatching { it.get(entry) }.getOrNull() }

        when {
            isColor && currentValue is String -> {
                visualizer = Visualizer.ColorVisualizer::class.java
                extraMetadata["noAlpha"] = true
                property = Properties.functional(
                    getter = { parseColorHex(field.get(null) as? String) },
                    setter = { v: Int -> runCatching { field.set(null, formatColorHex(v)) } },
                    id = id,
                    name = name,
                    description = description,
                    type = Int::class.javaObjectType,
                )
                defaultValue = (defaultValue as? String)?.let(::parseColorHex)
            }

            isColor && isNumber -> {
                visualizer = Visualizer.ColorVisualizer::class.java
                property = functionalField(field, id, name, description)
            }

            currentValue is Boolean -> {
                visualizer = Visualizer.SwitchVisualizer::class.java
                property = functionalField(field, id, name, description)
            }

            isNumber -> {
                visualizer = if (isSlider) Visualizer.SliderVisualizer::class.java else Visualizer.NumberVisualizer::class.java
                extraMetadata["min"] = readAnnotationDouble(entryAnnotation, "min")?.toFloat() ?: 0f
                extraMetadata["max"] = readAnnotationDouble(entryAnnotation, "max")?.toFloat() ?: 100f
                if (isSlider && (currentValue is Float || currentValue is Double)) {
                    readAnnotationDouble(entryAnnotation, "precision")?.takeIf { it > 0 }?.let { extraMetadata["step"] = (1.0 / it).toFloat() }
                }
                property = functionalField(field, id, name, description)
            }

            currentValue is Enum<*> -> {
                visualizer = Visualizer.DropdownVisualizer::class.java
                val constants = currentValue::class.java.enumConstants?.map { it.toString() } ?: emptyList()
                extraMetadata["options"] = constants
                extraMetadata["optionLabels"] = constants.map { enumLabel(modid, currentValue::class.java, it) }
                property = functionalField(field, id, name, description)
            }

            currentValue is String && idMode == 0 -> {
                visualizer = Visualizer.ItemListVisualizer::class.java
                extraMetadata["maxEntries"] = 1
                property = singleItemProperty(id, name, description, read = { field.get(null) as? String }, write = { field.set(null, it) })
                defaultValue = (defaultValue as? String)?.let { arrayListOf(it) }
            }

            currentValue is String && selectionMode > -1 -> {
                visualizer = Visualizer.FileVisualizer::class.java
                extraMetadata["directory"] = selectionMode == 1
                val extensions = readAnnotationStringArray(entryAnnotation, "fileExtensions")
                if (extensions.isNotEmpty() && extensions.none { it == "*" }) extraMetadata["types"] = extensions.toTypedArray()
                property = functionalField(field, id, name, description)
            }

            currentValue is String -> {
                visualizer = Visualizer.TextVisualizer::class.java
                property = functionalField(field, id, name, description)
            }

            //? if >= 1.20.1 {
            currentValue is Identifier && idMode == 0 -> {
                visualizer = Visualizer.ItemListVisualizer::class.java
                extraMetadata["maxEntries"] = 1
                property = singleItemProperty(
                    id,
                    name,
                    description,
                    read = { field.get(null)?.toString() },
                    write = { s -> Identifier.tryParse(s)?.takeIf { s.isNotBlank() }?.let { field.set(null, it) } },
                )
                defaultValue = defaultValue?.let { arrayListOf(it.toString()) }
            }

            currentValue is Identifier -> {
                visualizer = Visualizer.TextVisualizer::class.java
                property = Properties.functional(
                    getter = { runCatching { field.get(null)?.toString() }.getOrNull() ?: "" },
                    setter = { v: String -> Identifier.tryParse(v)?.let { runCatching { field.set(null, it) } } },
                    id = id,
                    name = name,
                    description = description,
                    type = String::class.java,
                )
                defaultValue = defaultValue?.toString()
            }

            //?}

            currentValue is List<*> -> {
                val element = listElementType(entry, currentValue) ?: return null
                when {
                    isColor && element == String::class.java -> {
                        visualizer = Visualizer.ColorListVisualizer::class.java
                        extraMetadata["noAlpha"] = true
                        property = listProperty(
                            field,
                            id,
                            name,
                            description,
                            read = { parseColorHex(it as? String) },
                            write = { formatColorHex((it as? Number)?.toInt() ?: 0) },
                        )
                        defaultValue = (defaultValue as? List<*>)?.map { parseColorHex(it as? String) }
                    }

                    isColor && isNumeric(element) -> {
                        visualizer = Visualizer.ColorListVisualizer::class.java
                        property = listProperty(
                            field,
                            id,
                            name,
                            description,
                            read = { (it as? Number)?.toInt() ?: 0 },
                            write = { coerceNumber(it, element) },
                        )
                        defaultValue = (defaultValue as? List<*>)?.map { (it as? Number)?.toInt() ?: 0 }
                    }

                    isNumeric(element) -> {
                        visualizer = if (isSlider) Visualizer.SliderListVisualizer::class.java else Visualizer.NumberListVisualizer::class.java
                        extraMetadata["min"] = readAnnotationDouble(entryAnnotation, "min")?.toFloat() ?: 0f
                        extraMetadata["max"] = readAnnotationDouble(entryAnnotation, "max")?.toFloat() ?: 100f
                        property = listProperty(
                            field,
                            id,
                            name,
                            description,
                            read = { it as? Number ?: 0 },
                            write = { coerceNumber(it, element) },
                        )
                        defaultValue = (defaultValue as? List<*>)?.filterIsInstance<Number>()
                    }

                    element == String::class.java -> {
                        visualizer = if (idMode == 0) Visualizer.ItemListVisualizer::class.java else Visualizer.TextListVisualizer::class.java
                        property = listProperty(
                            field,
                            id,
                            name,
                            description,
                            read = { it?.toString() ?: "" },
                            write = { it?.toString() ?: "" },
                        )
                        defaultValue = defaultValue?.let(::stringsOf)
                    }

                    //? if >= 1.20.1 {
                    element == Identifier::class.java -> {
                        visualizer = if (idMode == 0) Visualizer.ItemListVisualizer::class.java else Visualizer.TextListVisualizer::class.java
                        property = listProperty(
                            field,
                            id,
                            name,
                            description,
                            read = { it?.toString() ?: "" },
                            write = { it?.toString()?.takeIf(String::isNotBlank)?.let(Identifier::tryParse) },
                        )
                        defaultValue = (defaultValue as? Collection<*>)?.mapTo(ArrayList()) { it.toString() }
                    }

                    //?}

                    else -> return null
                }
            }

            else -> return null // nested objects / unsupported types
        }

        property.addMetadata("visualizer", visualizer)
        extraMetadata.forEach { (k, v) -> property.addMetadata(k, v) }
        defaultValue?.let { property.addMetadata("default", it) }
        readAnnotationString(entryAnnotation, "requiredMod")?.takeIf { it.isNotBlank() && !CompatLoader.hasMod(it) }
            ?.let { property.addDisplayCondition(Supplier { Property.Display.HIDDEN }) }

        val category = categoryOf(modid, readAnnotationString(entryAnnotation, "category"))
        property.category = category
        property.subcategory = subcategoryByCategory[category] ?: category
        return property
    }

    private fun stringsOf(value: Any?): ArrayList<String> =
        ArrayList((value as? Collection<*>)?.filterIsInstance<String>() ?: emptyList())

    private fun listElementType(entry: Any, current: List<*>): Class<*>? {
        val declared = readField(entry, "dataType")?.let { runCatching { it.get(entry) as? Class<*> }.getOrNull() }
        if (declared != null && declared != Any::class.java) return boxed(declared)
        return current.firstOrNull { it != null }?.javaClass
    }

    private fun boxed(type: Class<*>): Class<*> = when (type) {
        Int::class.java -> Int::class.javaObjectType
        Long::class.java -> Long::class.javaObjectType
        Float::class.java -> Float::class.javaObjectType
        Double::class.java -> Double::class.javaObjectType
        Boolean::class.java -> Boolean::class.javaObjectType
        else -> type
    }

    private fun isNumeric(type: Class<*>): Boolean = Number::class.java.isAssignableFrom(type)

    private fun coerceNumber(value: Any?, type: Class<*>): Any {
        val number = value as? Number ?: 0
        return when (type) {
            Int::class.javaObjectType -> number.toInt()
            Long::class.javaObjectType -> number.toLong()
            Float::class.javaObjectType -> number.toFloat()
            Double::class.javaObjectType -> number.toDouble()
            else -> number
        }
    }

    private fun listProperty(
        field: Field,
        id: String,
        name: String,
        description: String?,
        read: (Any?) -> Any?,
        write: (Any?) -> Any?,
    ): Property<*> = Properties.functional(
        getter = {
            runCatching { ArrayList((field.get(null) as? List<*> ?: emptyList<Any?>()).map(read)) }
                .getOrDefault(ArrayList())
        },
        setter = { v: List<Any?> -> runCatching { field.set(null, v.mapNotNullTo(ArrayList(), write)) } },
        id = id,
        name = name,
        description = description,
        type = List::class.java,
    )

    private fun singleItemProperty(
        id: String,
        name: String,
        description: String?,
        read: () -> String?,
        write: (String) -> Unit,
    ): Property<*> = Properties.functional(
        getter = { ArrayList(listOfNotNull(runCatching(read).getOrNull()?.takeIf { it.isNotBlank() })) },
        setter = { v: List<Any?> -> runCatching { write(v.firstOrNull()?.toString() ?: "") } },
        id = id,
        name = name,
        description = description,
        type = List::class.java,
    )

    private fun functionalField(field: Field, id: String, name: String, description: String?): Property<*> =
        Properties.functional(
            getter = { runCatching { field.get(null) }.getOrNull() },
            setter = { v: Any? -> runCatching { field.set(null, v) } },
            id = id,
            name = name,
            description = description,
        )

    private fun wireConditions(pending: List<Pending>, propertyByField: Map<String, Property<*>>) {
        for (p in pending) {
            for (condition in p.conditions) {
                val locked = readAnnotationBoolean(condition, "visibleButLocked")
                readAnnotationString(condition, "requiredModId")?.takeIf { it.isNotBlank() && !CompatLoader.hasMod(it) }?.let {
                    p.property.addDisplayCondition(Supplier { if (locked) Property.Display.DISABLED else Property.Display.HIDDEN })
                }
                val requiredOption = readAnnotationString(condition, "requiredOption")?.takeIf { it.isNotBlank() } ?: continue
                val requiredValues = readAnnotationStringArray(condition, "requiredValue")
                val source = propertyByField[requiredOption] ?: continue

                val evaluate = Supplier {
                    val value = runCatching { source.get() }.getOrNull()?.toString()
                    when {
                        value != null && requiredValues.contains(value) -> Property.Display.SHOWN
                        locked -> Property.Display.DISABLED
                        else -> Property.Display.HIDDEN
                    }
                }
                p.property.addDisplayCondition(evaluate)
                // the option's value type is only known at runtime
                @Suppress("UNCHECKED_CAST")
                (source as Property<Any?>).addCallback {
                    p.property.revaluateDisplay()
                    false
                }
            }
        }
    }

    private fun categoryOf(modid: String, raw: String?): String {
        val cat = raw?.takeIf { it.isNotBlank() && it != "default" } ?: return "General"
        // MidnightLib itself uses "<modid>.midnightconfig.<category>" but the ".category." form is also
        // common in the wild so accept both
        return translateOrNull("$modid.midnightconfig.$cat")
            ?: translateOrNull("$modid.midnightconfig.category.$cat")
            ?: prettify(cat)
    }

    private fun commentLabel(modid: String, entry: Any, fieldName: String, comment: Any): String {
        val key = translationKeyOf(entry, comment, "$modid.midnightconfig.$fieldName")
        return labelOf(key) ?: prettify(fieldName.trimStart('_'))
    }

    /**
     * The key MidnightLib would render for this entry [EntryInfo.translationKey] if the field is present
     * otherwise the annotation's `name` otherwise [fallbackKey]
     */
    private fun translationKeyOf(entry: Any?, annotation: Any, fallbackKey: String): String {
        entry?.let { readString(it, "translationKey") }?.takeIf { it.isNotBlank() }?.let { return it }
        readAnnotationString(annotation, "name")?.takeIf { it.isNotBlank() }?.let { return it }
        return fallbackKey
    }

    /** Translates [key] or returns it verbatim when mods pass a literal label instead of a key */
    private fun labelOf(key: String): String? =
        translateOrNull(key) ?: key.takeIf { it.any(Char::isWhitespace) || !it.contains('.') }

    private fun enumLabel(modid: String, enumClass: Class<*>, constant: String): String =
        translateOrNull("$modid.midnightconfig.enum.${enumClass.simpleName}.$constant") ?: prettify(constant)

    private fun parseColorHex(hex: String?): Int {
        val h = hex?.trim()?.removePrefix("#") ?: return 0xFF000000.toInt()
        return runCatching {
            when (h.length) {
                6 -> 0xFF000000.toInt() or h.toInt(16)
                8 -> h.toLong(16).toInt()
                else -> 0xFF000000.toInt()
            }
        }.getOrDefault(0xFF000000.toInt())
    }

    private fun formatColorHex(argb: Int): String = "#%06X".format(Locale.ROOT, argb and 0xFFFFFF)

    private fun prettify(name: String): String =
        name.replace('_', ' ').trim().replaceFirstChar { it.uppercase() }

    private fun translateOrNull(key: String): String? =
        if (Platform.i18n().hasTranslation(key)) Platform.i18n().translateString(key)?.takeIf { it.isNotBlank() && it != key } else null

    private fun readString(obj: Any, name: String): String? =
        readField(obj, name)?.let { runCatching { it.get(obj) as? String }.getOrNull() }

    private fun readAnnotation(field: Field, entry: Any, entryInfoField: String, annotationName: String): Any? {
        readField(entry, entryInfoField)?.let { runCatching { it.get(entry) }.getOrNull() }?.let { return it }
        return field.annotations.firstOrNull { it.annotationClass.java.name == annotationName }
    }

    private fun readConditions(entry: Any): List<Any> {
        val raw = readField(entry, "conditions")?.let { runCatching { it.get(entry) }.getOrNull() } ?: return emptyList()
        return (raw as? Array<*>)?.filterNotNull() ?: emptyList()
    }

    private fun readField(obj: Any, name: String): Field? =
        findField(obj.javaClass, name)?.apply { isAccessible = true }

    private fun readAnnotationBoolean(annotation: Any, method: String): Boolean =
        runCatching { annotation.javaClass.getMethod(method).invoke(annotation) as? Boolean }.getOrNull() ?: false

    private fun readAnnotationString(annotation: Any, method: String): String? =
        runCatching { annotation.javaClass.getMethod(method).invoke(annotation) as? String }.getOrNull()

    private fun readAnnotationStringArray(annotation: Any, method: String): List<String> =
        runCatching { (annotation.javaClass.getMethod(method).invoke(annotation) as? Array<*>)?.filterIsInstance<String>() }
            .getOrNull() ?: emptyList()

    private fun readAnnotationDouble(annotation: Any, method: String): Double? =
        runCatching { (annotation.javaClass.getMethod(method).invoke(annotation) as? Number)?.toDouble() }.getOrNull()

    private fun findWriteMethod(config: Class<*>) =
        runCatching {
            var cls: Class<*>? = config
            while (cls != null && cls != Any::class.java) {
                cls.declaredMethods.firstOrNull { it.name == "write" && it.parameterCount == 1 }?.let {
                    it.isAccessible = true
                    return@runCatching it
                }
                cls = cls.superclass
            }
            null
        }.getOrNull()

    private fun findField(cls: Class<*>, name: String): Field? {
        var current: Class<*>? = cls
        while (current != null && current != Any::class.java) {
            current.declaredFields.firstOrNull { it.name == name }?.let { return it }
            current = current.superclass
        }
        return null
    }
}
//? }
