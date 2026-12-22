/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.config.v1

import org.jetbrains.annotations.ApiStatus
import org.jetbrains.annotations.Contract
import org.jetbrains.annotations.UnmodifiableView
import java.io.Serializable
import java.util.Collections
import java.util.function.BiConsumer
import java.util.function.Function
import java.util.stream.Collectors

/**
 * The Tree class represents a tree structure that contains properties and other trees as children
 *
 * It provides methods to access and modify and compare the tree and its elements
 */
// public members are used by mods outside OneConfig
// hashCode is final in Node, and nothing relies on a fixed serial form
@Suppress("unused", "EqualsWithHashCodeExist", "SerialVersionUIDInSerializableClass")
public open class Tree public constructor(
    id: String?,
    title: Any?,
    description: Any?,
    items: Map<String, @JvmSuppressWildcards Node>?,
) : Node(id, title, description), Serializable {
    private val theMap: LinkedHashMap<String, Node> = if (items != null) LinkedHashMap(items) else LinkedHashMap()

    @JvmField public val map: @UnmodifiableView Map<String, Node> = Collections.unmodifiableMap(theMap)

    // a node without an ID sits under a null key
    @Suppress("UNCHECKED_CAST")
    private inline val nullableKeys: LinkedHashMap<String?, Node> get() = theMap as LinkedHashMap<String?, Node>

    public open fun put(vararg nodes: Node): Tree {
        for (n in nodes) {
            put(n)
        }
        return this
    }

    // nodes are compared by identity to find the one being replaced
    public open fun put(n: Node): Tree {
        val old = nullableKeys[n.id]
        if (old === n) return this
        if (old != null) {
            n.overwrite(old, false)
        }
        nullableKeys[n.id] = n
        return this
    }

    @ApiStatus.Experimental
    public open fun remove(id: String): Node? = theMap.remove(id)

    public open operator fun set(id: String, n: Node): Tree {
        if (n.id == null) n.setID(id)
        else if (id != n.id) {
            //noinspection DataFlowIssue
            n.setID(null)
            n.setID(id)
        }
        put(n)
        return this
    }

    public open operator fun get(id: String?): Node? = nullableKeys[id]

    public open operator fun get(vararg id: String?): Node? {
        var t: Tree = this
        var n: Node? = null
        for (s in id) {
            n = t.get(s)
            if (n is Tree) t = n
            else return n
        }
        return n
    }

    public open operator fun get(id: Iterable<String>): Node? {
        var t: Tree = this
        var n: Node? = null
        for (s in id) {
            n = t.get(s)
            if (n is Tree) t = n
            else return n
        }
        return n
    }

    public open fun getChild(vararg id: String?): Tree? {
        val n = get(*id)
        return n as? Tree
    }

    public open fun getChild(id: String?): Tree? {
        val n = get(id)
        return n as? Tree
    }

    public open fun getOrPutChild(id: String?): Tree {
        var n: Tree? = getChild(id)
        if (n == null) {
            n = Tree(id, null, null, null)
            put(n)
        }
        return n
    }

    public open fun getProp(vararg id: String?): Property<*>? {
        val n = get(*id)
        return n as? Property<*>
    }

    public open fun getProp(id: String?): Property<*>? {
        val n = get(id)
        return n as? Property<*>
    }

    public open fun onAll(action: BiConsumer<String, Node>) {
        visitAll(this, action)
    }

    public open fun onAllProps(action: BiConsumer<String, Property<*>>) {
        visitAllProps(this, action)
    }

    override fun equals(other: Any?): Boolean {
        if (other == null) return false
        if (other === this) return true
        if (other !is Tree) return false
        return this.theMap.size == other.theMap.size && this.id == other.id
    }

    /**
     * Check if the tree contents equal another tree
     *
     * This checks the values and children of the tree
     *
     * @param other the tree to check against
     * @return whether the trees are equal
     */
    override fun deepEquals(other: Any?): Boolean {
        if (!equals(other)) return false
        val that = other as Tree
        for (e in this.theMap.entries) {
            val n = that.get(e.key)
            if (n == null) {
                return false
            }
            if (!e.value.deepEquals(n)) {
                return false
            }
        }
        return true
    }

    /**
     * Overwrite this tree with the supplied tree using the keyMapper to map between key names from old to new if needed
     *
     * @param with      the tree to overwrite with
     * @param keyMapper the key mapper function to use
     */
    public open fun overwrite(with: Tree, keyMapper: Function<String, String>, preserveMissingOptions: Boolean, skipOverwritten: Boolean, root: Tree?) {
        overwriteTree(this, with, keyMapper, preserveMissingOptions, skipOverwritten, root)
    }

    override fun overwrite(with: Node, preserveMissingOptions: Boolean, skipOverwritten: Boolean, root: Tree?) {
        require(with is Tree) { "Cannot overwrite a tree with a non-tree node!" }
        require(!skipOverwritten || root != null) { "Cannot mark overwritten without a root tree!" }
        val migrationMap = getMetadata<Map<String, String>>("migrationMap")
        if (migrationMap == null) {
            overwriteTree(this, with, null, preserveMissingOptions, skipOverwritten, root)
        } else {
            overwriteTree(this, with, Function { migrationMap[it] }, preserveMissingOptions, skipOverwritten, root)
        }
    }

    /**
     * Unpack this tree into a map of objects containing either more Maps or the values of the properties of this tree
     */
    public open fun unpack(): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>(theMap.size)
        unpackInto(out, this)
        return out
    }

    override fun toString(): String {
        val sb = StringBuilder(72)
        sb.append("Tree(id=").append(id)
        if (title != null) sb.append(", title=").append(title)
        if (description != null) sb.append(", description=").append(description)
        sb.append(", theMap=").append(theMap.entries.stream().map { entry -> entry.key + "=" + entry.value.toString() }.collect(Collectors.joining(",", "{", "}")))
        sb.append(", size=").append(theMap.size).append(')')
        return sb.toString()
    }

    public open fun contentToString(): String {
        val sb = StringBuilder(128)
        appendContent(sb, 0, this)
        return sb.toString()
    }

    /**
     * Clear this tree of all its members
     *
     * This function is used internally to discard trees to prevent illegal usage of 'dead' trees
     */
    @ApiStatus.Internal
    public open fun clear() {
        theMap.clear()
        clearMetadata()
    }

    public companion object {

        private val OVERWRITE_FAILURES = ThreadLocal<MutableList<String>>()

        @JvmStatic
        public fun beginFailureCollection() {
            OVERWRITE_FAILURES.set(ArrayList<String>(2))
        }

        @JvmStatic
        public fun endFailureCollection(): List<String> {
            val out = OVERWRITE_FAILURES.get()
            OVERWRITE_FAILURES.remove()
            return out ?: Collections.emptyList()
        }

        @ApiStatus.Experimental
        @JvmStatic
        public fun collectFailures(action: Runnable): List<String> {
            beginFailureCollection()
            try {
                action.run()
            } catch (t: Throwable) {
                endFailureCollection()
                throw t
            }
            return endFailureCollection()
        }

        private fun visitAll(t: Tree, action: BiConsumer<String, Node>) {
            for (e in t.theMap.entries) {
                action.accept(e.key, e.value)
            }
        }

        private fun visitAllProps(t: Tree, action: BiConsumer<String, Property<*>>) {
            for (e in t.theMap.entries) {
                if (e.value is Property<*>) action.accept(e.key, e.value as Property<*>)
            }
        }

        private fun overwriteTree(
            self: Tree,
            `in`: Tree,
            keyMapper: Function<String, out String?>?,
            preserveMissingOptions: Boolean,
            skipOverwritten: Boolean,
            root: Tree?,
        ) {
            var overwritten: Node? = null
            if (root != null) {
                overwritten = root.get("reserved:overwritten")
            }
            for (from in `in`.theMap.entries) {
                val key = if (keyMapper == null) from.key else keyMapper.apply(from.key)
                val own = self.get(key)
                val that = from.value
                if (own == null) {
                    // asm: node was removed so only re-add it when preserving
                    if (preserveMissingOptions) {
                        self.put(that)
                    }
                    continue
                }
                var scope: Tree? = root
                if (own is Tree) {
                    if (skipOverwritten && overwritten is Tree && overwritten.get(that.id) != null) {
                        continue
                    }
                    if (that is Tree) {
                        // also marks this tree; its children are marked inside it, as IDs are only unique among siblings
                        if (root != null) scope = root.getOrPutChild("reserved:overwritten").getOrPutChild(that.id)
                        overwriteTree(own, that, keyMapper, preserveMissingOptions, skipOverwritten, scope)
                        own.addMetadata(that.metadata)
                    }
                    // do not attempt to overwrite a tree with a property
                    else continue
                }
                val failures = OVERWRITE_FAILURES.get()
                if (failures != null) {
                    try {
                        own.overwrite(that, preserveMissingOptions, skipOverwritten, scope)
                    } catch (e: Throwable) {
                        if (own is Property<*> && own.keepUnappliedStoredValue(that)) {
                            LOGGER.warn("failed to apply stored value for '{}' (incompatible or corrupted); using its default and keeping the stored value", key, e)
                        } else {
                            LOGGER.error("failed to apply stored value for '{}' (incompatible or corrupted); resetting it to its default", key, e)
                            failures.add(from.key)
                        }
                    }
                } else {
                    own.overwrite(that, preserveMissingOptions, skipOverwritten, scope)
                }
            }
        }

        private fun unpackInto(out: MutableMap<String, Any?>, t: Tree) {
            for (e in t.theMap.entries) {
                val n = e.value
                if (n is Tree) {
                    val sub = LinkedHashMap<String, Any?>(n.theMap.size)
                    unpackInto(sub, n)
                    out[e.key] = sub
                } else {
                    val p = n as Property<*>
                    if (p.type === Void::class.java) continue
                    out[e.key] = p.get()
                }
            }
        }

        private fun appendContent(sb: StringBuilder, depth: Int, t: Tree) {
            sb.repeat("\t", Math.max(0, depth))
            sb.append(t.title).append(":\n")
            for (e in t.theMap.entries) {
                if (e.value is Property<*>) {
                    sb.repeat("\t", Math.max(0, depth + 1))
                    sb.append(e.value).append('\n')
                } else {
                    appendContent(sb, depth + 1, e.value as Tree)
                }
            }
        }

        @JvmStatic
        public fun tree(): Tree = Tree(null, null, null, null)

        @Contract("_, -> new")
        @JvmStatic
        public fun tree(id: String?): Tree = Tree(id, null, null, null)

        /**
         * Create a new builder from the given tree
         *
         * This will copy all the data from the tree into the builder
         */
        @Contract("_ -> new")
        @JvmStatic
        public fun tree(src: Tree): Tree = Tree(src.id, src.title, src.description, src.theMap)

        /**
         * Figure out what the path from the given root to the given node is
         */
        @JvmStatic
        public fun evaluatePath(root: Tree?, node: Node?): String? {
            if (node == null || root == null) return null
            val sb = StringBuilder(32)
            findPath(sb, root, node)
            return sb.toString()

        }

        // nodes are compared by identity to find the one being replaced
            private fun findPath(sb: StringBuilder, root: Tree, node: Node): Boolean {
            if (root === node) {
                if (sb.isNotEmpty()) sb.append('.')
                sb.append(node.id)
                return true
            }
            for (e in root.theMap.entries) {
                if (e.value === node) {
                    if (sb.isNotEmpty()) sb.append('.')
                    sb.append(e.key)
                    return true
                }
                if (e.value is Tree) {
                    val found = findPath(sb, e.value as Tree, node)
                    if (found) {
                        sb.append('.').append(e.key)
                        return true
                    }
                }
            }
            return false
        }
    }
}
