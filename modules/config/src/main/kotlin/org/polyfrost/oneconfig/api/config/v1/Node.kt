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

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.jetbrains.annotations.Contract
import org.jetbrains.annotations.UnmodifiableView
import org.jetbrains.annotations.VisibleForTesting
import java.util.function.Supplier

// subclasses define equals, and equal nodes share the id that hashCode uses
@Suppress("EqualsWithHashCodeExist")
public abstract class Node public constructor(id: String?, title: Any?, description: Any?) {
    @Transient @JvmField public var description: Any? = null
    @Transient private var nodeId: String? = null
    @Transient private var nodeTitle: Any? = null
    @Transient private var data: MutableMap<String, Any>? = null

    init {
        this.nodeId = strv(id) as String?
        this.nodeTitle = strv(title)
        this.description = strv(description)
    }

    /**
     * The ID of this node, or null while it has none.
     */
    public open fun getID(): String? = nodeId

    /**
     * Kotlin's name for [getID] and [setID].
     */
    @get:JvmSynthetic
    @set:JvmSynthetic
    public var id: String?
        get() = getID()
        set(value) {
            setID(value)
        }

    /**
     * The title of this node, which can only be set once.
     */
    public open var title: Any?
        get() = nodeTitle
        set(value) {
            val trimmed = strv(value) ?: throw IllegalArgumentException("title cannot be null or empty")
            if (nodeTitle != null) {
                if (nodeTitle == trimmed) return
                throw IllegalArgumentException("title is already set")
            }
            nodeTitle = trimmed
        }

    public val metadata: @UnmodifiableView Map<String, Any>?
        get() = data

    private fun writableData(capacity: Int): MutableMap<String, Any> = data ?: HashMap<String, Any>(capacity).also { data = it }

    /**
     * Set the ID of this node
     *
     * The ID is used solely by the backend to identify it and may only contain alphanumeric characters and underscores
     * note that this operation is permanent and cannot be undone or changed
     */
    public open fun setID(id: String?) {
        //noinspection ConstantValue
        if (id == null) {
            nodeId = null
            return
        }
        check(nodeId == null) { "ID is already set" }
        val s = id.trim { it <= ' ' }.replace(Regex("[^\\w\$\\-./\\\\]"), "_")
        require(s.isNotEmpty()) { "ID cannot be empty (or contain only whitespace)" }
        nodeId = s
    }

    internal fun replaceTitle(title: Any?) {
        nodeTitle = strv(title)
    }

    public fun addMetadata(key: String, value: Any?) {
        if (value == null || value == "") return
        if (key == "title") {
            nodeTitle = strv(value.toString())
            return
        }
        if (key == "description") {
            this.description = strv(value.toString())
            return
        }
        writableData(4)[key] = value
    }

    public fun addMetadata(metadata: Map<String, @JvmSuppressWildcards Any>?) {
        if (metadata == null) return
        writableData(metadata.size)
        for (entry in metadata.entries) {
            addMetadata(entry.key, entry.value)
        }
    }

    public fun removeMetadata(key: String): Boolean {
        val data = data ?: return false
        val res = data.remove(key) != null
        if (data.isEmpty()) this.data = null
        return res
    }

    /**
     * Return some metadata attached to this node
     *
     * @param key the key of the metadata
     * @param M the type of the metadata
     * @return the metadata or null if it does not exist
     * @throws ClassCastException if the metadata is not of the expected type M
     */
    // metadata is stored untyped, and the caller names the type it stored
    @Suppress("UNCHECKED_CAST")
    public fun <M> getMetadata(key: String): M? {
        val data = data ?: return null
        return data[key] as M?
    }

    /**
     * Return some metadata attached to this node or put def if it is not present
     *
     * @param key the key of the metadata
     * @param def the default value to put if there currently is no metadata on this value
     * @param M the type of the metadata
     * @return the metadata or null if it does not exist
     */
    // metadata is stored untyped, and the caller names the type it stored
    @Suppress("UNCHECKED_CAST")
    public fun <M> getOrPutMetadata(key: String, def: Supplier<M>): M {
        return writableData(4).computeIfAbsent(key) { _ -> def.get() as Any } as M
    }

    /**
     * Consume some metadata attached to this node meaning it will be removed
     *
     * @param key the key of the metadata
     * @param M the type of the metadata
     * @return the metadata or null if it does not exist
     */
    // metadata is stored untyped, and the caller names the type it stored
    @Suppress("UNCHECKED_CAST")
    public fun <M> consumeMetadata(key: String): M? {
        val data = data ?: return null
        return data.remove(key) as M?
    }

    protected fun clearMetadata() {
        data?.clear()
        data = null
    }

    public fun hasMetadata(): Boolean = data != null

    public open fun overwrite(with: Node, preserveMissingOptions: Boolean) {
        overwrite(with, preserveMissingOptions, false, null)
    }

    /**
     * Overwrite all data in this node with the data from another node
     *
     * - For a node all metadata will be copied from the input onto this and any duplicate keys will be overwritten
     * - For a [Property] the value and callbacks and display conditions are copied onto this
     * - For a [Tree] all children and properties will be overwritten if they are present and this operation is recursive
     *
     *
     * @param with the node to overwrite this with
     * @param preserveMissingOptions if true then any properties missing in THIS tree that are present in the input tree will be added to this tree
     * @param skipOverwritten **DEPENDS ON PARAM "ROOT" BEING NOT NULL** skips being overwritten if a child node has already been marked as overwritten in the root tree
     * @param root The root tree used to mark overwritten nodes for skipOverwritten
     *
     *             May be null if skipOverwritten is false
     */
    public abstract fun overwrite(with: Node, preserveMissingOptions: Boolean, skipOverwritten: Boolean, root: Tree?)

    // public API that mods already use, so it keeps its shape
    @VisibleForTesting
    @Contract(pure = true)
    public abstract fun deepEquals(other: Any?): Boolean

    final override fun hashCode(): Int = id?.hashCode() ?: System.identityHashCode(this)

    public companion object {
        @JvmField protected val LOGGER: Logger = LogManager.getLogger("OneConfig/Config")

        /**
         * validate and trim the given string returning null if it is empty
         */
        @Contract("null -> null")
        @JvmStatic
        public fun strv(s: Any?): Any? {
            if (s == null) return null
            if (s !is String) return s
            val s1 = s.trim { it <= ' ' }
            if (s1.isEmpty()) return null
            return s1
        }
    }
}
