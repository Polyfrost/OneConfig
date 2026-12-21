package org.polyfrost.oneconfig.internal.compat

//? if modmenu_compat {
import com.terraformersmc.modmenu.api.ConfigScreenFactory
import com.terraformersmc.modmenu.api.ModMenuApi
import net.minecraft.client.gui.screens.Screen
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen

internal object ModMenuEntrypoint : ModMenuApi {

    override fun getModConfigScreenFactory(): ConfigScreenFactory<*> {
        return try {
            ConfigScreenFactory { OneConfigUIScreen.open() }
        } catch (e: LinkageError) {
            reportUnlinkable(e)
            ConfigScreenFactory<Screen> { null }
        }
    }

    override fun getProvidedConfigScreenFactories(): Map<String, ConfigScreenFactory<*>> {
        return try {
            val manager = ConfigManager.active()
            val version = manager.treesVersion()
            val cached = cachedFactories
            if (cached != null && manager === cachedManager && version == cachedVersion) return cached
            manager.trees()
                .filter { it.id != null }
                .associate { it.id to ConfigScreenFactory { _ -> OneConfigUIScreen(initialTree = it) } }
                .also {
                    cachedFactories = it
                    cachedManager = manager
                    cachedVersion = version
                }
        } catch (e: LinkageError) {
            reportUnlinkable(e)
            emptyMap()
        }
    }

    private var cachedManager: ConfigManager? = null
    private var cachedVersion = 0
    private var cachedFactories: Map<String, ConfigScreenFactory<*>>? = null

    private fun reportUnlinkable(e: LinkageError) {
        LOGGER.error(
            "OneConfig's screen class could not be linked, so its ModMenu entries are unavailable. " +
                "This is usually another mod's mixin failing to apply to OneConfigUIScreen - check the " +
                "log above for the Mixin error naming the responsible mod.",
            e,
        )
    }

    private val LOGGER = LogManager.getLogger("OneConfig/ModMenu")

    internal const val MOD_ID = "oneconfig"

}
//? }
