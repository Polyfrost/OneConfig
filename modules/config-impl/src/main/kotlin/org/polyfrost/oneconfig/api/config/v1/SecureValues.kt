@file:JvmName("SecureValues")

package org.polyfrost.oneconfig.api.config.v1

import com.electronwill.nightconfig.core.CommentedConfig
import com.electronwill.nightconfig.core.Config
import org.polyfrost.oneconfig.utils.v1.WrappingUtils

internal val Property<*>.isSecure: Boolean get() = getMetadata<Any?>("secure") == true

internal val Property<*>.holdsSecure: Boolean get() = holdsSecure(HashSet(), HashSet())

private fun Property<*>.holdsSecure(syntheticSeen: MutableSet<Class<*>>, liveSeen: MutableSet<Any>): Boolean {
    if (isSecure) return true
    val list = TreeList.of(this) ?: return false
    if (list.entries().isNotEmpty()) {
        return list.anyLiveSchema(liveSeen) { hasSecure(it, syntheticSeen, liveSeen) }
    }
    val type = list.entryType()
    if (!syntheticSeen.add(type)) return false
    try {
        return hasSecure(list.sampleSchema(), syntheticSeen, liveSeen)
    } finally {
        syntheticSeen.remove(type)
    }
}

private fun hasSecure(tree: Tree, syntheticSeen: MutableSet<Class<*>>, liveSeen: MutableSet<Any>): Boolean = tree.map.values.any { node ->
    when (node) {
        is Tree -> hasSecure(node, syntheticSeen, liveSeen)
        is Property<*> -> node.holdsSecure(syntheticSeen, liveSeen)
        else -> false
    }
}

/** Whether a mod has declared any option in [tree], which one that was only read from a file has none of */
internal fun declaresOptions(tree: Tree): Boolean = tree.map.values.any { node ->
    if (node is Tree) declaresOptions(node) else node is Property<*> && !node.isStoredOnly && !isButton(node)
}

/** Removes the values from [saved] that are secure, or may be as [live] doesn't declare them */
internal fun stripSecure(live: Tree, saved: Tree) {
    stripSecure(listOf(live), saved, null)
}

private fun stripSecure(live: List<Tree>, saved: Tree, migrations: Map<*, *>?) {
    val activeMigrations = live.firstNotNullOfOrNull { it.getMetadata<Any?>("migrationMap") as? Map<*, *> } ?: migrations
    for (id in saved.map.keys.toList()) {
        // only has the names of options
        if (id == "reserved:overwritten") continue
        val stored = saved[id] ?: continue
        val nodes = live.flatMap { resolveAll(it, id, migrations) }
        val options = declaredOptions(nodes)
        val sections = nodes.filterIsInstance<Tree>().filter(::declaresOptions)
        if (stored is Tree && options.isEmpty() && sections.isNotEmpty()) {
            stripSecure(sections, stored, activeMigrations)
            continue
        }
        val lists = options.mapNotNull { TreeList.of(it) }
        if (stored is Property<*> && options.isNotEmpty() && lists.isEmpty() && options.none { it.isSecure }) {
            clearComments(stored.unappliedStoredValue)
            continue
        }
        saved.remove(id)
        if (stored !is Property<*> || lists.isEmpty() || options.any { it.isSecure }) continue
        // nobody can tell which part of unreadable data is secure
        val entries = (if (stored.unappliedStoredValue == null) stored.get() as? List<*> else null) ?: continue
        saved.put(Properties.simple(id, null, null, Declarations(lists.flatMap { it.schemas() }).filter(entries)))
    }
}

// an object that was read from a file still has its comments
private fun clearComments(value: Any?) {
    when (value) {
        is Config -> {
            (value as? CommentedConfig)?.clearComments()
            for (entry in value.entrySet()) clearComments(entry.getRawValue<Any?>())
        }
        is Collection<*> -> value.forEach(::clearComments)
    }
}

/** [value], which is stored for this option, without the fields that the entries of a list don't declare */
internal fun Property<*>.withoutUndeclared(value: Any?): Any? {
    val list = TreeList.of(this) ?: return value
    return Declarations(list.schemas()).filter(value as? List<*> ?: return null)
}

private fun declaredOptions(nodes: List<Node>): List<Property<*>> = nodes.filterIsInstance<Property<*>>().filterNot { it.isStoredOnly || isButton(it) }

private fun resolveAll(tree: Tree, key: String, migrations: Map<*, *>?): List<Node> {
    val out = ArrayList<Node>(2)
    tree[key]?.let(out::add)
    val local = tree.getMetadata<Any?>("migrationMap") as? Map<*, *>
    val migrated = (local?.get(key) ?: migrations?.get(key)) as? String
    if (migrated != null && migrated != key) tree[migrated]?.let(out::add)
    return out
}

/** What the entries of a list declare, looked up once per field as there can be many entries */
private class Declarations(private val schemas: List<Tree>) {
    private val fields = HashMap<String, Field>()

    // entries are always maps, and any other ones are dropped when they are loaded
    fun filter(entries: List<*>): List<Any?> = entries.filterIsInstance<Map<*, *>>().map(::filter)

    private fun filter(values: Map<*, *>): Map<*, *> {
        val out = LinkedHashMap<Any?, Any?>(values.size)
        for ((key, value) in values) {
            val name = key as? String ?: continue
            val field = fields.getOrPut(name) { Field(schemas.flatMap { resolveAll(it, name, null) }) }
            out[name] = when {
                field.isSecure -> continue
                field.isList -> field.entries.filter(value as? List<*> ?: continue)
                // objects, which name their class, are values, but what is left of a section isn't
                field.isOption -> if (field.isSimple && value is Map<*, *> && value["class"] == null) continue else value
                field.isSection && value is Map<*, *> -> field.section.filter(value)
                else -> continue
            }
        }
        return out
    }

    private class Field(nodes: List<Node>) {
        private val options = declaredOptions(nodes)
        private val lists = options.mapNotNull { TreeList.of(it) }
        val isOption = options.isNotEmpty()
        val isSecure = options.any { it.isSecure }
        val isList = lists.isNotEmpty()
        private val sections = nodes.filterIsInstance<Tree>().filter(::declaresOptions)
        val isSection = sections.isNotEmpty()
        val isSimple = options.all { WrappingUtils.isSimpleClass(it.type) }
        val entries by lazy { Declarations(lists.flatMap { it.schemas() }) }
        val section by lazy { Declarations(sections) }
    }
}
