package org.polyfrost.oneconfig.internal.compat

import dev.moon.hotwire.config.ProfileStore
import dev.moon.hotwire.engine.EngineApi
import net.fabricmc.loader.api.FabricLoader
import org.apache.logging.log4j.LogManager
import java.util.concurrent.atomic.AtomicBoolean

private val LOGGER = LogManager.getLogger("OneConfig/Hotwire")

private val told = AtomicBoolean()

/**
 * What [read] gets from Hotwire's own classes, or [fallback] when this Hotwire doesn't have them as OneConfig knows
 * them, which is logged once
 */
internal fun <T> askHotwireInternals(fallback: T, read: HotwireInternals.() -> T): T = try {
    HotwireInternals.read()
} catch (e: LinkageError) {
    fallback.also { tell(e) }
} catch (e: RuntimeException) {
    fallback.also { tell(e) }
}

private fun tell(cause: Throwable) {
    if (told.compareAndSet(false, true)) LOGGER.warn("This Hotwire's own classes aren't the ones OneConfig knows, so its page goes by Hotwire's API alone", cause)
}

/**
 * What only Hotwire's own classes tell, as its API has no answer yet
 *
 * A Hotwire update can change those classes at any time. So nothing else names them, and this is only used through
 * [askHotwireInternals], where one that is gone can't keep any other class from loading.
 */
internal object HotwireInternals {
    /** Whether the player made Hotwire's first choices, or null while it hasn't started */
    fun choicesMade(): Boolean? = EngineApi.findEngine()?.settings?.isChoicesMade

    /** The profile Hotwire switched to last, where the API can also give another one with the same mods */
    fun loadedProfile(): String? = ProfileStore(FabricLoader.getInstance().configDir.resolve("hotwire/profiles.txt")).current

    /** The settings Hotwire greys out, which the API lists and takes choices for like any other */
    fun greyedOutSettings(): Set<String> =
        EngineApi.findEngine()?.settingsSections.orEmpty().flatMap { it.options() }.filterNot { it.enabled() }.mapTo(HashSet()) { it.id() }
}
