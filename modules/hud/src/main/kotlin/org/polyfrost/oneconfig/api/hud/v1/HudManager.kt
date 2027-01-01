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

@file:OptIn(ExperimentalOneConfigUiApi::class, InternalOneConfigUiApi::class)

package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import org.apache.logging.log4j.LogManager
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.compose.node.RootNode
import org.polyfrost.compose.render.CapturingRenderer
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.compose.render.RenderContext
import org.polyfrost.compose.runtime.PolyComposeHost
import org.polyfrost.compose.runtime.PolyComposeRuntime
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.hud.v1.events.HudEditorToggleEvent
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyPressMode
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyPressState
import org.polyfrost.oneconfig.utils.v1.MHUtils
import java.lang.ref.WeakReference
import java.nio.file.Files
import java.util.Collections
import java.util.IdentityHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.function.BooleanSupplier
import java.util.function.Consumer
import java.util.function.Predicate

internal fun Throwable.isFatalHudFailure(): Boolean = this is VirtualMachineError

// the HUD registry, layout and persistence share this object's state
@Suppress("LargeClass")
public object HudManager {
    internal val LOGGER = LogManager.getLogger("OneConfig/HUD")

    private val hudProviders = HashMap<Class<out Hud>, Hud>()
    private val unsupportedHuds: MutableSet<String> = ConcurrentHashMap.newKeySet()
    // classes registered and not unregistered here, which still names a provider that Hotwire took out of hudProviders
    private val registeredHuds: MutableSet<String> = ConcurrentHashMap.newKeySet()
    // the providers as of the last load or of Hotwire's last word that it would turn mods off, by name, as it takes
    // the classes of a mod it turns off out of any collection
    private var loadedProviders: Set<String> = emptySet()
    // wrapped HUDs of mods that Hotwire turned off, kept as only their mod's compat could make them again
    private val parked = ArrayList<Hud>()
    private var drawnBeforeOff: List<PolyComposeRuntime> = emptyList()

    private val pendingUnsupported: MutableSet<Class<out Hud>> = ConcurrentHashMap.newKeySet()
    private val hudIcons = HashMap<String, String>()
    private val registrationListeners = CopyOnWriteArrayList<Runnable>()

    public var revision: Int by mutableIntStateOf(0)
        private set

    private var init = false
    private const val UI_THREAD_TIMEOUT_SECONDS = 30L
    @Volatile private var profileReloadDispatcher = Consumer<Runnable> { it.run() }
    private data class ProfileReload(
        val profile: String,
        val saveCurrent: Boolean,
        val trees: Collection<Tree>? = null,
    )
    private val pendingProfileReload = AtomicReference<ProfileReload?>(null)
    private val profileChangeListener = ConfigManager.ProfileChangeListener { newProfile ->
        pendingProfileReload.set(
            ProfileReload(newProfile, saveCurrent = false, trees = gatherHudTrees())
        )
        applyPendingProfileReload()
    }
    private const val HIDDEN_HUD_ALPHA = 0.35f
    private const val VOLATILE_HITS = 60

    /**
     * `true` while HUDs are being shown for editing or preview
     *
     * That is while either the HUD editor or the main OneConfig UI is open
     *
     * Use [isPreviewing] to decide whether a HUD should render example content, since HUDs that turn off
     * [Hud.previewsBehindMenu] stay live while the main OneConfig UI is open
     */
    @get:JvmName("isEditing")
    public val isEditing: Boolean get() = isEditorOpen || isConfigUiOpen

    /** Whether [hud] should render example content right now, see [isEditing] and [Hud.previewsBehindMenu] */
    @JvmStatic
    public fun isPreviewing(hud: Hud): Boolean = isEditorOpen || isConfigUiOpen && hud.previewsBehindMenu

    @get:ApiStatus.Internal
    @set:ApiStatus.Internal
    @JvmStatic
    public var hideInMenu: Boolean by mutableStateOf(false)

    /** Only skip drawing when this is true, skipping layout would detach merged HUDs */
    @get:ApiStatus.Internal
    @JvmStatic
    public val isHiddenByMenu: Boolean get() = hideInMenu && isConfigUiOpen && !isEditorOpen

    /** `true` only while the HUD editor screen itself is open */
    @Volatile public var isEditorOpen: Boolean = false
        private set

    /** `true` while OneConfig draws vanilla HUD elements off-screen to measure them for the HUD editor */
    @Volatile @JvmField public var isSamplingVanilla: Boolean = false

    /** Set by the OneConfig UI screen while it is open so HUDs behind it still render as previews */
    @Volatile @JvmField public var isConfigUiOpen: Boolean = false

    @ExperimentalOneConfigUiApi
    @Volatile @JvmField public var partialTick: Float = 1f

    @Volatile @JvmField public var guiScreenWidth: Float = 960f
    @Volatile @JvmField public var guiScreenHeight: Float = 540f

    @Volatile @JvmField public var layoutRefWidth: Float = 0f

    @Volatile @JvmField public var layoutRefHeight: Float = 0f

    @get:ApiStatus.Experimental
    @JvmStatic
    public val layoutReferenceWidth: Float get() = layoutRefWidth

    @get:ApiStatus.Experimental
    @JvmStatic
    public val layoutReferenceHeight: Float get() = layoutRefHeight

    @Volatile private var loadingLayout = false

    @Volatile @JvmField internal var systemReposition = false

    @ExperimentalOneConfigUiApi
    @get:JvmName("isSystemPosition")
    @JvmStatic
    public val isSystemPosition: Boolean get() = systemReposition

    internal fun noteLayoutArranged() {
        if (loadingLayout || systemReposition) return
        val w = guiScreenWidth
        val h = guiScreenHeight
        if (w > 0f) layoutRefWidth = w
        if (h > 0f) layoutRefHeight = h
    }

    @Volatile @JvmField public var isDebugScreenVisible: Boolean = false
    @Volatile @JvmField public var isTabListVisible: Boolean = false
    @Volatile @JvmField public var isGuiScreenOpen: Boolean = false
    @Volatile @JvmField public var isChatScreenOpen: Boolean = false

    /** Set by mods like Chatting while they show the full chat without opening the chat screen */
    @Volatile @JvmField public var isChatPeeking: Boolean = false

    private val isChatShown: Boolean get() = isChatScreenOpen || isChatPeeking && !isGuiScreenOpen

    /**
     * Mirrors MC's `options.hideGui` (F1)
     *
     * Hides every HUD unless the editor is open
     */
    @Volatile @JvmField public var isGuiHidden: Boolean = false

    /**
     * Set while the global HUD visibility keybind is hiding every HUD
     *
     * Like [isGuiHidden] this never applies while the editor is open
     */
    @Volatile
    @get:JvmStatic
    public var allHudsHiddenByKey: Boolean = false
        private set

    private val allHudsKeyState = KeyPressState()

    /**
     * Feeds the global HUD visibility keybind
     *
     * Presses are ignored while the editor is open, releases still count so a held key never sticks
     */
    @ApiStatus.Internal
    @JvmStatic
    public fun allHudsKeyInput(down: Boolean, mode: KeyPressMode, holdThresholdMs: Long) {
        if (isEditing && down) return
        allHudsKeyState.input(down, mode, holdThresholdMs)
        allHudsHiddenByKey = allHudsKeyState.active
    }

    /** Shows every HUD the global HUD visibility keybind hid, leaving the per-HUD keybinds alone */
    @JvmStatic
    public fun resetAllHudsKey() {
        allHudsKeyState.reset()
        allHudsHiddenByKey = false
    }

    /** Puts every HUD back to its configured visibility, undoing both the global and the per-HUD keybinds */
    @JvmStatic
    public fun resetVisibilityKeys() {
        resetAllHudsKey()
        for (hud in activeInstances) hud.resetVisibilityKey()
    }

    /**
     * Overrides how OneConfig decides whether the tab list is open, for mods which change when it opens
     *
     * `null` falls back to whether the player list key is held
     */
    @Volatile @JvmField public var tabListVisibility: BooleanSupplier? = null

    
    @Volatile @JvmField public var overrideShowInScreens: Boolean = false

    /**
     * The frame HUDs are drawn into, or null for the whole window. The mod that sets it must clear it when its
     * frame goes away.
     */
    @ApiStatus.Experimental
    @Volatile @JvmField public var viewport: HudViewport? = null

    @ApiStatus.Internal
    @Volatile @JvmField public var targetPixelWidth: Int = 0

    @ApiStatus.Internal
    @Volatile @JvmField public var targetPixelHeight: Int = 0

    @ApiStatus.Internal
    @Volatile @JvmField public var inWorld: Boolean = true

    @ApiStatus.Internal
    @Volatile @JvmField public var pendingSelection: Hud? = null

    @ApiStatus.Internal
    @Volatile @JvmField public var pendingAdd: Hud? = null

    private var wasEditing = false
    private var wasEditorOpen = false

    @ApiStatus.Internal
    public val previewRevision: MutableIntState = mutableIntStateOf(0)

    @ApiStatus.Internal
    public val renderRevision: MutableIntState = mutableIntStateOf(0)

    /** Compose cannot see changes to [activeInstances] so bump this whenever a HUD is added or removed */
    @ApiStatus.Internal
    public val instancesRevision: MutableIntState = mutableIntStateOf(0)

    @ApiStatus.Internal
    public val editorOpenRevision: MutableIntState = mutableIntStateOf(0)

    /** Bumped when [pendingSelection] is set while the editor is open, which [editorOpenRevision] does not cover */
    @ApiStatus.Internal
    public val selectionRevision: MutableIntState = mutableIntStateOf(0)

    /** Compose cannot see writes to [guiScreenWidth] and [guiScreenHeight] so this is bumped when either changes */
    @ApiStatus.Internal
    public val screenRevision: MutableIntState = mutableIntStateOf(0)

    private var notedScreenW = Float.NaN
    private var notedScreenH = Float.NaN

    private fun noteScreenSize() {
        if (guiScreenWidth == notedScreenW && guiScreenHeight == notedScreenH) return
        notedScreenW = guiScreenWidth
        notedScreenH = guiScreenHeight
        screenRevision.intValue++
    }

    private val redrawCacheDisabled = java.lang.Boolean.getBoolean("oneconfig.hud.nocache")

    @Volatile private var contentDirty = true
    private var relaidOut = false

    @JvmStatic
    public fun invalidate() {
        drawEpoch++
        contentDirty = true
    }

    // watches the snapshot state read while drawing so a change to it repaints the cached frame
    private val drawReadObserver = SnapshotStateObserver { it() }.also { it.start() }
    private val onDrawStateChanged: (Any) -> Unit = { invalidate() }
    private val onHudDrawStateChanged: (Any) -> Unit = { scope ->
        (scope as Hud).drawReads++
        contentDirty = true
    }

    internal class HudDraw(
        val runtime: PolyComposeRuntime,
        val revision: Long,
        val reads: Int,
        val epoch: Int,
        val editing: Boolean,
        val key: Any,
        val captured: Any,
        val missFrame: Long,
        var volatile: Boolean,
    ) {
        var hits = 0
    }

    private var drawnHuds = ArrayList<Hud>()
    private val layerDrawnHuds = Array(3) { ArrayList<Hud>() }
    private val layerSpareHuds = Array(3) { ArrayList<Hud>() }
    private val layerLastRender = LongArray(3) { Long.MIN_VALUE }
    private val layerReadScopes = arrayOf<Any>(this, Any(), Any())
    private var renderId = 0L
    private var drawEpoch = 0
    private var framePos = FloatArray(0)
    private var frameRedraw = BooleanArray(0)
    private var frameVolatile = BooleanArray(0)
    private var frameSize = FloatArray(0)

    private class MergedDraw {
        var groups: List<HudBackgroundMerge.Group>? = null
        var key: Any? = null
        var captured: Any? = null
    }

    /** The different z orders of [frameGroups] from low to high */
    private var groupLevels = IntArray(0)
    private var groupLevelsOf: List<HudBackgroundMerge.Group> = emptyList()

    /** One entry for each layer of each entry in [groupLevels], also used as the scope its state reads belong to */
    private var mergedDraw = emptyArray<MergedDraw>()

    internal var frameId = 0L
        private set
    private val preparedFrameValid = BooleanArray(3)
    private var lastFrameKey = Long.MIN_VALUE
    private var lastFrameViewport: HudViewport? = null
    private var lastFrameWidth = Float.NaN
    private var lastFrameHeight = Float.NaN
    private var lastFrameScale = Float.NaN

    private val frameOrder = ArrayList<Hud>()

    /** [frameOrder] plus the hidden HUDs which still contribute their background to a fused shape */
    private val layoutOrder = ArrayList<Hud>()

    private val prepareOrder = ArrayList<Hud>()

    private val backgroundOrder = ArrayList<Hud>()

    private val frameDrawn = IdentityHashMap<Hud, Boolean>()

    private var frameGroups: List<HudBackgroundMerge.Group> = emptyList()
    private var lastMergeKey: Int? = null

    private val renderable = ArrayList<Hud>()
    private var zOrderCache: List<Hud> = emptyList()
    private var zOrderFrame = Long.MIN_VALUE
    private var zOrderHuds = arrayOfNulls<Hud>(0)
    private var zOrderBounds = FloatArray(0)
    private var zOrderDrawn = BooleanArray(0)
    private var zOrderStamps = IntArray(0)
    private var zOrderValues = IntArray(0)
    private val boundsScratch = FloatArray(4)

    private const val REGISTRY_ID = "hud-registry.json"
    private const val KNOWN_HUDS = "knownHuds"
    private const val KNOWN_GROUPS = "knownGroups"

    private val knownProviders = LinkedHashSet<String>()
    private val knownGroups = LinkedHashSet<String>()
    private var registryTree: Tree? = null

    private fun registryProperty() = Properties.simple(
        KNOWN_HUDS, "Known HUDs",
        "HUD providers which have already been given their default instance.",
        emptyArray<String>(), Array<String>::class.java
    )

    private fun knownGroupsProperty() = Properties.simple(
        KNOWN_GROUPS, "Known HUD groups",
        "Default HUD groups which have already been applied once.",
        emptyArray<String>(), Array<String>::class.java
    )

    private fun loadRegistry() {
        try {
            val mgr = ConfigManager.active()
            val t = mgr.trees().firstOrNull { it.id == REGISTRY_ID }
                ?: mgr.register(Tree.tree(REGISTRY_ID).put(registryProperty()).put(knownGroupsProperty())).get()
            if (t.getProp(KNOWN_HUDS) == null) t.put(registryProperty())
            if (t.getProp(KNOWN_GROUPS) == null) t.put(knownGroupsProperty())
            t.addMetadata("hidden", true)
            t.addMetadata(ConfigManager.PROFILE_LOCAL_METADATA, true)
            registryTree = t
            readInto(t.getProp(KNOWN_HUDS)?.get(), knownProviders)
            readInto(t.getProp(KNOWN_GROUPS)?.get(), knownGroups)
        } catch (e: Exception) {
            LOGGER.error("Failed to load HUD registry, HUD deletions may not persist", e)
        }
    }

    private fun readInto(stored: Any?, into: MutableSet<String>) {
        when (stored) {
            is Array<*> -> stored.forEach { if (it != null) into.add(it.toString()) }
            is Iterable<*> -> stored.forEach { if (it != null) into.add(it.toString()) }
        }
    }

    internal fun isGroupKnown(id: String): Boolean = id in knownGroups

    internal fun markGroupKnown(id: String) {
        if (knownGroups.add(id)) saveRegistry()
    }

    private fun saveRegistry() {
        val t = registryTree ?: return
        try {
            t.getProp(KNOWN_HUDS)?.setAs(knownProviders.toTypedArray())
            t.getProp(KNOWN_GROUPS)?.setAs(knownGroups.toTypedArray())
            ConfigManager.active().save(REGISTRY_ID)
        } catch (e: Exception) {
            LOGGER.error("Failed to save HUD registry", e)
        }
    }

    @JvmStatic
    public fun markProviderKnown(hud: Hud) {
        if (knownProviders.add(savedName(hud::class.java))) saveRegistry()
    }

    /**
     * NOTE NEVER CALL THIS RAW
     *
     * THERE ARE CERTAIN THINGS THAT MUST BE DONE TO PROPERLY REGISTER AN ACTIVE HUD
     */
    public val activeInstances: ArrayList<Hud> = ArrayList<Hud>()

    @ApiStatus.Experimental
    @JvmStatic
    public fun instances(): List<Hud> = activeInstances.toList()

    private class DateTestHud : TextHud.DateTime("Date:", "yyyy-MM-dd", title = "Date")

    private class TimeTestHud : TextHud.DateTime("Time:", "HH:mm:ss", title = "Time")

    private class TextTestHud : TextHud("test", "test", Category.COMBAT, "") {
        override fun getText(): String = "mmrp\nmeow"
    }

    init {
        if (java.lang.Boolean.getBoolean("oneconfig.test")) {
            register(DateTestHud())
            register(TimeTestHud())
            register(TextTestHud())
        }
    }

    /**
     * Adds a listener that is run when a new Hud is registered
     */
    @ApiStatus.Internal
    public fun addRegistrationListener(listener: Runnable) {
        registrationListeners.add(listener)
    }

    internal fun notifyRegistrationChanged() = registrationListeners.forEach(Runnable::run)

    @JvmStatic
    public fun register(hud: Hud) {
        unsupportedHuds.remove(savedName(hud::class.java))
        registeredHuds.add(savedName(hud::class.java))
        HudStyles.captureBuiltIn(hud)
        hudProviders[hud::class.java] = hud
        revision++
        // Providers are commonly registered by later InitializationEvent handlers, after the
        // manager has already performed its first load. Coalesce those registrations into one
        // render-thread reload so default and persisted HUD instances appear on the first launch.
        if (init && activeInstances.none { it::class.java == hud::class.java }) {
            pendingProfileReload.compareAndSet(
                null,
                ProfileReload(
                    ConfigManager.activeProfile(),
                    saveCurrent = true,
                ),
            )
        }
        if (hud.updateFrequency() == 0L) LOGGER.warn("update of HUD ${hud.title} is 0, this is not recommended!")
        notifyRegistrationChanged()
    }

    @JvmStatic
    public fun register(vararg huds: Hud) {
        for (hud in huds) register(hud)
    }

    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun register(hud: Hud, configId: String? = null, icon: String? = null, supported: () -> Boolean = { true }) {
        afterInit {
            val ok = try {
                supported()
            } catch (e: Throwable) {
                if (e.isFatalHudFailure()) throw e
                LOGGER.error("Failed to check whether HUD ${hud.title} is supported, it will not be registered", e)
                false
            }
            if (!ok) {
                if (hud::class.java !in hudProviders) {
                    unsupportedHuds.add(savedName(hud::class.java))
                    pendingUnsupported.add(hud::class.java)
                }
                LOGGER.info("HUD ${hud.title} is not supported here and was not registered")
                return@afterInit
            }
            val id = configId ?: hud.configId
            when {
                id != null && icon != null -> register(hud, id, icon)
                id != null -> register(hud, id)
                else -> {
                    if (icon != null) LOGGER.warn("HUD ${hud.title} has no config id, so its icon $icon was not used")
                    register(hud)
                }
            }
        }
    }

    @JvmStatic
    public fun register(hud: Hud, configId: String) {
        hud.configId = configId
        register(hud)
    }

    /**
     * Registers a HUD under [configId] and associates a menu [icon] with that id
     *
     * The icon is used for the HUD library per-mod icon column
     *
     * [icon] is either an OC icon name such as `"combat"` resolved under `assets/oneconfig/ico/`
     * or a classpath or absolute resource path such as `"/assets/yourmod/icon.svg"`
     *
     * Lets HUD-only mods set a menu icon without registering a matching
     * [org.polyfrost.oneconfig.api.config.v1.Config]
     */
    @JvmStatic
    public fun register(hud: Hud, configId: String, icon: String) {
        hudIcons[configId] = icon
        register(hud, configId)
    }

    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun registerLater(factory: () -> Hud) {
        afterInit {
            val hud = try {
                factory()
            } catch (e: Throwable) {
                if (e.isFatalHudFailure()) throw e
                LOGGER.error("Failed to create a HUD registered with registerLater", e)
                return@afterInit
            }
            register(hud)
        }
    }

    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun registerLater(configId: String?, icon: String? = null, supported: () -> Boolean = { true }, factory: () -> Hud) {
        afterInit {
            val hud = try {
                factory()
            } catch (e: Throwable) {
                if (e.isFatalHudFailure()) throw e
                LOGGER.error("Failed to create a HUD registered with registerLater", e)
                return@afterInit
            }
            register(hud, configId, icon, supported)
        }
    }

    private val pendingRegistrations = ArrayList<() -> Unit>()
    private var registrationsOpen = false

    private fun afterInit(action: () -> Unit) {
        synchronized(pendingRegistrations) {
            if (!registrationsOpen) {
                pendingRegistrations.add(action)
                return
            }
        }
        action()
    }

    private fun runPendingRegistrations() {
        while (true) {
            val batch = synchronized(pendingRegistrations) {
                registrationsOpen = true
                if (pendingRegistrations.isEmpty()) return
                ArrayList(pendingRegistrations).also { pendingRegistrations.clear() }
            }
            for (action in batch) {
                try {
                    action()
                } catch (e: Throwable) {
                    if (e.isFatalHudFailure()) throw e
                    LOGGER.error("Failed to run a deferred HUD registration", e)
                }
            }
        }
    }

    /** The menu icon associated with [configId] via [register] or `null` if none was set */
    public fun iconFor(configId: String): String? = hudIcons[configId]

    // without the wrapped HUDs kept aside, which would be offered for adding while their mod is off
    public fun providers(): Collection<Hud> =
        if (parked.isEmpty()) hudProviders.values else hudProviders.values - parked.toSet()

    public fun <T : Hud> unregister(hud: T, removeActiveInstances: Boolean = false, delete: Boolean = false): ArrayList<T>? {
        registeredHuds.remove(savedName(hud::class.java))
        if (hudProviders.remove(hud::class.java) != null) {
            revision++
            notifyRegistrationChanged()
        }
        if (!removeActiveInstances) return null
        val out = ArrayList<T>(10.coerceAtMost(activeInstances.size))
        val iter = activeInstances.iterator()
        while (iter.hasNext()) {
            val it = iter.next()
            if (it::class.java == hud::class.java) {
                iter.remove()
                instancesRevision.intValue++
                disposeHudLogging(it, delete)
                // the class was compared just before
                @Suppress("UNCHECKED_CAST")
                out.add(it as T)
            }
        }
        return out
    }

    public fun <T : Hud> getHudsOfType(hudClass: Class<T>): ArrayList<T> {
        val out = ArrayList<T>(10.coerceAtMost(activeInstances.size))
        for (it in activeInstances) {
            if (it::class.java == hudClass) {
                // the class was compared just before
                @Suppress("UNCHECKED_CAST")
                out.add(it as T)
            }
        }
        return out
    }

    @ApiStatus.Internal
    @JvmStatic
    public fun addInstance(hud: Hud) {
        if (hud in activeInstances) return
        activeInstances.add(hud)
        instancesRevision.intValue++
        hud.setup()
        hud.captureStaticSizeDefaults()
        hud.capturePositionDefaults()
    }

    /** Whether the active profile's HUDs are loaded, which [createHud] needs. It happens while the game starts */
    @get:JvmName("isLoaded")
    @JvmStatic
    public val isLoaded: Boolean get() = init && !loadingLayout

    /**
     * Adds a new HUD of the [registered][register] type [hudClass] to the active profile, as if the player had picked it
     * in the HUD editor, and saves it
     *
     * [setup] runs before the HUD is shown or saved, to set its options and [position][Hud.setAbsolutePosition]. It
     * starts out at its [Hud.defaultPosition], or in the top left corner without one. If [setup] throws, no HUD is left
     * behind.
     *
     * Call this on the render thread. Switching profiles replaces every HUD, so look yours up with [getHudsOfType]
     * instead of keeping it.
     *
     * @return the new HUD, or `null` if its type is not registered, or allows one HUD and already has it
     * @throws IllegalStateException if HUDs are not loaded yet, see [isLoaded]
     */
    @JvmStatic
    @JvmOverloads
    public fun <T : Hud> createHud(hudClass: Class<T>, setup: Consumer<T> = Consumer {}): T? {
        // a type registered just now reloads every HUD on the next frame, which would replace the new one
        applyPendingProfileReload()
        check(isLoaded) { "HUDs are not loaded yet, so ${hudClass.name} cannot be created" }
        val provider = hudProviders[hudClass]?.takeUnless { it in parked } ?: return null
        val single = !provider.multipleInstancesAllowed()
        if (provider.isReal || single && hasHudOfType(hudClass)) return null
        val hadFile = single && Files.exists(ConfigManager.active().folder.resolve(provider.singletonTreeId))
        val hud = checkNotNull(hudClass.cast(provider.make()))
        try {
            hud.withSystemPosition {
                val (x, y) = hud.defaultPosition() ?: (10f to 10f)
                hud.setAbsolutePosition(x, y)
                setup.accept(hud)
            }
            // the size is only a guess until the content is laid out, which the position must not depend on
            if (hud.isPlacedOnScreen) {
                hud.pinCorner(HudAnchor.TopLeft)
                hud.unpinCorner()
            }
            addInstance(hud)
            if (hud !is LegacyHudMarker) layOutNew(hud)
        } catch (failure: Throwable) {
            if (!hadFile) ConfigManager.active().delete(hud.tree?.id)
            discard(hud)
            throw failure
        }
        markProviderKnown(hud)
        hud.save()
        invalidate()
        return hud
    }

    private fun layOutNew(hud: Hud) {
        try {
            updateIfDue(hud)
            layout(hud, guiScreenWidth, guiScreenHeight, 1f)
        } catch (failure: Throwable) {
            if (failure.isFatalHudFailure()) throw failure
            LOGGER.error("Failed to lay out HUD ${hud.title}", failure)
        }
    }

    public fun hasHudOfType(hudClass: Class<out Hud>): Boolean = activeInstances.any { it::class.java == hudClass }

    public fun getProvider(hudClass: Class<out Hud>): Hud? = hudProviders[hudClass]

    /** The live HUD whose config tree has this [id] used to resolve [Hud.anchorTargetId] */
    public fun instanceById(id: String): Hud? {
        val instances = activeInstances
        for (i in instances.indices) {
            val hud = instances[i]
            if (hud.tree?.id == id) return hud
        }
        return null
    }

    public fun toggleAllHuds(hud: Hud, hidden: Boolean) {
        hudProviders[hud::class.java]?.hidden = hidden
        for (it in activeInstances) {
            if (it::class.java == hud::class.java) it.hidden = hidden
        }
    }

    /**
     * Takes [hud] off the screen
     *
     * With [delete] its saved settings go too, as when the player deletes it. Without, it is back the next time HUDs load
     */
    public fun removeHud(hud: Hud, delete: Boolean = false) {
        if (!hud.isReal) LOGGER.warn("Removing HUD ${hud.title}, which has no config tree")
        if (activeInstances.remove(hud)) instancesRevision.intValue++
        disposeHudLogging(hud, delete)
    }

    private fun disposeHudLogging(hud: Hud, delete: Boolean) {
        try {
            disposeHud(hud, delete)
        } catch (failure: Throwable) {
            if (failure.isFatalHudFailure()) throw failure
            LOGGER.error("Failed to dispose HUD ${hud.title}", failure)
        }
    }

    private fun disposeHud(hud: Hud, delete: Boolean) {
        val treeId = hud.tree?.id
        var failure: Throwable? = null
        fun cleanup(action: () -> Unit) {
            try {
                action()
            } catch (next: Throwable) {
                val first = failure
                if (first == null) failure = next else first.addSuppressed(next)
            }
        }

        // A user DisposableEffect is allowed to run while the composition is disposed. Even if it
        // fails, finish detaching the HUD so a profile switch cannot leave instances from two
        // profiles active at the same time.
        cleanup { hud.runtimeInstance?.dispose() }
        hud.runtimeInstance = null
        hud.lastDraw = null
        drawReadObserver.clear(hud)
        hud.lastUpdate = Long.MIN_VALUE
        // anything hanging off this HUD goes back to screen positioning and stays where it is
        // because the relative position kept alongside the anchor is already up to date
        treeId?.let { gone ->
            for (it in activeInstances) {
                if (it.anchorTargetId == gone) cleanup { it.clearAnchor() }
            }
        }
        for (it in activeInstances) {
            if (it.mergeLinkX?.parent === hud || it.mergeLinkY?.parent === hud) cleanup { it.clearMergeLink() }
        }
        lastMergeKey = null
        if (delete) cleanup { dropSuppressionsOf(hud) }
        cleanup { invalidate() }
        try { hud.remove() } catch (_: Throwable) {}
        // a HUD the user cannot delete must never lose its config because an errant
        // unregister(delete = true) would wipe it from disk with no way to restore it
        if (delete && !hud.deletable()) {
            LOGGER.warn("refusing to delete the config of ${hud.title}, which is marked as not user-deletable")
        } else if (delete && treeId != null) {
            cleanup { ConfigManager.active().delete(treeId) }
            cleanup { CompatSnapshots.untrack(treeId) }
            cleanup {
                hud.groupPath = ""
                hud.groupBackground = ""
            }
        }
        // back to being a plain provider so a single-instance HUD can be made again later
        cleanup { hud.detachTree() }
        failure?.let { throw it }
    }

    internal fun bodyBounds(hud: Hud): FloatArray? = screenBounds(hud)

    private fun screenBounds(hud: Hud): FloatArray? {
        val out = FloatArray(4)
        return if (fillBounds(hud, out, 0)) out else null
    }

    internal fun bodyBounds(hud: Hud, out: FloatArray): Boolean = fillBounds(hud, out, 0)

    private fun fillBounds(hud: Hud, out: FloatArray, offset: Int): Boolean {
        val scale = hud.frameEffectiveScale
        val w = if (hud.staticWidth) {
            val s = hud.staticW
            if (s > 0f) s * scale else return false
        } else {
            val r = hud.renderedW
            if (r > 0f) {
                r
            } else {
                val s = hud.staticW
                if (s > 0f) s * scale else return false
            }
        }
        val h = if (hud.staticWidth) {
            val s = hud.staticH
            if (s > 0f) s * scale else return false
        } else {
            val r = hud.renderedH
            if (r > 0f) {
                r
            } else {
                val s = hud.staticH
                if (s > 0f) s * scale else return false
            }
        }
        out[offset] = hud.frameX
        out[offset + 1] = hud.frameY
        out[offset + 2] = w
        out[offset + 3] = h
        return true
    }

    private fun encloses(outer: FloatArray, inner: FloatArray): Boolean =
        inner[0] >= outer[0] && inner[1] >= outer[1] &&
            inner[0] + inner[2] <= outer[0] + outer[2] &&
            inner[1] + inner[3] <= outer[1] + outer[3]

    private fun encloses(b: FloatArray, outer: Int, inner: Int): Boolean =
        b[inner] >= b[outer] && b[inner + 1] >= b[outer + 1] &&
            b[inner] + b[inner + 2] <= b[outer] + b[outer + 2] &&
            b[inner + 1] + b[inner + 3] <= b[outer + 1] + b[outer + 3]

    @ApiStatus.Internal
    public fun zOrderedInstances(bounds: (Hud) -> FloatArray? = ::screenBounds): List<Hud> = zOrdered(activeInstances, bounds = bounds)

    private var pointerHuds = arrayOfNulls<Hud>(0)
    private var pointerStamps = IntArray(0)
    private var pointerHas = BooleanArray(0)
    private var pointerZ = IntArray(0)
    private var pointerBounds = FloatArray(0)
    private var pointerOrderHas = BooleanArray(0)
    private var pointerOrderBounds = FloatArray(0)
    private var pointerCount = -1
    private var pointerLayerKey = 0L
    private var pointerTopUnder = 0
    private var pointerTopOver = 0
    private var pointerCache: List<Hud> = emptyList()
    private val pointerScratch = FloatArray(4)

    // the ordering rules are one decision chain
    @Suppress("CyclomaticComplexMethod")
    internal fun pointerOrder(): List<Hud> {
        val list = activeInstances
        val n = list.size
        if (pointerHuds.size < n) {
            pointerHuds = arrayOfNulls(n)
            pointerStamps = IntArray(n)
            pointerHas = BooleanArray(n)
            pointerZ = IntArray(n)
            pointerBounds = FloatArray(n * 4)
            pointerOrderHas = BooleanArray(n)
            pointerOrderBounds = FloatArray(n * 4)
            pointerCount = -1
        }
        var same = pointerCount == n
        pointerCount = -1
        val b = pointerScratch
        val bounds = pointerBounds
        for (i in 0 until n) {
            val hud = list[i]
            val z = hud.frameZOrder
            if (pointerZ[i] != z) same = false
            pointerZ[i] = z
            val stamp = if (hud is LegacyHudMarker) -1 else hud.geometryStamp
            if (same && pointerHuds[i] === hud && stamp != -1 && pointerStamps[i] == stamp) continue
            val has = fillBounds(hud, b, 0)
            pointerStamps[i] = stamp
            val o = i * 4
            if (same && (pointerHuds[i] !== hud || pointerHas[i] != has || has && (
                    !bounds[o].sameBound(b[0]) || !bounds[o + 1].sameBound(b[1]) ||
                    !bounds[o + 2].sameBound(b[2]) || !bounds[o + 3].sameBound(b[3])))
            ) {
                same = false
            }
            pointerHuds[i] = hud
            pointerHas[i] = has
            if (has) {
                bounds[o] = b[0]
                bounds[o + 1] = b[1]
                bounds[o + 2] = b[2]
                bounds[o + 3] = b[3]
            }
        }
        val split = chatLayersSplit
        val layerKey = if (split) underChatKey else 0L
        val topUnder = if (split) topComposeZOrder(LAYER_UNDER_CHAT) else 0
        val topOver = topComposeZOrder(if (split) LAYER_OVER_CHAT else LAYER_ALL)
        if (layerKey != pointerLayerKey || topUnder != pointerTopUnder || topOver != pointerTopOver) {
            pointerLayerKey = layerKey
            pointerTopUnder = topUnder
            pointerTopOver = topOver
            same = false
        }
        if (same) {
            pointerCount = n
            return pointerCache
        }
        val has = pointerHas
        val depth = IntArray(n)
        for (i in 0 until n) {
            // legacy HUDs are drawn in the order they were added and do not lift the HUDs inside them
            if (!has[i] || list[i] is LegacyHudMarker) continue
            val oi = i * 4
            for (j in 0 until n) {
                if (i == j || !has[j] || list[j] is LegacyHudMarker) continue
                val oj = j * 4
                if (encloses(bounds, oj, oi) && (!encloses(bounds, oi, oj) || j < i)) depth[i]++
            }
        }
        val out = ArrayList<Hud>(n)
        val orderHas = pointerOrderHas
        val orderBounds = pointerOrderBounds
        // the same passes the HUDs are drawn in: legacy ones go under or over all Compose HUDs of their layer
        fun pass(hud: Hud): Int {
            val under = split && hud.frameUnderChat
            val within = if (hud !is LegacyHudMarker) 1 else if (hud.zOrder > (if (under) topUnder else topOver)) 2 else 0
            return if (under) within else within + 3
        }
        val order = stackOrder(list, depth, n)
        for (pass in 0..5) {
            for (i in order) {
                if (pass(list[i]) != pass) continue
                val k = out.size
                out.add(list[i])
                orderHas[k] = has[i]
                val o = i * 4
                val ok = k * 4
                orderBounds[ok] = bounds[o]
                orderBounds[ok + 1] = bounds[o + 1]
                orderBounds[ok + 2] = bounds[o + 2]
                orderBounds[ok + 3] = bounds[o + 3]
            }
        }
        pointerCache = out
        pointerCount = n
        return out
    }

    internal fun pointerBody(index: Int, out: FloatArray): Boolean {
        if (index >= pointerCache.size || !pointerOrderHas[index]) return false
        val o = index * 4
        val bounds = pointerOrderBounds
        out[0] = bounds[o]
        out[1] = bounds[o + 1]
        out[2] = bounds[o + 2]
        out[3] = bounds[o + 3]
        return true
    }

    private fun zOrdered(list: List<Hud>, byZOrder: Boolean = true, bounds: (Hud) -> FloatArray?): List<Hud> {
        val n = list.size
        if (n <= 1) return list
        val b = arrayOfNulls<FloatArray>(n)
        for (i in 0 until n) b[i] = bounds(list[i])
        val depth = IntArray(n)
        for (i in 0 until n) {
            val bi = b[i] ?: continue
            for (j in 0 until n) {
                if (i == j) continue
                val bj = b[j] ?: continue
                if (encloses(bj, bi) && (!encloses(bi, bj) || j < i)) depth[i]++
            }
        }
        return stackOrder(list, depth, n, byZOrder).map(list::get)
    }

    private fun zOrderedByBounds(list: List<Hud>, drawnOnly: Boolean, byZOrder: Boolean = true): List<Hud> {
        val n = list.size
        if (n <= 1) return list
        val b = FloatArray(n * 4)
        val has = BooleanArray(n)
        for (i in 0 until n) {
            val hud = list[i]
            if (drawnOnly && hud !in frameDrawn) continue
            has[i] = fillBounds(hud, b, i * 4)
        }
        val depth = IntArray(n)
        for (i in 0 until n) {
            if (!has[i]) continue
            val oi = i * 4
            for (j in 0 until n) {
                if (i == j || !has[j]) continue
                val oj = j * 4
                if (encloses(b, oj, oi) && (!encloses(b, oi, oj) || j < i)) depth[i]++
            }
        }
        return stackOrder(list, depth, n, byZOrder).map(list::get)
    }

    private fun stackOrder(list: List<Hud>, depth: IntArray, n: Int, byZOrder: Boolean = true): List<Int> =
        (0 until n).sortedWith(compareBy({ if (byZOrder) list[it].zOrder else 0 }, { depth[it] }))

    private fun updateAndAdvance() {
        var providerContent = false
        if (isEditing) for (hud in hudProviders.values) {
            val stamp = hud.contentStamp
            updateIfDue(hud)
            if (hud.contentStamp != stamp) providerContent = true
        }
        if (PolyComposeHost.frameWithReport()) {
            contentDirty = true
            if (isEditing) renderRevision.intValue++
        }
        if (isEditing) {
            PolyComposeHost.previews.frame(notify = false)
            if (PolyComposeHost.previews.appliedChange || providerContent) previewRevision.intValue++
        }
    }

    private fun layout(hud: Hud, screenWidth: Float, screenHeight: Float, scale: Float): RootNode {
        val hudScale = hud.frameEffectiveScale
        val rt = hud.runtime
        val changed = rt.layoutIfChanged(screenWidth / scale / hudScale, screenHeight / scale / hudScale)
        if (changed) relaidOut = true
        val root = rt.root
        if (changed || hudScale != hud.sizedScale || hud.stateRevision != hud.sizedRevision || hud.hasExternalGeometry) {
            val w = root.width * hudScale
            val h = root.height * hudScale
            if (hud.renderedW != w || hud.renderedH != h) {
                contentDirty = true
                Snapshot.withMutableSnapshot {
                    hud.renderedW = w
                    hud.renderedH = h
                }
            }
            hud.sizedW = w
            hud.sizedH = h
            hud.sizedScale = hudScale
            hud.sizedRevision = hud.stateRevision
        }
        hud.settlePin()
        return root
    }

    @ApiStatus.Internal
    @InternalOneConfigUiApi
    public fun updateIfDue(hud: Hud) {
        val frequency = hud.updateFrequency()
        if (frequency >= 0L) {
            val now = System.nanoTime()
            val last = hud.lastUpdate
            if (last != Long.MIN_VALUE && now - last < frequency) return
            hud.lastUpdate = now
        }
        try {
            hud.update()
            hud.updateFailing = false
        } catch (e: Throwable) {
            // HUDs update every frame by default, so only log until the next successful update
            if (!hud.updateFailing) LOGGER.error("Failed to update HUD ${hud.title}", e)
            hud.updateFailing = true
        }
    }

    private fun layoutOnce(hud: Hud, screenWidth: Float, screenHeight: Float, scale: Float): RootNode {
        if (hud.lastLayoutFrame == frameId) return hud.runtime.root
        hud.lastLayoutFrame = frameId
        return layout(hud, screenWidth, screenHeight, scale)
    }

    /** Whether [hud], one of the [activeInstances], should be drawn right now */
    @JvmStatic
    public fun shouldDraw(hud: Hud): Boolean =
        !isHiddenByMenu && passesVisibilityRules(hud) && (isPreviewing(hud) || shouldShow(hud))

    /** Everything [shouldDraw] checks apart from [isHiddenByMenu] and [Hud.shouldShow], which needs the HUD to be updated first */
    @ApiStatus.Internal
    @JvmStatic
    public fun passesVisibilityRules(hud: Hud): Boolean {
        if (!isPreviewing(hud) && ((hud.frameHidden && !drawsWhileHidden(hud)) || isSuppressed(hud))) return false
        return allowedOnScreen(hud)
    }

    private fun drawsWhileHidden(hud: Hud): Boolean = try {
        hud.drawsWhileHidden()
    } catch (e: Throwable) {
        LOGGER.error("Failed to check whether HUD ${hud.title} draws while hidden", e)
        false
    }

    private fun keepsBackgroundOnly(hud: Hud): Boolean =
        !isPreviewing(hud) && hud.frameHidden && !isSuppressed(hud) && hud.keepsHiddenBackground && allowedOnScreen(hud)

    private class Suppression(owner: Hud, val target: String, val reason: String) : AutoCloseable {
        private val ownerRef = WeakReference(owner)
        val owner: Hud? get() = ownerRef.get()

        override fun close() {
            if (suppressions.remove(this)) invalidate()
        }
    }

    private val suppressions = CopyOnWriteArrayList<Suppression>()

    @Volatile private var suppressed: Map<Hud, List<String>> = emptyMap()

    internal fun addSuppression(owner: Hud, otherHudId: String, reason: String): AutoCloseable {
        val suppression = Suppression(owner, normaliseHudId(otherHudId), reason)
        suppressions.add(suppression)
        invalidate()
        return suppression
    }

    private fun normaliseHudId(id: String): String = id.trim().removeSuffix(".json").removePrefix("huds/")

    private fun hasHudId(hud: Hud, id: String): Boolean =
        normaliseHudId(hud.id) == id || hud.tree?.id?.let(::normaliseHudId) == id ||
            hud.configId?.let(::normaliseHudId) == id

    private fun isActive(hud: Hud): Boolean = activeInstances.any { it === hud }

    private val frameClaims = ArrayList<Suppression>()

    private fun isOwnerShown(hud: Hud): Boolean = !hud.frameHidden && allowedOnScreen(hud) && shouldShow(hud)

    private fun refreshSuppressed() {
        if (suppressions.isEmpty()) {
            var any = false
            val instances = activeInstances
            for (i in instances.indices) {
                if (instances[i].overridesReplacesIds) {
                    any = true
                    break
                }
            }
            if (!any) {
                if (suppressed.isNotEmpty()) {
                    suppressed = emptyMap()
                    invalidate()
                }
                return
            }
        }
        val claims = frameClaims
        claims.clear()
        suppressions.removeIf { it.owner == null }
        for (s in suppressions) {
            val owner = s.owner ?: continue
            if (!isActive(owner) || !isOwnerShown(owner)) continue
            claims.add(s)
        }
        for (hud in activeInstances) {
            if (!hud.overridesReplacesIds || hud.effectivelyHidden || !isOwnerShown(hud)) continue
            val ids = try {
                hud.replacesIds
            } catch (e: Throwable) {
                if (e.isFatalHudFailure()) throw e
                LOGGER.error("Failed to read the HUDs that ${hud.title} replaces", e)
                continue
            }
            for (id in ids) claims.add(Suppression(hud, normaliseHudId(id), hud.title))
        }
        val next: Map<Hud, List<String>> = if (claims.isEmpty()) {
            emptyMap()
        } else {
            val incoming = IdentityHashMap<Hud, MutableList<Suppression>>()
            for (hud in activeInstances) {
                for (claim in claims) {
                    if (claim.owner !== hud && hasHudId(hud, claim.target)) {
                        incoming.getOrPut(hud) { ArrayList(1) }.add(claim)
                    }
                }
            }
            claims.clear()
            val effective = IdentityHashMap<Hud, Boolean>()
            val resolving = Collections.newSetFromMap(IdentityHashMap<Hud, Boolean>())
            fun isEffective(hud: Hud): Boolean {
                effective[hud]?.let { return it }
                if (!resolving.add(hud)) return true
                val shown = incoming[hud]?.none { claim -> claim.owner?.let(::isEffective) == true } != false
                resolving.remove(hud)
                effective[hud] = shown
                return shown
            }
            val map = IdentityHashMap<Hud, MutableList<String>>()
            for (hud in activeInstances) {
                if (isEffective(hud)) continue
                val reasons = ArrayList<String>(1)
                for (claim in incoming[hud] ?: continue) {
                    if (claim.owner?.let(::isEffective) == true) reasons.add(claim.reason)
                }
                map[hud] = reasons
            }
            map
        }
        if (!sameSuppressions(next, suppressed)) {
            suppressed = next
            invalidate()
        }
    }

    private fun sameSuppressions(a: Map<Hud, List<String>>, b: Map<Hud, List<String>>): Boolean {
        if (a.size != b.size) return false
        for ((hud, reasons) in a) {
            if (b[hud] != reasons) return false
        }
        return true
    }

    private fun dropSuppressionsOf(hud: Hud) {
        if (suppressions.removeIf { it.owner === hud }) invalidate()
    }

    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun isSuppressed(hud: Hud): Boolean = suppressed.containsKey(hud)

    @ExperimentalOneConfigUiApi
    @JvmStatic
    public fun suppressionReasons(hud: Hud): List<String> = suppressed[hud]?.toList() ?: emptyList()

    @Volatile private var previewSessionId = 0

    internal val previewSession: Int get() = previewSessionId

    /** Whether the current game state lets [hud] show */
    private fun allowedOnScreen(hud: Hud): Boolean {
        if (isPreviewing(hud)) return true
        if (isGuiHidden) return false
        if (allHudsHiddenByKey) return false
        if (isDebugScreenVisible && !hud.showInF3) return false
        if (isTabListVisible && !hud.showInTab) return false
        if (!overrideShowInScreens && !isConfigUiOpen) {
            // chat has its own toggle so it is never governed by "Show in GUIs"
            if (isChatShown) {
                if (!hud.showInChat) return false
            } else if (isGuiScreenOpen && !hud.showInScreens) return false
        }
        return true
    }

    private fun liveRedraw(hud: Hud): Boolean = !hud.redrawOverridden && lastDraw(hud) != null

    private fun lastDraw(hud: Hud): HudDraw? {
        return if (hud.lastDrawRender == layerLastRender[hud.lastDrawLayer]) hud.lastDraw else null
    }

    private fun readDrawsUnderChat(hud: Hud): Boolean = try {
        hud.drawsUnderChat
    } catch (e: Throwable) {
        LOGGER.error("Failed to check whether HUD ${hud.title} draws under chat", e)
        false
    }

    private fun chatZOrder(): Int {
        val instances = activeInstances
        for (i in instances.indices) if (instances[i].isChatWindow) return instances[i].zOrder
        return 0
    }

    @ApiStatus.Internal
    public fun inLayer(hud: Hud, layer: Int): Boolean = layer == LAYER_ALL || hud.frameUnderChat == (layer == LAYER_UNDER_CHAT)

    /** The highest [Hud.zOrder] of the visible Compose HUDs and merged backgrounds in [layer], which every legacy HUD above it is drawn over */
    @ApiStatus.Internal
    public fun topComposeZOrder(layer: Int): Int {
        val instances = activeInstances
        var top = Int.MIN_VALUE
        for (i in instances.indices) {
            val hud = instances[i]
            if (hud is LegacyHudMarker) continue
            val z = hud.frameZOrder
            if (z > top && hud.isVisible.value && inLayer(hud, layer)) top = z
        }
        // hidden HUDs can leave their background behind
        for (i in frameGroups.indices) if (inLayer(frameGroups[i], layer)) top = maxOf(top, frameGroups[i].zOrder)
        return top
    }

    private fun inLayer(group: HudBackgroundMerge.Group, layer: Int): Boolean =
        layer == LAYER_ALL || group.members.isNotEmpty() && inLayer(group.members[0], layer)

    private var underChatKey = 0L

    private fun assignChatLayers() {
        for (group in frameGroups) {
            val huds = group.members
            if (huds.any { it.frameUnderChat } && !huds.all { it.frameUnderChat }) {
                for (hud in huds) hud.frameUnderChat = false
            }
        }
        var key = 0L
        var under = false
        for (hud in activeInstances) {
            if (!hud.frameUnderChat) continue
            under = true
            key = key * 31L + System.identityHashCode(hud)
        }
        if (key != underChatKey) {
            underChatKey = key
            contentDirty = true
            for (draw in mergedDraw) draw.groups = null
        }
        hasUnderChatHuds = under
    }

    private fun updateGroupLevels() {
        val groups = frameGroups
        var changed = groups !== groupLevelsOf
        for (i in groups.indices) {
            val group = groups[i]
            val z = lowestZOrder(group)
            if (group.zOrder != z) {
                group.zOrder = z
                changed = true
            }
        }
        if (!changed) return
        groupLevelsOf = groups
        groupLevels = levelsOf(groups)
        for (draw in mergedDraw) drawReadObserver.clear(draw)
        mergedDraw = Array(groupLevels.size * 3) { MergedDraw() }
        contentDirty = true
    }

    private fun lowestZOrder(group: HudBackgroundMerge.Group): Int {
        val members = group.members
        var z = Int.MAX_VALUE
        for (i in members.indices) z = minOf(z, members[i].zOrder)
        return z
    }

    private fun levelsOf(groups: List<HudBackgroundMerge.Group>): IntArray =
        groups.map(::lowestZOrder).distinct().sorted().toIntArray()

    @ApiStatus.Internal
    public const val LAYER_ALL: Int = 0

    @ApiStatus.Internal
    public const val LAYER_UNDER_CHAT: Int = 1

    @ApiStatus.Internal
    public const val LAYER_OVER_CHAT: Int = 2

    @ApiStatus.Internal
    @JvmStatic
    public var hasUnderChatHuds: Boolean = false
        private set

    @ApiStatus.Internal
    @JvmStatic
    public var chatLayersSplit: Boolean = false

    private fun stored(hud: Hud, draw: HudDraw) {
        hud.lastDraw = draw
        hud.lastDrawRender = renderId
        hud.lastDrawLayer = renderLayer
        drawnHuds.add(hud)
    }

    private var liveChroma = false

    private fun collapsesWhenNotShown(hud: Hud): Boolean = try {
        hud.collapsesWhenNotShown()
    } catch (e: Throwable) {
        LOGGER.error("Failed to check whether HUD ${hud.title} collapses when not shown", e)
        false
    }

    private fun collectFrameOrder(): Boolean {
        frameOrder.clear()
        layoutOrder.clear()
        frameDrawn.clear()
        var volatileContent = false
        val instances = activeInstances
        val chatZ = chatZOrder()
        var drawnKey = instances.size.toLong()
        for (i in instances.indices) {
            val hud = instances[i]
            hud.frameUnderChat = false
            if (hud is LegacyHudMarker) {
                hud.frameUnderChat = hud.canReorder && !hud.isChatWindow && hud.zOrder < chatZ && passesVisibilityRules(hud)
                continue
            }
            val visible = passesVisibilityRules(hud)
            val backgroundOnly = !visible && keepsBackgroundOnly(hud)
            if (visible || backgroundOnly) {
                updateIfDue(hud)
                val show = isPreviewing(hud) || shouldShow(hud)
                if (!show) {
                    hud.setVisible(false)
                    continue
                }
                frameDrawn[hud] = visible
                hud.frameUnderChat = if (hud.zOrder == chatZ) readDrawsUnderChat(hud) else hud.zOrder < chatZ
                drawnKey = drawnKey * 31L + System.identityHashCode(hud) * 2L + (if (visible) 1L else 0L)
            }
            hud.setVisible(visible)
        }
        for (hud in activeInstances) {
            hud.setCollapsed(!isEditing && hud !is LegacyHudMarker && hud !in frameDrawn && collapsesWhenNotShown(hud))
            if (hud.lastDraw != null) dropUnusedDraw(hud)
        }
        val writes = hudStateWrites.get()
        val guiScale = prepareScale
        geometrySkip = geometryStable && !isEditing && writes == geometryWrites && drawnKey == geometryDrawn &&
            guiScreenWidth == geometryW && guiScreenHeight == geometryH && guiScale == geometryScale && polledUnchanged()
        geometryWrites = writes
        geometryDrawn = drawnKey
        geometryW = guiScreenWidth
        geometryH = guiScreenHeight
        geometryScale = guiScale
        if (geometrySkip) zOrderFrame = frameId
        val ordered = if (geometrySkip) zOrderCache else orderedForRender()
        val backgroundOnly = backgroundOrder
        backgroundOnly.clear()
        for (i in ordered.indices) {
            val hud = ordered[i]
            val visible = frameDrawn[hud] ?: continue
            if (visible) {
                frameOrder.add(hud)
                if (hud.frameAlwaysRedraw && !(liveChroma && !isEditing && liveRedraw(hud))) volatileContent = true
            } else {
                backgroundOnly.add(hud)
                if (hud.bgChroma) volatileContent = true
            }
        }
        for (i in frameOrder.indices) layoutOrder.add(frameOrder[i])
        for (i in backgroundOnly.indices) layoutOrder.add(backgroundOnly[i])
        backgroundOnly.clear()
        return volatileContent
    }

    // a draw can hold large images, and the layer it was made for may not be rendered again
    private fun dropUnusedDraw(hud: Hud) {
        if (frameDrawn[hud] == true) return
        hud.lastDraw = null
        drawReadObserver.clear(hud)
    }

    private fun shouldShow(hud: Hud): Boolean = try {
        hud.shouldShow()
    } catch (e: Throwable) {
        LOGGER.error("Failed to check whether HUD ${hud.title} should show", e)
        true
    }

    private inline fun prepareFrame(
        screenWidth: Float,
        screenHeight: Float,
        selectHuds: () -> List<Hud>,
        afterPreparation: Runnable? = null,
    ): Float {
        drainProfileReload()
        drainUnsupported()
        noteScreenSize()
        if (init) HudGroups.applyPendingDefaults()
        migratePositions(screenWidth, screenHeight)
        val scale = drawScale()
        prepareScale = scale

        frameId++

        // opening or closing the menu or editor swaps between preview and live content, so every HUD gets
        // one immediate update on the edge instead of waiting out its remaining interval
        if (wasEditing != isEditing || wasEditorOpen != isEditorOpen) {
            wasEditing = isEditing
            wasEditorOpen = isEditorOpen
            previewSessionId++
            for (hud in activeInstances) hud.lastUpdate = Long.MIN_VALUE
        }
        refreshSuppressed()

        geometrySkip = false
        val huds = selectHuds()
        updateAndAdvance()
        relaidOut = false
        layoutAll(huds, screenWidth, screenHeight, scale)
        if (relaidOut) {
            contentDirty = true
            if (isEditing) renderRevision.intValue++
        }
        updateBackgroundGroups(huds, screenWidth, screenHeight, scale)
        assignChatLayers()
        updateGroupLevels()

        // Atlas rendering can invalidate HUD content after composition has reconciled icon handles.
        // Run it before consuming contentDirty so those changes are drawn in this frame.
        afterPreparation?.run()
        return scale
    }

    @ApiStatus.Internal
    @InternalOneConfigUiApi
    @JvmOverloads
    public fun beginFrame(screenWidth: Float, screenHeight: Float, beforeDirtyCheck: Runnable? = null, alwaysRender: Boolean = false, liveChroma: Boolean = false): Boolean {
        var volatileContent = false
        this.liveChroma = liveChroma
        val scale = prepareFrame(screenWidth, screenHeight, {
            volatileContent = collectFrameOrder()
            layoutOrder
        }, beforeDirtyCheck)
        if (liveChroma && anyChromaGroup()) volatileContent = true

        val key = frameKey()
        val vp = viewport
        val keyChanged = key != lastFrameKey || vp != lastFrameViewport ||
            screenWidth != lastFrameWidth || screenHeight != lastFrameHeight || scale != lastFrameScale
        lastFrameKey = key
        lastFrameViewport = vp
        lastFrameWidth = screenWidth
        lastFrameHeight = screenHeight
        lastFrameScale = scale

        val neverCache = redrawCacheDisabled || volatileContent

        val dirty = contentDirty || keyChanged || neverCache
        contentDirty = false
        preparedFrameValid.fill(dirty || alwaysRender)
        return dirty
    }

    private fun drawScale(): Float = viewport?.scale ?: Platform.compatibility().options().guiScale

    private fun anyChromaGroup(): Boolean {
        val groups = frameGroups
        for (i in groups.indices) if (groups[i].chroma) return true
        return false
    }

    private fun layoutAll(huds: List<Hud>, screenWidth: Float, screenHeight: Float, scale: Float) {
        for (i in huds.indices) {
            val hud = huds[i]
            try {
                layoutOnce(hud, screenWidth, screenHeight, scale)
            } catch (e: Throwable) {
                LOGGER.error("Failed to lay out HUD ${hud.title}", e)
            }
        }
    }

    /**
     * Rebuilds the fused background shapes for HUDs which sit against each other
     *
     * Tells the HUDs in a fused shape to stop drawing their own background
     *
     * Cheap on frames where nothing moved because the shapes are only re-traced
     * when a position or size or background style actually changed
     */
    // the grouping rules are one decision chain
    @Suppress("CyclomaticComplexMethod")
    private fun updateBackgroundGroups(ordered: List<Hud>, screenWidth: Float, screenHeight: Float, scale: Float) {
        val writes = hudStateWrites.get()
        val skip = geometrySkip && lastMergeKey != null && writes == mergeWrites
        mergeWrites = writes
        if (skip) return
        var collapsedKey = 0
        var collapsedStable = true
        for (hud in activeInstances) {
            if (!hud.isCollapsed) continue
            val stamp = try {
                hud.geometryStamp
            } catch (e: Throwable) {
                LOGGER.error("Failed to read the geometry of HUD ${hud.title}", e)
                -1
            }
            if (stamp == -1) collapsedStable = false
            collapsedKey = (collapsedKey * 31 + System.identityHashCode(hud)) * 31 + stamp
        }
        var stable = collapsedStable && lastMergeKey != null && ordered.size == mergeCheckHuds.size && collapsedKey == mergeCollapsedKey
        mergeCollapsedKey = collapsedKey
        if (mergeCheckHuds.size != ordered.size) {
            mergeCheckHuds = arrayOfNulls(ordered.size)
            mergeCheckStamps = IntArray(ordered.size)
        }
        for (i in ordered.indices) {
            val hud = ordered[i]
            val stamp = hud.geometryStamp
            if (stamp == -1 || mergeCheckHuds[i] !== hud || mergeCheckStamps[i] != stamp) stable = false
            mergeCheckHuds[i] = hud
            mergeCheckStamps[i] = stamp
        }
        if (stable) return
        val key = HudBackgroundMerge.layoutKey(ordered) * 31 + collapsedKey
        if (key == lastMergeKey) return
        lastMergeKey = key
        // the fused outline can change without anything else asking for a redraw
        // for example when a hidden HUD which keeps its background resizes
        // so the cached frame is no longer good
        contentDirty = true

        // the first HUD of a fused shape is the one the others follow
        // so visible ones go first and the drawing order must not change it
        val instances = activeInstances.toList()
        val huds = if (ordered.all { it.zOrder == 0 }) ordered
        else zOrderedByBounds(ordered.sortedBy(instances::indexOf), drawnOnly = false, byZOrder = false)
            .sortedBy { frameDrawn[it] == false }

        val wholeShapes = ArrayList<HudBackgroundMerge.Group>()
        val inWholeGroup = Collections.newSetFromMap(IdentityHashMap<Hud, Boolean>())
        for ((members, styled) in wholeGroupMembers(huds).values) {
            wholeShapes.add(HudBackgroundMerge.wholeGroup(members, styled) ?: continue)
            inWholeGroup.addAll(members)
        }
        val mergeable = if (mergeExclusions.isEmpty() && inWholeGroup.isEmpty()) {
            huds
        } else {
            huds.filter { hud -> !isMergeExcluded(hud) && hud !in inWholeGroup }
        }
        val refW = if (layoutRefWidth > 0f) layoutRefWidth else screenWidth
        val refH = if (layoutRefHeight > 0f) layoutRefHeight else screenHeight
        val collapsed = activeInstances.filter { it.isCollapsed && !isMergeExcluded(it) }
        for (hud in collapsed) {
            if (hud.renderedW > 0f && hud.renderedH > 0f) continue
            try {
                layoutOnce(hud, screenWidth, screenHeight, scale)
            } catch (e: Throwable) {
                LOGGER.error("Failed to lay out HUD ${hud.title}", e)
            }
        }
        val linkGroups = withCollapseIgnored {
            val linkable = if (collapsed.isEmpty()) mergeable
            else zOrdered(activeInstances.filter { it in mergeable || it in collapsed }, byZOrder = false) {
                floatArrayOf(it.x, it.y, it.scaledWidth, it.scaledHeight)
            }
            var groups = HudBackgroundMerge.computeGroups(linkable, refW, refH)
            if (releaseStaleMergeLinks(groups)) groups = HudBackgroundMerge.computeGroups(linkable, refW, refH)
            updateMergeLinks(groups)
            groups
        }
        val fusedGroups = if (collapsed.isEmpty()) linkGroups else HudBackgroundMerge.computeGroups(mergeable, refW, refH)
        frameGroups = wholeShapes + fusedGroups
        val merged = Collections.newSetFromMap(IdentityHashMap<Hud, Boolean>())
        for (group in fusedGroups) merged.addAll(group.huds)

        var changed = false
        for (hud in activeInstances) {
            if (hud.bgFused != (hud in merged) || hud.bgGrouped != (hud in inWholeGroup)) {
                changed = true
                break
            }
        }
        if (!changed) return

        Snapshot.withMutableSnapshot {
            for (hud in activeInstances) {
                hud.bgFused = hud in merged
                hud.bgGrouped = hud in inWholeGroup
            }
        }
        // the flag is read during composition so recompose and re-lay out now
        // instead of letting the change land a frame late
        // which would show a doubled or missing background for one frame
        Snapshot.sendApplyNotifications()
        PolyComposeHost.frame()
        for (hud in huds) hud.lastLayoutFrame = -1L
        layoutAll(huds, screenWidth, screenHeight, scale)
        contentDirty = true
    }

    private var mergeExclusions: List<Hud> = emptyList()

    internal var ignoreCollapse = false
        private set

    private inline fun <T> withCollapseIgnored(block: () -> T): T {
        ignoreCollapse = true
        try {
            return block()
        } finally {
            ignoreCollapse = false
        }
    }
    internal var prepareScale = Float.NaN
        private set

    private fun wholeGroupMembers(huds: List<Hud>): Map<String, Pair<List<Hud>, List<Hud>>> {
        val members = LinkedHashMap<String, Pair<MutableList<Hud>, MutableList<Hud>>>()
        val drawn = Collections.newSetFromMap(IdentityHashMap<Hud, Boolean>()).apply { addAll(huds) }
        for (hud in activeInstances) {
            if (hud is LegacyHudMarker || !hud.canMergeBackground() || hud.borderEnabled) continue
            val id = HudGroups.wholeGroupBackgroundOf(hud) ?: continue
            val (shown, styled) = members.getOrPut(id) { ArrayList<Hud>() to ArrayList() }
            styled.add(hud)
            if (hud in drawn && !hud.isCollapsed && (!hud.effectivelyHidden || hud.keepBgWhenHidden) && (isEditing || hud in frameDrawn)) shown.add(hud)
        }
        return members.entries.filter { it.value.first.isNotEmpty() }
            .sortedBy { (id, value) -> value.first.first().groupPath.split(HudGroups.SEPARATOR).indexOf(id) }
            .associate { it.key to it.value }
    }
    private var geometrySkip = false
    private var geometryStable = false
    private var geometryWrites = -1
    private var geometryDrawn = 0L
    private var geometryW = Float.NaN
    private var geometryH = Float.NaN
    private var geometryScale = Float.NaN
    private val polled = ArrayList<Hud>()
    private var polledStamps = IntArray(0)
    private var mergeWrites = -1
    private var mergeCollapsedKey = 0
    private var mergeCheckHuds = arrayOfNulls<Hud>(0)
    private var mergeCheckStamps = IntArray(0)

    /**
     * HUDs kept out of merging for now
     *
     * Used by the editor while the user pulls one out of a fused shape
     *
     * An excluded HUD draws its own background again and stops dragging its neighbours along
     * so it comes away cleanly and re-merges wherever it is dropped
     */
    @ApiStatus.Internal
    @JvmStatic
    public fun setMergeExclusions(huds: Collection<Hud>) {
        val next = huds.toList()
        if (next.size == mergeExclusions.size && next.indices.all { next[it] === mergeExclusions[it] }) return
        mergeExclusions = next
        invalidate()
        // unlink right away so moving an excluded HUD never drags its neighbours with it
        Snapshot.withMutableSnapshot {
            for (hud in activeInstances) {
                val excluded = isMergeExcluded(hud)
                hud.clearMergeLinks(
                    clearX = excluded || hud.mergeLinkX?.parent?.let(::isMergeExcluded) == true,
                    clearY = excluded || hud.mergeLinkY?.parent?.let(::isMergeExcluded) == true,
                )
            }
        }
        lastMergeKey = null
        invalidate()
    }

    private fun isMergeExcluded(hud: Hud): Boolean = mergeExclusions.any { it === hud }

    /** Every HUD fused into the same background shape as [hud] including [hud] itself */
    @ApiStatus.Internal
    @JvmStatic
    public fun mergeGroupOf(hud: Hud): List<Hud> =
        frameGroups.firstOrNull { group -> group.huds.any { it === hud } }?.huds ?: listOf(hud)

    @ApiStatus.Internal
    @JvmStatic
    public fun isMergeCandidate(hud: Hud): Boolean = HudBackgroundMerge.canMerge(hud)

    @ApiStatus.Internal
    @JvmStatic
    public fun backgroundStylesMatch(a: Hud, b: Hud): Boolean = HudBackgroundMerge.canFuse(a, b)

    /**
     * Holds every HUD in a fused shape against the neighbour it touches at the point where the two meet
     * so a HUD which grows keeps the shape flush
     *
     * These links live only as long as the merge does
     *
     * A HUD which stops being merged is let go and stays where it was left
     */
    private fun updateMergeLinks(groups: List<HudBackgroundMerge.Group>) {
        Snapshot.withMutableSnapshot {
            for (group in groups) {
                for (link in group.links) {
                    link.child.applyMergeLink(link.parent, link.childPoint, link.parentPoint, link.axis)
                }
            }
            releaseStaleMergeLinks(groups)
            for (hud in activeInstances) hud.keepMergedPosition()
        }
    }

    private fun releaseStaleMergeLinks(groups: List<HudBackgroundMerge.Group>): Boolean {
        val linkedX = Collections.newSetFromMap(IdentityHashMap<Hud, Boolean>())
        val linkedY = Collections.newSetFromMap(IdentityHashMap<Hud, Boolean>())
        for (group in groups) {
            for (link in group.links) (if (link.axis == MergeAxis.X) linkedX else linkedY).add(link.child)
        }
        var released = false
        Snapshot.withMutableSnapshot {
            for (hud in activeInstances) {
                val clearX = hud !in linkedX && hud.mergeLinkX != null
                val clearY = hud !in linkedY && hud.mergeLinkY != null
                if (!clearX && !clearY) continue
                hud.releaseMergeLinks(clearX, clearY)
                released = true
            }
        }
        return released
    }

    /**
     * Paints the fused backgrounds of merged HUDs in gui units
     *
     * Used by renderers which draw the HUD trees themselves (the editor viewport)
     * instead of going through [render]
     *
     * The HUDs in a fused shape do not draw their own background
     * so without this they would show up bare
     */
    @ApiStatus.Internal
    @InternalOneConfigUiApi
    public fun drawMergedBackgrounds(ctx: RenderContext) {
        drawMergedBackgrounds(ctx, LAYER_ALL, null)
    }

    /**
     * Calls [drawHud] for each of [huds], which must be in the order of [zOrderedInstances], and paints every fused
     * background in gui units right before the first HUD at its [Hud.zOrder]
     */
    @ApiStatus.Internal
    @InternalOneConfigUiApi
    public fun drawWithMergedBackgrounds(ctx: RenderContext, huds: List<Hud>, drawHud: (Hud) -> Unit) {
        var next = 0
        for (level in levelsOf(frameGroups)) {
            while (next < huds.size && huds[next].zOrder < level) drawHud(huds[next++])
            drawMergedBackgrounds(ctx, LAYER_ALL, level)
        }
        while (next < huds.size) drawHud(huds[next++])
    }

    private fun drawMergedBackgrounds(ctx: RenderContext, layer: Int, level: Int?) {
        for (group in frameGroups) {
            if (!inLayer(group, layer) || level != null && lowestZOrder(group) != level) continue
            try {
                group.draw(ctx)
            } catch (e: Throwable) {
                LOGGER.error("Failed to draw merged HUD background", e)
            }
        }
    }

    private fun frameKey(): Long {
        var key = activeInstances.size.toLong() * 31L + frameOrder.size
        key = key * 31L + layoutOrder.size
        // one HUD hiding while another appears must not leave the cached frame in place
        val order = layoutOrder
        for (i in order.indices) key = key * 31L + System.identityHashCode(order[i])
        key = key * 31L + (if (isDebugScreenVisible) 1 else 0)
        key = key * 31L + (if (isTabListVisible) 1 else 0)
        key = key * 31L + (if (isGuiScreenOpen) 1 else 0)
        key = key * 31L + (if (isChatShown) 1 else 0)
        key = key * 31L + (if (isGuiHidden) 1 else 0)
        key = key * 31L + (if (allHudsHiddenByKey) 1 else 0)
        key = key * 31L + (if (overrideShowInScreens) 1 else 0)
        key = key * 31L + (if (isEditing) 1 else 0)
        key = key * 31L + (if (inWorld) 1 else 0)
        key = key * 31L + targetPixelWidth
        key = key * 31L + targetPixelHeight
        return key
    }

    private fun orderedForRender(): List<Hud> {
        // legacy and compat HUDs draw through their own renderers, and reading their size or hidden
        // flag can mean measuring text or going through reflection, so keep them out of this pass
        geometryStable = false
        val list = renderable
        list.clear()
        for (hud in activeInstances) if (hud !is LegacyHudMarker) list.add(hud)
        val n = list.size
        if (n <= 1) return list
        if (zOrderHuds.size < n) {
            zOrderHuds = arrayOfNulls(n)
            zOrderBounds = FloatArray(n * 4)
            zOrderDrawn = BooleanArray(n)
            zOrderStamps = IntArray(n)
            zOrderValues = IntArray(n)
        }
        var same = zOrderCache.size == n
        val b = boundsScratch
        for (i in 0 until n) {
            val hud = list[i]
            val drawn = hud in frameDrawn
            val z = hud.zOrder
            if (zOrderValues[i] != z) same = false
            zOrderValues[i] = z
            val stamp = if (drawn) hud.geometryStamp else 0
            if (same && zOrderHuds[i] === hud && zOrderDrawn[i] == drawn && stamp != -1 && zOrderStamps[i] == stamp) continue
            zOrderDrawn[i] = drawn
            zOrderStamps[i] = stamp
            val bounded = drawn && fillBounds(hud, b, 0)
            val x = if (bounded) b[0] else Float.NaN
            val y = if (bounded) b[1] else Float.NaN
            val w = if (bounded) b[2] else Float.NaN
            val h = if (bounded) b[3] else Float.NaN
            val o = i * 4
            if (same && (zOrderHuds[i] !== hud ||
                    !zOrderBounds[o].sameBound(x) || !zOrderBounds[o + 1].sameBound(y) ||
                    !zOrderBounds[o + 2].sameBound(w) || !zOrderBounds[o + 3].sameBound(h))
            ) {
                same = false
            }
            zOrderHuds[i] = hud
            zOrderBounds[o] = x
            zOrderBounds[o + 1] = y
            zOrderBounds[o + 2] = w
            zOrderBounds[o + 3] = h
        }
        var stable = true
        polled.clear()
        for (i in 0 until n) {
            if (!zOrderDrawn[i]) continue
            val hud = list[i]
            if (hud.geometryStateOnly) continue
            if (hud.geometryPollable) polled.add(hud) else stable = false
        }
        if (polledStamps.size < polled.size) polledStamps = IntArray(polled.size)
        for (i in polled.indices) polledStamps[i] = polled[i].geometryStamp
        geometryStable = stable
        zOrderFrame = frameId
        if (same) return zOrderCache
        contentDirty = true
        zOrderCache = zOrderedByBounds(list, true)
        return zOrderCache
    }

    private fun polledUnchanged(): Boolean {
        for (i in polled.indices) {
            val stamp = polled[i].geometryStamp
            if (stamp == -1 || stamp != polledStamps[i]) return false
        }
        return true
    }

    private fun Float.sameBound(other: Float): Boolean =
        this == other || (this.isNaN() && other.isNaN())

    @ApiStatus.Internal
    @InternalOneConfigUiApi
    public fun prepare(screenWidth: Float, screenHeight: Float) {
        prepareFrame(screenWidth, screenHeight, {
            prepareOrder.clear()
            val instances = activeInstances
            for (i in instances.indices) {
                val hud = instances[i]
                if (hud is LegacyHudMarker) continue
                val previewing = isPreviewing(hud)
                val visible = previewing || inWorld && passesVisibilityRules(hud)
                val backgroundOnly = !visible && inWorld && keepsBackgroundOnly(hud)
                if (visible || backgroundOnly) {
                    updateIfDue(hud)
                    if (previewing || shouldShow(hud)) {
                        hud.setVisible(visible)
                        prepareOrder.add(hud)
                        continue
                    }
                }
                hud.setVisible(false)
            }
            prepareOrder
        })
    }

    @ApiStatus.Internal
    @InternalOneConfigUiApi
    @JvmOverloads
    public fun render(ctx: RenderContext, screenWidth: Float, screenHeight: Float, volatileCtx: RenderContext? = null, layer: Int = LAYER_ALL) {
        val prepared = preparedFrameValid[layer]
        if (layer == LAYER_ALL) preparedFrameValid.fill(false) else {
            preparedFrameValid[layer] = false
            preparedFrameValid[LAYER_ALL] = false
        }
        val scale = if (prepared) {
            drawScale()
        } else {
            prepareFrame(screenWidth, screenHeight, {
                collectFrameOrder()
                layoutOrder
            })
        }

        val vp = viewport
        ctx.save()
        if (vp != null) ctx.translate(vp.x, vp.y)
        ctx.scale(scale, scale)

        val cr = ctx.renderer as? CapturingRenderer
        val cacheNodes = ctx.cacheNodes
        ctx.cacheNodes = cr != null
        renderLayer = layer
        val previous = layerDrawnHuds[layer]
        drawnHuds = layerSpareHuds[layer]
        drawnHuds.clear()
        val framePositions = !isEditing
        if (framePositions) {
            if (framePos.size < frameOrder.size * 3) {
                framePos = FloatArray(frameOrder.size * 3)
                frameRedraw = BooleanArray(frameOrder.size)
                frameVolatile = BooleanArray(frameOrder.size)
            }
            for (i in frameOrder.indices) {
                val hud = frameOrder[i]
                framePos[i * 3] = hud.frameX
                framePos[i * 3 + 1] = hud.frameY
                framePos[i * 3 + 2] = hud.frameEffectiveScale
                frameRedraw[i] = hud.frameAlwaysRedraw
            }
        }
        val split = volatileCtx != null && cr != null && volatileCtx.renderer is CapturingRenderer && framePositions && splitLayers(layer)
        if (split) {
            volatileCtx.save()
            if (vp != null) volatileCtx.translate(vp.x, vp.y)
            volatileCtx.scale(scale, scale)
        }
        val volatileCacheNodes = volatileCtx?.cacheNodes ?: false
        volatileCtx?.cacheNodes = split
        val splitCtx = if (split) volatileCtx else null
        if (framePositions) {
            drawFrame(ctx, cr, splitCtx, true, screenWidth, screenHeight, scale, layer)
        } else {
            drawReadObserver.observeReads(layerReadScopes[layer], onDrawStateChanged) {
                drawFrame(ctx, cr, splitCtx, false, screenWidth, screenHeight, scale, layer)
            }
        }
        for (i in previous.indices) {
            val hud = previous[i]
            if (hud.lastDrawRender != renderId && hud.lastDrawLayer == layer) drawReadObserver.clear(hud)
        }
        layerSpareHuds[layer] = previous
        layerDrawnHuds[layer] = drawnHuds
        layerLastRender[layer] = renderId
        renderId++

        ctx.cacheNodes = cacheNodes
        ctx.restore()
        volatileCtx?.cacheNodes = volatileCacheNodes
        if (split) volatileCtx.restore()
    }

    private var mergedCtx: RenderContext? = null
    private var mergedCr: CapturingRenderer? = null
    private var mergedLayer = LAYER_ALL
    private var mergedLevel = 0
    private var renderLayer = LAYER_ALL

    private val mergedBackgroundsBlock: () -> Unit = {
        val ctx = mergedCtx
        if (ctx != null) drawMergedBackgroundsCached(ctx, mergedCr, mergedLayer, mergedLevel)
    }

    private fun drawMergedBackgroundsCached(ctx: RenderContext, cr: CapturingRenderer?, layer: Int, level: Int) {
        if (cr == null || anyChromaGroup()) {
            drawMergedBackgrounds(ctx, layer, groupLevels[level])
        } else {
            val cached = mergedDraw[level * 3 + layer]
            val key = cached.key
            val captured = cached.captured
            if (cached.groups === frameGroups && key != null && captured != null && cr.sameState(key) && cr.valid(captured)) {
                cr.append(captured)
            } else {
                val state = cr.stateKey()
                val mark = cr.mark()
                drawMergedBackgrounds(ctx, layer, groupLevels[level])
                cached.groups = frameGroups
                cached.key = state
                cached.captured = cr.since(mark)
            }
        }
    }

    // the renderer, its caches and the frame's size all have to reach the HUDs
    @Suppress("LongParameterList")
    private fun drawFrame(
        ctx: RenderContext,
        cr: CapturingRenderer?,
        splitCtx: RenderContext?,
        framePositions: Boolean,
        screenWidth: Float,
        screenHeight: Float,
        scale: Float,
        layer: Int,
    ) {
        var from = 0
        for (level in groupLevels.indices) {
            var to = from
            while (to < frameOrder.size && frameOrder[to].zOrder < groupLevels[level]) to++
            if (to > from) drawFrameHuds(ctx, cr, splitCtx, framePositions, screenWidth, screenHeight, scale, layer, from, to)
            from = to
            mergedCtx = ctx
            mergedCr = cr
            mergedLayer = layer
            mergedLevel = level
            try {
                drawReadObserver.observeReads(mergedDraw[level * 3 + layer], onDrawStateChanged, mergedBackgroundsBlock)
            } finally {
                mergedCtx = null
                mergedCr = null
            }
        }
        drawFrameHuds(ctx, cr, splitCtx, framePositions, screenWidth, screenHeight, scale, layer, from, frameOrder.size)
    }

    private fun drawFrameHuds(
        ctx: RenderContext,
        cr: CapturingRenderer?,
        splitCtx: RenderContext?,
        framePositions: Boolean,
        screenWidth: Float,
        screenHeight: Float,
        scale: Float,
        layer: Int,
        from: Int,
        to: Int,
    ) {
        val splitCr = splitCtx?.renderer as? CapturingRenderer
        try {
            for (i in from until to) {
                val hud = frameOrder[i]
                if (!inLayer(hud, layer)) continue
                val hudCtx: RenderContext
                val hudCr: CapturingRenderer?
                if (splitCtx != null && frameVolatile[i]) {
                    hudCtx = splitCtx
                    hudCr = splitCr
                } else {
                    hudCtx = ctx
                    hudCr = cr
                }
                val hudScale = if (framePositions) framePos[i * 3 + 2] else hud.effectiveScale
                val clickPass = HudClickInput.passStart(hud)
                val root = try {
                    layoutOnce(hud, screenWidth, screenHeight, scale)
                } catch (e: Throwable) {
                    LOGGER.error("Failed to lay out HUD ${hud.title}", e)
                    continue
                }
                hudCtx.save()
                if (framePositions) hudCtx.translate(framePos[i * 3], framePos[i * 3 + 1]) else hudCtx.translate(hud.x, hud.y)
                if (hudScale != 1f) hudCtx.scale(hudScale, hudScale)
                val rt = hud.runtimeOrNull
                val redraw = if (framePositions) frameRedraw[i] else hud.alwaysRedraw
                if (hudCr == null || rt == null || redraw && hud.redrawOverridden) {
                    HudClickInput.recorded(hud, clickPass)
                    drawHud(hud, root, hudCtx)
                } else {
                    val cached = lastDraw(hud)
                    if (cached != null && cached.runtime === rt && cached.revision == rt.revision && cached.reads == hud.drawReads &&
                        cached.epoch == drawEpoch && cached.editing == isEditing && hudCr.sameState(cached.key) && hudCr.valid(cached.captured)
                    ) {
                        hudCr.append(cached.captured)
                        stored(hud, cached)
                        if (cached.volatile && ++cached.hits > VOLATILE_HITS) cached.volatile = false
                    } else {
                        val key = hudCr.stateKey()
                        val reads = hud.drawReads
                        val chroma = PolyColor.chromaReads
                        val mark = hudCr.mark()
                        HudClickInput.recorded(hud, clickPass)
                        drawReadObserver.observeReads(hud, onHudDrawStateChanged) { drawHud(hud, root, hudCtx) }
                        val captured = hudCr.since(mark)
                        val volatile = cached != null && (cached.volatile || cached.missFrame == frameId - 1)
                        if (!redraw || PolyColor.chromaReads == chroma) stored(hud, HudDraw(rt, rt.revision, reads, drawEpoch, isEditing, key, captured, frameId, volatile))
                    }
                }
                hudCtx.restore()
            }
        } finally {
            HudClickInput.passEnd()
        }
    }

    private fun splitLayers(layer: Int): Boolean {
        var any = false
        var topGroup = Int.MIN_VALUE
        for (i in frameGroups.indices) if (inLayer(frameGroups[i], layer)) topGroup = maxOf(topGroup, frameGroups[i].zOrder)
        for (i in frameOrder.indices) {
            val hud = frameOrder[i]
            val v = frameRedraw[i] && !liveRedraw(hud) || lastDraw(hud)?.volatile == true
            frameVolatile[i] = v
            if (!v || !inLayer(hud, layer)) continue
            // the volatile HUDs are drawn over everything else, including the fused backgrounds above them
            if (hud.zOrder < topGroup) return false
            any = true
        }
        if (!any) return false
        if (frameSize.size < frameOrder.size * 2) frameSize = FloatArray(frameOrder.size * 2)
        for (i in frameOrder.indices) {
            val hud = frameOrder[i]
            val external = hud.hasExternalGeometry
            frameSize[i * 2] = if (external) hud.renderedW else hud.sizedW
            frameSize[i * 2 + 1] = if (external) hud.renderedH else hud.sizedH
        }
        for (i in frameOrder.indices) {
            if (!frameVolatile[i] || !inLayer(frameOrder[i], layer)) continue
            for (j in i + 1 until frameOrder.size) {
                if (frameVolatile[j] || !inLayer(frameOrder[j], layer)) continue
                if (framePos[i * 3] < framePos[j * 3] + frameSize[j * 2] && framePos[j * 3] < framePos[i * 3] + frameSize[i * 2] &&
                    framePos[i * 3 + 1] < framePos[j * 3 + 1] + frameSize[j * 2 + 1] && framePos[j * 3 + 1] < framePos[i * 3 + 1] + frameSize[i * 2 + 1]
                ) return false
            }
        }
        return true
    }

    private fun drawHud(hud: Hud, root: RootNode, ctx: RenderContext) {
        if (isPreviewing(hud) && (hud.effectivelyHidden || isSuppressed(hud))) {
            ctx.saveLayerAlpha(HIDDEN_HUD_ALPHA)
            root.render(ctx)
            ctx.restore()
        } else {
            root.render(ctx)
        }
    }

    @ApiStatus.Internal
    public fun toggleEditor() {
        if (isEditorOpen) closeEditor() else openEditor()
    }

    @ApiStatus.Internal
    public fun openEditor() {
        // always re-assert editing and post OPEN even when isEditorOpen is already true because
        // the flag can get stuck and an early return would make the Edit HUD button do nothing
        isEditorOpen = true
        EventManager.INSTANCE.post(HudEditorToggleEvent.OPEN)
    }

    /** Opens the HUD editor with [selected] selected and its settings open. If the editor is open already, it selects it there */
    @JvmStatic
    public fun openEditor(selected: Hud) {
        pendingAdd = null
        pendingSelection = selected
        if (isEditorOpen) selectionRevision.intValue++
        openEditor()
    }

    @ApiStatus.Internal
    public fun closeEditor() {
        if (!isEditorOpen) return
        isEditorOpen = false
        EventManager.INSTANCE.post(HudEditorToggleEvent.CLOSE)
    }

    /**
     * The editor screen has been installed, which also happens when Minecraft removes it and
     * replaces it with itself, clearing the flag while the editor stays open
     */
    @ApiStatus.Internal
    public fun onEditorScreenAdded() {
        if (!isEditorOpen) openEditor()
    }

    @ApiStatus.Internal
    public fun onEditorScreenRemoved() {
        val wasOpen = isEditorOpen
        isEditorOpen = false
        // a drag interrupted by the editor closing must not leave a HUD unable to merge
        setMergeExclusions(emptyList())

        for (hud in activeInstances) {
            hud.unpinCorner()
            hud.settlePin()
        }

        if (wasOpen) EventManager.INSTANCE.post(HudEditorToggleEvent.SCREEN_REMOVED)
    }

    @ApiStatus.Internal
    public fun initialize() {
        check(!init) { "HudManager.initialize() called twice!" }
        ConfigManager.active()
        runPendingRegistrations()
        init = true
        ConfigManager.addProfileChangeListener(profileChangeListener)
        ConfigManager.setStoredTreeResolver(::optionsOf)
        LOGGER.info("Initializing HUD...")
        loadFromActiveProfile()
    }

    @ApiStatus.Internal
    public fun setProfileReloadDispatcher(dispatcher: Consumer<Runnable>) {
        profileReloadDispatcher = dispatcher
    }

    /**
     * Brings the HUDs in line with the mods that Hotwire turned off or on. It takes a mod's providers and HUDs out of
     * the collections here and puts the same ones back, so the active profile's HUDs are loaded again when the
     * providers are not the ones its last load saw, which also disposes what a HUD that was put back last drew with
     *
     * A HUD that wraps something of a mod is not Hotwire's to take out, and is kept aside while [isOff] holds for
     * its mod
     */
    @ApiStatus.Internal
    public fun syncWithMods(isOff: Predicate<String>) {
        if (!init) return
        val drawing = drawing()
        for (runtime in drawnBeforeOff) {
            if (runtime in drawing) continue
            try {
                runtime.dispose()
            } catch (failure: Throwable) {
                if (failure.isFatalHudFailure()) throw failure
                LOGGER.error("Failed to dispose what a HUD drew with that Hotwire took out", failure)
            }
        }
        drawnBeforeOff = emptyList()
        val leaving = activeInstances.filter { it is LegacyHudMarker && it.configId?.let(isOff::test) == true }
        val returning = parked.filter { it.configId?.let(isOff::test) != true }
        activeInstances.removeAll(leaving.toSet())
        parked.addAll(leaving)
        parked.removeAll(returning.toSet())
        activeInstances.addAll(returning)
        if (loadedProviders != providerNames()) {
            pendingProfileReload.set(ProfileReload(ConfigManager.activeProfile(), saveCurrent = true))
            applyPendingProfileReload()
        } else if (leaving.isNotEmpty() || returning.isNotEmpty()) {
            instancesRevision.intValue++
            revision++
            invalidate()
        } else {
            return
        }
        // Hotwire changes the providers without the calls that tell what lists them, as the search does
        notifyRegistrationChanged()
    }

    /**
     * Notes what there is before Hotwire turns mods off, for [syncWithMods] to tell what it took out
     *
     * That is what the HUDs draw with, which Hotwire leaves undisposed and so running their effects, and the
     * providers, of which some may have registered or unregistered since the last load
     */
    @ApiStatus.Internal
    public fun beforeModsOff() {
        drawnBeforeOff = drawing()
        loadedProviders = providerNames()
    }

    private fun drawing(): List<PolyComposeRuntime> =
        (activeInstances + hudProviders.values).mapNotNull { it.runtimeInstance }

    private fun providerNames(): Set<String> = hudProviders.keys.mapTo(HashSet()) { it.name }

    private fun savedName(cls: Class<*>): String = ObjectSerializer.savedName.apply(cls)

    private fun teardownForProfile(profile: String) {
        val kept = ArrayList<Hud>(activeInstances.size)
        for (hud in ArrayList(activeInstances)) {
            if (!hud.profileLocalTree) {
                kept.add(hud)
                continue
            }
            activeInstances.remove(hud)
            instancesRevision.intValue++
            try {
                disposeHud(hud, delete = false)
            } catch (failure: Throwable) {
                if (failure.isFatalHudFailure()) throw failure
                LOGGER.error("Failed to dispose HUD ${hud.title} while switching profiles", failure)
            }
        }
        knownProviders.clear()
        knownGroups.clear()
        registryTree = null
        zOrderCache = emptyList()
        zOrderFrame = Long.MIN_VALUE
        preparedFrameValid.fill(false)
        lastMergeKey = null
        frameOrder.clear()
        layoutOrder.clear()
        frameGroups = emptyList()
        setMergeExclusions(emptyList())
        pendingSelection = null
        pendingAdd = null
        LOGGER.info("Reloading HUDs for profile '{}' ({} wrapped HUDs kept)", profile, kept.size)
    }

    private fun restoreProviderDefaults() {
        for (provider in hudProviders.values) {
            if (!provider.profileLocalTree) continue
            try {
                provider.restoreCapturedDefaults()
            } catch (failure: Throwable) {
                if (failure.isFatalHudFailure()) throw failure
                LOGGER.error("Failed to restore defaults for HUD ${provider.title}", failure)
            }
        }
    }

    private fun drainUnsupported() {
        if (pendingUnsupported.isEmpty()) return
        val classes = pendingUnsupported.toList()
        pendingUnsupported.removeAll(classes.toSet())
        for (cls in classes) {
            if (cls in hudProviders || savedName(cls) !in unsupportedHuds) continue
            for (hud in activeInstances.filter { it.javaClass == cls }) {
                LOGGER.info("Removing loaded HUD ${hud.title} because it is not supported here")
                removeHud(hud, delete = false)
            }
        }
    }

    private fun drainProfileReload() {
        val reload = pendingProfileReload.getAndSet(null) ?: return
        try {
            synchronized(ConfigManager::class.java) {
                if (reload.saveCurrent && ConfigManager.activeProfile() == reload.profile) {
                    ConfigManager.active().saveAll()
                }
            }
            teardownForProfile(reload.profile)
            synchronized(ConfigManager::class.java) {
                restoreProviderDefaults()
                loadFromActiveProfile(reload.trees)
            }
            revision++
            invalidate()
        } catch (e: Throwable) {
            if (e.isFatalHudFailure()) throw e
            LOGGER.error("Failed to reload HUDs for profile '{}'", reload.profile, e)
        }
    }

    /** Applies a queued profile change on the UI thread and waits for it to finish. */
    private fun applyPendingProfileReload() {
        if (pendingProfileReload.get() == null) return
        ConfigManager.dispatchAndWait(
            profileReloadDispatcher,
            ::drainProfileReload,
            TimeUnit.SECONDS.toNanos(UI_THREAD_TIMEOUT_SECONDS),
            "the HUD profile reload",
        )
    }

    // the HUDs of other profiles are not loaded, so their options come from another HUD of the same class
    private fun optionsOf(stored: Tree): Tree? {
        val name = stored.getProp("hudClass")?.get() as? String ?: return null
        var options: Tree? = null
        try {
            ConfigManager.dispatchAndWait(
                profileReloadDispatcher,
                {
                    val hud = activeInstances.firstOrNull { savedName(it::class.java) == name }
                        ?: hudProviders.entries.firstOrNull { savedName(it.key) == name }?.value
                    options = hud?.optionTree()
                },
                TimeUnit.SECONDS.toNanos(UI_THREAD_TIMEOUT_SECONDS),
                "the options of a HUD",
            )
        } catch (e: Throwable) {
            if (e.isFatalHudFailure()) throw e
            LOGGER.error("Failed to read the options of HUD {}", name, e)
        }
        return options
    }

    private fun gatherHudTrees(): Collection<Tree> = try {
        ConfigManager.active().gatherAll("huds")
    } catch (e: Throwable) {
        if (e.isFatalHudFailure()) throw e
        LOGGER.error("Failed to read HUDs from the active profile", e)
        emptyList()
    }

    private fun migratePositions(screenWidth: Float, screenHeight: Float) {
        if (screenWidth <= 0f || screenHeight <= 0f) return
        val gridW = screenWidth / GRID_SIZE
        val gridH = screenHeight / GRID_SIZE
        var migrated = false
        for (hud in activeInstances) {
            if (hud.posSchema >= POS_SCHEMA) continue
            hud.relativeX *= gridW
            hud.relativeY *= gridH
            hud.posSchema = POS_SCHEMA
            migrated = true
        }
        if (!migrated) return
        layoutRefWidth = screenWidth
        layoutRefHeight = screenHeight
        invalidate()
    }

    private fun loadFromActiveProfile(prefetched: Collection<Tree>? = null) {
        val now = System.nanoTime()
        loadingLayout = true
        layoutRefWidth = 0f
        layoutRefHeight = 0f
        try {
            loadHuds(now, prefetched)
        } finally {
            loadingLayout = false
        }
    }

    private fun migrateLoaded(hud: Hud, saved: Tree) {
        try {
            if (hud.migrateLoaded(saved)) hud.tree?.let { ConfigManager.active().save(it) }
        } catch (e: Throwable) {
            if (e.isFatalHudFailure()) throw e
            LOGGER.error("Failed to migrate saved data for HUD ${hud.title}", e)
        }
    }

    /** Drops a HUD that could not be added, leaving its file as it is */
    private fun discard(candidate: Hud?) {
        if (candidate == null) return
        val treeId = candidate.tree?.id
        if (treeId != null) {
            try {
                ConfigManager.active().unregister(treeId)
            } catch (failure: Throwable) {
                LOGGER.error("Failed to untrack broken HUD tree $treeId", failure)
            }
        }
        if (activeInstances.remove(candidate)) instancesRevision.intValue++
        try {
            disposeHud(candidate, delete = false)
        } catch (failure: Throwable) {
            candidate.detachTree()
            LOGGER.error("Failed to dispose broken HUD ${candidate.title}", failure)
        }
    }

    private fun loadHuds(now: Long, prefetched: Collection<Tree>?) {
        val used = HashSet<Class<out Hud>>(hudProviders.size)
        val failedProviders = HashSet<Class<out Hud>>()
        val failed = HashMap<String, Int>(8)
        var i = 0

        loadRegistry()

        (prefetched ?: gatherHudTrees()).forEach { data ->
            var candidate: Hud? = null
            var providerClass: Class<out Hud>? = null
            try {
                // mods (e.g. VanillaHUD) pre-seed settings without hudClass; the default HUD of that ID adopts them below
                val clsName = data.getProp("hudClass")?.get() as? String ?: return@forEach
                if (clsName.endsWith(".OneConfigHudCompat")) return@forEach
                if (clsName in unsupportedHuds) return@forEach
                // its mod is off, so its class must not be instantiated and its file stays as it is
                if (clsName in registeredHuds && hudProviders.keys.none { savedName(it) == clsName }) return@forEach
                // HUD files may come from shared profiles, so never run code of a class that isn't a Hud
                val cls = (ObjectSerializer.runningClass.apply(clsName) ?: throw ClassNotFoundException(clsName))
                    .asSubclass(Hud::class.java)
                // only found so far, and initializing it may be what registers its provider
                Class.forName(cls.name, true, cls.classLoader)
                providerClass = cls
                val h = hudProviders[cls] ?: MHUtils.instantiate(cls, true).getOrThrow()
                // A previous HUD instance may still own this ID when the same backend is reloaded.
                // Drop only the in-memory binding; make() will load the unchanged file into the new HUD.
                ConfigManager.active().unregister(data.id)
                val savedSchema = data.getProp("posSchema")?.getAs<Number?>()?.toInt() ?: 0
                var made: Hud? = null
                val failures = Tree.collectFailures { made = h.make(data) }
                val hud = made ?: error("HUD from ${data.id} was not created")
                candidate = hud
                if (failures.isNotEmpty()) LOGGER.warn("Reset {} unreadable value(s) of HUD {} to defaults: {}", failures.size, hud.title, failures)
                val sec = data.getProp("section")?.getAs<Section?>()
                if (sec != null) {
                    hud.section = sec
                    val rx = data.getProp("relativeX")?.getAs<Number?>()?.toFloat() ?: 0f
                    val ry = data.getProp("relativeY")?.getAs<Number?>()?.toFloat() ?: 0f
                    hud.relativeX = rx
                    hud.relativeY = ry
                    hud.posSchema = savedSchema
                } else {
                    val absX = data.getProp("x")?.getAs<Number?>()?.toFloat() ?: 0f
                    val absY = data.getProp("y")?.getAs<Number?>()?.toFloat() ?: 0f
                    hud.setAbsolutePosition(absX, absY)
                }
                migrateLoaded(hud, data)
                addInstance(hud)
                used.add(cls)
                i++
            } catch (e: ClassNotFoundException) {
                discard(candidate)
                providerClass?.let(failedProviders::add)
                val cls = e.message?.substringAfter(':')?.trim() ?: "unknown"
                failed[cls] = failed.getOrDefault(cls, 0) + 1
            } catch (e: Throwable) {
                discard(candidate)
                providerClass?.let(failedProviders::add)
                if (e.isFatalHudFailure()) throw e
                LOGGER.error("Failed to load HUD from ${data.id}", e)
            }
        }

        if (failed.isNotEmpty()) {
            LOGGER.warn("Failed to load HUDs from ${failed.size} providers (mods may have been removed):")
            failed.forEach { (cls, count) -> LOGGER.warn("  $cls: $count HUDs") }
        }

        var registryChanged = false
        for (cls in used) registryChanged = knownProviders.add(savedName(cls)) or registryChanged

        hudProviders.forEach { (cls, h) ->
            var candidate: Hud? = null
            try {
                if (cls in used || cls in failedProviders) return@forEach
                if (h.isReal) return@forEach
                val known = savedName(cls) in knownProviders
                val deletable = h.deletable()
                // A HUD the user cannot delete has no legitimate "deleted" state, so a missing
                // instance always means its config was lost. Restore it instead of stranding it.
                val restore = if (deletable) {
                    h.showByDefault() && !known
                } else {
                    h.showByDefault() || known
                }
                if (!restore) return@forEach
                if (known && !deletable) {
                    LOGGER.warn("HUD ${h.title} cannot be deleted but had no instance; restoring it")
                }
                val (dx, dy) = h.defaultPosition() ?: (10f to 10f)
                val hud = h.make()
                candidate = hud
                hud.setAbsolutePosition(dx, dy)
                addInstance(hud)
                registryChanged = knownProviders.add(savedName(cls)) or registryChanged
                LOGGER.info("Added HUD ${hud.title} at default position ($dx, $dy)")
            } catch (e: Throwable) {
                discard(candidate)
                if (e.isFatalHudFailure()) throw e
                LOGGER.error("Failed to add default HUD ${h.title}", e)
            }
        }

        if (registryChanged) saveRegistry()
        loadedProviders = providerNames()

        try {
            HudGroups.applyDefaults()
        } catch (e: Throwable) {
            if (e.isFatalHudFailure()) throw e
            LOGGER.error("Failed to apply default HUD groups", e)
        }

        LOGGER.info("HUD load took {}ms, loaded {} HUDs from {} providers ({} registered)",
            (System.nanoTime() - now) / 1_000_000.0, i, used.size, hudProviders.size)
    }
}
