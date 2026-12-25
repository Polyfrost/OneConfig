@file:JvmName("SecureValues")

package org.polyfrost.oneconfig.api.config.v1

internal val Property<*>.isSecure: Boolean get() = getMetadata<Any?>("secure") == true

internal val Property<*>.holdsSecure: Boolean get() = holdsSecure(HashSet(), HashSet())

internal fun hasSecure(tree: Tree): Boolean = hasSecure(tree, HashSet(), HashSet())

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
    if (node is Tree) declaresOptions(node) else node is Property<*> && !node.isStoredOnly
}

/** Removes the values from [saved] that are secure, or may be as [live] doesn't declare them, and returns if there were any */
internal fun stripSecure(live: Tree, saved: Tree): Boolean = stripSecure(listOf(live), saved, null)

private fun stripSecure(live: List<Tree>, saved: Tree, migrations: Map<*, *>?): Boolean {
    val activeMigrations = live.firstNotNullOfOrNull { it.getMetadata<Any?>("migrationMap") as? Map<*, *> } ?: migrations
    var changed = false
    for (id in saved.map.keys.toList()) {
        val stored = saved[id] ?: continue
        val nodes = live.flatMap { resolveAll(it, id, migrations) }.filterNot { it is Property<*> && it.isStoredOnly }
        val options = nodes.filterIsInstance<Property<*>>()
        if (stored is Tree && options.isEmpty()) {
            if (stripSecure(nodes.filterIsInstance<Tree>(), stored, activeMigrations)) changed = true
            continue
        }
        val unreadable = stored is Property<*> && stored.unappliedStoredValue != null
        if (options.any { it.isSecure } || options.isEmpty() && (nodes.isEmpty() || !unreadable)) {
            saved.remove(id)
            changed = true
            continue
        }
        if (nodes.none { if (it is Tree) hasSecure(it) else (it as Property<*>).holdsSecure }) continue
        changed = true
        saved.remove(id)
        // nobody can tell which part of unreadable data is secure
        if (stored !is Property<*> || unreadable) continue
        val entries = stored.get() as? List<*> ?: continue
        val schemas = options.mapNotNull { TreeList.of(it) }.flatMap { it.schemas() }
        saved.put(Properties.simple(id, null, null, withoutSecure(schemas, entries)))
    }
    return changed
}

private fun resolveAll(tree: Tree, key: String, migrations: Map<*, *>?): List<Node> {
    val out = ArrayList<Node>(2)
    tree[key]?.let(out::add)
    val local = tree.getMetadata<Any?>("migrationMap") as? Map<*, *>
    val migrated = (local?.get(key) ?: migrations?.get(key)) as? String
    if (migrated != null && migrated != key) tree[migrated]?.let(out::add)
    return out
}

private fun withoutSecure(schemas: List<Tree>, entries: List<*>): List<Any?> =
    entries.map { entry -> if (entry is Map<*, *>) withoutSecure(schemas, entry) else entry }

private fun withoutSecure(schemas: List<Tree>, values: Map<*, *>): Map<*, *> {
    val out = LinkedHashMap<Any?, Any?>(values.size)
    for ((key, value) in values) {
        val name = key as? String
        val nodes = if (name != null) schemas.flatMap { resolveAll(it, name, null) } else emptyList()
        out[key] = when {
            nodes.any { it is Property<*> && it.isSecure } -> continue
            value is List<*> -> {
                val nested = nodes.filterIsInstance<Property<*>>().mapNotNull { TreeList.of(it) }.flatMap { it.schemas() }
                if (nested.any { hasSecure(it) }) withoutSecure(nested, value) else value
            }
            value is Map<*, *> -> {
                val sub = nodes.filterIsInstance<Tree>()
                if (sub.isNotEmpty()) withoutSecure(sub, value) else value
            }
            else -> value
        }
    }
    return out
}
