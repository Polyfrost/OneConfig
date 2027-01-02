package org.polyfrost.oneconfig.api.config.v1

import org.apache.logging.log4j.LogManager
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.utils.v1.WrappingUtils
import java.util.ArrayDeque
import java.util.IdentityHashMap
import java.util.Locale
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
    createProperty: (TreeList<T>) -> Property<List<T>>,
) {
    private var keys: List<Any?> = emptyList()
    private var trees: List<Tree> = emptyList()
    private val ids = AtomicInteger()
    private var seen: List<Any?> = emptyList()
    private val loaded = IdentityHashMap<Any?, Tree>()
    private val changeListeners = CopyOnWriteArrayList<Runnable>()
    private val entryClass: Class<*> by lazy { newEntry.get()?.javaClass ?: Any::class.java }
    private val prop: Property<List<T>> = createProperty(this)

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
            trees = entries.mapIndexed { index, entry -> pool[entry]?.pollFirst() ?: loaded.remove(entry) ?: build(entry, index) }
            keys = ArrayList<Any?>(entries)
            loaded.clear()
        }
        trees.forEachIndexed { index, tree -> tree[MetaKeys.TITLE] = title(index) }
        return trees
    }

    @JvmName("builtTrees")
    @Synchronized
    internal fun builtTrees(): List<Tree> = trees + loaded.values

    /**
     * Notices that the entries changed without going through [property], such as a mod replacing its list after
     * loading a preset, and tells the listeners. Returns whether they changed since the last time this looked
     */
    public fun pollChanges(): Boolean {
        synchronized(this) {
            val entries = entries()
            if (sameEntries(entries, seen)) return false
            seen = ArrayList<Any?>(entries)
        }
        notifyChanged()
        return true
    }

    /** [listener] runs after the entries change through [property] or when [pollChanges] notices a change */
    public fun addListener(listener: Runnable) {
        changeListeners += listener
    }

    public fun removeListener(listener: Runnable) {
        changeListeners -= listener
    }

    private fun notifyChanged() {
        changeListeners.forEach { runCatching { it.run() }.onFailure { t -> LOGGER.error("tree list {} listener failed", prop.id, t) } }
        listeners.forEach { runCatching { it.accept(this) } }
    }

    public fun tree(index: Int): Tree? = trees().getOrNull(index)

    internal fun entryType(): Class<*> = entryClass

    internal fun anyLiveSchema(seen: MutableSet<Any>, predicate: (Tree) -> Boolean): Boolean {
        for ((index, entry) in entries().withIndex()) {
            val visit = entry?.let { LiveVisit(entryTree.javaClass, prop.id, it) }
            if (visit != null && !seen.add(visit)) return true
            try {
                if (predicate(schemaFor(index, entry))) return true
            } finally {
                if (visit != null) seen.remove(visit)
            }
        }
        return false
    }

    private class LiveVisit(private val builder: Class<*>, private val id: String?, private val entry: Any) {
        override fun equals(other: Any?): Boolean =
            other is LiveVisit && builder === other.builder && id == other.id && entry === other.entry

        override fun hashCode(): Int =
            31 * (31 * System.identityHashCode(builder) + (id?.hashCode() ?: 0)) + System.identityHashCode(entry)
    }

    internal fun sampleSchema(): Tree = build(newEntry.get(), 0)

    internal fun schemas(): List<Tree> {
        val entries = entries()
        if (entries.isEmpty()) return listOf(sampleSchema())
        return entries.mapIndexed(::schemaFor)
    }

    private fun schemaFor(index: Int, entry: T): Tree =
        synchronized(this) {
            trees.getOrNull(index)?.takeIf { keys.getOrNull(index) === entry }
                ?: trees.getOrNull(keys.indexOfFirst { it === entry })
        } ?: build(entry, index)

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
        return runCatching { pattern.format(Locale.getDefault(Locale.Category.FORMAT), number) }.getOrDefault(pattern)
    }

    public fun toggleOf(entry: T): Property<Boolean>? = treeOf(entry)?.let(::entryToggle)

    /** The [entry toggle][ENTRY_TOGGLE] in the settings of the entry that [tree] was built for */
    public fun entryToggle(tree: Tree): Property<Boolean>? {
        val id = prop.getMetadata<Any?>(ENTRY_TOGGLE)?.toString()?.takeIf { it.isNotBlank() } ?: return null
        val toggle = findProperty(tree, id) ?: return null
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
        tree.addMetadata(KEY, this)
        Config.captureDefaults(tree)
        return tree
    }

    /**
     * [entries] as the plain maps config files and share codes hold: the values of the settings in each entry's tree,
     * read back by [coerce]
     */
    @ApiStatus.Internal
    // the list holds entries of this TreeList's type
    @Suppress("UNCHECKED_CAST")
    public fun encode(entries: Any): Any? {
        val list = entries as? List<*> ?: return null
        return list.mapIndexedNotNull { index, entry ->
            when (entry) {
                null -> null
                is Map<*, *> -> entry
                else -> values(synchronized(this) { trees.getOrNull(keys.indexOfFirst { it === entry }) } ?: build(entry as T, index))
            }
        }
    }

    /**
     * Config files hold the entries as plain maps of their settings. Each becomes a fresh [newEntry] whose tree loads
     * those values the way any config loads, so the file never picks a class to create. Its tree keeps the defaults
     * [newEntry] made and is reused once the list holds the entry
     */
    // serialized config data is untyped
    @Suppress("UNCHECKED_CAST")
    private fun coerce(value: List<T>?): List<T>? {
        if (value == null || value.none(::isFileData)) return value
        return value.mapIndexedNotNull { index, element ->
            when {
                element is Map<*, *> -> try {
                    newEntry.get().also { entry ->
                        val tree = build(entry, index)
                        tree.overwrite(stored(tree, element), true, false, null)
                        synchronized(this) { loaded[entry] = tree }
                    }
                } catch (t: Throwable) {
                    LOGGER.error("dropped an entry of list {} that could not be read as {}", prop.id, entryClass.name, t)
                    null
                }
                isFileData(element) -> {
                    LOGGER.error("dropped an entry of list {} that is a {} instead of a {}", prop.id, element?.javaClass?.name, entryClass.name)
                    null
                }
                else -> element
            }
        }
    }

    /** Plain data from a config file or share code rather than an entry the mod made */
    private fun isFileData(element: Any?): Boolean =
        !entryClass.isInstance(element) && (element is Map<*, *> || element is List<*> || WrappingUtils.isSimpleObject(element))

    private fun values(tree: Tree): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        for ((id, node) in tree.map) {
            when (node) {
                is Tree -> out[id] = values(node)
                is Property<*> -> {
                    if (node.type == Void::class.java) continue
                    val value = node.get() ?: continue
                    out[id] = of(node)?.encode(value)
                        ?: if (!WrappingUtils.isSimpleObject(value) && ObjectSerializer.isSerializable(value)) ObjectSerializer.INSTANCE.serialize(value, true) else value
                }
            }
        }
        return out
    }

    /** [saved] as a tree of plain properties for [live] to overwrite itself with, objects read as their setting's type */
    // serialized config data is untyped
    @Suppress("UNCHECKED_CAST")
    private fun stored(live: Tree, saved: Map<*, *>): Tree {
        val out = Tree.tree(live.id)
        for ((key, raw) in saved) {
            if (key !is String || raw == null) continue
            when (val node = live[key]) {
                is Tree -> if (raw is Map<*, *>) out.put(stored(node, raw))
                is Property<*> -> {
                    val type = WrappingUtils.getWrapped(node.type)
                    val value = if (raw !is Map<*, *> || of(node) != null || Map::class.java.isAssignableFrom(type)) raw else try {
                        ObjectSerializer.INSTANCE.deserializeAs(raw as Map<String, Any?>, type)
                    } catch (t: Throwable) {
                        LOGGER.error("could not read setting {} of an entry of list {} as {}", key, prop.id, type.name, t)
                        continue
                    }
                    out.put(Properties.simple(key, null, null, value))
                }
            }
        }
        return out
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

        /**
         * A list setting whose entries each open their own settings page
         *
         * [entryTree] builds the settings of one entry, bound to that entry. Its tree is kept for as long as the entry
         * is in the list, also when it moves, so the index it is given is only where the entry was when it was built:
         * don't put it into ids, titles or anything else that has to follow the entry. [entryTitle][ENTRY_TITLE]
         * names entries by their current position
         *
         * [newEntry] makes the entry the add button inserts. Only the settings in an entry's tree are saved: loading
         * makes a new entry and sets its tree to the saved values, so state that isn't a setting there starts as
         * [newEntry] made it. [defaults] makes a fresh list for reset, or leaves the list without one when null
         *
         * Use [setReferential][Property.setReferential] on the returned property to change the list so open screens
         * see it straight away. A list the mod swaps on its own is picked up within a frame while it is on screen
         */
        @JvmStatic
        @JvmOverloads
        // the option's value type is only known at runtime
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
            // a null still reaches the mod as before, the cast only widens the type
            val nullable = setter as Consumer<List<T>?>
            val list = TreeList(newEntry, entryTree, defaults) { list ->
                Properties.functional(getter, { value -> nullable.accept(list.coerce(value)) }, id, title, description, List::class.java as Class<List<T>>)
            }
            val prop = list.prop
            prop.addMetadata(KEY, list)
            prop[MetaKeys.VISUALIZER] = Visualizer.TreeListVisualizer::class.java
            prop.addCallback(Predicate { _ ->
                synchronized(list) { list.seen = ArrayList<Any?>(list.entries()) }
                list.notifyChanged()
                false
            })
            return prop
        }

        private fun sameEntries(a: List<Any?>, b: List<Any?>): Boolean = a.size == b.size && a.indices.all { a[it] === b[it] }

        @JvmStatic
        public fun of(prop: Property<*>): TreeList<*>? = prop.getMetadata<Any?>(KEY) as? TreeList<*>

        /** The list whose entry [tree] holds the settings of */
        @JvmStatic
        public fun ofEntry(tree: Tree): TreeList<*>? = tree.getMetadata<Any?>(KEY) as? TreeList<*>

        @JvmStatic
        @ApiStatus.Internal
        public fun addChangeListener(listener: Consumer<TreeList<*>>) {
            listeners += listener
        }
    }
}
