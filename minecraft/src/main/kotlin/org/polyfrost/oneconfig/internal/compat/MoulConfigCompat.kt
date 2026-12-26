//? if moul_compat {

package org.polyfrost.oneconfig.internal.compat

import io.github.notenoughupdates.moulconfig.ChromaColour
import io.github.notenoughupdates.moulconfig.Config as MoulConfig
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean
import io.github.notenoughupdates.moulconfig.annotations.ConfigLink
import io.github.notenoughupdates.moulconfig.common.KeyboardConstants
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorAccordion
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorBoolean
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorButton
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorColour
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorDraggableList
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorInfoText
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorKeybind
import io.github.notenoughupdates.moulconfig.gui.editors.GuiOptionEditorText
import io.github.notenoughupdates.moulconfig.processor.MoulConfigProcessor
import io.github.notenoughupdates.moulconfig.processor.ProcessedCategory
import io.github.notenoughupdates.moulconfig.processor.ProcessedOption
import java.awt.Color
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Type
import java.util.Optional
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import kotlin.reflect.KClass
import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.config.v1.Visualizer.ButtonVisualizer
import org.polyfrost.oneconfig.api.config.v1.Visualizer.ColorVisualizer
import org.polyfrost.oneconfig.api.config.v1.Visualizer.DraggableListVisualizer
import org.polyfrost.oneconfig.api.config.v1.Visualizer.DropdownVisualizer
import org.polyfrost.oneconfig.api.config.v1.Visualizer.InfoVisualizer
import org.polyfrost.oneconfig.api.config.v1.Visualizer.KeybindVisualizer
import org.polyfrost.oneconfig.api.config.v1.Visualizer.SliderVisualizer
import org.polyfrost.oneconfig.api.config.v1.Visualizer.SwitchVisualizer
import org.polyfrost.oneconfig.api.config.v1.Visualizer.TextVisualizer
import org.polyfrost.oneconfig.api.config.v1.dsl.category
import org.polyfrost.oneconfig.api.config.v1.dsl.noCache
import org.polyfrost.oneconfig.api.config.v1.dsl.saveFunction
import org.polyfrost.oneconfig.api.config.v1.dsl.subcategory
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.internal.compat.CompatIds.idPart
import org.polyfrost.oneconfig.internal.compat.CompatIds.uniqueId
import org.polyfrost.oneconfig.internal.utils.MoulConfigGuiOptionEditorDropdownAccessor
import org.polyfrost.oneconfig.relocator.annotations.MoulConfig as Moulconfig

@Moulconfig
data object MoulConfigCompat {

    private val LOGGER = LogManager.getLogger("OneConfig/$this")

    @JvmStatic
    fun parseMoulconfig(processor: MoulConfigProcessor<*>, config: MoulConfig) {
        LOGGER.info("Loading compat.")
        register(processor.allCategories.values, config, "compat")
    }

    @JvmStatic
    fun parseMoulconfigFromEditor(categories: Collection<ProcessedCategory>, config: MoulConfig) {
        LOGGER.info("Loading editor compat.")
        register(categories, config, "editor compat")
    }

    private fun register(categories: Collection<ProcessedCategory>, config: MoulConfig, what: String) {
        val mod = CompatLoader.findFirstMod()
        if (CompatLoader.skipExtraction(mod?.id, config) { register(categories, config, what) }) return
        mod?.id?.let { CompatLoader.nativeLoadedConfigs.add(it) }
        CompatLoader.requireTranslations(skip = true) {
            runCatching {
                CompatLoader.withForcedModId(mod?.id) {
                    CompatSnapshots.register(parseConfigTree(config, categories))
                }
            }.onFailure {
                LOGGER.error("Failed to load moulconfig $what for ${mod?.id ?: "unknown"} due to $it")
            }
        }
    }

    fun parseConfigTree(config: MoulConfig, children: Iterable<ProcessedCategory>): Tree = Tree.tree().apply {
        val map = mutableMapOf<String?, Tree>()
        val usedIds = HashSet<String>()
        val wiring = VisibilityWiring()
        val mod = CompatLoader.findFirstMod()
        LOGGER.info("Loading for ${mod?.id ?: "unknown"}")
        this.id = mod?.id ?: config.toString()
        this.saveFunction = Runnable { config.saveNow() }
        this.noCache = true
        this.title = mod?.name?.takeIf { it.isNotBlank() } ?: config::class.java.simpleName.takeIf { it.isNotBlank() }
            ?: "MoulConfig"
        mod?.extractIconFile()?.let {
            this.addMetadata("icon_path", it)
        }

        children.forEach {
            val tree = parseCategory(config, it, this, usedIds, wiring) { parent -> map[parent] ?: this }
            map[it.identifier] = tree
            this.put(tree)
        }
        wiring.wire()
    }

    fun parseCategory(
        config: MoulConfig,
        category: ProcessedCategory,
        root: Tree,
        usedIds: MutableSet<String>,
        wiring: VisibilityWiring,
        parentResolver: (String?) -> Tree,
    ): Tree {
        val displayName = resolveDisplayName(category)
        val referenceParent = parentResolver(category.parentCategoryId)
        val categoryName = referenceParent.takeUnless { it === root }?.category ?: displayName

        val accordionMap = mutableMapOf<Int, Tree>()
        val accordionConditions = mutableMapOf<Int, List<() -> Boolean>>()

        category.options.forEach { option ->
            parseOption(config, option, categoryName, displayName, root, accordionMap, accordionConditions, usedIds, wiring)
        }

        return Tree.tree().apply {
            id = uniqueId(usedIds, idPart(category.identifier, "category"))
            this.category = categoryName
            this.title = displayName
            this.subcategory = displayName
        }
    }

    fun parseOption(
        config: MoulConfig,
        children: ProcessedOption,
        categoryName: String,
        subcategoryName: String,
        root: Tree,
        accordionMap: MutableMap<Int, Tree>,
        accordionConditions: MutableMap<Int, List<() -> Boolean>>,
        usedIds: MutableSet<String>,
        wiring: VisibilityWiring,
    ) {
        val inheritedConditions = if (children.accordionId >= 0) {
            accordionConditions[children.accordionId].orEmpty()
        } else {
            emptyList()
        }
        val editor = children.editor
        if (editor is GuiOptionEditorAccordion) {
            val builder = MoulPropertyBuilder(children)
            val accordionTree = Tree.tree()
            accordionTree.id = uniqueId(usedIds, idPart(builder.path ?: builder.name, "section"))
            accordionTree.title = builder.name?.takeIf { it.isNotBlank() } ?: "Section"
            accordionTree.category = categoryName
            accordionTree.subcategory = subcategoryName

            val parentTarget = if (children.accordionId >= 0) {
                accordionMap[children.accordionId] ?: root
            } else {
                root
            }
            parentTarget.put(accordionTree)
            accordionMap[editor.accordionId] = accordionTree
            // A Tree cannot carry display conditions, so a conditioned accordion passes it down to every option
            accordionConditions[editor.accordionId] =
                inheritedConditions + listOfNotNull(visibilityCondition(children, builder.backingField))
            return
        }

        val built = buildOptionProperty(config, children, categoryName, subcategoryName, usedIds, inheritedConditions, wiring) ?: return

        val parentTarget = if (children.accordionId >= 0) {
            accordionMap[children.accordionId] ?: root
        } else {
            root
        }
        parentTarget.put(built)
    }

    // one branch per option type of the mod's config library
    @Suppress("CyclomaticComplexMethod")
    private fun buildOptionProperty(
        config: MoulConfig,
        children: ProcessedOption,
        categoryName: String,
        subcategoryName: String,
        usedIds: MutableSet<String>,
        inheritedConditions: List<() -> Boolean> = emptyList(),
        wiring: VisibilityWiring? = null,
    ): Property<*>? {
        val property = MoulPropertyBuilder(children)

        // MoulConfig hands buttons over as runnable ids and colours as legacy strings
        @Suppress("DEPRECATION")
        val visualizer: Class<out Visualizer> = when (val editor = children.editor) {
            is GuiOptionEditorAccordion -> return null

            is GuiOptionEditorBoolean -> {
                val runnableId = property.backingField?.getAnnotation(ConfigEditorBoolean::class.java)?.runnableId ?: -1
                if (runnableId != -1) {
                    property.setter = { value ->
                        val old = children.get()
                        children.set(value)
                        if (old != value) config.executeRunnable(runnableId)
                    }
                }
                SwitchVisualizer::class.java
            }

            is GuiOptionEditorButton -> {
                if (property.backingField?.isAnnotationPresent(ConfigLink::class.java) == true) return null
                property.metadata["runnable"] = Runnable { editor.onClick() }
                resolveText(MoulPropertyBuilder.readMember(editor, "buttonText", "getButtonText"))
                    ?.takeIf { it.isNotBlank() }
                    ?.let { property.metadata["text"] = it }
                ButtonVisualizer::class.java
            }

            is GuiOptionEditorColour -> {
                fun toChroma(value: Any?): ChromaColour? = when (children.type) {
                    String::class.java -> (value as? String)?.let { ChromaColour.forLegacyString(it) }
                    ChromaColour::class.java -> value as? ChromaColour
                    else -> null
                }

                fun toPolyColor(value: Any?): PolyColor? {
                    val colour = toChroma(value) ?: return null
                    val rgb = Color.HSBtoRGB(colour.hue, colour.saturation, colour.brightness)
                    val millis = colour.timeForFullRotationInMillis
                    return PolyColor(
                        (colour.alpha shl 24) or (rgb and 0x00FFFFFF),
                        millis > 0,
                        if (millis > 0) (PolyColor.CHROMA_CYCLE_SECONDS * 1000 / millis).toFloat() else 1f,
                    )
                }

                property.getter = { toPolyColor(children.get()) ?: PolyColor() }
                property.defaultMapper = ::toPolyColor
                property.setter = setter@{
                    val (argb, millis) = when (it) {
                        is PolyColor -> it.rawArgb to (
                            if (!it.chroma) 0 else
                                (PolyColor.CHROMA_CYCLE_SECONDS * 1000 / it.chromaSpeed.coerceAtLeast(0.01f)).roundToInt().coerceIn(1000, 60000)
                            )

                        is Int -> it to (toChroma(children.get())?.timeForFullRotationInMillis ?: 0)

                        else -> return@setter
                    }
                    val awtColor = Color(argb, true)
                    val hsb = Color.RGBtoHSB(awtColor.red, awtColor.green, awtColor.blue, null)
                    val colour = ChromaColour(hsb[0], hsb[1], hsb[2], millis, awtColor.alpha)
                    when (children.type) {
                        String::class.java -> children.set(colour.toLegacyString())
                        ChromaColour::class.java -> children.set(colour)
                    }
                }
                ColorVisualizer::class.java
            }

            is MoulConfigGuiOptionEditorDropdownAccessor -> {
                fun indexOf(selectedObject: Any?): Int {
                    if (selectedObject == null) return -1

                    return if (editor.`oneconfig$useOrdinal`()) {
                        selectedObject as Int
                    } else if (editor.`oneconfig$constants`() != null) {
                        (selectedObject as Enum<*>).ordinal
                    } else {
                        editor.`oneconfig$values`().indexOf(selectedObject)
                    }
                }

                fun getIndex(): Int = indexOf(children.get())

                fun setIndex(index: Int) {
                    val constants = editor.`oneconfig$constants`()
                    if (constants != null) {
                        children.set(constants[index])
                    } else if (editor.`oneconfig$useOrdinal`()) {
                        children.set(index)
                    } else {
                        children.set(editor.`oneconfig$values`()[index])
                    }
                }

                property.getter = ::getIndex
                property.defaultMapper = { indexOf(it).takeIf { index -> index >= 0 } }
                property.setter = setter@{
                    val index = it as? Int ?: return@setter
                    setIndex(index)
                }

                property.metadata["options"] = editor.`oneconfig$values`()

                DropdownVisualizer::class.java
            }

            is GuiOptionEditorSliderAccessor -> {
                property.metadata["min"] = editor.`oneconfig$getMinValue`()
                property.metadata["max"] = editor.`oneconfig$getMaxValue`()
                property.metadata["step"] = editor.`oneconfig$getMinStep`()
                property.getter = { (children.get() as? Number)?.toFloat() ?: editor.`oneconfig$getMinValue`() }
                property.defaultMapper = { (it as? Number)?.toFloat() }
                property.setter = setter@{ value ->
                    val numberValue = value as? Number ?: return@setter
                    fun isAny(type: Type, numberType: KClass<out Number>): Boolean {
                        return numberType == type || numberType.java == type || numberType.javaObjectType == type || numberType.javaPrimitiveType == type
                    }

                    val type = children.type
                    when {
                        isAny(type, Int::class) -> children.set(numberValue.toInt())
                        isAny(type, Float::class) -> children.set(numberValue.toFloat())
                        isAny(type, Short::class) -> children.set(numberValue.toShort())
                        isAny(type, Long::class) -> children.set(numberValue.toLong())
                        isAny(type, Double::class) -> children.set(numberValue.toDouble())
                        else -> {}
                    }
                }

                SliderVisualizer::class.java
            }

            is GuiOptionEditorKeybind -> {
                // -1 (KeyboardConstants.none) = unbound
                // 0..9 = mouse buttons
                // anything else is a GLFW key code (see ModernKeybindHelper.getKeyName)
                // the action is a no-op because MoulConfig takes care of firing the keybind
                fun keybindOf(code: Int) = when {
                    code < 0 -> OneConfigKeybind(null, null, KeyModifiers.NONE, 0L) { true }
                    code <= 9 -> OneConfigKeybind(null, intArrayOf(code), KeyModifiers.NONE, 0L) { true }
                    else -> OneConfigKeybind(intArrayOf(code), null, KeyModifiers.NONE, 0L) { true }
                }

                property.getter = { keybindOf((children.get() as? Number)?.toInt() ?: KeyboardConstants.none) }
                property.defaultMapper = { value -> (value as? Number)?.toInt()?.let(::keybindOf) }
                property.setter = setter@{ value ->
                    val keybind = value as? OneConfigKeybind ?: return@setter
                    val code = keybind.keyCodes?.firstOrNull()
                        ?: keybind.mouseBtns?.firstOrNull()
                        ?: KeyboardConstants.none
                    children.set(code)
                }
                property.metadata["singleKey"] = true
                KeybindVisualizer::class.java
            }

            is GuiOptionEditorInfoText -> {
                resolveText(MoulPropertyBuilder.readMember(editor, "infoTitle", "getInfoTitle"))
                    ?.takeIf { it.isNotBlank() }
                    ?.let { title -> property.description = listOfNotNull(property.description?.takeIf { it.isNotBlank() }, title).joinToString("\n") }
                property.getter = { "" }
                property.setter = {}
                property.metadata[CompatSnapshots.NO_SNAPSHOT_META] = true
                InfoVisualizer::class.java
            }

            is GuiOptionEditorText -> TextVisualizer::class.java

            is GuiOptionEditorDraggableList -> {
                val labels = MoulPropertyBuilder.readMember(editor, "exampleText", "getExampleText") as? Map<*, *> ?: return null
                val keys: List<Any> = (MoulPropertyBuilder.readMember(editor, "enumConstants", "getEnumConstants") as? Array<*>)
                    ?.filterNotNull()
                    ?: labels.keys.filterIsInstance<Int>().sorted()
                fun nameOf(value: Any?): String? = (value as? Enum<*>)?.name ?: value?.toString()
                val byName = keys.associateBy { checkNotNull(nameOf(it)) }
                fun namesOf(value: Any?): Array<String> =
                    (value as? List<*>)?.mapNotNull(::nameOf)?.filter(byName::containsKey)?.toTypedArray() ?: emptyArray()

                property.getter = { namesOf(children.get()) }
                property.defaultMapper = ::namesOf
                property.setter = setter@{ value ->
                    val ordered = (value as? Array<*>)?.mapNotNullTo(ArrayList()) { (it as? String)?.let(byName::get) } ?: return@setter

                    // the option's value type is only known at runtime
                    @Suppress("UNCHECKED_CAST")
                    val current = children.get() as? MutableList<Any?>
                    if (current != null && runCatching {
                            current.clear()
                            current.addAll(ordered)
                        }.isSuccess
                    ) {
                        children.explicitNotifyChange()
                    } else {
                        children.set(ordered)
                    }
                }
                property.metadata["options"] = keys.map { checkNotNull(nameOf(it)) }.toTypedArray()
                property.metadata["optionLabels"] = keys.map { resolveText(labels[it]) ?: checkNotNull(nameOf(it)) }
                property.metadata["checkable"] = MoulPropertyBuilder.readMember(editor, "enableDeleting", "getEnableDeleting") == true
                DraggableListVisualizer::class.java
            }

            else -> {
                LOGGER.warn("Skipping ${children.path} - ${editor::class.java}")
                return null
            }
        }

        property.metadata["visualizer"] = visualizer
        val built = property.build(usedIds)
        built.category = categoryName
        built.subcategory = subcategoryName

        runCatching { children.searchTags.map { it.value } }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?.let { built.addMetadata("searchTags", it) }

        val conditions = inheritedConditions + listOfNotNull(visibilityCondition(children, property.backingField))
        if (conditions.isNotEmpty()) {
            conditions.forEach { condition ->
                built.addDisplayCondition {
                    if (condition()) Property.Display.SHOWN else Property.Display.HIDDEN
                }
            }
            wiring?.conditioned?.add(built)
        }
        wiring?.built?.add(built)
        return built
    }

    // Ensures conditioned properties get reevaluated whenever a config value changes
    class VisibilityWiring internal constructor() {
        internal val conditioned = mutableListOf<Property<*>>()
        internal val built = mutableListOf<Property<*>>()

        internal fun wire() {
            if (conditioned.isEmpty()) return
            val targets = conditioned.toList()
            built.forEach { property ->
                @Suppress("UNCHECKED_CAST") // the callback only triggers re-evaluation and never touches the value
                (property as Property<Any?>).addCallback { _ ->
                    targets.forEach(Property<*>::revaluateDisplay)
                    false
                }
            }
        }
    }

    private val visibilityMethods = ConcurrentHashMap<Class<*>, Optional<Method>>()

    // Support for SoftConfig's @ConfigVisibleIf annotation
    private fun visibilityCondition(option: ProcessedOption, field: Field?): (() -> Boolean)? {
        if (field == null || field.annotations.none { it.annotationClass.simpleName == "ConfigVisibleIf" }) return null
        val method = visibilityMethods.computeIfAbsent(option.javaClass) { cls ->
            Optional.ofNullable(runCatching { cls.getMethod("isVisible") }.getOrNull())
        }.orElse(null) ?: return null
        return { runCatching { method.invoke(option) as? Boolean }.getOrNull() ?: true }
    }

    @JvmStatic
    fun buildPropertiesForClass(
        processor: MoulConfigProcessor<*>,
        config: MoulConfig,
        declaringClass: Class<*>,
        category: String? = null,
        subcategory: String? = null,
    ): List<Property<*>> {
        val out = ArrayList<Property<*>>()
        val usedIds = HashSet<String>()
        val wiring = VisibilityWiring()
        runCatching {
            processor.allCategories.values.forEach { processed ->
                val catName = category ?: resolveDisplayName(processed)
                val subName = subcategory ?: catName
                processed.options.forEach { option ->
                    if (MoulPropertyBuilder(option).declaringClass != declaringClass) return@forEach
                    buildOptionProperty(config, option, catName, subName, usedIds, wiring = wiring)?.let(out::add)
                }
            }
        }.onFailure {
            LOGGER.error("Failed to build properties for ${declaringClass.name}: $it")
        }
        wiring.wire()
        return out
    }

    private fun resolveDisplayName(category: ProcessedCategory): String {
        val raw = runCatching {
            category::class.java.getMethod("getDisplayName").invoke(category)
        }.getOrNull()
        return resolveText(raw) ?: category.identifier
    }

    private fun resolveText(value: Any?): String? {
        if (value == null) return null
        if (value is String) return value
        val fromGetText = runCatching {
            value::class.java.getMethod("getText").invoke(value)
        }.getOrNull()
        return when (fromGetText) {
            null -> value.toString()
            is String -> fromGetText
            else -> fromGetText.toString()
        }
    }
}
//? }
