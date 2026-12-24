package org.polyfrost.oneconfig.internal.l10n

import dev.deftu.textualizer.minecraft.platform.MCLocalization
import java.util.concurrent.ConcurrentHashMap

object OneConfigTranslations {
    const val NAMESPACE = "oneconfig"
    private val localization = MCLocalization(NAMESPACE)
    private val valueNames = ConcurrentHashMap<String, List<String>>()

    @JvmStatic
    fun init() = Unit

    @JvmStatic
    fun has(key: String): Boolean = key in localization.keys

    @JvmStatic
    fun translate(key: String, vararg args: Any?): String? {
        if (!has(key)) return null
        if (args.isEmpty()) return localization.string(key)
        val names = valueNames.getOrPut(key) { localization.translation(key)?.names.orEmpty() }
        return localization.string(key, *Array(minOf(names.size, args.size)) { names[it] to args[it] })
    }

    @JvmStatic
    fun translateNamed(key: String, values: Map<String, *>): String? =
        if (localization.has(key)) localization.string(key, *values.toList().toTypedArray()) else null
}
