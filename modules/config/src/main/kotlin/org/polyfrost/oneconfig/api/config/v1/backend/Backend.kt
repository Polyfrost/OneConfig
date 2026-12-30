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

package org.polyfrost.oneconfig.api.config.v1.backend

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.jetbrains.annotations.ApiStatus
import org.jetbrains.annotations.UnmodifiableView
import org.polyfrost.oneconfig.api.config.v1.Node
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.platform.v1.Platform
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.function.BiConsumer
import java.util.function.BooleanSupplier
import java.util.function.Function

/**
 * A backend is a storage system for ConfigTrees
 *
 * It handles getting and putting ConfigTrees and also serializing and deserializing them
 */
public abstract class Backend {
    private val tracked = ConcurrentHashMap<String, Tree>()
    private val saveGenerations = ConcurrentHashMap<String, Long>()
    private val loading = ThreadLocal<Loading?>()

    /**
     * Register the given config with the system
     *
     * This is a hybrid of the load and save methods depending on the state of the given tree
     *
     * New trees will be saved to the backend
     *
     * Existing trees will be loaded and have the backend data overwritten onto them
     *
     * NOTE do NOT use the parameter tree after this method is called because it may have been cleared
     *
     * Use the returned tree instead
     */
    public fun register(`in`: Tree): RegistrationResult = register(`in`) { save(it) }

    @ApiStatus.Internal
    public fun registerInBackground(`in`: Tree): RegistrationResult = register(`in`) { saveInBackground(it) { _, _ -> } }

    private inline fun register(`in`: Tree, store: (Tree) -> Unit): RegistrationResult {
        val id = `in`.id ?: throw IllegalArgumentException("ID must be set before registering")
        // warm storage lookup
        val current = tracked[id]

        // merging it into itself would clear it
        if (current === `in`) return RegistrationResult(current, RegistrationResult.MERGED)
        if (current != null) {
            // already tracked so merge the input data into the stored tree and return that one

            if (isUiOnly(current) && isUiOnly(`in`)) {
                if (isUiPlaceholder(current) && !isUiPlaceholder(`in`)) {
                    tracked.remove(id)
                    putSafe(`in`)
                    return RegistrationResult(`in`, RegistrationResult.NEW)
                }
                `in`.clear()
                return RegistrationResult(current, RegistrationResult.MERGED)
            }
            if (isUiOnly(current)) {
                tracked.remove(id)
                if (load(`in`)) {
                    return RegistrationResult(`in`, RegistrationResult.LOADED)
                }
                store(`in`)
                return RegistrationResult(`in`, RegistrationResult.NEW)
            }

            if (`in`.map.isEmpty()) return RegistrationResult(current, RegistrationResult.MERGED)
            LOGGER.info("performing tree merge between {} and {}", current.title, `in`.title)
            current.overwrite(`in`, true)
            // clear the old tree to prevent illegal usage
            `in`.clear()
            store(current)
            return RegistrationResult(current, RegistrationResult.MERGED)
        } else {
            if (isUiOnly(`in`)) {
                putSafe(`in`)
                return RegistrationResult(`in`, RegistrationResult.NEW)
            }
            // untracked so start tracking it and pull any data that exists in cold storage
            if (load(`in`)) {
                return RegistrationResult(`in`, RegistrationResult.LOADED)
            } else {
                store(`in`)
                return RegistrationResult(`in`, RegistrationResult.NEW)
            }
        }
    }

    /**
     * Load in a tree with the given ID
     *
     * Returns null if the tree does not exist
     */
    @Throws(Exception::class)
    protected abstract fun load0(id: String): Tree?

    /**
     * Load the tree with data stored in this backend
     *
     * @return true if the tree was modified by the load operation
     */
    public fun load(tree: Tree): Boolean {
        if (isUiOnly(tree)) {
            putSafe(tree)
            return true
        }
        if (tree.getMetadata<Any>("custom_save") != null) {
            putSafe(tree)
            return true
        }
        val id = tree.id ?: throw IllegalArgumentException("tree must be master (have a valid ID)")
        val t = try {
            load0(id)
        } catch (e: Exception) {
            LOGGER.error("error loading tree with ID {}!", id, e)
            null
        }
        val outer = loading.get()
        val current = Loading(tree)
        loading.set(current)
        try {
            beforeApply(tree, t)
            if (t != null) apply(tree, t)
        } finally {
            if (outer == null) loading.remove() else loading.set(outer)
        }
        if (current.saveRequested) saveInBackground(tree) { _, _ -> }
        return t != null
    }

    /**
     * Called when a tree is loaded, before the stored values are applied to it
     *
     * @param stored what is stored for the tree, or null if there is nothing
     */
    @ApiStatus.Internal
    protected open fun beforeApply(tree: Tree, stored: Tree?) {
    }

    private fun apply(tree: Tree, loaded: Tree) {
        loaded.get("reserved:overwritten")?.let { tree.put(it) }
        tree.overwrite(loaded, true)

        putSafe(tree)
    }

    /**
     * Load a tree with the given ID
     *
     * @return the tree or null if it could not be loaded or does not exist
     */
    public fun load(id: String): Tree? {
        try {
            return load0(id)
        } catch (e: Exception) {
            LOGGER.error("error loading tree with ID {}!", id, e)
            return null
        }
    }

    @Throws(Exception::class)
    protected abstract fun save0(tree: Tree): Boolean

    @ApiStatus.Internal
    @Throws(Exception::class)
    protected open fun saveInBackground0(tree: Tree, onFinished: BiConsumer<Boolean, Exception?>): Boolean {
        if (!save0(tree)) return false
        onFinished.accept(true, null)
        return true
    }

    /**
     * Save a tree with the given ID
     *
     * @return true if the tree was saved successfully
     * @throws IllegalArgumentException if no tree with the given ID is registered
     */
    public fun save(id: String?): Boolean {
        if (id == null) throw NullPointerException("id cannot be null")
        val tree = tracked[id] ?: throw IllegalArgumentException("no registered tree with ID " + id)
        return save(tree)
    }

    /**
     * Save all trees under the given path
     */
    public fun saveAll(matching: String?) {
        val m = Node.strv(matching) as String?
        if (m == null) {
            for (t in tracked.values) {
                save(t)
            }
        } else {
            for (t in tracked.values) {
                if (t.id?.startsWith(m) == true) {
                    save(t)
                }
            }
        }
    }

    /**
     * Save all trees registered to this backend
     */
    public fun saveAll() {
        saveAll(null)
    }

    /**
     * Save the provided tree to the backend
     *
     * If it is not registered when this is called it will be registered
     *
     * @return true if the tree was saved successfully
     * @throws IllegalStateException if the tree has become synchronized with the backend
     */
    public fun save(tree: Tree): Boolean = save(tree) { save0(tree) }

    @ApiStatus.Internal
    public fun saveInBackground(tree: Tree, onFinished: BiConsumer<Boolean, Exception?>) {
        var handedOver = false
        val saved = save(tree) { saveInBackground0(tree, onFinished).also { handedOver = it } }
        if (!handedOver) onFinished.accept(saved, if (saved) null else lastSaveFailure())
    }

    private inline fun save(tree: Tree, store: () -> Boolean): Boolean {
        val id = tree.id ?: throw IllegalArgumentException("tree must be master (have a valid ID)")
        // a callback saves the tree while only some of the stored values are applied, which would overwrite the others
        val current = loading.get()
        if (current?.tree === tree) {
            current.saveRequested = true
            return true
        }
        putSafe(tree)
        LAST_SAVE_FAILURE.remove()
        saveGenerations.merge(id, 1L, java.lang.Long::sum)
        try {
            val customSave = tree.getMetadata<Any>("custom_save")
            if (customSave != null) {
                if (customSave is Runnable) {
                    runCustomSave(tree, customSave)
                }
                return true
            }
            if (isUiOnly(tree)) return true
            return store()
        } catch (e: Exception) {
            LOGGER.error("error saving tree with ID {}!", tree.id, e)
            LAST_SAVE_FAILURE.set(e)
            return false
        } finally {
            saveGenerations.merge(id, 1L, java.lang.Long::sum)
        }
    }

    public fun lastSaveFailure(): Exception? = LAST_SAVE_FAILURE.get()

    @Throws(Exception::class)
    protected abstract fun delete0(tree: Tree): Boolean

    /**
     * Untrack and permanently delete the tree with the given ID
     */
    public fun delete(id: String?): Boolean = delete(id) { delete0(it) }

    @ApiStatus.Internal
    public fun deleteInBackground(id: String?): Boolean = delete(id) { deleteInBackground0(it) }

    @ApiStatus.Internal
    @Throws(Exception::class)
    protected open fun deleteInBackground0(tree: Tree): Boolean = delete0(tree)

    private inline fun delete(id: String?, remove: (Tree) -> Boolean): Boolean {
        if (id == null) throw NullPointerException("id cannot be null")
        val tree = tracked.remove(id) ?: return false
        requireNotNull(tree.id) { "tree must be master (have a valid ID)" }
        try {
            return remove(tree)
        } catch (e: Exception) {
            LOGGER.error("error deleting tree with ID {}!", tree.id, e)
            return false
        }
    }

    /**
     * Stops tracking a tree without deleting its stored data.
     */
    @ApiStatus.Internal
    public fun unregister(id: String?): Tree? {
        if (id == null) throw NullPointerException("id cannot be null")
        return tracked.remove(id)
    }

    public open fun exists(id: String?): Boolean {
        if (id == null) return false
        return tracked.containsKey(id)
    }

    public operator fun get(id: String?): Tree? {
        if (id == null) return null
        val loader = Function<String, Tree?> { key -> load(key)?.also { if (it.id == null) it.setID(key) } }
        // returning null leaves the ID untracked, which the signature doesn't mention
        @Suppress("UNCHECKED_CAST")
        return tracked.computeIfAbsent(id, loader as Function<String, Tree>)
    }

    public val trees: @UnmodifiableView Collection<Tree>
        get() = Collections.unmodifiableCollection(tracked.values)

    protected fun canUpdate(id: String?): Boolean {
        val tree = if (id == null) null else tracked[id]
        return tree != null && !isUiOnly(tree) && tree.getMetadata<Any>("custom_save") == null
    }

    /**
     * Request that the tree with the given ID needs to be updated for example when the file has been edited externally
     */
    @ApiStatus.Experimental
    protected open fun requestUpdate(id: String) {
        requestUpdate(id) { true }
    }

    // trees are compared by identity to spot a replaced one
    protected open fun requestUpdate(id: String?, isActive: BooleanSupplier) {
        if (id == null) throw NullPointerException("id cannot be null")
        if (!isActive.asBoolean) return
        val tree = tracked[id]
        if (tree == null) {
            LOGGER.warn("can't update: no registered tree with ID {}", id)
            return
        }
        if (isUiOnly(tree) || tree.getMetadata<Any>("custom_save") != null) return
        val saveGeneration: Long = saveGenerations.getOrDefault(id, 0L)
        val loaded = load(id) ?: return
        Platform.screen().runOnUiThread {
            if (isActive.asBoolean && tracked[id] === tree &&
                    saveGenerations.getOrDefault(id, 0L) == saveGeneration) apply(tree, loaded)
        }
    }

    /**
     * Explicitly mark a tree as corrupted
     *
     * The given tree if present will be untracked by this backend
     * this method is also automatically called when a tree fails to load (implementation specific operation)
     *
     * @param id the ID of the tree to mark as corrupted
     * @return true if the tree was marked as corrupted or false if the tree was not found
     */
    @ApiStatus.Experimental
    public fun corrupt(id: String): Boolean {
        val t = tracked.remove(id) ?: return false
        return corrupt0(t)
    }

    protected abstract fun corrupt0(t: Tree): Boolean

    // trees are compared by identity to spot a replaced one
    protected open fun putSafe(`in`: Tree) {
        // the tree must either be new or be the exact same instance as the one already stored
        // anything else means the backend has desynced
        val id = `in`.id ?: throw NullPointerException("tree must have an ID")
        val out = tracked.put(id, `in`) ?: return
        check(out === `in`) { "Backend desync detected for tree " + `in`.id }
    }

    private class Loading(val tree: Tree) {
        var saveRequested = false
    }

    public class RegistrationResult public constructor(@JvmField public val tree: Tree, @JvmField public val state: Byte) {

        public fun get(): Tree = tree

        public companion object {
            /**
             * This tree has never been registered before or could not be found in the backend storage
             */
            public const val NEW: Byte = 0
            /**
             * This tree has been seen before by the backend so data has been loaded into it from the backend storage
             */
            public const val LOADED: Byte = 1
            /**
             * This tree was already registered to the active system and has been merged with the input tree
             */
            public const val MERGED: Byte = 2
        }
    }

    public companion object {
        @JvmField protected val LOGGER: Logger = LogManager.getLogger("OneConfig/Config")
        /**
         * Trees marked with this metadata are listed in the UI only such as Mod Menu compat entries
         *
         * They are tracked in memory but never loaded from or written to backend storage
         */
        public const val UI_ONLY_METADATA: String = "ui_only"
        public const val UI_PLACEHOLDER_METADATA: String = "ui_placeholder"
        public const val CUSTOM_SAVE_TRACKED_METADATA: String = "custom_save_tracked"
        public const val CUSTOM_SAVE_DIRTY_METADATA: String = "custom_save_dirty"

        private fun isUiOnly(tree: Tree): Boolean = tree.getMetadata<Any>(UI_ONLY_METADATA) == true

        private fun isUiPlaceholder(tree: Tree): Boolean = tree.getMetadata<Any>(UI_PLACEHOLDER_METADATA) == true

        private fun runCustomSave(tree: Tree, customSave: Runnable) {
            val tracked = tree.getMetadata<Any>(CUSTOM_SAVE_TRACKED_METADATA) == true
            if (tracked && tree.getMetadata<Any>(CUSTOM_SAVE_DIRTY_METADATA) != true) return
            customSave.run()
            if (tracked) tree.removeMetadata(CUSTOM_SAVE_DIRTY_METADATA)
        }

        private val LAST_SAVE_FAILURE = ThreadLocal<Exception?>()
    }
}
