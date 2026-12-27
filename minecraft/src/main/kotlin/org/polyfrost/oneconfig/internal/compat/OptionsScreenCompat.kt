//? if modmenu_compat && > 1.8.9 {
package org.polyfrost.oneconfig.internal.compat

import java.lang.reflect.Modifier
import java.util.Collections
import java.util.IdentityHashMap
import java.util.function.Consumer
import kotlin.math.roundToInt
//? if < 26.1
//import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.Minecraft
import net.minecraft.client.OptionInstance
import net.minecraft.client.Options
//? if > 1.21.1
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.OptionsList
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.options.OptionsSubScreen
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.contents.TranslatableContents
import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.minecraft.render.GpuBackend
import org.polyfrost.compose.minecraft.render.gl.resyncTextureBindCache
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import org.polyfrost.oneconfig.api.config.v1.dsl.category
import org.polyfrost.oneconfig.api.config.v1.dsl.noCache
import org.polyfrost.oneconfig.api.config.v1.dsl.saveFunction
import org.polyfrost.oneconfig.api.config.v1.dsl.subcategory
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.ScreenOpenEvent
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.compat.CompatIds.idPart
import org.polyfrost.oneconfig.internal.compat.CompatIds.uniqueId
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen

object OptionsScreenCompat {
    private val LOGGER = LogManager.getLogger("OneConfig/OptionsScreen-Compat")

    private const val DEFAULT_CATEGORY = "General"

    //? if >= 26.1 {
    private val unsupportedOverrides = setOf("init", "addFooter", "onClose")
    //?} else {
    /*private val unsupportedOverrides = FabricLoader.getInstance().mappingResolver.let { resolver ->
        setOf(
            resolver.mapMethodName("intermediary", "net.minecraft.class_437", "method_25426", "()V"),
            resolver.mapMethodName("intermediary", "net.minecraft.class_4667", "method_31387", "()V"),
            resolver.mapMethodName("intermediary", "net.minecraft.class_437", "method_25419", "()V"),
        )
    }
    *///?}

    private class Page(val build: () -> Screen?, var screen: OptionsSubScreen) {
        val slots = LinkedHashMap<String, Slot>()
        var refreshing = false

        fun rebuild(modId: String): Screen? {
            var built: Screen? = null
            if (!GpuBackend.isVulkan) runCatching { resyncTextureBindCache() }
            CompatLoader.withForcedModId(modId) { built = build() }
            return built
        }
    }

    private class Slot(var option: OptionInstance<Any>) {
        var property: Property<Any>? = null
    }

    private class Entry(val id: String, val category: String, val option: OptionInstance<Any>)

    private class Control(
        val getter: () -> Any,
        val setter: (Any) -> Unit,
        val visualizer: Class<out Visualizer>,
        val metadata: Map<String, Any> = emptyMap(),
    )

    private val pages = LinkedHashMap<String, Page>()

    init {
        EventManager.register(ScreenOpenEvent::class.java, Consumer<ScreenOpenEvent> { event ->
            if (event.getScreen<Any?>() !is OneConfigUIScreen) return@Consumer
            pages.forEach { (modId, page) ->
                CompatLoader.queueScreenWarmup { CompatSnapshots.withLiveValues(modId) { refresh(modId, page) } }
            }
        })
    }

    @JvmStatic
    fun load(modId: String, screen: Screen?, build: () -> Screen?): Boolean {
        if (screen !is OptionsSubScreen || !ConfigRegistry.shouldShowModCardId(modId)) return false
        if (!runCatching { isSupported(screen.javaClass) }.getOrDefault(false)) return false
        val retry = Runnable { CompatLoader.queueScreenWarmup { load(modId, screen, build) } }
        if (CompatLoader.skipExtraction(modId, OptionsScreenCompat to modId, retry)) return false
        runCatching {
            CompatSnapshots.withLiveValues(modId) {
                val page = Page(build, screen)
                val tree = createTree(modId, page) ?: return@withLiveValues
                CompatSnapshots.register(tree)
                CompatLoader.nativeLoadedConfigs.add(modId)
                pages[modId] = page
            }
        }.onFailure { LOGGER.warn("Failed to read the options screen of {}", modId, it) }
        return modId in pages
    }

    private fun isSupported(screen: Class<*>): Boolean {
        if (screen.name.startsWith("net.minecraft.")) return false
        return generateSequence<Class<*>>(screen) { it.superclass }
            .takeWhile { it != OptionsSubScreen::class.java }
            .none { cls -> cls.declaredMethods.any { it.name in unsupportedOverrides } }
    }

    private fun createTree(modId: String, page: Page): Tree? {
        val tree = Tree.tree()
        tree.id = modId
        val mod = ModInfo.loadedMods.firstOrNull { it.id == modId }
        tree.title = mod?.name?.takeIf { it.isNotBlank() } ?: page.screen.title.string
        tree.noCache = true
        mod?.extractIconFile()?.let { tree.addMetadata("icon_path", it) }
        tree.addMetadata(CompatLoader.OPEN_ORIGINAL_SCREEN, Runnable {
            page.rebuild(modId)?.let { Platform.screen().display(it) }
        })
        tree.addMetadata(CompatSnapshots.REFRESH_METADATA, Runnable {
            if (Minecraft.getInstance().isSameThread) {
                runCatching { refresh(modId, page) }.onFailure { LOGGER.warn("Failed to refresh the options of {}", modId, it) }
            }
        })
        tree.saveFunction = Runnable {
            val screen = page.screen
            Platform.screen().runOnUiThread {
                runCatching { screen.removed() }.onFailure { LOGGER.warn("Failed to save the options of {}", modId, it) }
            }
        }

        for (entry in readEntries(page.screen)) {
            runCatching {
                val slot = Slot(entry.option)
                val property = createProperty(page, slot, entry) ?: return@runCatching
                slot.property = property
                page.slots[entry.id] = slot
                tree.put(property)
            }.onFailure { LOGGER.warn("Failed to read option {} of {}", entry.id, modId, it) }
        }
        return tree.takeIf { page.slots.isNotEmpty() }
    }

    private fun refresh(modId: String, page: Page) {
        if (page.refreshing) return
        val tree = ConfigManager.active().get(modId) ?: return
        if (tree.getMetadata<Boolean>(Backend.CUSTOM_SAVE_DIRTY_METADATA) == true) return
        val screen = page.rebuild(modId) as? OptionsSubScreen ?: return
        if (screen.javaClass != page.screen.javaClass) return
        val entries = readEntries(screen)
        page.screen = screen
        page.refreshing = true
        try {
            entries.forEach { entry -> page.slots[entry.id]?.let { retarget(it, entry.option) } }
        } finally {
            page.refreshing = false
        }
    }

    private fun retarget(slot: Slot, option: OptionInstance<Any>) {
        if (option.get().javaClass != slot.option.get().javaClass) return
        val property = slot.property ?: return
        val previous = property.get()
        slot.option = option
        val current = property.get() ?: return
        if (current != previous) CompatSnapshots.showLive(property, current)
    }

    @Suppress("UNCHECKED_CAST") // the options found on the screen are of mixed value types
    private fun readEntries(screen: OptionsSubScreen): List<Entry> {
        //? if = 1.21.1 {
        /*screen.minecraft = Minecraft.getInstance()
        screen.font = Minecraft.getInstance().font
        *///?}
        screen.addContents()
        val vanilla = vanillaOptions()
        val usedIds = HashSet<String>()
        val entries = ArrayList<Entry>()
        //? if > 1.21.1 {
        var category = DEFAULT_CATEGORY
        //?} else
        //val category = DEFAULT_CATEGORY
        for (row in screen.list?.children().orEmpty()) {
            //? if > 1.21.1 {
            if (row !is OptionsList.Entry) {
                (row.children().firstOrNull() as? AbstractWidget)?.message?.string
                    ?.takeIf { it.isNotBlank() }?.let { category = it }
                continue
            }
            val options = row.children.mapNotNull { it.optionInstance() }
            //?} else
            //val options = (row as? OptionsList.OptionEntry)?.options?.keys.orEmpty()
            for (option in options) {
                if (option in vanilla) continue
                val key = (option.caption.contents as? TranslatableContents)?.key ?: option.caption.string
                entries.add(Entry(uniqueId(usedIds, idPart(key, "option")), category, option as OptionInstance<Any>))
            }
        }
        return entries
    }

    private fun vanillaOptions(): Set<Any> {
        val found = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
        val options = Minecraft.getInstance().options
        for (field in Options::class.java.declaredFields) {
            if (Modifier.isStatic(field.modifiers)) continue
            val isOption = field.type == OptionInstance::class.java
            if (!isOption && !Map::class.java.isAssignableFrom(field.type)) continue
            field.isAccessible = true
            val value = field.get(options) ?: continue
            if (isOption) found.add(value) else (value as Map<*, *>).values.filterIsInstance<OptionInstance<*>>().forEach(found::add)
        }
        return found
    }

    private fun createProperty(page: Page, slot: Slot, entry: Entry): Property<Any>? {
        val control = createControl(slot) ?: return null
        val property = Properties.functional(
            getter = { control.getter() },
            setter = { value ->
                if (!page.refreshing) {
                    runCatching { control.setter(value) }.onFailure { LOGGER.warn("Failed to set {}", entry.id, it) }
                }
            },
            id = entry.id,
            name = entry.option.caption.string,
            description = runCatching { entry.option.tooltip.apply(entry.option.get())?.text() }.getOrNull(),
        )
        property.addMetadata("visualizer", control.visualizer)
        control.metadata.forEach { (key, value) -> property.addMetadata(key, value) }
        property.category = entry.category
        property.subcategory = entry.category
        return property
    }

    //? if >= 26.4 {
    private fun Tooltip.text(): String = messages.joinToString("\n") { it.string }
    //?} else
    //private fun Tooltip.text(): String = message.string

    private fun createControl(slot: Slot): Control? {
        val values = slot.option.values()
        return when {
            //? if > 1.21.1
            values is OptionInstance.SliderableEnum<Any> -> dropdown(slot, values.values()) { slot.option.set(it) }

            slot.option.get() is Number && values is OptionInstance.SliderableValueSet<Any> -> slider(slot, values)

            values is OptionInstance.CycleableValueSet<Any> ->
                if (isSwitch(slot.option)) {
                    Control(
                        getter = { slot.option.get() },
                        setter = { cycle(slot.option, it) },
                        visualizer = Visualizer.SwitchVisualizer::class.java,
                    )
                } else {
                    dropdown(slot, values.valueListSupplier().selectedList) { cycle(slot.option, it) }
                }

            else -> null
        }
    }

    private fun isSwitch(option: OptionInstance<Any>): Boolean =
        option.get() is Boolean && option.toString.apply(true) == CommonComponents.OPTION_ON

    private fun cycle(option: OptionInstance<Any>, value: Any) {
        //? if >= 26.4 {
        option.set(value)
        //?} else
        //(option.values() as? OptionInstance.CycleableValueSet<Any>)?.valueSetter()?.set(option, value)
    }

    private fun slider(slot: Slot, values: OptionInstance.SliderableValueSet<Any>): Control? {
        val min = (values.fromSliderValue(0.0) as Number).toDouble()
        val max = (values.fromSliderValue(1.0) as Number).toDouble()
        if (min >= max) return null
        val isInt = when (slot.option.get()) {
            is Int -> true
            is Double -> false
            else -> return null
        }
        return Control(
            getter = { slot.option.get() },
            setter = { value ->
                val number = (value as Number).toDouble().coerceIn(min, max)
                slot.option.set(if (isInt) number.roundToInt() else number)
            },
            visualizer = Visualizer.SliderVisualizer::class.java,
            metadata = mapOf("min" to min.toFloat(), "max" to max.toFloat(), "step" to if (isInt) 1f else 0f),
        )
    }

    private fun dropdown(slot: Slot, choices: List<Any>, set: (Any) -> Unit): Control? {
        val keys = choices.map(::choiceKey)
        if (keys.isEmpty() || keys.distinct().size != keys.size) return null
        return Control(
            getter = { choiceKey(slot.option.get()) },
            setter = { value -> choices.getOrNull(keys.indexOf(value))?.let(set) },
            visualizer = Visualizer.DropdownVisualizer::class.java,
            metadata = mapOf("options" to choices.map { slot.option.toString.apply(it).string }, "optionValues" to keys),
        )
    }

    private fun choiceKey(value: Any): String = (value as? Enum<*>)?.name ?: value.toString()
}
//? }
