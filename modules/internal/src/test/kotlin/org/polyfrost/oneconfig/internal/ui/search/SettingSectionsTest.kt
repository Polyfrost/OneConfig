package org.polyfrost.oneconfig.internal.ui.search

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.MetaKeys
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer

class SettingSectionsTest {
    private fun option(id: String): Property<*> = Properties.simple(id, id, null, true).apply {
        addMetadata(MetaKeys.VISUALIZER.name, Visualizer.SwitchVisualizer::class.java)
        addMetadata(MetaKeys.CATEGORY.name, "Somewhere else")
    }

    @Test
    fun sectionsTakeOptionsFromAnyConfigInTheGivenOrder() {
        // both configs use the same id, which must not make one replace the other
        val first = option("same")
        val second = option("same")
        val page = Tree.tree("page").apply {
            addMetadata(SECTIONS, linkedMapOf("B" to listOf(second), "Empty" to emptyList(), "A" to listOf(option("other"), first)))
        }

        val category = buildCategories(page).single()

        assertEquals(listOf("B", "A"), category.subcategories.map { it.name })
        assertSame(second, (category.subcategories[0].nodes.single() as SettingNode.Leaf).prop)
        assertSame(first, (category.subcategories[1].nodes[1] as SettingNode.Leaf).prop)
    }
}
