package org.polyfrost.oneconfig.internal.ui.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.future.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Heading
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.Paragraph
import org.commonmark.node.Text
import org.commonmark.parser.Parser
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.ui.v1.ChangelogSource
import org.slf4j.LoggerFactory
import java.nio.charset.StandardCharsets
import kotlin.time.Duration.Companion.seconds

enum class ChangeKind(val heading: String) {
    ADDED("Added"),
    CHANGED("Changed"),
    DEPRECATED("Deprecated"),
    REMOVED("Removed"),
    FIXED("Fixed"),
    SECURITY("Security");

    val key: String get() = "oneconfig.changelog.kind.${name.lowercase()}"
}

class ChangelogEntry(val paragraph: Paragraph?, val text: String, val forDevelopers: Boolean, val children: List<ChangelogEntry>)

class ChangelogGroup(val kind: ChangeKind, val entries: List<ChangelogEntry>)

class ChangelogRelease(val version: String, val date: String?, val groups: List<ChangelogGroup>) {
    val searchText: String by lazy {
        buildString {
            append(version).append(' ').append(date.orEmpty())
            fun add(entries: List<ChangelogEntry>): Unit = entries.forEach { append(' ').append(it.text); add(it.children) }
            groups.forEach { add(it.entries) }
        }
    }
}

class ChangelogView(val releases: List<ChangelogRelease>, val installedVersion: String?)

object ChangelogData {
    private val logger = LoggerFactory.getLogger("OneConfig/Changelog")
    private const val RESOURCE = "/assets/oneconfig/CHANGELOG.md"
    private const val DEVELOPER_PREFIX = "API: "
    private val LOAD_TIMEOUT = 30.seconds
    private val releaseHeading = Regex("""^\[?([^]\s]+)]?(?:\s*-\s*(\S+))?""")
    @Volatile
    private var loaded: Pair<ChangelogSource, ChangelogView>? = null

    val releases: List<ChangelogRelease> by lazy {
        val text = runCatching {
            ChangelogData::class.java.getResourceAsStream(RESOURCE)?.use { String(it.readBytes(), StandardCharsets.UTF_8) }
        }.onFailure { logger.error("Failed to read the bundled changelog", it) }.getOrNull()
        if (text == null) emptyList() else parse(text)
    }

    val bundled: ChangelogView by lazy {
        val version = runCatching { ModInfo.loadedMods.firstOrNull { it.id == "oneconfig" }?.version }.getOrNull()
        ChangelogView(releases, version?.let(::cleanVersion))
    }

    fun cached(source: ChangelogSource?): ChangelogView? =
        if (source == null) bundled else loaded?.takeIf { it.first === source }?.second

    suspend fun load(source: ChangelogSource, ioDispatcher: CoroutineDispatcher = Dispatchers.IO): ChangelogView {
        cached(source)?.let { return it }
        val view = try {
            val future = withContext(ioDispatcher) { source.load() }
            val text = withTimeoutOrNull(LOAD_TIMEOUT) { future.copy().await() }
                ?: error("Timed out after $LOAD_TIMEOUT")
            withContext(ioDispatcher) { ChangelogView(parse(text), source.installedVersion()?.let(::cleanVersion)) }
        } catch (t: Throwable) {
            if (t is CancellationException) currentCoroutineContext().ensureActive()
            logger.error("Changelog source {} failed, showing the bundled changelog", source.javaClass.name, t)
            return bundled
        }
        loaded = source to view
        return view
    }

    private fun cleanVersion(version: String): String? = version.substringBefore('+').trim().takeIf { it.isNotEmpty() }

    fun parse(markdown: String): List<ChangelogRelease> {
        val releases = mutableListOf<ChangelogRelease>()
        var version: String? = null
        var date: String? = null
        var groups = mutableListOf<ChangelogGroup>()
        var kind: ChangeKind? = null

        fun finish() {
            val v = version ?: return
            if (!v.equals("Unreleased", ignoreCase = true) && groups.isNotEmpty()) releases += ChangelogRelease(v, date, groups)
        }

        var node = Parser.builder().build().parse(markdown).firstChild
        while (node != null) {
            when {
                node is Heading && node.level == 2 -> {
                    finish()
                    val match = releaseHeading.find(plainText(node).trim())
                    version = match?.groupValues?.get(1)
                    date = match?.groupValues?.get(2)?.takeIf { it.isNotEmpty() }
                    groups = mutableListOf()
                    kind = null
                }
                node is Heading && node.level == 3 -> {
                    val title = plainText(node).trim()
                    kind = ChangeKind.entries.firstOrNull { it.heading.equals(title, ignoreCase = true) }
                }
                node is BulletList && version != null -> {
                    val k = kind
                    if (k != null) {
                        val entries = entries(node)
                        val existing = groups.indexOfFirst { it.kind == k }
                        if (existing >= 0) groups[existing] = ChangelogGroup(k, groups[existing].entries + entries)
                        else groups += ChangelogGroup(k, entries)
                    }
                }
            }
            node = node.next
        }
        finish()
        return releases
    }

    private fun entries(list: BulletList): List<ChangelogEntry> = children(list).filterIsInstance<ListItem>().map { item ->
        val paragraph = item.firstChild as? Paragraph
        val first = paragraph?.firstChild as? Text
        val forDevelopers = first?.literal?.startsWith(DEVELOPER_PREFIX) == true
        if (forDevelopers) first.literal = first.literal.removePrefix(DEVELOPER_PREFIX)
        val nested = children(item).filterIsInstance<BulletList>().flatMap(::entries)
        ChangelogEntry(paragraph, paragraph?.let(::plainText).orEmpty(), forDevelopers, nested)
    }

    private fun children(node: Node): List<Node> = buildList {
        var c = node.firstChild
        while (c != null) { add(c); c = c.next }
    }

    private fun plainText(node: Node): String = buildString {
        fun walk(n: Node) {
            when (n) {
                is Text -> append(n.literal)
                is Code -> append(n.literal)
                else -> children(n).forEach(::walk)
            }
        }
        walk(node)
    }
}
