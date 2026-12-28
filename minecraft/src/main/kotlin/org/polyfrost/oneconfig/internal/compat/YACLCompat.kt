//? if yacl_compat {
package org.polyfrost.oneconfig.internal.compat

import java.awt.Color
import java.lang.reflect.Method
import java.util.IdentityHashMap
import java.util.function.BiConsumer
import java.util.function.BiFunction
import java.util.function.Consumer
import java.util.function.Supplier
import net.minecraft.client.Minecraft
import net.minecraft.world.item.Item
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.config.v1.dsl.category
import org.polyfrost.oneconfig.api.config.v1.dsl.noCache
import org.polyfrost.oneconfig.api.config.v1.dsl.saveFunction
import org.polyfrost.oneconfig.api.config.v1.dsl.subcategory
import org.polyfrost.oneconfig.api.event.v1.EventDelay
import org.polyfrost.oneconfig.api.event.v1.events.FramebufferRenderEvent
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.compat.CompatIds.componentKey
import org.polyfrost.oneconfig.internal.compat.CompatIds.idPart
import org.polyfrost.oneconfig.internal.compat.CompatIds.uniqueId
import org.polyfrost.oneconfig.internal.compat.toggle.ModGates

object YACLCompat {

    private val LOGGER = LogManager.getLogger("OneConfig/YACL-Compat")

    private const val FLAG_SETTLE_FRAMES = 20

    private const val MAX_STALE_PASSES = 5

    private val contexts = HashMap<String, Ctx>()

    /**
     * The option or placeholder category behind a property, which moves to its match on every newer screen.
     */
    private class Slot(var option: Any) {
        var property: Property<*>? = null
        var readLive: () -> Any? = { null }
        var resetPending: (Any) -> Boolean = { false }
    }

    private class Ctx(var yacl: Any, val modId: String?) {
        val usedIds = HashSet<String>()
        val properties = ArrayList<Property<*>>()
        val slots = HashMap<String, Slot>()
        val slotOf = IdentityHashMap<Any, Slot>()

        // edited on a YACL screen, where edits can still be canceled
        val unsaved = LinkedHashSet<Slot>()

        var save: Runnable? = null
        var fallbackScreen: Pair<Any?, Any>? = null

        var syncing = false
        var writing: Any? = null

        private val pendingFlags = LinkedHashSet<Any>()

        private var writeStamp = 0L
        private var drainScheduled = false

        fun revaluateDisplays() {
            for (property in properties) property.revaluateDisplay()
        }

        fun pendFlags(flags: Collection<Any>) {
            if (flags.isEmpty()) return
            synchronized(pendingFlags) { pendingFlags.addAll(flags) }
            scheduleDrain()
        }

        private fun scheduleDrain() {
            val client = Minecraft.getInstance()
            if (!client.isSameThread) {
                client.execute { scheduleDrain() }
                return
            }
            writeStamp++
            if (drainScheduled) return
            drainScheduled = true
            awaitSettle()
        }

        private fun awaitSettle() {
            val stamp = writeStamp
            EventDelay.of(
                FramebufferRenderEvent.End::class.java,
                FLAG_SETTLE_FRAMES,
                Runnable {
                    if (writeStamp != stamp) {
                        awaitSettle()
                    } else {
                        drainScheduled = false
                        runPendingFlags()
                    }
                }
            )
        }

        fun runPendingFlags() {
            if (synchronized(pendingFlags) { pendingFlags.isEmpty() }) return
            val client = Minecraft.getInstance()
            if (!client.isSameThread) {
                client.execute { runPendingFlags() }
                return
            }
            val flags = synchronized(pendingFlags) { pendingFlags.toList().also { pendingFlags.clear() } }
            for (flag in flags) {
                runCatching { (flag as Consumer<*>).let { consumeFlag(it, client) } }
                    .onFailure { LOGGER.warn("Failed to run YACL option flag", it) }
            }
        }

        // YACL keeps its flags untyped
        @Suppress("UNCHECKED_CAST")
        private fun consumeFlag(flag: Consumer<*>, client: Any) {
            (flag as Consumer<Any>).accept(client)
        }
    }

    @JvmStatic
    fun parseYACL(yaclInstance: Any) {
        runCatching {
            val mod = CompatLoader.findFirstMod()
            val key = mod?.let { "${it.id}|${screenKey(yaclInstance)}" }
            if (ConfigEntrypoints.skipExtraction(mod?.id, yaclInstance) { parseYACL(yaclInstance) }) return
            if (mod != null && mod.id in CompatLoader.nativeLoadedConfigs) {
                // Mods build new options for every screen, and edits made there only reach the ones on it.
                // A masked mod's new options hold the substitutes, so its properties keep the user's values.
                if (!ModGates.isMasked(mod.id)) contexts[key]?.let { retarget(yaclInstance, it) }
                return
            }
            LOGGER.info("Creating config wrapper for " + mod?.id)
            // the options were built from what the config held, which for a mod that is switched off is not
            // what the user chose, and they keep that copy rather than reading the config again
            val masked = ModGates.isMasked(mod?.id)
            CompatSnapshots.withLiveValues(mod?.id) {
                if (masked) forgetPendingValues(yaclInstance)
                val ctx = Ctx(yaclInstance, mod?.id)
                val tree = parseYACLInstance(yaclInstance, mod, ctx)
                if (tree != null) {
                    for (slot in ctx.slots.values) listenForExternalChanges(slot, ctx)
                    CompatSnapshots.register(tree)
                    CompatLoader.markFirstModAsSkip()
                    if (key != null) contexts[key] = ctx
                }
            }
        }.onFailure {
            LOGGER.warn("Failed to parse YACL config", it)
        }
    }

    private fun Any.call(name: String): Any? =
        javaClass.methods.firstOrNull { it.name == name && it.parameterCount == 0 }?.let {
            it.isAccessible = true
            runCatching { it.invoke(this) }.getOrNull()
        }

    // a mod can have several screens, whose options may share their ids
    private fun screenKey(yaclInstance: Any): String {
        fun label(component: Any?) = componentKey(component) ?: resolveComponent(component)
        val categories = (yaclInstance.call("categories") as? Collection<*>)?.map { label(it?.call("name")) }?.sortedBy { it.orEmpty() }
        return "${label(yaclInstance.call("title"))}|$categories"
    }

    private fun forgetPendingValues(yaclInstance: Any) {
        for (category in yaclInstance.call("categories") as? Collection<*> ?: return) {
            for (group in category?.call("groups") as? Collection<*> ?: continue) {
                // a list is a group that is an option itself
                group?.call("forgetPendingValue")
                for (option in group?.call("options") as? Collection<*> ?: continue) {
                    option?.call("forgetPendingValue")
                }
            }
        }
    }

    private fun retarget(yaclInstance: Any, ctx: Ctx) {
        val fresh = Ctx(yaclInstance, ctx.modId)
        parseYACLInstance(yaclInstance, null, fresh) ?: return
        ctx.yacl = yaclInstance
        ctx.fallbackScreen = null
        ctx.save = fresh.save
        for ((id, slot) in fresh.slots) {
            // the property's reflected methods only fit options of the class they were taken from
            val held = ctx.slots[id]?.takeIf { it.option.javaClass == slot.option.javaClass } ?: continue
            if (held.option === slot.option) continue
            held.option = slot.option
            ctx.unsaved -= held
            listenForExternalChanges(held, ctx)
        }
        ctx.revaluateDisplays()
    }

    private fun parseYACLInstance(yaclInstance: Any, mod: ModInfo?, ctx: Ctx): Tree? {
        val yaclClass = yaclInstance::class.java

        val categoriesMethod = yaclClass.methods.firstOrNull {
            it.name == "categories" && it.parameterCount == 0
        } ?: return null

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        val categories = categoriesMethod.invoke(yaclInstance) as? Collection<*> ?: return null
        if (categories.isEmpty()) return null

        val saveMethod = yaclClass.methods.firstOrNull {
            it.name == "saveFunction" && it.parameterCount == 0
        }
        ctx.save = saveMethod?.let {
            runCatching { it.invoke(yaclInstance) as? Runnable }.getOrNull()
        }

        val tree = Tree.tree()
        tree.id = mod?.id ?: yaclInstance::class.java.name
        tree.title = mod?.name?.takeIf { it.isNotBlank() } ?: "YACL Config"
        tree.noCache = true
        tree.saveFunction = Runnable {
            runCatching { ctx.save?.run() }.onFailure { LOGGER.warn("Failed to save YACL config", it) }
            ctx.runPendingFlags()
        }
        // YACL exposes no icon so fall back to the mod icon (same source Mod Menu uses)
        mod?.extractIconFile()?.let {
            tree.addMetadata("icon_path", it)
        }
        mod?.id?.let { id ->
            CompatLoader.originalScreenOpener(id)?.let { open ->
                tree.addMetadata(
                    CompatLoader.OPEN_ORIGINAL_SCREEN,
                    Runnable {
                        saveEdits(id)
                        open.run()
                    }
                )
            }
        }

        for (category in categories) {
            if (category == null) continue
            parseCategory(category, tree, ctx)
        }
        ctx.revaluateDisplays()

        return tree
    }

    // a new screen takes over saving, and may be built from what the mod saved last
    private fun saveEdits(modId: String) {
        val configs = ConfigManager.active()
        if (configs.exists(modId)) configs.save(modId)
    }

    private fun parseCategory(category: Any, root: Tree, ctx: Ctx) {
        val categoryClass = category::class.java

        val nameMethod = categoryClass.methods.firstOrNull { it.name == "name" && it.parameterCount == 0 }
        val nameComponent = nameMethod?.let { runCatching { it.invoke(category) }.getOrNull() }
        val categoryName = resolveComponent(nameComponent)?.nonBlankOrNull() ?: "General"
        val categoryPath = idPart(componentKey(nameComponent) ?: categoryName, "general")

        if (inheritsFrom(categoryClass, "PlaceholderCategory")) {
            parsePlaceholderCategory(category, categoryName, categoryPath, root, ctx)
            return
        }

        val groupsMethod = categoryClass.methods.firstOrNull {
            it.name == "groups" && it.parameterCount == 0
        }

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        val groups = groupsMethod?.invoke(category) as? Collection<*> ?: return

        for (group in groups) {
            if (group == null) continue
            parseGroup(group, categoryName, categoryPath, root, ctx)
        }
    }

    private fun parsePlaceholderCategory(
        category: Any,
        categoryName: String,
        categoryPath: String,
        root: Tree,
        ctx: Ctx,
    ) {
        if (category.call("screen") !is BiFunction<*, *, *>) return

        val tooltip = category::class.java.methods
            .firstOrNull { it.name == "tooltip" && it.parameterCount == 0 }
            ?.let { runCatching { resolveComponent(it.invoke(category)) }.getOrNull() }
            ?.nonBlankOrNull()

        val id = uniqueId(ctx.usedIds, "$categoryPath/open")
        val slot = Slot(category).also { ctx.slots[id] = it }
        val property = Properties.dummy(
            id = id,
            name = categoryName,
            description = tooltip,
        )
        property.addMetadata("visualizer", Visualizer.ButtonVisualizer::class.java)
        property.addMetadata("textKey", "Open")
        property.category = categoryName
        property.addMetadata("runnable", Runnable { openPlaceholderScreen(slot, ctx) })

        root.put(property)
    }

    // YACL keeps its screen factories untyped
    @Suppress("UNCHECKED_CAST")
    private fun openPlaceholderScreen(slot: Slot, ctx: Ctx) {
        runCatching {
            val client = Minecraft.getInstance()
            val parent = yaclScreen(ctx) ?: Platform.screen().current<Any>()
            val screenFactory = slot.option.call("screen") as BiFunction<Any?, Any?, Any?>
            val screen = screenFactory.apply(client, parent) ?: return@runCatching
            Platform.screen().display(screen)
        }.onFailure { LOGGER.warn("Failed to open YACL placeholder screen", it) }
    }

    /**
     * A screen that returns to the current one, built by the mod where possible since its buttons can keep the parent
     * they were built with. This moves the slots of [ctx] to the options of that screen.
     */
    private fun yaclScreen(ctx: Ctx): Any? {
        val screenClass = runCatching {
            Class.forName("dev.isxander.yacl3.gui.YACLScreen", false, ctx.yacl::class.java.classLoader)
        }.getOrNull() ?: return null
        val parent = Platform.screen().current<Any>()
        val modId = ctx.modId
        if (modId != null && !ModGates.isMasked(modId)) {
            saveEdits(modId)
            val previous = ctx.yacl
            val screen = CompatLoader.createOriginalScreen(modId, parent)
            if (ctx.yacl !== previous && screenClass.isInstance(screen)) return screen
            LOGGER.debug("The config screen of {} is not the one its buttons belong to", modId)
        }
        ctx.fallbackScreen?.let { (screenParent, screen) -> if (screenParent === parent) return screen }
        return runCatching { screenClass.constructors.firstOrNull { it.parameterCount == 2 }?.newInstance(ctx.yacl, parent) }
            .onFailure { LOGGER.warn("Failed to create a YACL screen", it) }
            .getOrNull()
            ?.also { ctx.fallbackScreen = parent to it }
    }

    private fun parseGroup(
        group: Any,
        categoryName: String,
        categoryPath: String,
        root: Tree,
        ctx: Ctx,
    ) {
        val groupClass = group::class.java

        val nameMethod = groupClass.methods.firstOrNull { it.name == "name" && it.parameterCount == 0 }
        val nameComponent = nameMethod?.let { runCatching { it.invoke(group) }.getOrNull() }
        val groupName = resolveComponent(nameComponent)?.nonBlankOrNull()
        val isRoot = groupClass.methods.firstOrNull {
            it.name == "isRoot" &&
                it.parameterCount == 0 &&
                (it.returnType == Boolean::class.java || it.returnType == Boolean::class.javaPrimitiveType)
        }?.let { runCatching { it.invoke(group) as? Boolean }.getOrNull() } ?: false
        val subcategoryName = if (isRoot) null else groupName

        if (isListOption(groupClass)) {
            // the group is the option itself so it keeps the category path rather than nesting under itself
            runCatching { parseOption(group, categoryName, null, categoryPath, root, ctx) }
                .onFailure { LOGGER.warn("Failed to parse YACL list option", it) }
            return
        }

        val groupPath = if (isRoot) {
            categoryPath
        } else {
            "$categoryPath/${idPart(componentKey(nameComponent) ?: groupName, "group")}"
        }

        val optionsMethod = groupClass.methods.firstOrNull {
            it.name == "options" && it.parameterCount == 0
        }

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        val options = optionsMethod?.invoke(group) as? Collection<*> ?: return
        if (options.isEmpty()) return

        for (option in options) {
            if (option == null) continue
            runCatching { parseOption(option, categoryName, subcategoryName, groupPath, root, ctx) }
                .onFailure { LOGGER.warn("Failed to parse YACL option", it) }
        }
    }

    // one branch per option type of the mod's config library
    @Suppress("CyclomaticComplexMethod", "LongMethod")
    private fun parseOption(
        option: Any,
        categoryName: String,
        subcategoryName: String?,
        groupPath: String,
        root: Tree,
        ctx: Ctx,
    ) {
        val usedIds = ctx.usedIds
        val optionClass = option::class.java
        val slot = Slot(option).also { ctx.slotOf[option] = it }

        val nameMethod = optionClass.methods.firstOrNull { it.name == "name" && it.parameterCount == 0 }
        val descMethod = optionClass.methods.firstOrNull { it.name == "description" && it.parameterCount == 0 }
        val nameComponent = nameMethod?.let { runCatching { it.invoke(option) }.getOrNull() }
        val name = resolveComponent(nameComponent)?.nonBlankOrNull() ?: return
        // ids are claimed only once a property is built so skipped options do not shift the suffixes
        val optionPath = "$groupPath/${idPart(componentKey(nameComponent) ?: name, "option")}"
        val desc = descMethod?.let {
            runCatching {
                val descResult = it.invoke(option)
                // description() returns OptionDescription which has text() -> Component
                val textMethod = descResult?.javaClass?.methods?.firstOrNull { m -> m.name == "text" && m.parameterCount == 0 }
                textMethod?.let { tm -> resolveComponent(tm.invoke(descResult)) }?.nonBlankOrNull()
            }.getOrNull()
        }

        // ButtonOption exposes no readable value (its binding throws) so handle it before the binding logic
        if (isButtonOption(optionClass)) {
            parseButtonOption(
                option,
                name,
                desc,
                uniqueId(usedIds, optionPath),
                categoryName,
                subcategoryName,
                root,
                ctx,
            )
            return
        }

        if (inheritsFrom(optionClass, "LabelOption")) {
            parseLabelOption(option, name, uniqueId(usedIds, optionPath), categoryName, subcategoryName, root)
            return
        }

        val bindingMethod = optionClass.methods.firstOrNull { it.name == "binding" && it.parameterCount == 0 }
        val binding = bindingMethod?.let { runCatching { it.invoke(option) }.getOrNull() }
        val defaultValue = binding?.let {
            it::class.java.methods
                .firstOrNull { m -> m.name == "defaultValue" && m.parameterCount == 0 }
                ?.apply { isAccessible = true }
                ?.let { m -> runCatching { m.invoke(binding) }.getOrNull() }
        }

        val pendingMethod = optionClass.methods
            .firstOrNull { it.name == "pendingValue" && it.parameterCount == 0 }?.apply { isAccessible = true }
        val requestSetMethod = optionClass.methods
            .firstOrNull { it.name == "requestSet" && it.parameterCount == 1 }?.apply { isAccessible = true }
        val applyValueMethod = optionClass.methods
            .firstOrNull { it.name == "applyValue" && it.parameterCount == 0 }?.apply { isAccessible = true }

        val getter: () -> Any?

        /** Writes the value and reports whether it changed which is what gates the flags */
        val baseSetter: (Any?) -> Boolean

        if (pendingMethod != null && requestSetMethod != null) {
            val liveMethod = binding?.javaClass?.methods
                ?.firstOrNull { it.name == "getValue" && it.parameterCount == 0 }?.apply { isAccessible = true }
            slot.readLive = {
                val live = if (bindingMethod == null || liveMethod == null) null
                else runCatching { liveMethod.invoke(bindingMethod.invoke(slot.option)) }.getOrNull()
                if (live is List<*>) live.toList() else live
            }
            slot.resetPending = { live ->
                (live != pendingMethod.invoke(slot.option)).also { if (it) requestSetMethod.invoke(slot.option, live) }
            }
            getter = {
                (if (ModGates.isMasked(ctx.modId)) null else slot.readLive()) ?: pendingMethod.invoke(slot.option)
            }
            baseSetter = { value ->
                requestSetMethod.invoke(slot.option, value)
                applyValueMethod?.let { it.invoke(slot.option) as? Boolean } ?: true
            }
        } else if (binding != null) {
            val bindingClass = binding::class.java
            val getValueMethod = bindingClass.methods.firstOrNull { it.name == "getValue" && it.parameterCount == 0 }?.apply { isAccessible = true } ?: return
            val setValueMethod = bindingClass.methods.firstOrNull { it.name == "setValue" && it.parameterCount == 1 }?.apply { isAccessible = true } ?: return
            getter = { getValueMethod.invoke(binding) }
            baseSetter = { value ->
                val before = runCatching { getValueMethod.invoke(binding) }.getOrNull()
                setValueMethod.invoke(binding, value)
                before != value
            }
        } else {
            return
        }

        val setter: (Any?) -> Unit = setter@{ value ->
            if (ctx.syncing) return@setter
            val target = slot.option
            writing(target, ctx) {
                val changed = runCatching { baseSetter(value) }
                    .onFailure { LOGGER.warn("Failed to write YACL option '$name'", it) }
                    .getOrDefault(false)
                if (changed) ctx.pendFlags(filterFlags(resolveFlags(target), target))
                ctx.revaluateDisplays()
            }
        }

        // value-less options expose a binding whose getValue() throws UnsupportedOperationException
        // (EmptyBinderImpl) so skip them instead of logging a warning
        val currentValue = runCatching { getter() }.getOrNull() ?: return

        if (currentValue is List<*>) {
            parseListOption(
                option,
                currentValue,
                name,
                desc,
                uniqueId(usedIds, optionPath),
                getter,
                setter,
                defaultValue,
                categoryName,
                subcategoryName,
                root,
                ctx,
            )
            return
        }

        if (currentValue !is Boolean && currentValue !is Enum<*>) {
            val cycling = resolveCyclingValues(option)
            if (cycling != null && cycling.size > 1) {
                parseCyclingOption(
                    option,
                    cycling,
                    name,
                    desc,
                    uniqueId(usedIds, optionPath),
                    getter,
                    setter,
                    defaultValue,
                    categoryName,
                    subcategoryName,
                    root,
                    ctx,
                )
                return
            }
        }

        if (currentValue is Item) {
            parseItemOption(
                option, name, desc, uniqueId(usedIds, optionPath), getter, setter, defaultValue,
                categoryName, subcategoryName, root, ctx,
            )
            return
        }

        if (currentValue is String) {
            val allowed = dropdownStringValues(resolveController(option))
            if (allowed != null && allowed.isNotEmpty()) {
                parseStringDropdown(
                    option,
                    allowed,
                    name,
                    desc,
                    uniqueId(usedIds, optionPath),
                    getter,
                    setter,
                    defaultValue,
                    categoryName,
                    subcategoryName,
                    root,
                    ctx,
                )
                return
            }
        }

        val numberField = currentValue is Number &&
            (isNumberFieldController(option) || sliderRange(resolveController(option)) == null)

        val visualizer: Class<out Visualizer> = when {
            currentValue is Boolean -> Visualizer.SwitchVisualizer::class.java

            numberField -> Visualizer.NumberVisualizer::class.java

            currentValue is Int || currentValue is Float || currentValue is Double || currentValue is Long ->
                Visualizer.SliderVisualizer::class.java

            currentValue is String -> Visualizer.TextVisualizer::class.java

            currentValue is Enum<*> -> Visualizer.DropdownVisualizer::class.java

            currentValue is Color -> Visualizer.ColorVisualizer::class.java

            else -> return
        }

        val property = Properties.functional(
            getter = { getter() },
            setter = { value -> setter(value) },
            id = uniqueId(usedIds, optionPath),
            name = name,
            description = desc,
        )

        property.addMetadata("visualizer", visualizer)
        defaultValue?.let { property.addMetadata("default", it) }
        property.category = categoryName
        property.subcategory = subcategoryName

        when {
            currentValue is Enum<*> -> {
                val constants = enumClassOf(currentValue)?.enumConstants?.toList() ?: emptyList()
                val values = resolveCyclingValues(option)
                    ?.takeIf { list -> list.isNotEmpty() && list.all { it is Enum<*> } }
                    ?: constants
                property.addMetadata("options", values.map { it.toString() })
                property.addMetadata("optionValues", values)
                resolveEnumLabels(option, values)?.let { property.addMetadata("optionLabels", it) }
            }

            numberField -> {
                val range = sliderRange(resolveController(option))
                val type = currentValue.javaClass
                property.addMetadata("min", boundedFloat(range?.first, type) ?: -Float.MAX_VALUE)
                property.addMetadata("max", boundedFloat(range?.second, type) ?: Float.MAX_VALUE)
            }

            currentValue is Number -> {
                val range = sliderRange(resolveController(option))
                property.addMetadata("min", range?.first ?: 0f)
                property.addMetadata("max", range?.second ?: 100f)
                range?.third?.let { property.addMetadata("step", it) }
            }

            currentValue is Color -> {
                if (resolveAllowAlpha(option) == false) property.addMetadata("noAlpha", true)
            }
        }

        registerProperty(property, option, ctx)
        root.put(property)
    }

    // reflection only hands out Object
    @Suppress("UNCHECKED_CAST")
    private fun parseListOption(
        option: Any,
        currentValue: List<*>,
        name: String,
        desc: String?,
        id: String,
        getter: () -> Any?,
        setter: (Any?) -> Unit,
        defaultValue: Any?,
        categoryName: String,
        subcategoryName: String?,
        root: Tree,
        ctx: Ctx,
    ) {
        val element = currentValue.firstOrNull { it != null }?.javaClass
            ?: initialEntryValue(option)?.javaClass
            ?: String::class.java

        resolveEnumEntryValues(option, currentValue, defaultValue)?.let { values ->
            parseEnumListOption(
                option, values, name, desc, id, getter, setter, defaultValue,
                categoryName, subcategoryName, root, ctx,
            )
            return
        }

        val numeric = Number::class.java.isAssignableFrom(element)
        val color = element == Color::class.java
        val item = Item::class.java.isAssignableFrom(element)

        val visualizer: Class<out Visualizer> = when {
            color -> Visualizer.ColorListVisualizer::class.java
            numeric -> Visualizer.NumberListVisualizer::class.java
            item -> Visualizer.ItemListVisualizer::class.java
            element == String::class.java -> Visualizer.TextListVisualizer::class.java
            else -> return // record entries have no OneConfig list equivalent
        }

        fun read(value: Any?): Any? = when {
            color -> (value as? Color)?.rgb ?: -1
            numeric -> value as? Number ?: 0
            item -> CompatItems.id(value)
            else -> value?.toString() ?: ""
        }

        fun write(value: Any?): Any? = when {
            color -> Color((value as? Number)?.toInt() ?: -1, true)
            numeric -> coerceNumber(value, element)
            item -> CompatItems.byId(value)
            else -> value?.toString() ?: ""
        }

        val property = Properties.functional(
            getter = {
                val list = runCatching { getter() as? List<*> }.getOrNull() ?: emptyList<Any?>()
                list.mapNotNullTo(ArrayList(), ::read)
            },
            setter = { value: List<Any?> -> setter(value.mapNotNullTo(ArrayList(), ::write)) },
            id = id,
            name = name,
            description = desc,
            type = List::class.java,
        )

        property.addMetadata("visualizer", visualizer)
        (defaultValue as? List<*>)?.let { property.addMetadata("default", it.mapNotNullTo(ArrayList(), ::read)) }
        maximumNumberOfEntries(option)?.let { property.addMetadata("maxEntries", it) }
        if (numeric) {
            val range = sliderRange(resolveEntryController(option))
            property.addMetadata("min", range?.first ?: -Float.MAX_VALUE)
            property.addMetadata("max", range?.second ?: Float.MAX_VALUE)
            range?.third?.let { property.addMetadata("step", it) }
        }
        if (element == String::class.java) {
            dropdownStringValues(resolveEntryController(option))?.takeIf { it.isNotEmpty() }
                ?.let { allowed -> property.addMetadata("regex", allowed.joinToString("|") { Regex.escape(it) }) }
        }
        property.category = categoryName
        property.subcategory = subcategoryName

        registerProperty(property, option, ctx)
        root.put(property)
    }

    private fun parseEnumListOption(
        option: Any,
        values: List<Any>,
        name: String,
        desc: String?,
        id: String,
        getter: () -> Any?,
        setter: (Any?) -> Unit,
        defaultValue: Any?,
        categoryName: String,
        subcategoryName: String?,
        root: Tree,
        ctx: Ctx,
    ) {
        val byName = values.associateBy { (it as Enum<*>).name }

        fun namesOf(value: Any?): Array<String> =
            (value as? List<*>)?.mapNotNull { (it as? Enum<*>)?.name }?.toTypedArray() ?: emptyArray()

        val property = Properties.functional(
            getter = { namesOf(runCatching { getter() }.getOrNull()) },
            setter = { selected: Array<String> ->
                setter(selected.mapNotNullTo(ArrayList()) { byName[it] })
            },
            id = id,
            name = name,
            description = desc,
            type = Array<String>::class.java,
        )

        property.addMetadata("visualizer", Visualizer.DraggableListVisualizer::class.java)
        property.addMetadata("options", values.map { (it as Enum<*>).name }.toTypedArray())
        property.addMetadata("checkable", true)
        property.addMetadata("optionLabels", values.map { it.toString() })
        (defaultValue as? List<*>)?.let { property.addMetadata("default", namesOf(it)) }
        property.category = categoryName
        property.subcategory = subcategoryName

        registerProperty(property, option, ctx)
        root.put(property)
    }

    private fun parseItemOption(
        option: Any,
        name: String,
        desc: String?,
        id: String,
        getter: () -> Any?,
        setter: (Any?) -> Unit,
        defaultValue: Any?,
        categoryName: String,
        subcategoryName: String?,
        root: Tree,
        ctx: Ctx,
    ) {
        val property = Properties.functional(
            getter = { ArrayList<Any?>(listOfNotNull(CompatItems.id(runCatching { getter() }.getOrNull()))) },
            setter = { value: List<Any?> -> value.firstOrNull()?.let(CompatItems::byId)?.let(setter) },
            id = id,
            name = name,
            description = desc,
            type = List::class.java,
        )

        property.addMetadata("visualizer", Visualizer.ItemListVisualizer::class.java)
        property.addMetadata("maxEntries", 1)
        CompatItems.id(defaultValue)?.let { property.addMetadata("default", arrayListOf(it)) }
        property.category = categoryName
        property.subcategory = subcategoryName

        registerProperty(property, option, ctx)
        root.put(property)
    }

    private fun parseCyclingOption(
        option: Any,
        values: List<Any?>,
        name: String,
        desc: String?,
        id: String,
        getter: () -> Any?,
        setter: (Any?) -> Unit,
        defaultValue: Any?,
        categoryName: String,
        subcategoryName: String?,
        root: Tree,
        ctx: Ctx,
    ) {
        val labels = resolveCyclingLabels(option, values)

        val property = Properties.functional(
            getter = { values.indexOf(runCatching { getter() }.getOrNull()).coerceAtLeast(0) },
            setter = { index: Int -> values.getOrNull(index)?.let { setter(it) } },
            id = id,
            name = name,
            description = desc,
            type = Int::class.javaObjectType,
        )

        property.addMetadata("visualizer", Visualizer.DropdownVisualizer::class.java)
        property.addMetadata("options", labels)
        defaultValue?.let { default ->
            values.indexOf(default).takeIf { it >= 0 }?.let { property.addMetadata("default", it) }
        }
        property.category = categoryName
        property.subcategory = subcategoryName

        registerProperty(property, option, ctx)
        root.put(property)
    }

    private fun parseStringDropdown(
        option: Any,
        values: List<String>,
        name: String,
        desc: String?,
        id: String,
        getter: () -> Any?,
        setter: (Any?) -> Unit,
        defaultValue: Any?,
        categoryName: String,
        subcategoryName: String?,
        root: Tree,
        ctx: Ctx,
    ) {
        val property = Properties.functional(
            getter = { runCatching { getter() as? String }.getOrNull() ?: "" },
            setter = { value: String -> setter(value) },
            id = id,
            name = name,
            description = desc,
            type = String::class.java,
        )

        property.addMetadata("visualizer", Visualizer.DropdownVisualizer::class.java)
        property.addMetadata("options", values)
        property.addMetadata("optionValues", values)
        (defaultValue as? String)?.let { property.addMetadata("default", it) }
        property.category = categoryName
        property.subcategory = subcategoryName

        registerProperty(property, option, ctx)
        root.put(property)
    }

    private fun parseLabelOption(
        option: Any,
        name: String,
        id: String,
        categoryName: String,
        subcategoryName: String?,
        root: Tree,
    ) {
        val label = option::class.java.methods
            .firstOrNull { it.name == "label" && it.parameterCount == 0 }
            ?.let { runCatching { resolveComponent(it.invoke(option)) }.getOrNull() }
            ?.nonBlankOrNull()
            ?: return

        val property = Properties.dummy(id = id, name = name, description = label)
        property.addMetadata("visualizer", Visualizer.InfoVisualizer::class.java)
        property.category = categoryName
        property.subcategory = subcategoryName

        root.put(property)
    }

    private fun listenForExternalChanges(slot: Slot, ctx: Ctx) {
        val property = slot.property ?: return
        val option = slot.option
        val addListener = option::class.java.methods.firstOrNull {
            it.name == "addListener" && it.parameterCount == 1 && it.parameterTypes[0] == BiConsumer::class.java
        }?.apply { isAccessible = true } ?: return
        val applyValue = option::class.java.methods
            .firstOrNull { it.name == "applyValue" && it.parameterCount == 0 }?.apply { isAccessible = true }
        val listener = BiConsumer<Any?, Any?> { _, _ ->
            if (slot.option !== option || ctx.syncing || ctx.writing === option || CompatSnapshots.isApplying()) return@BiConsumer
            if (ctx.writing != null && applyValue != null) {
                val changed = runCatching { applyValue.invoke(option) as? Boolean ?: true }
                    .onFailure { LOGGER.debug("Failed to apply YACL option '${property.id}'", it) }
                    .getOrDefault(false)
                if (changed) ctx.pendFlags(resolveFlags(option))
            }
            Platform.screen().runOnUiThread {
                if (isYaclScreenOpen() && option.call("changed") == true) {
                    ctx.unsaved += slot
                } else {
                    ctx.unsaved -= slot
                    syncProperty(slot, ctx)
                }
                ctx.revaluateDisplays()
            }
        }
        runCatching { addListener.invoke(option, listener) }
            .onFailure { LOGGER.debug("Failed to listen to YACL option '${property.id}'", it) }
    }

    private fun writing(option: Any, ctx: Ctx, action: () -> Unit) {
        val outer = ctx.writing
        if (outer == null) forgetStaleValues(ctx)
        ctx.writing = option
        try {
            action()
        } finally {
            ctx.writing = outer
        }
    }

    private fun forgetStaleValues(ctx: Ctx) {
        if (ModGates.isMasked(ctx.modId)) return
        ctx.syncing = true
        try {
            val live = ctx.slots.values.filter { it !in ctx.unsaved }.mapNotNull { slot -> slot.readLive()?.let { slot to it } }
            repeat(MAX_STALE_PASSES) {
                val forgotten = live.count { (slot, value) ->
                    runCatching { slot.resetPending(value) }
                        .onFailure { LOGGER.debug("Failed to refresh YACL option '${slot.property?.id}'", it) }
                        .getOrDefault(false)
                }
                if (forgotten == 0) return
            }
        } finally {
            ctx.syncing = false
        }
    }

    // the option's value type is only known at runtime
    @Suppress("UNCHECKED_CAST")
    private fun syncProperty(slot: Slot, ctx: Ctx) {
        val property = slot.property as? Property<Any?> ?: return
        ctx.syncing = true
        try {
            runCatching { property.setAsReferential(property.get()) }
                .onFailure { LOGGER.debug("Failed to refresh YACL option '${property.id}'", it) }
        } finally {
            ctx.syncing = false
        }
    }

    @JvmStatic
    fun syncSavedEdits(yaclInstance: Any) {
        val ctx = contexts.values.firstOrNull { it.yacl === yaclInstance } ?: return
        ctx.unsaved.forEach { syncProperty(it, ctx) }
        ctx.unsaved.clear()
    }

    // its popups, like the color picker, are screens of their own
    private fun isYaclScreenOpen(): Boolean =
        runCatching { Platform.screen().current<Any>() }.getOrNull()?.javaClass?.name?.startsWith("dev.isxander.yacl3.") == true

    private fun registerProperty(property: Property<*>, option: Any, ctx: Ctx) {
        ctx.properties.add(property)
        val slot = ctx.slotOf.getValue(option)
        slot.property = property
        property.id?.let { ctx.slots[it] = slot }
        val availableMethod = option::class.java.methods.firstOrNull { m ->
            m.name == "available" && m.parameterCount == 0 &&
                (m.returnType == Boolean::class.java || m.returnType == Boolean::class.javaPrimitiveType)
        } ?: return
        property.addDisplayCondition {
            val available = runCatching { availableMethod.invoke(slot.option) as? Boolean }.getOrNull() ?: true
            if (available) Property.Display.SHOWN else Property.Display.DISABLED
        }
    }

    private fun filterFlags(flags: Collection<Any>, option: Any): Collection<Any> {
        if (flags.isEmpty() || !CompatSnapshots.isApplying()) return flags
        val restart = gameRestartFlag(option::class.java.classLoader) ?: return flags
        return flags.filter { it !== restart }
    }

    private var gameRestartFlag: Any? = null
    private var gameRestartResolved = false

    private fun gameRestartFlag(loader: ClassLoader?): Any? {
        if (!gameRestartResolved) {
            gameRestartResolved = true
            gameRestartFlag = runCatching {
                Class.forName("dev.isxander.yacl3.api.OptionFlag", false, loader)
                    .getField("GAME_RESTART").get(null)
            }.onFailure { LOGGER.debug("Could not resolve YACL GAME_RESTART flag", it) }.getOrNull()
        }
        return gameRestartFlag
    }

    private fun resolveFlags(option: Any): Collection<Any> {
        val method = option::class.java.methods.firstOrNull { it.name == "flags" && it.parameterCount == 0 }
            ?: return emptyList()
        return runCatching { (method.invoke(option) as? Collection<*>)?.filterNotNull() }.getOrNull() ?: emptyList()
    }

    private fun isNumberFieldController(option: Any): Boolean {
        val controller = resolveController(option) ?: return false
        val cls = controller::class.java
        return inheritsFrom(cls, "ISliderController") && inheritsFrom(cls, "IStringController")
    }

    private fun boundedFloat(value: Float?, type: Class<*>): Float? {
        if (value == null) return null
        val limit = when (type) {
            Int::class.javaObjectType -> Int.MAX_VALUE.toFloat()
            Long::class.javaObjectType -> Long.MAX_VALUE.toFloat()
            Float::class.javaObjectType -> Float.MAX_VALUE
            else -> Double.MAX_VALUE.toFloat() // infinite so only a genuinely infinite bound matches
        }
        return if (value <= -limit || value >= limit) null else value
    }

    private fun dropdownStringValues(controller: Any?): List<String>? {
        if (controller == null) return null
        val cls = controller::class.java
        if (!inheritsFrom(cls, "DropdownStringController")) return null
        if (inheritsFrom(cls, "EnumDropdownController")) return null

        val allowAny = runCatching {
            cls.getField("allowAnyValue").getBoolean(controller)
        }.getOrDefault(false)
        if (allowAny) return null

        var target: Class<*>? = cls
        while (target != null && target != Any::class.java) {
            val field = target.declaredFields.firstOrNull {
                it.name == "allowedValues" && List::class.java.isAssignableFrom(it.type)
            }
            if (field != null) {
                return runCatching {
                    (field.apply { isAccessible = true }.get(controller) as? List<*>)?.mapNotNull { it as? String }
                }.getOrNull()
            }
            target = target.superclass
        }
        return null
    }

    private fun resolveAllowAlpha(option: Any): Boolean? {
        val controller = resolveController(option) ?: return null
        if (!inheritsFrom(controller::class.java, "ColorController")) return null
        val method = controller::class.java.methods.firstOrNull {
            it.name == "allowAlpha" && it.parameterCount == 0
        } ?: return null
        return runCatching { method.invoke(controller) as? Boolean }.getOrNull()
    }

    private fun resolveEnumEntryValues(option: Any, currentValue: List<*>, defaultValue: Any?): List<Any>? {
        val entryController = resolveEntryController(option)

        if (entryController != null) {
            cyclingValuesOf(entryController)
                ?.takeIf { list -> list.isNotEmpty() && list.all { it is Enum<*> } }
                ?.let { return it.filterNotNull() }
        }

        val sample = currentValue.firstOrNull { it != null } as? Enum<*>
            ?: (defaultValue as? List<*>)?.firstOrNull { it != null } as? Enum<*>
            ?: initialEntryValue(option) as? Enum<*>

        val enumClass = sample?.let { enumClassOf(it) }
            ?: entryController?.let { enumClassOfController(it) }
            ?: return null
        return enumClass.enumConstants?.toList()
    }

    private fun initialEntryValue(option: Any): Any? {
        var cls: Class<*>? = option::class.java
        while (cls != null && cls != Any::class.java) {
            val field = cls.declaredFields.firstOrNull {
                it.name == "initialValue" && Supplier::class.java.isAssignableFrom(it.type)
            }
            if (field != null) {
                return runCatching {
                    (field.apply { isAccessible = true }.get(option) as? Supplier<*>)?.get()
                }.getOrNull()
            }
            cls = cls.superclass
        }
        return null
    }

    private fun resolveEntryController(option: Any): Any? {
        val entries = option::class.java.methods
            .firstOrNull { it.name == "options" && it.parameterCount == 0 }
            ?.let { runCatching { it.invoke(option) as? Collection<*> }.getOrNull() }
        val entry = entries?.firstOrNull { it != null } ?: return null
        val controller = resolveController(entry) ?: return null
        if (!inheritsFrom(controller::class.java, "EntryController")) return controller
        return controller::class.java.methods
            .firstOrNull { it.name == "controller" && it.parameterCount == 0 }
            ?.let { runCatching { it.invoke(controller) }.getOrNull() }
            ?: controller
    }

    private fun enumClassOfController(controller: Any): Class<*>? {
        val option = controller::class.java.methods
            .firstOrNull { it.name == "option" && it.parameterCount == 0 }
            ?.let { runCatching { it.invoke(controller) }.getOrNull() } ?: return null
        val value = option::class.java.methods
            .firstOrNull { it.name == "pendingValue" && it.parameterCount == 0 }
            ?.let { runCatching { it.invoke(option) }.getOrNull() } as? Enum<*> ?: return null
        return enumClassOf(value)
    }

    private fun resolveCyclingValues(option: Any): List<Any?>? =
        resolveController(option)?.let { cyclingValuesOf(it) }

    private fun cyclingValuesOf(controller: Any): List<Any?>? {
        if (!inheritsFrom(controller::class.java, "ICyclingController")) return null

        var cls: Class<*>? = controller::class.java
        while (cls != null && cls != Any::class.java) {
            val field = cls.declaredFields.firstOrNull {
                it.name == "values" && Iterable::class.java.isAssignableFrom(it.type)
            } ?: cls.declaredFields.singleOrNull { Iterable::class.java.isAssignableFrom(it.type) }
            if (field != null) {
                val values = runCatching {
                    (field.apply { isAccessible = true }.get(controller) as? Iterable<*>)?.toList()
                }.getOrNull()
                if (values != null) return values
            }
            cls = cls.superclass
        }
        return null
    }

    private fun resolveCyclingLabels(option: Any, values: List<Any?>): List<String> {
        val controller = resolveController(option)
        val formatter = controller?.let { resolveValueFormatter(it) }
        return values.map { value ->
            val formatted = formatter?.let { (target, format) ->
                runCatching { resolveComponent(format.invoke(target, value)) }.getOrNull()
            }
            formatted?.nonBlankOrNull() ?: value?.toString()?.nonBlankOrNull() ?: "—"
        }
    }

    private fun inheritsFrom(cls: Class<*>?, simpleName: String): Boolean {
        if (cls == null || cls == Any::class.java) return false
        if (cls.simpleName == simpleName) return true
        if (cls.interfaces.any { inheritsFrom(it, simpleName) }) return true
        return inheritsFrom(cls.superclass, simpleName)
    }

    private fun isListOption(optionClass: Class<*>): Boolean {
        var cls: Class<*>? = optionClass
        while (cls != null && cls != Any::class.java) {
            if (cls.simpleName == "ListOption") return true
            if (cls.interfaces.any { isListOption(it) }) return true
            cls = cls.superclass
        }
        return false
    }

    private fun maximumNumberOfEntries(option: Any): Int? {
        val method = option::class.java.methods.firstOrNull {
            it.name == "maximumNumberOfEntries" && it.parameterCount == 0
        } ?: return null
        val max = runCatching { (method.invoke(option) as? Number)?.toInt() }.getOrNull() ?: return null
        return if (max <= 0 || max == Int.MAX_VALUE) 0 else max
    }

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

    private fun isButtonOption(optionClass: Class<*>): Boolean {
        var cls: Class<*>? = optionClass
        while (cls != null && cls != Any::class.java) {
            if (cls.simpleName == "ButtonOption") return true
            if (cls.interfaces.any { isButtonOption(it) }) return true
            cls = cls.superclass
        }
        return false
    }

    private fun parseButtonOption(
        option: Any,
        name: String,
        desc: String?,
        id: String,
        categoryName: String,
        subcategoryName: String?,
        root: Tree,
        ctx: Ctx,
    ) {
        val optionClass = option::class.java

        val label = optionClass.methods.firstOrNull { it.name == "text" && it.parameterCount == 0 }
            ?.let { runCatching { resolveComponent(it.invoke(option)) }.getOrNull() }
            ?.nonBlankOrNull() ?: name

        val property = Properties.dummy(
            id = id,
            name = name,
            description = desc,
        )
        property.addMetadata("visualizer", Visualizer.ButtonVisualizer::class.java)
        property.addMetadata("textKey", label)
        property.category = categoryName
        property.subcategory = subcategoryName

        if (buttonAction(option) != null) {
            val slot = ctx.slotOf.getValue(option)
            property.addMetadata(
                "runnable",
                Runnable {
                    runCatching {
                        val newScreen = yaclScreen(ctx)
                        val target = slot.option
                        val (action, acceptMethod) = buttonAction(target) ?: return@runCatching
                        val paramTypes = acceptMethod.parameterTypes
                        val screen = newScreen?.takeIf { paramTypes[0].isInstance(it) }
                        writing(target, ctx) {
                            if (paramTypes.size == 2) {
                                acceptMethod.invoke(action, screen, target.takeIf { paramTypes[1].isInstance(it) })
                            } else {
                                acceptMethod.invoke(action, screen)
                            }
                        }
                    }.onFailure { LOGGER.warn("Failed to run YACL button action", it) }
                }
            )
        }

        registerProperty(property, option, ctx)
        root.put(property)
    }

    private fun buttonAction(option: Any): Pair<Any, Method>? {
        val action = option.call("action") ?: return null
        val acceptMethod = action::class.java.methods.firstOrNull {
            it.name == "accept" && (it.parameterCount == 1 || it.parameterCount == 2)
        } ?: return null
        acceptMethod.isAccessible = true
        return action to acceptMethod
    }

    private fun resolveController(option: Any): Any? {
        val controllerMethod = option::class.java.methods.firstOrNull {
            it.name == "controller" && it.parameterCount == 0
        } ?: return null
        // some YACL versions wrap the controller in a Supplier
        var controller = runCatching { controllerMethod.invoke(option) }.getOrNull() ?: return null
        (controller as? Supplier<*>)?.let { controller = it.get() ?: return null }
        return controller
    }

    private fun resolveEnumLabels(option: Any, constants: List<Any?>): List<String>? {
        if (constants.isEmpty()) return null
        val controller = resolveController(option) ?: return null
        val (formatter, formatMethod) = resolveValueFormatter(controller) ?: return null
        return constants.map {
            runCatching { resolveComponent(formatMethod.invoke(formatter, it)) }
                .getOrNull()?.nonBlankOrNull() ?: it.toString()
        }
    }

    private fun enumClassOf(value: Enum<*>): Class<*>? {
        val cls = value.javaClass
        return if (cls.isEnum) cls else cls.superclass?.takeIf { it.isEnum }
    }

    private fun resolveValueFormatter(controller: Any): Pair<Any, Method>? {
        var cls: Class<*>? = controller::class.java
        while (cls != null && cls != Any::class.java) {
            val field = cls.declaredFields.firstOrNull { it.type.name.endsWith("ValueFormatter") }
            if (field != null) {
                val formatter = runCatching { field.apply { isAccessible = true }.get(controller) }.getOrNull()
                val format = formatter?.let {
                    field.type.methods.firstOrNull { m -> m.name == "format" && m.parameterCount == 1 }
                        ?.apply { isAccessible = true }
                }
                if (formatter != null && format != null) return formatter to format
            }
            cls = cls.superclass
        }
        return null
    }

    private fun sliderRange(controller: Any?): Triple<Float, Float, Float?>? {
        val c = controller ?: return null
        val min = invokeNumber(c, "min") ?: return null
        val max = invokeNumber(c, "max") ?: return null
        val step = invokeNumber(c, "interval") ?: invokeNumber(c, "step")
        return Triple(min, max, step)
    }

    private fun invokeNumber(target: Any, name: String): Float? {
        val method = target::class.java.methods.firstOrNull {
            it.name == name && it.parameterCount == 0
        } ?: return null
        return runCatching { (method.invoke(target) as? Number)?.toFloat() }.getOrNull()
    }

    private fun resolveComponent(value: Any?): String? {
        if (value == null) return null
        if (value is String) return value

        runCatching {
            val method = value::class.java.getMethod("getString")
            return method.invoke(value) as? String
        }

        runCatching {
            val method = value::class.java.getMethod("string")
            return method.invoke(value) as? String
        }

        return value.toString()
    }

    private fun String?.nonBlankOrNull(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}

//? }
