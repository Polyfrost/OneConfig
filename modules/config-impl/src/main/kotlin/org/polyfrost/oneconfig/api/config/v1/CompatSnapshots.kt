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
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.utils.v1.Multithreading
import java.io.IOException
import java.util.TreeMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.function.BiConsumer
import java.util.function.BooleanSupplier
import java.util.function.Consumer
import java.util.regex.Pattern
import java.lang.reflect.Array as ReflectArray

@ApiStatus.Internal
public class CompatSnapshots private constructor() : ConfigManager.ProfileChangeListener {

    private val store = CompatSnapshotStore()
    private val baselineStore = CompatSnapshotStore(CompatSnapshotStore.BASELINE_FILE_NAME)
    private val known = ConcurrentHashMap<String, Tree>()
    private val defaults = ConcurrentHashMap<String, MutableMap<String, Any>>()
    // every tree seen since the game started, even if it is gone now
    private val seen = ConcurrentHashMap.newKeySet<String>()
    @Volatile private var switched = false
    // the one active until the first switch, whose values a config still has when it is first seen later on. Null once deleted
    @Volatile private var firstProfile: String? = null
    @Volatile private var dispatcher: Consumer<Runnable> = Consumer<Runnable> { it.run() }
    @Volatile private var currentProfile: String? = null
    private val waitingSaves = LinkedHashSet<String>()
    private val saveLock = Any()
    @Volatile private var writesDirectly = false

    private fun register0(tree: Tree): Tree {
        tree.addMetadata(Backend.UI_ONLY_METADATA, true)
        dropStaleRegistration(tree.id)
        return track0(ConfigManager.active().register(tree).get())
    }

    private fun track0(reg: Tree): Tree {
        reg.addMetadata(TAG, true)
        if (reg.getMetadata<Any>("custom_save") != null) {
            reg.addMetadata(Backend.CUSTOM_SAVE_TRACKED_METADATA, true)
        }
        known[idOf(reg)] = reg
        val profile = ConfigManager.activeProfile()
        if (currentProfile == null) currentProfile = profile
        val owner = firstProfile
        val late = seen.add(idOf(reg)) && switched && owner != profile
        captureDefaults(reg)
        wire(reg)
        dispatcher.accept {
            try {
                val replaceLive = late && (owner == null || !store.hasLoadFailure(owner))
                if (replaceLive && owner != null) {
                    captureAll(reg, owner, neverApplied = true)
                    // the live values are the only copy until then
                    flushForLifecycle(store, owner)
                }
                applyProfile(reg, profile, replaceLive)
            } catch (t: Throwable) {
                ConfigManager.LOGGER.error("Failed to apply compat snapshot for '{}'", reg.id, t)
            }
        }
        return reg
    }

    private fun dropStaleRegistration(id: String?) {
        if (id == null) return
        if (!ConfigManager.active().exists(id)) return
        val existing = ConfigManager.active().get(id)
        if (existing == null || true != existing.getMetadata<Any>(TAG)) return
        ConfigManager.active().unregister(id)
        known.remove(id, existing)
    }

    override fun onProfileChanged(newProfile: String) {
        val old = currentProfile ?: ConfigManager.activeProfile()
        currentProfile = newProfile
        if (newProfile == old) return
        // without a readable snapshot the live values are the only copy of the old profile's
        val replaceLive = !store.hasLoadFailure(old)
        dispatcher.accept {
            for (tree in known.values) {
                try {
                    applyProfile(tree, newProfile, replaceLive)
                } catch (t: Throwable) {
                    ConfigManager.LOGGER.error("Failed to apply compat snapshot for '{}'", tree.id, t)
                }
            }
        }
    }

    override fun onProfileUnloading(profile: String) {
        if (switched) return
        switched = true
        firstProfile = profile
    }

    override fun onProfileSaving(profile: String) {
        if (!canRewrite(profile)) return
        if (profile != currentProfile) {
            flushForLifecycle(store, profile)
            return
        }
        captureKnown(profile)
        flushSnapshotThenBaseline(store, profile, baselineStore, BASELINE_BUCKET)
    }

    public fun saveInBackground(profile: String) {
        if (profile != currentProfile || !canRewrite(profile)) return
        captureKnown(profile)
        synchronized(waitingSaves) { waitingSaves.add(profile) }
        if (writesDirectly) flushWaiting() else Multithreading.submit { flushWaiting() }
    }

    internal fun writeDirectly() {
        writesDirectly = true
        flushWaiting()
    }

    internal fun flushWaiting() {
        synchronized(saveLock) {
            val profiles = synchronized(waitingSaves) { waitingSaves.toList().also { waitingSaves.clear() } }
            for (profile in profiles) {
                try {
                    flushSnapshotThenBaseline(store, profile, baselineStore, BASELINE_BUCKET)
                } catch (t: Throwable) {
                    ConfigManager.LOGGER.error("Failed to save compat snapshot for profile '{}'", profile, t)
                }
            }
        }
    }

    private fun canRewrite(profile: String): Boolean {
        if (!store.hasLoadFailure(profile)) return true
        ConfigManager.LOGGER.warn("Not rewriting unreadable compat snapshot '{}'", profile)
        return false
    }

    private fun captureKnown(profile: String) {
        dispatchAndWait {
            for (tree in known.values) {
                try {
                    captureAll(tree, profile)
                } catch (t: Throwable) {
                    ConfigManager.LOGGER.error("Failed to capture compat snapshot for '{}'", tree.id, t)
                }
            }
        }
    }

    /**
     * The snapshot file of [profile] with only the values known not to be secure, or null if it can't be read
     *
     * The ids of trees that aren't registered, of which nothing is known, are added to [leftOut] instead
     */
    internal fun export(profile: String, leftOut: MutableCollection<String>): ByteArray? {
        val snapshot = try {
            store.peek(profile)
        } catch (_: IllegalStateException) {
            return null
        }
        val out = LinkedHashMap<String, Map<String, Any?>>()
        for ((treeId, values) in snapshot) {
            val tree = known[treeId]
            if (tree == null) {
                leftOut.add(treeId)
                continue
            }
            ensureKeys(tree)
            val options = HashMap<String, Property<*>>()
            forEachProp(tree) { p -> if (isValueProp(p) && !isButton(p) && !p.isStoredOnly && !p.holdsSecure) options[keyOf(p)] = p }
            val renamed = renamedLegacyKeys(tree, values)
            val kept = LinkedHashMap<String, Any?>()
            for ((key, value) in values) {
                val current = renamed[key] ?: key
                kept[current] = (options[current] ?: continue).withoutUndeclared(value)
            }
            out[treeId] = kept
        }
        return store.encode(out)
    }

    override fun onProfileCreated(profile: String) {
        store.deleteProfile(profile)
        currentProfile = profile
        dispatchAndWait {
            for (tree in known.values) {
                try {
                    restoreDefaults(tree)
                    captureAll(tree, profile)
                } catch (t: Throwable) {
                    ConfigManager.LOGGER.error("Failed to initialize compat defaults for '{}'", tree.id, t)
                }
            }
        }
        flushSnapshotThenBaseline(store, profile, baselineStore, BASELINE_BUCKET)
    }

    override fun onProfileRenamed(oldProfile: String, newProfile: String) {
        if (oldProfile == currentProfile) currentProfile = newProfile
        if (oldProfile == firstProfile) firstProfile = newProfile
        try {
            store.renameProfile(oldProfile, newProfile)
        } catch (e: IOException) {
            throw IllegalStateException("Failed to move compat snapshot to profile '" + newProfile + "'", e)
        }
    }

    override fun onProfileDeleted(profile: String) {
        store.deleteProfile(profile)
        if (profile == firstProfile) firstProfile = null
        if (profile == currentProfile) {
            currentProfile = ""
            dispatchAndWait {
                for (tree in known.values) {
                    try {
                        applyProfile(tree, "", true)
                    } catch (t: Throwable) {
                        ConfigManager.LOGGER.error("Failed to clear compat snapshot for '{}'", tree.id, t)
                    }
                }
            }
        }
    }

    private fun dispatchAndWait(action: Runnable) {
        ConfigManager.dispatchAndWait(
                dispatcher,
                action,
                TimeUnit.SECONDS.toNanos(DISPATCH_TIMEOUT_SECONDS),
                "the compat snapshot dispatcher"
        )
    }

    /**
     * @param replaceLive whether the live values are those of another profile, so options without a stored value get
     *   their default. Otherwise they are the profile's own and may be newer than what is stored
     */
    private fun applyProfile(tree: Tree, profile: String, replaceLive: Boolean) {
        liveValueScope.accept(idOf(tree)) { applyProfile0(tree, profile, replaceLive) }
    }

    private fun applyProfile0(tree: Tree, profile: String, replaceLive: Boolean) {
        if (gateClosed(tree)) return
        captureDefaults(tree)
        ensureKeys(tree)
        val treeId = idOf(tree)
        migrateLegacyKeys(tree, store, profile, treeId, true)
        migrateLegacyKeys(tree, baselineStore, BASELINE_BUCKET, treeId, false)
        val snap = store.load(profile)[treeId]
        val changed: BooleanArray = booleanArrayOf(false)
        val pending = LinkedHashMap<String, Any>()

        fun applyOption(p: Property<*>, key: String, liveSer: Any?) {
            val stored = snap?.get(key)
            if (stored != null && applyStored(p, treeId, key, stored, liveSer, changed)) return
            // a value that could not be captured would be lost
            val default = if (replaceLive && liveSer != null) defaults[treeId]?.get(key) else null
            if (default != null && applyStored(p, treeId, key, default, liveSer, changed)) {
                // a setter that only takes a part of the value may have ended up with what the option held before
                if (stored != null) applyStored(p, treeId, key, stored, default, changed)
                return
            }
            if (liveSer == null) return
            // a stored value that can't be used is kept until the option changes
            if (stored == null) pending[key] = liveSer else setBaseline(treeId, key, liveSer)
        }

        forEachProp(tree) { p ->
            if (!isValueProp(p)) return@forEachProp
            val key = keyOf(p)
            val liveSer = trySerialize(p.get())
            val baseline = getBaseline(treeId, key)

            if (!replaceLive && baseline != null && liveSer != null && !valuesEqual(liveSer, baseline)) {
                pending[key] = liveSer
                return@forEachProp
            }

            applyOption(p, key, liveSer)
        }
        // callbacks may have changed options that were already applied
        forEachProp(tree) { p ->
            val key = keyOf(p)
            if (!isValueProp(p) || key in pending) return@forEachProp
            val liveSer = trySerialize(p.get())
            if (liveSer != null && !valuesEqual(liveSer, getBaseline(treeId, key))) applyOption(p, key, liveSer)
        }
        val ownerStillThere = !gateClosed(tree)
        if (ownerStillThere) {
            pending.forEach { key, serialized ->
                store.putValue(profile, treeId, key, serialized)
                setBaseline(treeId, key, serialized)
            }
        }
        // Persist the profile snapshot before its baseline. If the first write fails, keeping an
        // older baseline is safe: the next load treats the live value as an external change and
        // repairs the snapshot. The opposite order could make a stale snapshot look current and
        // roll a setting back after a restart.
        flushSnapshotThenBaseline(store, profile, baselineStore, BASELINE_BUCKET)
        if (changed[0] && ownerStillThere) runSave(tree)
    }

    private fun applyStored(p: Property<*>, treeId: String, key: String, stored: Any, liveSer: Any?, changed: BooleanArray): Boolean {
        val loaded = try {
            deserialize(stored, p.type)
        } catch (t: Throwable) {
            ConfigManager.LOGGER.warn("Failed to deserialize compat value for '{}', keeping it until the option changes", key, t)
            return false
        }
        // some inputs do not exist on this Minecraft version
        // applying the partial bind would overwrite the mod's config
        if (loaded is OneConfigKeybind && loaded.hasUnresolvedInputs) return false
        val value = coerceStored(p.get(), loaded) ?: return false
        if (liveSer != null && valuesEqual(liveSer, trySerialize(value))) {
            // already set, so the mod's config doesn't need saving
            setBaseline(treeId, key, stored)
            return true
        }
        APPLYING_HERE.set(true)
        try {
            p.setAsReferential(value)
            // some setters ignore what they don't know, such as a choice that an update removed
            if (liveSer != null && valuesEqual(liveSer, trySerialize(p.get()))) return false
            changed[0] = true
            // some setters only take a part of the value or limit it
            setBaseline(treeId, key, trySerialize(p.get()) ?: stored)
            return true
        } catch (t: Throwable) {
            ConfigManager.LOGGER.warn("Failed to apply compat value for '{}'", key, t)
            return false
        } finally {
            APPLYING_HERE.remove()
        }
    }

    // for a tree that missed the switch to the active profile
    internal fun applyOrReset(tree: Tree) {
        applyProfile(tree, ConfigManager.activeProfile(), true)
    }

    /**
     * @param neverApplied whether what the profile has stored was not applied yet, so it only changes if the live
     *   values are known to be newer
     */
    private fun captureAll(tree: Tree, profile: String, neverApplied: Boolean = false) {
        liveValueScope.accept(idOf(tree)) { captureAll0(tree, profile, neverApplied) }
    }

    private fun captureAll0(tree: Tree, profile: String, neverApplied: Boolean) {
        if (gateClosed(tree)) return
        captureDefaults(tree)
        ensureKeys(tree)
        val treeId = idOf(tree)
        migrateLegacyKeys(tree, store, profile, treeId, true)
        val pending = LinkedHashMap<String, Any>()
        forEachProp(tree) { p ->
            if (!isValueProp(p)) return@forEachProp
            val serialized = trySerialize(p.get())
            if (serialized != null) pending[keyOf(p)] = serialized
        }
        if (gateClosed(tree)) return
        val stored = store.load(profile)[treeId]
        pending.forEach { key, serialized ->
            // unchanged since it was applied, so what is stored instead is a value that could not be used
            val unchanged = getBaseline(treeId, key)?.let { valuesEqual(serialized, it) } ?: neverApplied
            if (unchanged && stored?.containsKey(key) == true) return@forEach
            store.putValue(profile, treeId, key, serialized)
            setBaseline(treeId, key, serialized)
        }
    }

    private fun captureDefaults(tree: Tree) {
        liveValueScope.accept(idOf(tree)) { captureDefaults0(tree) }
    }

    private fun captureDefaults0(tree: Tree) {
        if (gateClosed(tree)) return
        ensureKeys(tree)
        val snapshot = defaults.computeIfAbsent(idOf(tree)) { _ -> ConcurrentHashMap<String, Any>() }
        forEachProp(tree) { property ->
            if (!isValueProp(property)) return@forEachProp
            val defaultValue = property.getMetadata<Any>("default")
            val serialized = trySerialize(defaultValue ?: property.get())
            if (serialized != null) snapshot.putIfAbsent(keyOf(property), serialized)
        }
    }

    private fun restoreDefaults(tree: Tree) {
        if (gateClosed(tree)) return
        if (runCustomReset(tree)) return
        val snapshot = defaults[idOf(tree)] ?: return
        val changed: BooleanArray = booleanArrayOf(false)
        forEachProp(tree) { property ->
            val stored = snapshot[keyOf(property)]
            if (stored == null) return@forEachProp
            val loaded = try {
                deserialize(stored, property.type)
            } catch (t: Throwable) {
                ConfigManager.LOGGER.warn("Failed to deserialize compat default for '{}'", keyOf(property), t)
                return@forEachProp
            }
            val value = coerceStored(property.get(), loaded) ?: return@forEachProp
            APPLYING_HERE.set(true)
            try {
                property.setAsReferential(value)
                changed[0] = true
            } catch (t: Throwable) {
                ConfigManager.LOGGER.warn("Failed to apply compat default for '{}'", keyOf(property), t)
            } finally {
                APPLYING_HERE.remove()
            }
        }
        if (changed[0]) runSave(tree)
    }

    private fun wire(tree: Tree) {
        ensureKeys(tree)
        val treeId = idOf(tree)
        forEachProp(tree) { p ->
            if (!isValueProp(p)) return@forEachProp
            val identity = System.identityHashCode(p)
            synchronized(p) {
                if (identity == p.getMetadata<Any>(WIRED_METADATA)) return@forEachProp
                p.addMetadata(WIRED_METADATA, identity)
            }
            val key = keyOf(p)
            // the option's value type is only known at runtime
            @Suppress("UNCHECKED_CAST") val prop = p as Property<Any>
            prop.addCallback { value ->
                // also when the mod changes this option because another one was applied
                if (isApplying()) return@addCallback false
                tree.addMetadata(Backend.CUSTOM_SAVE_DIRTY_METADATA, true)
                val serialized = trySerialize(value)
                if (serialized != null) {
                    store.putValue(ConfigManager.activeProfile(), treeId, key, serialized)
                    setBaseline(treeId, key, serialized)
                }
                false
            }
        }
    }

    private fun runCustomReset(tree: Tree): Boolean {
        val customReset = tree.getMetadata<Any>(CUSTOM_RESET_METADATA)
        if (customReset !is Runnable) return false
        try {
            customReset.run()
        } catch (t: Throwable) {
            ConfigManager.LOGGER.warn("custom_reset failed for compat tree '{}'", tree.id, t)
            return false
        }
        runSave(tree)
        return true
    }

    private fun runSave(tree: Tree) {
        val customSave = tree.getMetadata<Any>("custom_save")
        if (customSave is Runnable) {
            try {
                customSave.run()
            } catch (t: Throwable) {
                ConfigManager.LOGGER.warn("custom_save failed for compat tree '{}'", tree.id, t)
            }
        }
    }

    private fun getBaseline(treeId: String, key: String): Any? = baselineStore.getValue(BASELINE_BUCKET, treeId, key)

    private fun setBaseline(treeId: String, key: String, serialized: Any) {
        // Baselines are deliberately not scheduled independently. They are only made durable
        // after the corresponding profile snapshot has been flushed successfully.
        baselineStore.putValueWithoutScheduling(BASELINE_BUCKET, treeId, key, serialized)
    }

    public companion object {
        @JvmField public val INSTANCE: CompatSnapshots = CompatSnapshots()

        public const val SNAPSHOT_METADATA: String = "oc_compat_snapshot"
        public const val CUSTOM_RESET_METADATA: String = "custom_reset"
        /**
         * The id of the mod a compat tree was extracted from, for when the tree's own id differs from it
         */
        public const val OWNER_METADATA: String = "oc_compat_owner"
        private const val TAG = SNAPSHOT_METADATA
        private const val BASELINE_BUCKET = ""
        private const val DISPATCH_TIMEOUT_SECONDS = 30L
        private const val WIRED_METADATA = "oc_compat_snapshot_wired"
        private val APPLYING_HERE = ThreadLocal.withInitial { false }

        @Volatile private var liveValueScope: BiConsumer<String?, Runnable> = BiConsumer<String?, Runnable> { _, action -> action.run() }

        @JvmStatic
        public fun isApplying(): Boolean = APPLYING_HERE.get()

        @JvmStatic
        public fun setDispatcher(dispatcher: Consumer<Runnable>?) {
            INSTANCE.dispatcher = dispatcher ?: Consumer { it.run() }
        }

        /**
         * Sets what every read of the live option values runs inside
         *
         * Lets whoever temporarily overwrites a mod's options put the user's own values back for the duration,
         * so the substitutes are never mistaken for them
         */
        @ApiStatus.Internal
        @JvmStatic
        public fun setLiveValueScope(scope: BiConsumer<String?, Runnable>?) {
            liveValueScope = scope ?: BiConsumer { _, action -> action.run() }
        }

        /**
         * Runs `action` with the options of the config `id` holding what the user chose, see
         * [setLiveValueScope]
         */
        @ApiStatus.Internal
        @JvmStatic
        public fun withLiveValues(id: String?, action: Runnable) {
            liveValueScope.accept(id, action)
        }

        @JvmStatic
        public fun register(tree: Tree): Tree = INSTANCE.register0(tree)

        @JvmStatic
        public fun track(registered: Tree): Tree = INSTANCE.track0(registered)

        @JvmStatic
        public fun untrack(treeId: String?) {
            if (treeId == null) return
            INSTANCE.known.remove(treeId)
            INSTANCE.defaults.remove(treeId)
        }

        private fun flushForLifecycle(snapshotStore: CompatSnapshotStore, profile: String, beforeWrite: () -> Unit = {}) {
            try {
                snapshotStore.flushOrThrow(profile, beforeWrite)
            } catch (e: IOException) {
                throw IllegalStateException("Failed to save compat snapshot for profile '" + profile + "'", e)
            }
        }

        @JvmStatic
        internal fun flushSnapshotThenBaseline(
            snapshotStore: CompatSnapshotStore,
            profile: String,
            baselineStore: CompatSnapshotStore,
            baselineProfile: String,
        ) {
            flushForLifecycle(baselineStore, baselineProfile) { flushForLifecycle(snapshotStore, profile) }
        }

        @JvmStatic
        public fun capture(tree: Tree?) {
            if (tree == null || true != tree.getMetadata<Any>(TAG)) return
            INSTANCE.captureAll(tree, ConfigManager.activeProfile())
        }

        // serialized config data is untyped, and the same instance is equal by identity first
        @Suppress("UNCHECKED_CAST")
        private fun valuesEqual(a: Any?, b: Any?): Boolean {
            if (a === b) return true
            if (a == null || b == null) return false
            if (a is Number && b is Number) {
                return a.toDouble() == b.toDouble()
            }
            if (a is Map<*, *> && b is Map<*, *>) {
                val ma = a as Map<String, Any?>
                val mb = b as Map<String, Any?>
                if (ma.size != mb.size) return false
                for (e in ma.entries) {
                    if (!mb.containsKey(e.key)) return false
                    if (!valuesEqual(e.value, mb[e.key])) return false
                }
                return true
            }
            // colors serialize to an array, which is a list once it was read back
            val la = asList(a)
            val lb = asList(b)
            if (la != null && lb != null) {
                if (la.size != lb.size) return false
                for (i in la.indices) {
                    if (!valuesEqual(la[i], lb[i])) return false
                }
                return true
            }
            return a == b
        }

        private fun asList(value: Any): List<*>? = when {
            value is List<*> -> value
            value.javaClass.isArray -> List(ReflectArray.getLength(value)) { ReflectArray.get(value, it) }
            else -> null
        }

        private fun trySerialize(value: Any?): Any? {
            try {
                val serialized = ObjectSerializer.INSTANCE.serialize(value, true, true)
                return if (isStorable(serialized)) serialized else null
            } catch (_: Throwable) {
                return null
            }
        }

        private fun isStorable(value: Any?): Boolean {
            if (value == null || value is CharSequence || value is Number ||
                    value is Boolean || value is Enum<*>) return true
            if (value is List<*>) {
                for (o in value) {
                    if (!isStorable(o)) return false
                }
                return true
            }
            if (value.javaClass.isArray) {
                val len = ReflectArray.getLength(value)
                for (i in 0 until len) {
                    if (!isStorable(ReflectArray.get(value, i))) return false
                }
                return true
            }
            if (value is Map<*, *>) {
                for (e in value.entries) {
                    if (e.key !is String || !isStorable(e.value)) return false
                }
                return true
            }
            return false
        }

        // serialized config data is untyped
        @Suppress("UNCHECKED_CAST")
        private fun deserialize(stored: Any, type: Class<*>): Any? = if (stored is Map<*, *>) ObjectSerializer.INSTANCE.deserialize(stored as Map<String, Any>, type) else stored

        public const val KEY_METADATA: String = "oc_snapshot_key"
        private const val ACTION_META = "runnable"
        public const val NO_SNAPSHOT_META: String = "oc_no_snapshot"
        public const val GATE_METADATA: String = "oc_snapshot_gate"
        private const val PATH_KEY_PREFIX = "path:"
        private val LEGACY_KEY = Pattern.compile("^(\\d+)\\|")

        private fun gateClosed(tree: Tree): Boolean {
            val gate = tree.getMetadata<Any>(GATE_METADATA)
            return gate is BooleanSupplier &&
                    !gate.asBoolean
        }

        private fun isValueProp(p: Property<*>): Boolean = p.getMetadata<Any>(ACTION_META) == null && p.getMetadata<Any>(NO_SNAPSHOT_META) == null

        internal fun ensureKeys(tree: Tree) {
            ensureKeys(tree, "")
        }

        private fun ensureKeys(tree: Tree, prefix: String) {
            for (e in tree.map.entries) {
                val node = e.value
                if (node is Tree) {
                    ensureKeys(node, prefix + e.key + "/")
                } else if (node is Property<*> && node.getMetadata<Any>(KEY_METADATA) == null) {
                    node.addMetadata(KEY_METADATA, PATH_KEY_PREFIX + prefix + e.key)
                }
            }
        }

        @JvmStatic
        internal fun migrateLegacyKeys(tree: Tree, target: CompatSnapshotStore, profile: String, treeId: String, schedule: Boolean) {
            val bucket = target.load(profile)[treeId] ?: return
            val renamed = renamedLegacyKeys(tree, bucket)
            for ((legacy, key) in renamed) {
                val value = bucket.remove(legacy) ?: continue
                if (schedule) target.putValue(profile, treeId, key, value)
                else target.putValueWithoutScheduling(profile, treeId, key, value)
            }
        }

        // what the legacy keys in [bucket] are called now, without those that several options could be meant by
        private fun renamedLegacyKeys(tree: Tree, bucket: Map<String, Any>): Map<String, String> {
            val legacy = TreeMap<Int, String>()
            for (key in bucket.keys) {
                val m = LEGACY_KEY.matcher(key)
                if (m.find()) legacy[Integer.parseInt(m.group(1))] = key
            }
            if (legacy.isEmpty()) return emptyMap()

            val props = LinkedHashMap<String, MutableList<String>>()
            forEachProp(tree) { p ->
                val key = keyOf(p)
                if (!isValueProp(p) || !key.startsWith(PATH_KEY_PREFIX) || bucket.containsKey(key)) return@forEachProp
                props.computeIfAbsent(titleOf(p)) { _ -> ArrayList<String>() }.add(key)
            }
            val old = legacy.values.groupBy { it.substring(it.indexOf('|') + 1) }
            val renamed = LinkedHashMap<String, String>()
            for ((title, keys) in props) {
                val legacyKeys = old[title]
                if (legacyKeys != null && legacyKeys.size == keys.size) renamed.putAll(legacyKeys.zip(keys))
            }
            return renamed
        }

        private fun titleOf(p: Property<*>): String {
            return p.title?.toString() ?: ""
        }

        @JvmStatic
        internal fun coerceStored(live: Any?, value: Any?): Any? {
            if (live == null || value == null || live.javaClass === value.javaClass) return value
            if (live is Number && value is Number) return value
            if (live is List<*> && value is List<*>) return value
            if (live.javaClass.isArray && value is List<*>) return value
            if (live is PolyColor && value is Number) {
                val argb = value.toInt()
                return PolyColor.rgba((argb shr 16) and 0xFF, (argb shr 8) and 0xFF, argb and 0xFF, (argb shr 24) and 0xFF)
            }
            if (live is List<*> && value is CharSequence &&
                    (live.isEmpty() || live[0] is CharSequence)) {
                return if (value.toString().isEmpty()) ArrayList<Any>() else ArrayList<String>(listOf(value.toString()))
            }
            return null
        }

        private fun idOf(tree: Tree): String = tree.id ?: throw NullPointerException("tree has no ID")

        private fun keyOf(p: Property<*>): String {
            return p.getMetadata<Any>(KEY_METADATA)?.toString() ?: p.id ?: throw NullPointerException("option has no ID")
        }

        private fun forEachProp(tree: Tree, action: Consumer<Property<*>>) {
            for (node in tree.map.values) {
                if (node is Tree) forEachProp(node, action)
                else if (node is Property<*>) action.accept(node)
            }
        }
    }
}
