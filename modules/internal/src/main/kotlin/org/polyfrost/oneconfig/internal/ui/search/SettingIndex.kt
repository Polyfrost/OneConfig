package org.polyfrost.oneconfig.internal.ui.search

import org.polyfrost.oneconfig.api.config.v1.MetaKeys
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.TreeList
import org.polyfrost.oneconfig.api.config.v1.enableToggle
import org.polyfrost.oneconfig.api.config.v1.get
import org.polyfrost.oneconfig.api.config.v1.internal.ConfigVisualizer
import org.polyfrost.oneconfig.internal.ui.api.ConfigData
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.MASTER_TOGGLE
import org.polyfrost.oneconfig.internal.ui.api.TreeConfigData
import org.polyfrost.oneconfig.internal.ui.components.asRenderText
import org.polyfrost.oneconfig.internal.ui.components.localizedGroup
import org.polyfrost.oneconfig.internal.ui.components.localizedTitle
import java.util.IdentityHashMap

internal const val PRIMARY = "primary"
internal const val SUBMENU = "submenu"

/**
 * Metadata of a tree that lays out options from any configs, as a map from each section's title to its options
 *
 * The options keep their own config, which is where they are saved. OneClient sets this and the metadata below by name
 */
internal const val SECTIONS = "sections"

/** Metadata next to [SECTIONS] with the titles of the sections that start folded */
internal const val FOLDED_SECTIONS = "foldedSections"

/** Metadata next to [SECTIONS] with the titles of the sections that show two options per row */
internal const val PAIRED_SECTIONS = "pairedSections"

/** Metadata of an option with the id of the Settings page it is on */
internal const val SETTINGS_PAGE = "settingsPage"

/**
 * One row of a settings list being a single property, an accordion with the body it expands to or a submenu
 * opening its options on a page of their own
 *
 * [Submenu.path] is the ids of the submenus down to it joined by "/"
 */
internal sealed interface SettingNode {
    data class Leaf(val prop: Property<*>) : SettingNode
    data class Accordion(val tree: Tree, val head: Property<*>?, val body: List<Property<*>>) : SettingNode
    data class Submenu(val tree: Tree, val head: Property<*>?, val path: String, val content: List<CategoryGroup>) : SettingNode
}

internal data class CategoryGroup(
    val name: String,
    val subcategories: List<SubcategoryGroup>
)

internal data class SubcategoryGroup(
    val name: String,
    val nodes: List<SettingNode>
)

/** The option or group a node stands for, which stays the same object when a page rebuilds its rows */
internal fun SettingNode.anchor(): Any = when (this) {
    is SettingNode.Leaf -> prop
    is SettingNode.Accordion -> tree
    is SettingNode.Submenu -> tree
}

internal sealed interface ConfigListEntry {
    data class CategoryHeader(val title: String) : ConfigListEntry
    data class SubcategoryHeader(val title: String) : ConfigListEntry
    data class Item(val node: SettingNode) : ConfigListEntry
}

/**
 * Splits [tree] into the rows a settings screen renders grouped by category and subcategory
 *
 * [path] is where [tree] sits among the submenus and [include] can filter the elements
 */
internal fun buildCategories(tree: Tree, path: String? = null, include: (Node) -> Boolean = { true }): List<CategoryGroup> {
    tree.sections?.let { sections ->
        val groups = sections.mapNotNull { (title, nodes) ->
            val rows = nodes.filter(include).mapNotNull { settingNode(it, path) }
            if (rows.isEmpty()) null else SubcategoryGroup(title, rows)
        }
        return if (groups.isEmpty()) emptyList() else listOf(CategoryGroup(ConfigVisualizer.DEFAULT_CATEGORY, groups))
    }
    val grouped = LinkedHashMap<String, LinkedHashMap<String, MutableList<SettingNode>>>()
    tree.map.values.forEach { node ->
        if (!include(node)) return@forEach

        val row = settingNode(node, path) ?: return@forEach

        val category = nodeGroup(node, MetaKeys.CATEGORY.name, ConfigVisualizer.DEFAULT_CATEGORY)
        val subcategory = nodeGroup(node, MetaKeys.SUBCATEGORY.name, ConfigVisualizer.DEFAULT_SUBCATEGORY)
        grouped.getOrPut(category) { LinkedHashMap() }.getOrPut(subcategory) { ArrayList() } += row
    }

    return grouped.mapNotNull { (category, subcategories) ->
        val groups = subcategories.mapNotNull { (subcategory, nodes) ->
            if (nodes.isEmpty()) null else SubcategoryGroup(subcategory, nodes.toList())
        }
        if (groups.isEmpty()) null else CategoryGroup(category, groups)
    }
}

internal val Tree.sections: Map<String, List<Node>>? get() = getMetadata<Map<String, List<Node>>>(SECTIONS)

private fun settingNode(node: Node, path: String?): SettingNode? = when (node) {
    is Property<*> -> if (isRenderableProperty(node)) SettingNode.Leaf(node) else null
    is Tree -> when {
        node.getMetadata<Any?>(MetaKeys.HIDDEN.name).let { it != null && it != false } -> null
        node.isSubmenu() -> buildSubmenuNode(node, path)
        else -> buildAccordionNode(node)
    }
    else -> null
}

internal fun buildAccordionNode(tree: Tree): SettingNode.Accordion? {
    val head = groupHead(tree)
    val body = tree.map.values
        .filterIsInstance<Property<*>>()
        .filter { it !== head }
        .filter(::isRenderableProperty)

    if (body.isEmpty() && head == null) {
        return null
    }

    return SettingNode.Accordion(tree, head, body)
}

private fun buildSubmenuNode(tree: Tree, parentPath: String?): SettingNode.Submenu? {
    val path = if (parentPath == null) tree.id.orEmpty() else "$parentPath/${tree.id}"
    val content = submenuContent(tree, path)
    val head = groupHead(tree)
    if (content.isEmpty() && head == null) {
        return null
    }

    return SettingNode.Submenu(tree, head, path, content)
}

/** The option shown on the header of [tree] which is the marked primary or else the toggle of an old style accordion */
internal fun groupHead(tree: Tree): Property<*>? {
    tree.enableToggle?.let { return it }
    val properties = tree.map.values.filterIsInstance<Property<*>>()
    return properties.firstOrNull { it.getMetadata<Boolean>(PRIMARY) == true }
        ?: properties.firstOrNull(::isAccordionToggle)
}

private fun isAccordionToggle(prop: Property<*>): Boolean {
    return prop.isBooleanHead() && !prop.hasVisualizer() && prop.getMetadata<Any?>(MASTER_TOGGLE) == null
}

internal fun Property<*>.isBooleanHead(): Boolean = type == Boolean::class.java || type == Boolean::class.javaPrimitiveType

internal fun Property<*>.hasVisualizer(): Boolean = this[MetaKeys.VISUALIZER] != null

internal fun Tree.isSubmenu(): Boolean = getMetadata<Boolean>(SUBMENU) == true

/** The submenus from this tree down to the one at [path] or null when a part of it is missing or no submenu */
internal fun Tree.submenuTrail(path: String): List<Tree>? = submenuSteps(path)?.map { it.tree }

internal class SubmenuStep(val path: String, val depth: Int, val tree: Tree, val list: TreeList<*>?)

private val ENTRY_SEGMENT = Regex("""^(.+)\[(\d+)]$""")

internal fun Tree.submenuSteps(path: String): List<SubmenuStep>? {
    val segments = path.split('/')
    val steps = ArrayList<SubmenuStep>()
    var scope = this
    for ((at, segment) in segments.withIndex()) {
        val depth = at + 1
        val entry = ENTRY_SEGMENT.matchEntire(segment)
        if (entry != null) {
            val list = (scope.get(entry.groupValues[1]) as? Property<*>)?.let { TreeList.of(it) } ?: return null
            val tree = entry.groupValues[2].toIntOrNull()?.let { list.tree(it) } ?: return null
            steps += SubmenuStep(segments.take(depth).joinToString("/"), depth, tree, list)
            scope = tree
        } else {
            val tree = scope.get(segment) as? Tree ?: return null
            if (tree.isSubmenu()) steps += SubmenuStep(segments.take(depth).joinToString("/"), depth, tree, null)
            scope = tree
        }
    }
    return steps.takeIf { it.lastOrNull()?.tree === scope }
}

internal fun List<SubmenuStep>.followEntries(path: String): String? {
    val segments = path.split('/').toMutableList()
    var holder: String? = null
    for (step in this) {
        val list = step.list
        if (list != null) {
            val at = list.trees().indexOfFirst { it === step.tree }
            if (at < 0) return holder
            val last = step.depth - 1
            segments[last] = "${segments[last].substringBeforeLast('[')}[$at]"
        }
        holder = segments.take(step.depth).joinToString("/")
    }
    return segments.joinToString("/")
}

internal fun childPath(parent: String?, segment: String): String = if (parent == null) segment else "$parent/$segment"

internal fun entryPath(parent: String?, prop: Property<*>, index: Int): String = childPath(parent, "${prop.id}[$index]")

internal fun treeListEntries(prop: Property<*>, parentPath: String?): List<SettingNode.Submenu> {
    val list = TreeList.of(prop) ?: return emptyList()
    return list.trees().mapIndexed { index, tree ->
        val path = entryPath(parentPath, prop, index)
        SettingNode.Submenu(tree, rowHead(tree), path, submenuContent(tree, path))
    }
}

/**
 * The option on the row that opens [tree]. A tree list entry row only has room for a switch, so it shows the entry's
 * boolean head ahead of the list's entry toggle, and an entry's other heads stay on its page
 */
internal fun rowHead(tree: Tree): Property<*>? {
    val list = TreeList.ofEntry(tree) ?: return groupHead(tree)
    return groupHead(tree)?.takeIf { it.isBooleanHead() } ?: list.entryToggle(tree)
}

/** The rows of the page of the submenu [tree] without its own head which sits on the row opening it */
internal fun submenuContent(tree: Tree, path: String?): List<CategoryGroup> {
    val head = rowHead(tree)
    return buildCategories(tree, path) { it !== head }
}

internal fun isRenderableProperty(prop: Property<*>): Boolean {
    if (prop.getMetadata<Any?>(MetaKeys.HIDDEN.name).let { it != null && it != false }) return false
    return prop.hasVisualizer()
}

internal fun nodeGroup(node: Node, key: String, default: String): String {
    return node.localizedGroup(key, "${key}Key", default)
}

internal fun Property<*>.isHidden(): Boolean = display == Property.Display.HIDDEN

private fun Property<*>.isUnlisted(): Boolean = isHidden() || getMetadata<Any?>("keybindsPageOnly") == true

internal fun SearchRow.leadsTo(target: Any?): Boolean =
    node.isListed() && (target as? Property<*>)?.isUnlisted() != true

internal fun isShownKeybind(target: Any?): Boolean = (target as? Property<*>)?.isHidden() != true

internal fun SettingNode.isListed(): Boolean = when (this) {
    is SettingNode.Leaf -> !prop.isUnlisted()
    is SettingNode.Accordion -> when {
        head != null && !head.hasVisualizer() -> !head.isUnlisted()
        else -> head?.isUnlisted() == false || body.any { !it.isUnlisted() }
    }
    is SettingNode.Submenu -> head?.isUnlisted() == false || content.any { filterHiddenNodes(it) != null }
}

internal fun filterHiddenNodes(category: CategoryGroup): CategoryGroup? {
    val subcategories = category.subcategories.mapNotNull { subcategory ->
        val nodes = subcategory.nodes.filter { it.isListed() }
        if (nodes.isEmpty()) null else subcategory.copy(nodes = nodes)
    }
    return if (subcategories.isEmpty()) null else category.copy(subcategories = subcategories)
}

internal fun flattenEntries(category: CategoryGroup): List<ConfigListEntry> {
    val showHeaders = category.subcategories.size > 1 || category.subcategories.any {
        it.name != ConfigVisualizer.DEFAULT_SUBCATEGORY
    }
    return buildList {
        category.subcategories.forEach { subcategory ->
            if (showHeaders) {
                add(ConfigListEntry.SubcategoryHeader(subcategory.name))
            }
            subcategory.nodes.forEach { add(ConfigListEntry.Item(it)) }
        }
    }
}

internal fun flattenSearchEntries(categories: List<CategoryGroup>): List<ConfigListEntry> {
    return buildList {
        val showCategoryHeaders = categories.size > 1
        categories.forEach { category ->
            if (showCategoryHeaders) {
                add(ConfigListEntry.CategoryHeader(category.name))
            }
            addAll(flattenEntries(category))
        }
    }
}

internal class SearchRow(
    val modTitle: String?,
    val category: String,
    val subcategory: String,
    /**
     * How this row is headed inside its mod
     *
     * The titles of the submenus holding it or else the category or the subcategory when the config has one
     * category or null when it has one of each
     */
    val groupLabel: String?,
    val node: SettingNode,
    val mod: ConfigData? = null,
    /** Path of the submenu page this row is on, or null when it is on its config's own page */
    val submenu: String? = null,
)

/**
 * Maps every node the corpus can return back to the row which renders it
 *
 * [trail] is the titles of the submenus [categories] sit in and labels the options inside them
 */
internal fun buildSearchIndex(
    categories: List<CategoryGroup>,
    modTitle: String? = null,
    mod: ConfigData? = null,
    trail: String? = null,
    submenu: String? = null,
): Map<Node, SearchRow> {
    val owners = IdentityHashMap<Node, SearchRow>()
    val singleCategory = categories.size == 1
    categories.forEach { category ->
        category.subcategories.forEach { subcategory ->
            val groupLabel = when {
                trail != null -> trail
                !singleCategory -> category.name
                category.subcategories.size > 1 -> subcategory.name
                else -> null
            }
            val subcategoryLabel = when {
                trail == null -> subcategory.name
                subcategory.name == ConfigVisualizer.DEFAULT_SUBCATEGORY -> trail
                else -> "$trail / ${subcategory.name}"
            }
            fun indexEntries(prop: Property<*>, parent: String?) {
                treeListEntries(prop, parent).forEach { entry ->
                    val entryRow = SearchRow(modTitle, category.name, subcategoryLabel, groupLabel, entry, mod, entry.path)
                    owners[entry.tree] = entryRow
                    rowHead(entry.tree)?.let { owners[it] = entryRow }
                    val entryTrail = listOfNotNull(trail, entry.tree.localizedTitle().asRenderText()).joinToString(" / ")
                    val named = entry.content.size > 1
                    entry.content.forEach { inner ->
                        val innerTrail = if (named) "$entryTrail / ${inner.name}" else entryTrail
                        owners.putAll(buildSearchIndex(listOf(inner.copy(name = category.name)), modTitle, mod, innerTrail, entry.path))
                    }
                }
            }
            subcategory.nodes.forEach { node ->
                val row = SearchRow(modTitle, category.name, subcategoryLabel, groupLabel, node, mod, submenu)
                when (node) {
                    is SettingNode.Leaf -> {
                        owners[node.prop] = row
                        indexEntries(node.prop, submenu)
                    }
                    is SettingNode.Accordion -> {
                        owners[node.tree] = row
                        node.head?.let { owners[it] = row }
                        node.body.forEach { owners[it] = row }
                        val scope = childPath(submenu, node.tree.id.orEmpty())
                        node.head?.let { indexEntries(it, scope) }
                        node.body.forEach { indexEntries(it, scope) }
                    }
                    is SettingNode.Submenu -> {
                        owners[node.tree] = row
                        node.head?.let { owners[it] = row }
                        // the options inside are listed under the category of the row opening them
                        val inside = node.content.map { it.copy(name = category.name) }
                        val insideTrail = listOfNotNull(trail, node.tree.localizedTitle().asRenderText()).joinToString(" / ")
                        owners.putAll(buildSearchIndex(inside, modTitle, mod, insideTrail, node.path))
                    }
                }
            }
        }
    }
    return owners
}

/** Narrows one row to what its hits matched handling accordions and hidden options, a hidden switch head hiding its accordion */
internal fun searchNode(node: SettingNode, documents: List<SearchDocument<*>>): SettingNode? {
    return when (node) {
        is SettingNode.Leaf -> node.takeUnless { it.prop.isHidden() }
        is SettingNode.Accordion -> {
            if (node.head?.let { !it.hasVisualizer() && it.isHidden() } == true) return null
            val whole = documents.any { it.payload === node.tree || it.payload === node.head }
            val body = if (whole) node.body else documents.mapNotNull { it.payload as? Property<*> }
            val visible = body.any { !it.isHidden() } || (whole && node.head?.isHidden() == false)
            if (visible) node.copy(body = body) else null
        }
        is SettingNode.Submenu -> node.takeIf { documents.isNotEmpty() }
    }
}

/** The node to row index across every searchable config for screens searching outside a single config */
internal object GlobalSettingIndex {
    @Volatile
    private var rows: Map<Node, SearchRow> = emptyMap()

    /** The row which renders [document]'s payload or null */
    fun rowOf(document: SearchDocument<*>): SearchRow? = (document.payload as? Node)?.let(rows::get)

    fun rebuild() {
        val built = IdentityHashMap<Node, SearchRow>()
        ConfigRegistry.configs.toList().forEach { config ->
            if (!ConfigRegistry.shouldShowInSearch(config)) return@forEach
            val tree = (config as? TreeConfigData)?.tree ?: return@forEach
            built += buildSearchIndex(buildCategories(tree), config.title.asRenderText(), config)
        }
        rows = built
    }
}
