package org.polyfrost.oneconfig.api.config.v1

import org.apache.logging.log4j.LogManager
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.platform.v1.Platform
import java.util.ArrayDeque
import java.util.IdentityHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.function.BiFunction
import java.util.function.Consumer
import java.util.function.Predicate
import java.util.function.Supplier

public class TreeList<T> private constructor(
    private val newEntry: Supplier<out T>,
    private val entryTree: BiFunction<in T, Int, Tree>,
    private val defaults: Supplier<out List<T>>?,
) {
    private lateinit var prop: Property<List<T>>
    private var keys: List<Any?> = emptyList()
    private var trees: List<Tree> = emptyList()
    private val ids = AtomicInteger()

    public val property: Property<List<T>> get() = prop

    public val minEntries: Int get() = prop[MetaKeys.MIN]?.toInt()?.coerceAtLeast(0) ?: 0

    public val maxEntries: Int get() = prop[MetaKeys.MAX]?.toInt()?.takeIf { it > 0 } ?: Int.MAX_VALUE

    public val canReset: Boolean get() = defaults != null

    public fun entries(): List<T> = prop.get().orEmpty()

    public val size: Int get() = entries().size

    @Synchronized
    public fun trees(): List<Tree> {
        val entries = entries()
        if (entries.size != keys.size || entries.indices.any { entries[it] !== keys[it] }) {
            val pool = IdentityHashMap<Any?, ArrayDeque<Tree>>()
            keys.forEachIndexed { index, key -> pool.getOrPut(key) { ArrayDeque() }.addLast(trees[index]) }
            trees = entries.mapIndexed { index, entry -> pool[entry]?.pollFirst() ?: build(entry, index) }
            keys = ArrayList<Any?>(entries)
        }
        trees.forEachIndexed { index, tree -> tree[MetaKeys.TITLE] = title(index) }
        return trees
    }

    public fun tree(index: Int): Tree? = trees().getOrNull(index)

    public fun treeOf(entry: T): Tree? {
        val trees = trees()
        val index = keys.indexOfFirst { it === entry }
        return if (index < 0) null else trees[index]
    }

    public fun indexOf(entry: T): Int = entries().indexOfFirst { it === entry }

    public fun title(index: Int): String {
        val key = prop.getMetadata<Any?>(ENTRY_TITLE)?.toString()?.takeIf { it.isNotBlank() }
        val number = index + 1
        val i18n = Platform.i18n()
        if (key != null && i18n.hasTranslation(key)) return i18n.translateString(key, number)
        if (key == null && i18n.hasTranslation(DEFAULT_TITLE_KEY)) return i18n.translateString(DEFAULT_TITLE_KEY, number)
        val pattern = key ?: DEFAULT_TITLE
        return runCatching { pattern.format(number) }.getOrDefault(pattern)
    }

    public fun toggleOf(entry: T): Property<Boolean>? {
        val id = prop.getMetadata<Any?>(ENTRY_TOGGLE)?.toString()?.takeIf { it.isNotBlank() } ?: return null
        val toggle = treeOf(entry)?.let { findProperty(it, id) } ?: return null
        if (toggle.type != Boolean::class.javaPrimitiveType && toggle.type != Boolean::class.javaObjectType) return null
        return Property.recast(toggle)
    }

    public fun newEntry(): T = newEntry.get()

    public fun add(): Boolean {
        val entries = entries()
        if (entries.size >= maxEntries) return false
        return replace(entries.toMutableList().apply { add(newEntry.get()) })
    }

    public fun remove(index: Int): Boolean {
        val entries = entries()
        if (index !in entries.indices || entries.size <= minEntries) return false
        return replace(entries.filterIndexed { i, _ -> i != index })
    }

    public fun move(from: Int, to: Int): Boolean {
        val entries = entries().toMutableList()
        if (from !in entries.indices || to !in entries.indices || from == to) return false
        entries.add(to, entries.removeAt(from))
        return replace(entries)
    }

    public fun replace(entries: List<T>): Boolean = !prop.setReferential(bounded(entries))

    public fun reset(): Boolean {
        val fresh = defaults?.get() ?: return false
        return replace(fresh)
    }

    private fun bounded(entries: List<T>): ArrayList<T> {
        val out = ArrayList(entries)
        while (out.size < minEntries) out.add(newEntry.get())
        val max = maxEntries
        while (out.size > max) out.removeAt(out.lastIndex)
        return out
    }

    private fun build(entry: T, index: Int): Tree {
        val tree = try {
            entryTree.apply(entry, index)
        } catch (t: Throwable) {
            LOGGER.error("failed to build the settings of entry {} of list {}", index, prop.id, t)
            Tree.tree()
        }
        if (tree.id == null) tree.setID("entry" + ids.incrementAndGet())
        tree.addMetadata(SUBMENU, true)
        return tree
    }

    private fun findProperty(tree: Tree, id: String): Property<*>? {
        tree.getProp(id)?.let { return it }
        for (node in tree.map.values) {
            if (node is Tree && node.getMetadata<Boolean>(SUBMENU) != true) findProperty(node, id)?.let { return it }
        }
        return null
    }

    public companion object {
        public const val KEY: String = "treeList"
        public const val ENTRY_TITLE: String = "entryTitle"
        public const val ENTRY_TOGGLE: String = "entryToggle"

        private val LOGGER = LogManager.getLogger("OneConfig/Config")
        private const val SUBMENU = "submenu"
        private const val DEFAULT_TITLE_KEY = "oneconfig.list.entry"
        private const val DEFAULT_TITLE = "Entry %s"

        private val listeners = CopyOnWriteArrayList<Consumer<TreeList<*>>>()

        @JvmStatic
        @JvmOverloads
        @Suppress("UNCHECKED_CAST")
        public fun <T> property(
            id: String,
            title: Any?,
            description: Any?,
            getter: Supplier<List<T>>,
            setter: Consumer<List<T>>,
            newEntry: Supplier<out T>,
            entryTree: BiFunction<in T, Int, Tree>,
            defaults: Supplier<out List<T>>? = null,
        ): Property<List<T>> {
            val list = TreeList(newEntry, entryTree, defaults)
            val prop = Properties.functional(getter, setter, id, title, description, List::class.java as Class<List<T>>)
            list.prop = prop
            prop.addMetadata(KEY, list)
            prop[MetaKeys.VISUALIZER] = Visualizer.TreeListVisualizer::class.java
            prop.addCallback(Predicate { _ ->
                listeners.forEach { runCatching { it.accept(list) } }
                false
            })
            return prop
        }

        @JvmStatic
        public fun of(prop: Property<*>): TreeList<*>? = prop.getMetadata<Any?>(KEY) as? TreeList<*>

        @JvmStatic
        @ApiStatus.Internal
        public fun addChangeListener(listener: Consumer<TreeList<*>>) {
            listeners += listener
        }
    }
}
