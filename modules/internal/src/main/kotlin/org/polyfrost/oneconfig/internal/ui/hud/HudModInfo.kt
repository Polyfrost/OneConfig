package org.polyfrost.oneconfig.internal.ui.hud

import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.HudPreset
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.internal.ui.api.ConfigData
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.components.asRenderText

internal fun configForHud(configId: String): ConfigData? {
    ConfigRegistry.findById(configId)?.let { return it }
    ConfigRegistry.findById("$configId.json")?.let { return it }
    val modId = configId.removeSuffix(".json").substringBefore('/')
    val configs = ConfigRegistry.configs.toList()
    return configs.firstOrNull { it.id.removeSuffix(".json") == modId }
        ?: configs.singleOrNull { it.id.substringBefore('/') == configId }
}

internal fun modNameFor(configId: String): String? {
    val modId = configId.removeSuffix(".json").substringBefore('/')
    ModInfo.loadedMods.firstOrNull { it.id == modId }?.name?.let { return it }
    return configForHud(configId)?.title?.asRenderText()
}

internal val HudPreset.libraryConfigId: String?
    get() = configId ?: members.firstNotNullOfOrNull { HudManager.getProvider(it)?.configId }
