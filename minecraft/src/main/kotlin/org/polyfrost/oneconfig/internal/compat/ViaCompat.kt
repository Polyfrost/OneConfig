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

/**
 * Builds OneConfig pages for ViaFabric and ViaFabricPlus, whose config screens are made of vanilla widgets that no
 * config library compat can read
 */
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

    // runs from requireTranslations, which waits for the entrypoints to be decided, so nothing needs retrying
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
        // the main class moves to a package per Minecraft version, while the config class it holds is shared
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
        ))
        tree.put(switch(
            uniqueId(usedIds, "hide_button"),
            translate("gui.hide_via_button.enable") ?: "Hide VIA button",
            null,
            { isHideButton.invoke(config) as Boolean },
            { saved(setHideButton, it) },
            category,
        ))

        val versions = specialsFirst(protocolVersions(config.javaClass.classLoader))
        val ids = versions.map(::protocolId).toMutableList()
        val labels = versions.map(::protocolName).toMutableList()
        val current = getVersion.invoke(config) as Int
        if (current !in ids) {
            ids.add(0, current)
            labels.add(0, current.toString())
        }
        tree.put(dropdown(
            uniqueId(usedIds, "protocol_version"),
            translate("gui.protocol_version_field.name") ?: "Protocol Version",
            labels,
            { ids.indexOf(getVersion.invoke(config) as Int).coerceAtLeast(0) },
            { index -> ids.getOrNull(index)?.let { saved(setVersion, it) } },
            category,
        ))
        return tree
    }

    private fun viaFabricPlusTree(): Tree? {
        val api = Class.forName(VFP_API).getMethod("api").invoke(null) ?: return null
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

        val tree = createTree(VIAFABRICPLUS)
        val usedIds = HashSet<String>()
        var added = false

        val firstCategory = groups.firstNotNullOfOrNull { group ->
            (group?.let { groupClass.getMethod("name").invoke(it) } as? Component)?.string
        } ?: "General"

        val getTarget = apiClass.getMethod("targetVersion")
        val setTarget = apiClass.getMethods().first {
            it.name == "setTargetVersion" && it.parameterCount == 1
        }
        val versions = specialsFirst(protocolVersions(loader))
        if (versions.isNotEmpty()) {
            val targetName = translate("base.viafabricplus.target_version", "")?.trimEnd(' ', ':')
            tree.put(dropdown(
                uniqueId(usedIds, "target_version"),
                targetName?.takeIf { it.isNotBlank() } ?: "Target version",
                versions.map(::protocolName),
                { versions.indexOf(getTarget.invoke(api)).coerceAtLeast(0) },
                { index -> versions.getOrNull(index)?.let { setTarget.invoke(api, it) } },
                firstCategory,
            ))
            added = true
        }

        for (group in groups) {
            if (group == null) continue
            val groupName = (groupClass.getMethod("name").invoke(group) as? Component) ?: continue
            val category = groupName.string
            // keys look like "general_settings.viafabricplus" for a group and "<group key>.<setting>" for its settings
            val groupKey = componentKey(groupName)
            val groupPath = idPart(groupKey?.substringBefore('.') ?: category, "general")
            val entries = groupClass.getMethod("settings").invoke(group) as? List<*> ?: continue
            for (setting in entries) {
                if (setting == null) continue
                runCatching {
                    val name = settingClass.getMethod("name").invoke(setting) as Component
                    val id = uniqueId(usedIds, "$groupPath/${idPart(componentKey(name)?.removePrefix("$groupKey.") ?: name.string, "option")}")
                    val property = when {
                        versionedClass.isInstance(setting) -> {
                            val range = versionedClass.getMethod("versionRange").invoke(setting)?.toString()
                            switch(
                                id, name.string, range,
                                { versionedClass.getMethod("value").invoke(setting) as Boolean },
                                { booleanClass.getMethod("setActive", Boolean::class.javaPrimitiveType).invoke(setting, it) },
                                category,
                            )
                        }
                        booleanClass.isInstance(setting) -> switch(
                            id, name.string, null,
                            { booleanClass.getMethod("isActive").invoke(setting) as Boolean },
                            { booleanClass.getMethod("setActive", Boolean::class.javaPrimitiveType).invoke(setting, it) },
                            category,
                        )
                        enumClass.isInstance(setting) -> {
                            val values = (enumClass.getMethod("values").invoke(setting) as Array<*>).toList()
                            val labels = values.map { value ->
                                (enumValueClass.getMethod("component").invoke(value) as? Component)?.string
                                    ?: value.toString()
                            }
                            val setValue = enumClass.getMethod("setValue", enumValueClass)
                            dropdown(
                                id, name.string, labels,
                                { values.indexOf(enumClass.getMethod("value").invoke(setting)).coerceAtLeast(0) },
                                { index -> values.getOrNull(index)?.let { setValue.invoke(setting, it) } },
                                category,
                            )
                        }
                        else -> null
                    }
                    if (property != null) {
                        tree.put(property)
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
    ): Property<Int> {
        val property = Properties.functional(
            { runCatching(getter).getOrDefault(0) },
            { value -> runCatching { setter(value) }.onFailure { LOGGER.warn("Failed to set {}", id, it) } },
            id,
            name,
            null,
            Int::class.javaObjectType,
        )
        property.addMetadata("visualizer", Visualizer.DropdownVisualizer::class.java)
        property.addMetadata("options", options)
        property.category = category
        property.subcategory = category
        return property
    }

    private fun protocolVersions(loader: ClassLoader): List<Any> = runCatching {
        Class.forName(PROTOCOL_VERSION, true, loader).getMethod("getReversedProtocols").invoke(null) as List<*>
    }.getOrNull()?.filterNotNull() ?: emptyList()

    // auto detect and the other special versions have negative ids and lead the list, as in ViaFabricPlus
    private fun specialsFirst(versions: List<Any>): List<Any> = versions.sortedBy { if (protocolId(it) < 0) 0 else 1 }

    private fun protocolId(version: Any): Int = version.javaClass.getMethod("getVersion").invoke(version) as Int

    private fun protocolName(version: Any): String = version.javaClass.getMethod("getName").invoke(version) as String

    private fun translate(key: String, vararg args: Any): String? {
        val translated = runCatching { Component.translatable(key, *args).string }.getOrNull() ?: return null
        return if (translated == key || translated.isBlank()) null else translated
    }
}
//? }
