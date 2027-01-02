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

package org.polyfrost.oneconfig.internal.compat

import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.ModContainer
import net.fabricmc.loader.api.entrypoint.EntrypointContainer
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.ConfigEntrypoint
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.internal.CompatibilityPlatformImpl
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.function.Supplier

object ConfigEntrypoints {
    private val LOGGER = LogManager.getLogger("OneConfig/ConfigEntrypoints")

    private class Provider(val modId: String, val name: String, val factory: Supplier<ConfigEntrypoint>)

    // modId is the mod the hook resolved, which for a nested mod is not its provider
    private class Skipped(val modId: String, val extraction: Runnable)

    @Volatile private var providers: List<Provider>? = null

    @Volatile private var providerIds: Set<String>? = null

    // mods nested in a provider's jar, whose classes compat resolves to the nested id rather than the provider's
    @Volatile private var nestedIds: Map<String, String>? = null
    private val DISCOVERY_LOCK = Any()
    private var discoveryFailureLogged: Boolean = false

    // mods whose original config is extracted after all, read without the lock by provides()
    private val failed: MutableSet<String> = ConcurrentHashMap.newKeySet<String>()
    private val succeeded = HashSet<String>()

    // keyed so a hook that fires more than once before the mod is decided is only retried once
    private val skippedExtractions = HashMap<String, MutableMap<Any, Skipped>>()
    private val registered = AtomicBoolean()
    private val listening = AtomicBoolean()
    private val treeOwners = ConcurrentHashMap<String, String>()

    // configs claimed only because they existed before the entrypoint ran, which do not count when it threw
    private val earlierConfigs: MutableSet<String> = ConcurrentHashMap.newKeySet<String>()
    private val customOpeners = ConcurrentHashMap<String, Runnable>()

    // only found openers are cached, so a mod whose screen was not known yet is looked up again on the next tree
    private val defaultOpeners = ConcurrentHashMap<String, Runnable>()

    // mods whose entrypoints ran but which are only decided once ConfigManager.initialize() built their configs
    private val undecided = LinkedHashMap<String, Boolean>()

    // per thread so trees and configs made elsewhere while an entrypoint runs are not claimed by it
    private val registeringModId = ThreadLocal<String?>()

    // configs of the current call whose constructor may still be running, with where that constructor sits on the stack
    private val constructing = ThreadLocal<MutableMap<Config, Construction>?>()

    /**
     * @param depth    the stack depth of the outermost constructor frame, counted from the frame of register() or else the bottom
     * @param caller   the frame that called that constructor, null if it is the bottom of the stack
     * @param anchored whether the depth is counted from register() rather than the bottom
     */
    internal data class Construction(val depth: Int, val caller: StackTraceElement?, val anchored: Boolean = false)

    @JvmStatic
    fun providerModIds(): List<String> = ArrayList<String>(providerIds())

    @JvmStatic
    fun provides(modId: String?): Boolean {
        if (modId == null) return false
        val actualModId = providerOf(modId)
        return !failed.contains(actualModId) && providerIds().contains(actualModId)
    }

    // the provider a mod nested in its jar belongs to, or the id itself
    private fun providerOf(modId: String): String {
        providers()
        val nested = nestedIds
        return if (nested == null) modId else nested.getOrDefault(modId, modId)
    }

    /**
     * Skips an extraction for a mod that provides its own config, queueing it to be retried if the entrypoint
     * fails. Extractions sharing a `key` are only queued once.
     */
    // locks the class like the other users of it, which @Synchronized would not do in here
    @JvmStatic
    fun skipExtraction(modId: String?, key: Any, extraction: Runnable): Boolean {
        synchronized(ConfigEntrypoints::class.java) {
            if (modId == null || !provides(modId)) return false
            val provider = providerOf(modId)
            if (!succeeded.contains(provider)) skippedExtractions.computeIfAbsent(provider) { _ -> LinkedHashMap<Any, Skipped>() }.putIfAbsent(key, Skipped(modId, extraction))
            return true
        }
    }

    /**
     * The trees of the active profile that belong to a mod's config entrypoint
     */
    @JvmStatic
    fun ownedTrees(modId: String): MutableList<Tree> {
        val owned = ArrayList<Tree>()
        if (treeOwners.isEmpty()) return owned
        for (tree in ConfigManager.active().trees()) {
            val id = tree.id
            if (id != null && modId == treeOwners[id]) owned.add(tree)
        }
        return owned
    }

    /**
     * Runs the entrypoints, before [ConfigManager.initialize] so the configs they create are initialized
     * with the rest. Whether each mod's original is extracted is decided by [finishRegistration].
     */
    // never holds the lock while running mod code or touching CompatLoader, whose init calls back into here
    @JvmStatic
    fun registerAll() {
        if (!registered.compareAndSet(false, true)) return
        if (providers().isEmpty()) return
        listen()
        claimEarlierConfigs()
        // a mod may name more than one entrypoint, which only decide together whether its original is extracted
        val byMod = LinkedHashMap<String, MutableList<Provider>>()
        for (provider in providers()) byMod.computeIfAbsent(provider.modId) { _ -> ArrayList<Provider>() }.add(provider)
        byMod.forEach { modId, entrypoints -> undecided[modId] = register(modId, entrypoints) }
    }

    private fun listen() {
        if (!listening.compareAndSet(false, true)) return
        ConfigManager.addTreeRegistrationListener(ConfigEntrypoints::onTreeRegistered)
        ConfigManager.addConfigSubmissionListener(ConfigEntrypoints::onConfigSubmitted)
    }

    /**
     * Runs the entrypoints of mods that Hotwire started after the game did, to be decided by the next
     * [finishStarted]. A mod that was already decided is left alone, as it only gained other entrypoints.
     * A copy is not, as [startOver] was called for it.
     *
     * shortcut: a second config entrypoint that an update adds to a decided mod only runs at the next launch, track
     * which definitions ran if a mod ever does that
     */
    @JvmStatic
    fun registerStarted(modIds: Collection<String>) {
        // registerAll has not run yet and will find them itself
        if (!registered.get()) return
        val started = HashSet<String>()
        for (id in modIds) started.add(CompatibilityPlatformImpl.liveCopies.getOrDefault(id, id))
        val byMod = LinkedHashMap<String, MutableList<Provider>>()
        for (provider in providers()) {
            if (started.contains(provider.modId) && !isDecided(provider.modId)) byMod.computeIfAbsent(provider.modId) { _ -> ArrayList<Provider>() }.add(provider)
        }
        if (byMod.isEmpty()) return
        listen()
        claimEarlierConfigs()
        byMod.forEach { modId, entrypoints ->
            // as CompatLoader did for the providers it saw when it initialized
            CompatLoader.nativeLoadedConfigs.add(modId)
            undecided[modId] = register(modId, entrypoints)
        }
    }

    /**
     * Lets the copies among the mods that Hotwire is about to start be decided and extracted anew, as the configs
     * of the mods they stand in for went out with those
     */
    @JvmStatic
    fun startOver(modIds: Collection<String>) {
        for (id in modIds) {
            val original = CompatibilityPlatformImpl.liveCopies[id] ?: continue
            forgetDecision(original)
            CompatLoader.nativeLoadedConfigs.remove(original)
        }
    }

    /**
     * Lets the entrypoints of mods run again whose start Hotwire took back, for when they are started once more
     */
    @JvmStatic
    fun forgetStarted(modIds: Collection<String>) {
        for (id in modIds) {
            // a mod that is still there only failed to start what an update added to it
            if (FabricLoader.getInstance().isModLoaded(id)) continue
            undecided.remove(id)
            forgetDecision(id)
            // or the config of the next jar added under this id would not be extracted
            CompatLoader.nativeLoadedConfigs.remove(id)
        }
    }

    // locks the class like the other users of it, which @Synchronized would not do in here
    private fun forgetDecision(modId: String) {
        synchronized(ConfigEntrypoints::class.java) {
            succeeded.remove(modId)
            failed.remove(modId)
        }
    }

    /**
     * Looks the entrypoints up again at their next use, for when the mods that provide them changed
     */
    @JvmStatic
    internal fun forgetProviders() {
        synchronized(DISCOVERY_LOCK) {
            providers = null
        }
        defaultOpeners.clear()
    }

    /**
     * Decides for each mod that ran an entrypoint whether to keep its configs or extract its original. Called after
     * [ConfigManager.initialize], as a config only counts once its tree was built and registered.
     */
    @JvmStatic
    fun finishRegistration() {
        finishRegistration(true)
    }

    /**
     * As [finishRegistration] for [registerStarted], where a provider that has not run is left alone,
     * as it may be of a mod that Hotwire is yet to start
     */
    @JvmStatic
    fun finishStarted() {
        finishRegistration(false)
    }

    // compat waits for this, so it always ends by releasing it even if deciding a mod threw
    private fun finishRegistration(all: Boolean) {
        try {
            val pending = LinkedHashMap<String, Boolean>(undecided)
            undecided.clear()
            pending.forEach { modId, broken ->
                try {
                    decide(modId, broken)
                } catch (t: Throwable) {
                    // a mod already marked as succeeded keeps its configs, extracting its original too would show two cards
                    if (isDecided(modId)) {
                        LOGGER.error("Failed to finish deciding the OneConfig config entrypoint of {}", modId, t)
                        return@forEach
                    }
                    LOGGER.error("Failed to decide the OneConfig config entrypoint of {}, extracting its original config instead", modId, t)
                    fallBackToOriginal(modId)
                }
            }
            // providers registerAll never reached, such as when it threw partway, would otherwise stay skipped forever
            for (modId in providerIds()) {
                if (!all || pending.containsKey(modId) || isDecided(modId)) continue
                LOGGER.warn("The OneConfig config entrypoint of {} never ran, extracting its original config instead", modId)
                try {
                    fallBackToOriginal(modId)
                } catch (t: Throwable) {
                    LOGGER.error("Failed to extract the original config of {}", modId, t)
                }
            }
        } finally {
            // caught so a broken CompatLoader never hides an exception from ConfigManager.initialize()
            try {
                CompatLoader.onEntrypointsDecided()
            } catch (t: Throwable) {
                LOGGER.error("Failed to release the compat waiting for the OneConfig config entrypoints", t)
            }
        }
    }

    // configs a mod created before its entrypoint ran, such as during its own initializer, belong to it too,
    // otherwise a mod that forgot Context.register would show them next to its extracted original
    private fun claimEarlierConfigs() {
        val ids = providerIds()
        for (config in ConfigManager.pendingConfigs()) {
            val owner = CompatLoader.findModByClass(config.javaClass)
            val modId = if (owner == null) null else providerOf(owner.id)
            if (modId == null || !ids.contains(modId)) continue
            if (treeOwners.putIfAbsent(config.id, modId) == null) earlierConfigs.add(config.id)
        }
    }

    // returns whether any of the entrypoints threw
    private fun register(modId: String, entrypoints: List<Provider>): Boolean {
        var broken = false
        registeringModId.set(modId)
        try {
            for (provider in entrypoints) {
                val context = Context(modId)
                val built = IdentityHashMap<Config, Construction>()
                constructing.set(built)
                try {
                    provider.factory.get().registerConfigs(context)
                    LOGGER.info("Ran OneConfig config entrypoint {} ({})", provider.name, modId)
                } catch (t: Throwable) {
                    broken = true
                    LOGGER.error("Mod {} provides a broken OneConfig config entrypoint {}", modId, provider.name, t)
                    discardHalfBuilt(t, built)
                } finally {
                    context.open = false
                }
            }
        } finally {
            registeringModId.remove()
            constructing.remove()
        }
        return broken
    }

    // a config whose subclass constructor threw was already submitted by the Config base constructor
    private fun discardHalfBuilt(t: Throwable, constructing: Map<Config, Construction>) {
        constructing.forEach { config, construction ->
            if (!constructorFailed(t, config.javaClass, construction)) return@forEach
            ConfigManager.cancelInitialization(config)
            // another config sharing the id, such as one claimed before the entrypoint ran, keeps its owner
            if (ConfigManager.pendingConfigs().none { it.id == config.id }) treeOwners.remove(config.id)
            LOGGER.warn("Discarding config {} whose constructor failed", config.id)
        }
    }

    // checks the frame at the depth of this instance's constructor, as another instance of the same class may have
    // been built fine from a different depth
    // the caller frame tells apart another instance at the same depth whose constructor threw before it reached
    // Config, so it never replaced this one in the map, as long as it was constructed from another line
    @JvmStatic
    internal fun constructorFailed(t: Throwable, type: Class<*>, construction: Construction): Boolean {
        val chain = constructorChain(type)
        val seen = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
        for (cause in generateSequence(t) { it.cause }) {
            if (!seen.add(cause)) break
            val frames = cause.stackTrace
            // a trace cut off above register() cannot be lined up with the depth, such as a StackOverflowError's,
            // so the config is left to ConfigManager.initialize(), which skips it if it fails to initialize
            if ((registerFrame(frames) >= 0) != construction.anchored) continue
            val i = bottom(frames) - construction.depth
            if (i < 0 || i >= frames.size || "<init>" != frames[i].methodName || !chain.contains(frames[i].className)) continue
            val caller = if (i + 1 < frames.size) frames[i + 1] else null
            if (caller == construction.caller) return true
        }
        return false
    }

    /**
     * Where the outermost constructor frame building a config of this type sits, or null if it is not being constructed
     */
    @JvmStatic
    internal fun construction(type: Class<*>, frames: Array<StackTraceElement>): Construction? {
        val depth = constructorDepth(type, frames)
        if (depth < 0) return null
        val caller = bottom(frames) - depth + 1
        return Construction(depth, if (caller < frames.size) frames[caller] else null, registerFrame(frames) >= 0)
    }

    // depths are counted from the frame of register(), which sits below every construction and throw of an entrypoint,
    // as the JVM drops the bottom of stack traces deeper than MaxJavaStackTraceDepth, by a different amount for each
    // trace, falling back to the bottom of the stack when it is missing
    private fun bottom(frames: Array<StackTraceElement>): Int {
        val register = registerFrame(frames)
        return if (register >= 0) register else frames.size - 1
    }

    private fun registerFrame(frames: Array<StackTraceElement>): Int {
        for (i in frames.indices) {
            if ("register" == frames[i].methodName && ConfigEntrypoints::class.java.name == frames[i].className) return i
        }
        return -1
    }

    // the config class and its superclasses up to Config, most derived first
    private fun constructorChain(type: Class<*>): List<String> {
        val chain = ArrayList<String>()
        var c: Class<*>? = type
        while (c != null && c !== Any::class.java) {
            chain.add(c.name)
            if (c === Config::class.java) break
            c = c.superclass
        }
        return chain
    }

    /**
     * The depth from the bottom of the stack of the outermost constructor frame building a config of this type,
     * or -1 if it is not being constructed
     */
    @JvmStatic
    internal fun constructorDepth(type: Class<*>, frames: Array<StackTraceElement>): Int {
        val chain = constructorChain(type)
        var outer = -1
        var last = Int.MAX_VALUE
        for (i in frames.indices) {
            val index = if ("<init>" == frames[i].methodName) chain.indexOf(frames[i].className) else -1
            // going down the stack one construction only moves to more derived classes, anything else is another instance
            if (index >= 0 && index <= last) {
                outer = i
                last = index
            } else if (outer >= 0) {
                break
            }
        }
        return if (outer < 0) -1 else bottom(frames) - outer
    }

    private fun decide(modId: String, broken: Boolean) {
        val owned = ownedTrees(modId)
        // an entrypoint that threw only keeps the configs it registered itself, not ones that existed before it ran
        if (broken) owned.removeIf { tree -> earlierConfigs.contains(tree.id) }
        if (owned.isNotEmpty()) {
            // keep what it registered rather than also extracting the original, which would show two cards
            if (broken) LOGGER.warn("Keeping the OneConfig configs {} registered before its entrypoint failed", modId)
            markSucceeded(modId)
            // CompatLoader only marked the providers it saw when it initialized
            CompatLoader.nativeLoadedConfigs.add(modId)
            LOGGER.info("Using the OneConfig configs registered by {}", modId)
            return
        }
        if (!broken) LOGGER.info("Mod {} registered no working OneConfig configs from its entrypoint, extracting its original config instead", modId)
        fallBackToOriginal(modId)
    }

    private fun fallBackToOriginal(modId: String) {
        // un-marked before failing so a hook firing in between still sees provides() and queues itself
        try {
            CompatLoader.nativeLoadedConfigs.remove(modId)
        } finally {
            retrySkippedExtractions(modId, markFailed(modId))
        }
    }

    // locks the class like the other users of it, which @Synchronized would not do in here
    private fun isDecided(modId: String): Boolean = synchronized(ConfigEntrypoints::class.java) { succeeded.contains(modId) || failed.contains(modId) }

    // locks the class like the other users of it, which @Synchronized would not do in here
    private fun markSucceeded(modId: String) {
        synchronized(ConfigEntrypoints::class.java) {
            succeeded.add(modId)
            skippedExtractions.remove(modId)
        }
    }

    // locks the class like the other users of it, which @Synchronized would not do in here
    private fun markFailed(modId: String): Collection<Skipped> {
        synchronized(ConfigEntrypoints::class.java) {
            failed.add(modId)
            return skippedExtractions.remove(modId)?.values.orEmpty()
        }
    }

    private fun retrySkippedExtractions(modId: String, skipped: Collection<Skipped>) {
        if (skipped.isEmpty()) return
        LOGGER.info("Retrying {} skipped config extraction(s) for {}", skipped.size, modId)
        for (extraction in skipped) {
            try {
                CompatLoader.withForcedModId(extraction.modId) { extraction.extraction.run() }
            } catch (t: Throwable) {
                LOGGER.error("Failed to retry a skipped config extraction for {}", modId, t)
            }
        }
    }

    // keep the "open original" button for configs that replaced an extracted one
    // done on registration rather than once since switching profiles rebuilds the trees
    private fun onTreeRegistered(tree: Tree) {
        val id = tree.id ?: return
        // trees registered directly with the ConfigManager from within the entrypoint
        val current = registeringModId.get()
        if (current != null) {
            // a tree that another mod registered while this entrypoint called into it, such as through compat, stays its own
            val owner = CompatLoader.findFirstMod()
            if (owner == null || current == providerOf(owner.id)) treeOwners.putIfAbsent(id, current)
        }
        val modId = treeOwners[id] ?: return
        addOwner(tree, modId)
        if (tree.getMetadata<Any>(CompatLoader.OPEN_ORIGINAL_SCREEN) != null) return
        attachOpener(tree, modId)
    }

    // configs created within the entrypoint belong to it even when they are not passed to Context.register,
    // otherwise a failing entrypoint would leave them next to the extracted original
    private fun onConfigSubmitted(config: Config) {
        val current = registeringModId.get() ?: return
        // a config whose class resolves to another mod, such as one a library built when this entrypoint initialized
        // its class, belongs to that mod, otherwise it would count as this mod's and stop its original being extracted
        val owner = CompatLoader.findModByClass(config.javaClass)
        if (owner != null && current != providerOf(owner.id)) return
        treeOwners.putIfAbsent(config.id, current)
        val pending = constructing.get() ?: return
        val construction = construction(config.javaClass, Throwable("only read for its stack trace").stackTrace) ?: return
        // this config is not nested in one at the same depth or deeper, so their constructors have returned
        pending.values.removeIf { c -> c.depth >= construction.depth }
        pending[config] = construction
    }

    private fun addOwner(tree: Tree, modId: String) {
        if (tree.getMetadata<String>(CompatSnapshots.OWNER_METADATA) == null) tree.addMetadata(CompatSnapshots.OWNER_METADATA, modId)
    }

    private fun attachOpener(tree: Tree, modId: String) {
        if (failed.contains(modId)) return
        // looked up once per mod, as trees are registered again on every profile switch
        val opener = customOpeners[modId] ?: defaultOpeners[modId]
            ?: CompatLoader.originalScreenOpener(modId)?.also { defaultOpeners.putIfAbsent(modId, it) } ?: return
        tree.addMetadata(CompatLoader.OPEN_ORIGINAL_SCREEN, opener)
    }

    private class Context(private val modId: String) : ConfigEntrypoint.Context {
        @Volatile var open = true

        override fun modId(): String = modId

        override fun <T : Config> register(config: T): T {
            if (!open) {
                LOGGER.warn("Mod {} registered config {} after its config entrypoint returned", modId, config.id)
                // its original was already extracted, claiming the config now would not remove that card
                if (failed.contains(modId)) return config
            }
            val owner = treeOwners.putIfAbsent(config.id, modId)
            if (owner != null && owner != modId) {
                LOGGER.warn("Mod {} registered config {} which already belongs to {}", modId, config.id, owner)
                return config
            }
            // registered on purpose, so it counts even if the entrypoint throws afterwards
            earlierConfigs.remove(config.id)
            // the tree normally only exists once the config initializes, where onTreeRegistered picks it up
            val tree = config.tree
            if (tree != null) {
                addOwner(tree, modId)
                attachOpener(tree, modId)
            }
            return config
        }

        override fun originalScreen(opener: Runnable) {
            customOpeners[modId] = opener
            // swap the opener on trees that already got the default one, such as a config initialized before
            // registerAll whose tree ConfigManager.initialize() will not register again
            // looked up from the active profile so trees left over from a profile switch are not touched
            for (tree in ownedTrees(modId)) attachOpener(tree, modId)
        }
    }

    private fun providerIds(): Set<String> {
        providers()
        return providerIds.orEmpty()
    }

    private fun providers(): List<Provider> {
        providers?.let { return it }
        synchronized(DISCOVERY_LOCK) {
            providers?.let { return it }
            val found = ArrayList<Provider>()
            // looked up by the ids the loader has them under, which for a copy is not the one OneConfig knows it by
            val containers = LinkedHashMap<String, ModContainer>()
            val copies = CompatibilityPlatformImpl.liveCopies
            try {
                for (container in FabricLoader.getInstance().getEntrypointContainers(ConfigEntrypoint.ENTRYPOINT, ConfigEntrypoint::class.java)) {
                    val id = container.provider.metadata.id
                    val ownId = copies.getOrDefault(id, id)
                    containers.putIfAbsent(ownId, container.provider)
                    found.add(Provider(ownId, container.definition, container::getEntrypoint))
                }
            } catch (t: Throwable) {
                // not cached so a discovery attempted too early is retried
                if (!discoveryFailureLogged) LOGGER.error("Failed to discover OneConfig config entrypoints", t)
                discoveryFailureLogged = true
                return emptyList()
            }
            nestedIds = nestedIds(containers, copies)
            providerIds = LinkedHashSet(containers.keys)
            providers = found
            return found
        }
    }

    /**
     * The provider of each mod nested in a provider's jar, by the ids OneConfig knows the mods by
     *
     * @param providers the providers' containers by those ids
     * @param copies    by its own id, the mod each copy stands in for that Hotwire runs
     */
    @JvmStatic
    internal fun nestedIds(providers: Map<String, ModContainer>, copies: Map<String, String>): Map<String, String> {
        val nested = HashMap<String, String>()
        providers.forEach { id, container -> collectNested(container, id, providers.keys, copies, nested) }
        return nested
    }

    // a nested mod that provides an entrypoint itself is left as its own provider
    private fun collectNested(container: ModContainer, providerId: String, ids: Set<String>, copies: Map<String, String>, nested: MutableMap<String, String>) {
        for (child in container.containedMods) {
            val loaderId = child.metadata.id
            val childId = copies.getOrDefault(loaderId, loaderId)
            if (ids.contains(childId) || nested.putIfAbsent(childId, providerId) != null) continue
            collectNested(child, providerId, ids, copies, nested)
        }
    }
}
