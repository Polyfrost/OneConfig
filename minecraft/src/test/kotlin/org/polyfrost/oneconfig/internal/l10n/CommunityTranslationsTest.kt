package org.polyfrost.oneconfig.internal.l10n

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CommunityTranslationsTest {
    private fun call(name: String, arg: String): Any? =
        CommunityTranslations::class.java.getDeclaredMethod(name, String::class.java)
            .apply { isAccessible = true }
            .invoke(CommunityTranslations, arg)

    private fun files(manifest: String): Any? {
        val parsed = call("parseManifest", manifest) ?: return null
        return parsed.javaClass.getDeclaredMethod("getFiles").apply { isAccessible = true }.invoke(parsed)
    }

    private fun arity(text: String) = call("arity", text)

    @Test
    fun manifestKeepsOnlySafeJsonPaths() {
        val files = files(
            """
            {"timestamp": 5, "content": {
                "de-DE": [
                    "/de_DE/oneconfig.json", "/../x.json", "/de_de/notes.txt",
                    "de_de/hud.json", "/de_de/OneConfig.json", "/de_de/...json"
                ],
                "..": ["/../hud.json"]
            }}
            """,
        )
        // a ".." segment never becomes a language or namespace so cache paths stay inside the cache directory
        assertEquals(mapOf("de_de" to mapOf("oneconfig" to "/de_DE/oneconfig.json", "x" to "/../x.json")), files)
        assertNull(files("""{"content": {}}"""), "no timestamp")
    }

    @Test
    fun arityCountsFormatArguments() {
        assertEquals(0, arity("100%% done%n"))
        assertEquals(2, arity("%s and %.2f"))
        assertEquals(3, arity("%3\$s then %1\$s"))
        assertEquals(1, arity("%1\$s or %s"))
    }
}
