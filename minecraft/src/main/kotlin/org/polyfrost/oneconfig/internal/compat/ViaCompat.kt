//? if fabric && > 1.8.9 {
package org.polyfrost.oneconfig.internal.compat

import java.lang.reflect.Method
import net.fabricmc.api.ModInitializer
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.network.chat.Component
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.config.v1.dsl.category
import org.polyfrost.oneconfig.api.config.v1.dsl.noCache
import org.polyfrost.oneconfig.api.config.v1.dsl.subcategory
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.internal.compat.CompatIds.componentKey
import org.polyfrost.oneconfig.internal.compat.CompatIds.idPart
import org.polyfrost.oneconfig.internal.compat.CompatIds.uniqueId

object ViaCompat {
    private val LOGGER = LogManager.getLogger("OneConfig/Via-Compat")

    private const val VIAFABRIC = "viafabric"
    private const val VIAFABRICPLUS = "viafabricplus"

    private const val PROTOCOL_VERSION = "com.viaversion.viaversion.api.protocol.version.ProtocolVersion"
    private const val VFP_API = "com.viaversion.viafabricplus.ViaFabricPlus"
    private const val VFP_BASE = "com.viaversion.viafabricplus.api.settings.base."

    @JvmStatic
    fun register() {
        if (CompatLoader.hasMod(VIAFABRIC)) {
            CompatLoader.requireTranslations(skip = true) { load(VIAFABRIC, ::viaFabricTree) }
        }
        if (CompatLoader.hasMod(VIAFABRICPLUS)) {
            CompatLoader.requireTranslations(skip = true) { load(VIAFABRICPLUS, ::viaFabricPlusTree) }
        }
    }

    private fun load(modId: String, build: () -> Tree?) {
        if (ConfigEntrypoints.provides(modId) || modId in CompatLoader.nativeLoadedConfigs) return
        runCatching {
            val tree = build() ?: return
            CompatSnapshots.register(tree)
            CompatLoader.nativeLoadedConfigs.add(modId)
        }.onFailure { LOGGER.warn("Failed to build the {} page", modId, it) }
    }

    private fun createTree(modId: String): Tree {
        val tree = Tree.tree()
        tree.id = modId
        val mod = ModInfo.loadedMods.firstOrNull { it.id == modId }
        tree.title = mod?.name?.takeIf { it.isNotBlank() } ?: modId
        tree.noCache = true
        mod?.extractIconFile()?.let { tree.addMetadata("icon_path", it) }
        CompatLoader.originalScreenOpener(modId)?.let { tree.addMetadata(CompatLoader.OPEN_ORIGINAL_SCREEN, it) }
        return tree
    }

    private fun viaFabricTree(): Tree? {
        val main = FabricLoader.getInstance().getEntrypointContainers("main", ModInitializer::class.java)
            .firstOrNull { it.provider.metadata.id.startsWith("$VIAFABRIC-") }
            ?.entrypoint?.javaClass ?: return null
        val config = main.getField("config").get(null) ?: return null
        val cls = config.javaClass
        val save = cls.getMethod("save")
        val isClientSide = cls.getMethod("isClientSideEnabled")
        val setClientSide = cls.getMethod("setClientSideEnabled", Boolean::class.javaPrimitiveType)
        val isHideButton = cls.getMethod("isHideButton")
        val setHideButton = cls.getMethod("setHideButton", Boolean::class.javaPrimitiveType)
        val getVersion = cls.getMethod("getClientSideVersion")
        val setVersion = cls.getMethod("setClientSideVersion", Int::class.javaPrimitiveType)

        val tree = createTree(VIAFABRIC)
        val category = translate("gui.viafabric_config.title") ?: "ViaFabric"
        val usedIds = HashSet<String>()

        fun saved(set: Method, value: Any) {
            set.invoke(config, value)
            save.invoke(config)
        }

        tree.put(switch(
            uniqueId(usedIds, "client_side"),
            translate("gui.client_side.enable") ?: "Enable client-side",
            translate("gui.enable_client_side.warning"),
            { isClientSide.invoke(config) as Boolean },
            { saved(setClientSide, it) },
            category,
            false,
        ))
        tree.put(switch(
            uniqueId(usedIds, "hide_button"),
            translate("gui.hide_via_button.enable") ?: "Hide VIA button",
            null,
            { isHideButton.invoke(config) as Boolean },
            { saved(setHideButton, it) },
            category,
            false,
        ))

        val versions = specialsFirst(protocolVersions(config.javaClass.classLoader))
        val ids = versions.map { protocolId(it).toString() }.toMutableList()
        val labels = versions.map(::protocolName).toMutableList()
        val current = (getVersion.invoke(config) as Int).toString()
        for (extra in listOf("-1", current)) {
            if (extra in ids) continue
            ids.add(0, extra)
            labels.add(0, extra)
        }
        tree.put(valueDropdown(
            uniqueId(usedIds, "protocol_version"),
            translate("gui.protocol_version_field.name") ?: "Protocol Version",
            labels,
            ids,
            { (getVersion.invoke(config) as Int).toString() },
            { value -> value.toIntOrNull()?.let { saved(setVersion, it) } },
            category,
            "-1",
        ))
        return tree
    }

    private fun viaFabricPlusTree(): Tree? {
        val main = runCatching { Class.forName(VFP_API) }.getOrNull()
        return when {
            main == null -> legacyViaFabricPlusTree()
            main.methods.any { it.name == "api" } -> modernViaFabricPlusTree(main)
            else -> implViaFabricPlusTree(main)
        }
    }

    private fun modernViaFabricPlusTree(main: Class<*>): Tree? {
        val api = main.getMethod("api").invoke(null) ?: return null
        val loader = api.javaClass.classLoader
        val apiClass = Class.forName("com.viaversion.viafabricplus.api.ViaFabricPlusAPI", false, loader)
        val settings = apiClass.getMethod("settings").invoke(api) ?: return null
        val groups = Class.forName("com.viaversion.viafabricplus.api.settings.Settings", false, loader)
            .getMethod("groups").invoke(settings) as? List<*> ?: return null

        val groupClass = Class.forName(VFP_BASE + "SettingGroup", false, loader)
        val settingClass = Class.forName(VFP_BASE + "Setting", false, loader)
        val booleanClass = Class.forName(VFP_BASE + "BooleanSetting", false, loader)
        val versionedClass = Class.forName(VFP_BASE + "VersionedBooleanSetting", false, loader)
        val enumClass = Class.forName(VFP_BASE + "EnumSetting", false, loader)
        val enumValueClass = Class.forName(VFP_BASE + "EnumSetting\$EnumValue", false, loader)

        return buildViaFabricPlusTree(
            groups,
            groupClass.getMethod("name"), groupClass.getMethod("settings"), settingClass.getMethod("name"),
        ) { setting, id, name, category ->
            when {
                versionedClass.isInstance(setting) -> switch(
                    id, name, versionedClass.getMethod("versionRange").invoke(setting)?.toString(),
                    { versionedClass.getMethod("value").invoke(setting) as Boolean },
                    { booleanClass.getMethod("setActive", Boolean::class.javaPrimitiveType).invoke(setting, it) },
                    category,
                    booleanClass.getMethod("defaultValue").invoke(setting) as? Boolean,
                )
                booleanClass.isInstance(setting) -> switch(
                    id, name, null,
                    { booleanClass.getMethod("isActive").invoke(setting) as Boolean },
                    { booleanClass.getMethod("setActive", Boolean::class.javaPrimitiveType).invoke(setting, it) },
                    category,
                    booleanClass.getMethod("defaultValue").invoke(setting) as? Boolean,
                )
                enumClass.isInstance(setting) -> {
                    val values = (enumClass.getMethod("values").invoke(setting) as Array<*>).toList()
                    val labels = values.map { value ->
                        (enumValueClass.getMethod("component").invoke(value) as? Component)?.string ?: value.toString()
                    }
                    val setValue = enumClass.getMethod("setValue", enumValueClass)
                    dropdown(
                        id, name, labels,
                        { values.indexOf(enumClass.getMethod("value").invoke(setting)).coerceAtLeast(0) },
                        { index -> values.getOrNull(index)?.let { setValue.invoke(setting, it) } },
                        category,
                        default = values.indexOf(enumClass.getMethod("defaultValue").invoke(setting)).takeIf { it >= 0 },
                    )
                }
                else -> null
            }
        }
    }

    private fun implViaFabricPlusTree(main: Class<*>): Tree? {
        val impl = main.getMethod("getImpl").invoke(null) ?: return null
        val loader = impl.javaClass.classLoader
        val base = Class.forName("com.viaversion.viafabricplus.api.ViaFabricPlusBase", false, loader)
        return legacySettingsTree(
            base.getMethod("getSettingGroups").invoke(impl) as? List<*> ?: return null, loader,
            "com.viaversion.viafabricplus.api.settings.", "com.viaversion.viafabricplus.api.settings.type.",
        )
    }

    private fun legacyViaFabricPlusTree(): Tree? {
        val main = Class.forName("de.florianmichael.viafabricplus.ViaFabricPlus")
        val loader = main.classLoader
        val manager = main.getMethod("getSettingsManager").invoke(main.getMethod("global").invoke(null)) ?: return null
        val settingsPackage = "de.florianmichael.viafabricplus.settings.base."
        return legacySettingsTree(
            manager.javaClass.getMethod("getGroups").invoke(manager) as? List<*> ?: return null, loader,
            settingsPackage, settingsPackage,
        )
    }

    private fun legacySettingsTree(
        groups: List<*>,
        loader: ClassLoader,
        settingsPackage: String,
        typePackage: String,
    ): Tree? {
        val groupClass = Class.forName(settingsPackage + "SettingGroup", false, loader)
        val settingClass = Class.forName(settingsPackage + "AbstractSetting", false, loader)
        val booleanClass = Class.forName(typePackage + "BooleanSetting", false, loader)
        val versionedClass = Class.forName(typePackage + "VersionedBooleanSetting", false, loader)
        val modeClass = Class.forName(typePackage + "ModeSetting", false, loader)
        val getValue = settingClass.methods.firstOrNull { it.name == "getCurrentValue" } ?: settingClass.getMethod("getValue")
        val setValue = settingClass.getMethod("setValue", Any::class.java)
        val getDefault = settingClass.methods.firstOrNull { it.name == "getDefaultValue" }
        fun defaultOf(setting: Any) = runCatching { getDefault?.invoke(setting) }.getOrNull()
        val toggleLabels = listOf("on" to "On", "off" to "Off", "auto" to "Auto").map { (key, fallback) ->
            translate("base.viafabricplus.$key") ?: fallback
        }

        return buildViaFabricPlusTree(
            groups,
            groupClass.getMethod("getName"), groupClass.getMethod("getSettings"), settingClass.getMethod("getName"),
        ) { setting, id, name, category ->
            when {
                versionedClass.isInstance(setting) -> dropdown(
                    id, name, toggleLabels,
                    { getValue.invoke(setting) as Int },
                    { setValue.invoke(setting, it) },
                    category,
                    versionedClass.getMethod("getProtocolRange").invoke(setting)?.toString(),
                    defaultOf(setting) as? Int,
                )
                booleanClass.isInstance(setting) -> switch(
                    id, name, null,
                    { getValue.invoke(setting) as Boolean },
                    { setValue.invoke(setting, it) },
                    category,
                    defaultOf(setting) as? Boolean,
                )
                modeClass.isInstance(setting) -> {
                    val options = (modeClass.getMethod("getOptions").invoke(setting) as Array<*>).toList()
                    dropdown(
                        id, name,
                        options.map { (it as Component).string },
                        { modeClass.getMethod("getIndex").invoke(setting) as Int },
                        { modeClass.getMethod("setValue", Int::class.javaPrimitiveType).invoke(setting, it) },
                        category,
                        default = options.indexOf(defaultOf(setting)).takeIf { it >= 0 },
                    )
                }
                else -> null
            }
        }
    }

    private fun buildViaFabricPlusTree(
        groups: List<*>,
        groupName: Method,
        groupSettings: Method,
        settingName: Method,
        property: (setting: Any, id: String, name: String, category: String) -> Property<*>?,
    ): Tree? {
        val tree = createTree(VIAFABRICPLUS)
        val usedIds = HashSet<String>()
        var added = false

        for (group in groups) {
            if (group == null) continue
            val name = (groupName.invoke(group) as? Component) ?: continue
            val category = name.string
            val groupKey = componentKey(name)
            val groupPath = idPart(groupKey?.substringBefore('.') ?: category, "general")
            val entries = groupSettings.invoke(group) as? List<*> ?: continue
            for (setting in entries) {
                if (setting == null) continue
                runCatching {
                    val settingLabel = settingName.invoke(setting) as Component
                    val id = uniqueId(usedIds, "$groupPath/${idPart(componentKey(settingLabel)?.removePrefix("$groupKey.") ?: settingLabel.string, "option")}")
                    property(setting, id, settingLabel.string, category)?.let {
                        tree.put(it)
                        added = true
                    }
                }.onFailure { LOGGER.warn("Failed to read a ViaFabricPlus setting", it) }
            }
        }
        return if (added) tree else null
    }

    private fun switch(
        id: String,
        name: String,
        description: String?,
        getter: () -> Boolean,
        setter: (Boolean) -> Unit,
        category: String,
        default: Boolean? = null,
    ): Property<Boolean> {
        val property = Properties.functional(
            { getter() },
            { value -> runCatching { setter(value) }.onFailure { LOGGER.warn("Failed to set {}", id, it) } },
            id,
            name,
            description,
            Boolean::class.javaObjectType,
        )
        property.addMetadata("visualizer", Visualizer.SwitchVisualizer::class.java)
        default?.let { property.addMetadata("default", it) }
        property.category = category
        property.subcategory = category
        return property
    }

    private fun dropdown(
        id: String,
        name: String,
        options: List<String>,
        getter: () -> Int,
        setter: (Int) -> Unit,
        category: String,
        description: String? = null,
        default: Int? = null,
    ): Property<Int> {
        val property = Properties.functional(
            { runCatching(getter).getOrDefault(0) },
            { value -> runCatching { setter(value) }.onFailure { LOGGER.warn("Failed to set {}", id, it) } },
            id,
            name,
            description,
            Int::class.javaObjectType,
        )
        property.addMetadata("visualizer", Visualizer.DropdownVisualizer::class.java)
        property.addMetadata("options", options)
        default?.let { property.addMetadata("default", it) }
        property.category = category
        property.subcategory = category
        return property
    }

    private fun valueDropdown(
        id: String,
        name: String,
        labels: List<String>,
        values: List<String>,
        getter: () -> String,
        setter: (String) -> Unit,
        category: String,
        default: String? = null,
    ): Property<String> {
        val property = Properties.functional(
            { runCatching(getter).getOrDefault(values.first()) },
            { value -> runCatching { setter(value) }.onFailure { LOGGER.warn("Failed to set {}", id, it) } },
            id,
            name,
            null,
            String::class.java,
        )
        property.addMetadata("visualizer", Visualizer.DropdownVisualizer::class.java)
        property.addMetadata("options", labels)
        property.addMetadata("optionValues", values)
        default?.let { property.addMetadata("default", it) }
        property.category = category
        property.subcategory = category
        return property
    }

    private fun protocolVersions(loader: ClassLoader): List<Any> = runCatching {
        val cls = Class.forName(PROTOCOL_VERSION, true, loader)
        runCatching { cls.getMethod("getReversedProtocols").invoke(null) as List<*> }
            .getOrElse { (cls.getMethod("getProtocols").invoke(null) as List<*>).asReversed() }
    }.getOrNull()?.filterNotNull() ?: emptyList()

    private fun specialsFirst(versions: List<Any>): List<Any> = versions.sortedBy { if (protocolId(it) < 0) 0 else 1 }

    private fun protocolId(version: Any): Int = protocolCall(version, "getVersion") as Int

    private fun protocolName(version: Any): String = protocolCall(version, "getName") as String

    private fun protocolCall(version: Any, method: String): Any? =
        Class.forName(PROTOCOL_VERSION, false, version.javaClass.classLoader).getMethod(method).invoke(version)

    private fun translate(key: String, vararg args: Any): String? {
        val translated = runCatching { Component.translatable(key, *args).string }.getOrNull() ?: return null
        return if (translated == key || translated.isBlank()) null else translated
    }
}
//? }
