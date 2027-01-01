package org.polyfrost.oneconfig.api.ui.v1.keybind

import org.polyfrost.oneconfig.api.platform.v1.Platform

internal class ShortcutLayout(private val printed: Map<Int, Int>) {
    private val keys: Map<Int, Int>
    private val codes: Map<Int, Int>

    init {
        val unplacedCodes = (printed.values.toSet() - printed.keys).sorted()
        val unnamedKeys = (printed.keys - printed.values.toSet()).sorted()
        keys = printed + unplacedCodes.zip(unnamedKeys)
        codes = keys.entries.associate { (code, key) -> key to code }
    }

    fun keyOf(code: Int): Int = keys[code] ?: code

    fun codeOf(key: Int): Int = codes[key] ?: key

    companion object {
        @Volatile
        var current: ShortcutLayout = ShortcutLayout(emptyMap())
            private set

        fun refresh(): Boolean {
            val printed = Platform.compatibility().keys().printedKeys()
            if (printed == current.printed) return false
            current = ShortcutLayout(printed)
            return true
        }
    }
}
