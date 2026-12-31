@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.oneconfig.api.hud.v1

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.jetbrains.annotations.ApiStatus
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi

/**
 * Which HUDs the editor leaves out while [hideInactive] is on, because they are not showing in game right now
 *
 * A HUD left out is neither drawn nor given bounds, and one which is showing in game has its real content. With
 * [hideInactive] off nothing here runs and every HUD is an example
 */
@ApiStatus.Internal
public object HudEditorVisibility {
    private const val CHECK_NANOS = 250_000_000L

    private var hideInactiveState by mutableStateOf(false)

    /** Whether the editor only has the HUDs which are showing in game, which outlasts the editor closing */
    @JvmStatic
    public var hideInactive: Boolean
        get() = hideInactiveState
        set(value) {
            if (hideInactiveState == value) return
            hideInactiveState = value
            forget()
        }

    /** How many HUDs are left out right now */
    @JvmStatic
    public var hiddenCount: Int by mutableIntStateOf(0)
        private set

    private var live: Set<Hud> by mutableStateOf(emptySet())
    private var leftOut: Set<Hud> by mutableStateOf(emptySet())
    private var liveIds: Set<String> = emptySet()
    private var leftOutIds: Set<String> = emptySet()
    private var revealed: Set<Hud> = emptySet()
    private var selected: Set<Hud> = emptySet()
    private var kept: Set<Hud> = emptySet()
    private var picked: Hud? = null
    private var lastCheck = Long.MIN_VALUE

    /** Goes up whenever a HUD enters or leaves the editor's view, or one left out is selected along with its group or let go */
    @JvmStatic
    public var viewRevision: Int by mutableIntStateOf(0)
        private set

    // a mod can update its HUD from a thread of its own while the render thread is asking another one
    private val askingHere = ThreadLocal<Hud>()

    /** Whether this thread is asking a HUD what it has to show in game, so it must not answer with example content */
    internal val asking: Boolean get() = askingHere.get() != null

    /**
     * Whether the open editor leaves HUDs out right now
     *
     * Without a world or with the GUI hidden nothing is showing, so every HUD is an example then
     */
    @JvmStatic
    public val hiding: Boolean
        get() = HudManager.isEditorOpen && hideInactiveState && HudManager.inWorld && !HudManager.isGuiHidden

    /** Whether the open editor has [hud] on its canvas */
    @JvmStatic
    public fun isInView(hud: Hud): Boolean = !hiding || hud !in leftOut

    /** Whether [hud] is out of view and not part of the selection either, so nothing the user does moves it */
    @JvmStatic
    public fun isOutOfReach(hud: Hud): Boolean = !isInView(hud) && hud !in selected

    /** Whether the open editor leaves out the HUD with this [id], for a mod which draws its own elements */
    @JvmStatic
    public fun isLeftOut(id: String): Boolean = hiding && id in leftOutIds

    /** Whether the open editor shows the HUD with this [id] as it is in game, so its mod needs no example for it */
    @JvmStatic
    public fun isLive(id: String): Boolean = hiding && id in liveIds

    /** Whether [hud] stands in the open editor with example content */
    internal fun needsExample(hud: Hud): Boolean = askingHere.get() !== hud && (!hiding || hud !in live && hud !in leftOut)

    /** Updates [hud], as the game would if the editor shows it as it is in game */
    internal fun update(hud: Hud) {
        // the editor is checked first since this runs for every HUD each frame in game
        if (!HudManager.isEditorOpen || asking || !hiding || hud !in live) {
            hud.update()
            return
        }
        askingHere.set(hud)
        try {
            hud.update()
        } finally {
            askingHere.remove()
        }
    }

    /** Brings [huds] into view until the selection changes, for ones which were just added or changed */
    @JvmStatic
    public fun reveal(huds: Collection<Hud>) {
        if (!hiding || revealed.containsAll(huds)) return
        revealed = revealed + huds
        sortOut()
    }

    /**
     * Keeps the selection in view for as long as it lasts, so HUDs not showing in game leave again after it
     *
     * Selecting a group which is partly showing in game leaves out the members which were not in view, apart from one
     * given to [pick]
     */
    @JvmStatic
    public fun select(huds: Set<Hud>) {
        if (huds != selected && (huds.any { it in leftOut } || selected.any { it in leftOut })) viewRevision++
        selected = huds
        kept = keptOf(huds)
        revealed = emptySet()
        if (picked !in huds) picked = null
        if (hiding) sortOut()
    }

    private fun keptOf(huds: Set<Hud>): Set<Hud> =
        if (huds.none { it in live }) huds else huds.filterTo(HashSet()) { it in live || it in revealed || it in kept }

    /** Has [hud], chosen by name instead of on the canvas, in view for as long as it is then selected */
    @JvmStatic
    public fun pick(hud: Hud) {
        picked = hud
        if (hiding) sortOut()
    }

    /** Checks which HUDs are showing in game when that is due, at [at] instead of the current time if given */
    internal fun refresh(at: Long? = null) {
        if (!hiding) {
            if (lastCheck != Long.MIN_VALUE) forget()
            return
        }
        val now = at ?: System.nanoTime()
        val first = lastCheck == Long.MIN_VALUE
        if (!first && now - lastCheck < CHECK_NANOS) return
        lastCheck = now
        val next = ArrayList(HudManager.activeInstances).filterTo(LinkedHashSet(), ::showsInGame)
        if (next != live) {
            live = next
            liveIds = next.mapTo(HashSet()) { it.id }
        }
        if (first) kept = keptOf(selected)
        else if (selected.any { it in live && it !in kept }) kept = kept + selected.filter { it in live }
        sortOut()
    }

    private fun sortOut() {
        val next = HudManager.activeInstances.filterTo(LinkedHashSet()) {
            it !in live && it !in revealed && it !in kept && it !== picked
        }
        if (next != leftOut) {
            leftOut = next
            viewRevision++
            leftOutIds = next.mapTo(HashSet()) { it.id }
        }
        hiddenCount = next.size
    }

    private fun forget() {
        // these hold what they have in game, so their next update has to bring the example content back
        for (hud in live) hud.lastUpdate = Long.MIN_VALUE
        lastCheck = Long.MIN_VALUE
        live = emptySet()
        liveIds = emptySet()
        leftOut = emptySet()
        leftOutIds = emptySet()
        revealed = emptySet()
        kept = emptySet()
        viewRevision++
        hiddenCount = 0
    }

    private fun showsInGame(hud: Hud): Boolean {
        if (HudManager.isSuppressed(hud)) return false
        if (HudManager.isDebugScreenVisible && !hud.showInF3 || HudManager.isTabListVisible && !hud.showInTab) return false
        if (hud.effectivelyHidden) return hud.keepsHiddenBackground
        // one already showing is updated and laid out by the frame, so only what that left behind is read
        val wasLive = hud in live
        var shows = true
        val wasSampling = HudManager.isSamplingVanilla
        askingHere.set(hud)
        HudManager.isSamplingVanilla = true
        return try {
            if (!wasLive) hud.update()
            shows = hud.shouldShow() && !hud.drawsNothing(layout = !wasLive)
            shows
        } catch (e: Throwable) {
            if (e.isFatalHudFailure()) throw e
            true
        } finally {
            HudManager.isSamplingVanilla = wasSampling
            askingHere.remove()
            if (!shows) hud.lastUpdate = Long.MIN_VALUE else if (!wasLive) hud.lastUpdate = System.nanoTime()
        }
    }
}
