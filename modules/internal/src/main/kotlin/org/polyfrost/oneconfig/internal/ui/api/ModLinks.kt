package org.polyfrost.oneconfig.internal.ui.api

import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.utils.v1.NetworkUtils
import java.net.URI
import java.util.concurrent.CompletableFuture

internal class ModLink(val label: String, val icon: String, val url: String) {
    fun open() {
        CompletableFuture.runAsync { runCatching { NetworkUtils.browseLink(url) } }
    }
}

internal class ModLinks(val pinned: List<ModLink>, val more: List<ModLink>) {
    val all: List<ModLink> get() = pinned + more

    companion object {
        val None = ModLinks(emptyList(), emptyList())

        init {
            PolyTheme.registerPixelIcons(
                listOf("discord", "bug", "github", "code", "globe").associateWith { "assets/oneconfig/ico/minecraft/$it.svg" },
            )
        }

        fun of(configId: String): ModLinks {
            val modId = (ConfigRegistry.findById(configId) as? TreeConfigData)?.modId ?: return None
            return parse(runCatching { Platform.compatibility().getModLinks(modId) }.getOrDefault(emptyMap()))
        }

        private fun parse(declared: Map<String, String>): ModLinks {
            val links = declared.mapValues { it.value.trim() }.filterValues { hostOf(it) != null }
            val discord = links.entries.firstOrNull { it.key.substringAfterLast('.').equals("discord", ignoreCase = true) }
                ?: links.entries.firstOrNull { isDiscord(it.value) }
            val seen = HashSet<String>()
            fun link(url: String?, label: () -> String, icon: String): ModLink? =
                url?.takeIf { seen.add(it.trimEnd('/').lowercase()) }?.let { ModLink(label(), icon, it) }

            val sources = links["sources"]
            val pinned = listOfNotNull(
                link(discord?.value, { "Discord" }, "discord"),
                link(links["issues"], { translated("oneconfig.header.link.issues", "Report a bug") }, "bug"),
                link(sources, { translated("oneconfig.header.link.source", "Source code") }, if (isGitHub(sources)) "github" else "code"),
                link(links["homepage"], { translated("oneconfig.header.link.website", "Website") }, "globe"),
            )
            val more = links.mapNotNull { (key, url) -> link(url, { labelOf(key) }, "external-link") }
            return ModLinks(pinned, more)
        }

        private fun hostOf(url: String): String? = runCatching {
            URI(url).takeIf { it.scheme.equals("https", ignoreCase = true) || it.scheme.equals("http", ignoreCase = true) }
                ?.host?.lowercase()?.removePrefix("www.")
        }.getOrNull()

        private fun isDiscord(url: String): Boolean = hostOf(url) in setOf("discord.gg", "discord.com", "discordapp.com")

        private fun isGitHub(url: String?): Boolean = url != null && hostOf(url) == "github.com"

        private fun labelOf(key: String): String {
            val i18n = Platform.i18n()
            if (i18n.hasTranslation(key)) return i18n.translateString(key)
            return key.substringAfterLast('.').split('_', '-', ' ').filter { it.isNotEmpty() }
                .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
        }
    }
}
