package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.runtime.mutableStateMapOf
import org.polyfrost.oneconfig.internal.ui.search.ConfigListEntry

internal sealed interface PageRow {
    class Heading(val entry: ConfigListEntry.CategoryHeader) : PageRow

    class Section(
        val id: String,
        val title: String?,
        val items: List<ConfigListEntry.Item>,
        val folded: Boolean = false,
        val paired: Boolean = false,
    ) : PageRow {
        val lines: Int get() = if (paired) (items.size + 1) / 2 else items.size

        fun lineOf(item: Int): Int = if (paired) item / 2 else item
    }
}

internal fun groupSections(
    entries: List<ConfigListEntry>,
    scope: String,
    folded: Set<String> = emptySet(),
    paired: Set<String> = emptySet(),
): List<PageRow> {
    val rows = ArrayList<PageRow>()
    var category = scope
    var title: String? = null
    var items = ArrayList<ConfigListEntry.Item>()
    fun flush() {
        if (items.isNotEmpty()) rows += PageRow.Section("$category/${title.orEmpty()}", title, items, title in folded, title in paired)
        items = ArrayList()
        title = null
    }
    for (entry in entries) {
        when (entry) {
            is ConfigListEntry.CategoryHeader -> {
                flush()
                category = "$scope/${entry.title}"
                rows += PageRow.Heading(entry)
            }
            is ConfigListEntry.SubcategoryHeader -> {
                flush()
                title = entry.title
            }
            is ConfigListEntry.Item -> items += entry
        }
    }
    flush()
    return rows
}

internal object SectionCollapse {
    private val collapsed = mutableStateMapOf<String, Boolean>()

    fun isCollapsed(section: PageRow.Section): Boolean = collapsed[section.id] ?: section.folded

    fun toggle(section: PageRow.Section) {
        collapsed[section.id] = !isCollapsed(section)
    }

    fun expand(section: PageRow.Section) {
        collapsed[section.id] = false
    }
}
