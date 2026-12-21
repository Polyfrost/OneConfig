package org.polyfrost.oneconfig.internal.ui.search

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.MetaKeys
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree

class HiddenTreeRowsTest {
    private fun group(id: String, category: String? = null, hidden: Boolean = false) =
        Tree.tree(id).put(Properties.simple("enabled", null, null, true, Boolean::class.javaObjectType)).also {
            if (category != null) it.addMetadata(MetaKeys.CATEGORY.name, category)
            if (hidden) it.addMetadata(MetaKeys.HIDDEN.name, true)
        }

    @Test
    fun aHiddenGroupHasNoRow() {
        val shown = group("shown")
        val hidden = group("hidden", hidden = true)
        val rows = buildCategories(Tree.tree("root").put(shown, hidden)).flatMap { c -> c.subcategories.flatMap { it.nodes } }

        assertEquals(listOf<Any>(shown), rows.map { it.anchor() })
    }

    @Test
    fun aHiddenGroupDoesNotOrderTheCategories() {
        val root = Tree.tree("root").put(group("hidden", "B", hidden = true), group("first", "A"), group("last", "B"))

        assertEquals(listOf("A", "B"), buildCategories(root).map { it.name })
    }
}
