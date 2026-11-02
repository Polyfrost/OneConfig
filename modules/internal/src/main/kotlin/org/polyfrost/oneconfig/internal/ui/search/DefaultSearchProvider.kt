package org.polyfrost.oneconfig.internal.ui.search

import org.polyfrost.oneconfig.internal.OneConfigConfig
import kotlin.math.abs

internal object DefaultSearchProvider : SearchProvider {
    override val priority: Int = 0

    override fun isAvailable(): Boolean = true

    override fun search(
        query: String,
        scopes: Set<SearchScope>
    ): List<SearchDocument<*>> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val searchingKeybinds = SearchScope.Keybinds in scopes
        val searchingConfig = scopes.any { it is SearchScope.Config }
        return SearchCorpus.corpus.values.filter {
            if (scopes.none { s -> s in it.scopes }) {
                return@filter false
            }

            val meta = it.metadata
            if (it.scopes.contains(SearchScope.Mods)) {
                return@filter meta.title.matches(q) || meta.tags.any { t -> t.matches(q) }
            }
            if (meta.title.matches(q) || meta.description.matches(q)) return@filter true
            if (meta.tags.any { t -> t.matches(q) }) return@filter true
            if (searchingConfig && it.scopes.any { s -> s is SearchScope.Config } &&
                (meta.category.matches(q) || meta.subcategory.matches(q) || meta.id.matches(q))) {
                return@filter true
            }
            if (SearchScope.Huds in it.scopes && (
                        meta.category.matches(q) || meta.subcategory.matches(q) ||
                                meta.id.matches(q) || meta.modTitle.matches(q)
                        )
            ) return@filter true
            if (searchingKeybinds && SearchScope.Keybinds in it.scopes && (
                        meta.category.matches(q) || meta.subcategory.matches(q) ||
                                meta.id.matches(q) || meta.path.matches(q)
                        )
            ) return@filter true
            false
        }
    }

    override fun <T> searchGrouped(
        query: String,
        scopes: Set<SearchScope>,
        grouper: (SearchDocument<*>) -> T
    ): Map<T, List<SearchDocument<*>>> {
        return search(query, scopes).groupBy(grouper)
    }

    private fun String?.matches(query: String): Boolean = this != null && searchMatches(this, query)
}

/** Computes the optimal string alignment distance (Levenshtein plus adjacent swaps) between two strings, capped early once it exceeds [max] */
private fun editDistance(a: String, b: String, max: Int): Int {
    if (a == b) return 0
    if (a.isEmpty()) return b.length
    if (b.isEmpty()) return a.length
    if (abs(a.length - b.length) > max) return max + 1
    var prevPrev = IntArray(b.length + 1)
    var prev = IntArray(b.length + 1) { it }
    var curr = IntArray(b.length + 1)
    for (i in 1..a.length) {
        curr[0] = i
        var rowMin = curr[0]
        for (j in 1..b.length) {
            val cost = if (a[i - 1] == b[j - 1]) 0 else 1
            curr[j] = minOf(prev[j] + 1, curr[j - 1] + 1, prev[j - 1] + cost)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                curr[j] = minOf(curr[j], prevPrev[j - 2] + 1)
            }
            if (curr[j] < rowMin) rowMin = curr[j]
        }
        if (rowMin > max) return max + 1
        val tmp = prevPrev; prevPrev = prev; prev = curr; curr = tmp
    }
    return prev[b.length]
}

private fun fuzzyMatches(word: String, query: String, max: Int): Boolean = when {
    // any other single edit to a query this short mostly yields unrelated words ("fov" -> "for"), so only allow a swap
    query.length < 4 -> word.length == query.length &&
            word.toList().sorted() == query.toList().sorted() && editDistance(word, query, 1) <= 1
    query.length < 8 -> editDistance(word, query, 1) <= 1
    else -> editDistance(word, query, max) <= max
}

private val camelCaseBoundary = Regex("(?<=\\p{Ll})(?=\\p{Lu})|(?<=\\p{Lu})(?=\\p{Lu}\\p{Ll})")

/**
 * Whether [text] matches [query] as a substring or by a fuzzy match against the whole string or any of its words
 * when "Search Typo Tolerance" is above 0, tolerating fewer typos the shorter the query is
 */
internal fun searchMatches(text: String, query: String): Boolean = searchMatches(text, query, OneConfigConfig.searchDistance)

internal fun searchMatches(text: String, query: String, dist: Int): Boolean {
    val q = query.lowercase()
    val t = text.lowercase()
    if (t.contains(q)) return true
    if (dist <= 0) return false
    if (fuzzyMatches(t, q, dist)) return true
    return text.splitToSequence(' ', '.', '_', '-', '/').any { word ->
        if (word.isEmpty()) return@any false
        if (fuzzyMatches(word.lowercase(), q, dist)) return@any true
        val parts = word.split(camelCaseBoundary)
        parts.size > 1 && parts.any {
            val partDist = minOf(dist, it.length / 4)
            partDist > 0 && fuzzyMatches(it.lowercase(), q, partDist)
        }
    }
}
