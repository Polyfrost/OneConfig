package org.polyfrost.oneconfig.internal.ui.hud.screens

import androidx.compose.runtime.snapshots.Snapshot
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudEditorVisibility
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.internal.ui.components.settings.bumpResetEpoch
import org.polyfrost.oneconfig.internal.ui.hud.bumpHudUiEpoch
import org.polyfrost.oneconfig.utils.v1.WrappingUtils
import java.util.Objects
import kotlin.math.abs

private val LOGGER = LogManager.getLogger("OneConfig/HudHistory")

private const val HISTORY_LIMIT = 100
private const val FLOAT_TOLERANCE = 1e-3f
private const val PATH_SEPARATOR = "\n"
private const val OWN_STATE_PREFIX = "\u0000"

// layoutRefW, layoutRefH and posSchema change with the window and the layout pass, so they are never a user edit
private val IGNORED_OPTIONS = setOf("layoutRefW", "layoutRefH", "posSchema", "hudClass")
private val POSITION_OPTIONS = setOf("section", "relativeX", "relativeY")
private val DERIVED_WHEN_ANCHORED = setOf("relativeX", "relativeY")

private class OwnState(val id: String, val get: (Hud) -> Any?, val set: (Hud, Any?) -> Unit)

// HUDs wrapping another mod's element keep these outside their config tree
private val OWN_STATE = listOf(
    OwnState("hidden", { it.hidden }) { hud, v -> hud.hidden = v as Boolean },
    OwnState("locked", { it.locked }) { hud, v -> hud.locked = v as Boolean },
    OwnState("relativeX", { it.relativeX }) { hud, v -> hud.relativeX = v as Float },
    OwnState("relativeY", { it.relativeY }) { hud, v -> hud.relativeY = v as Float },
    OwnState("customScale", { it.customScale }) { hud, v -> hud.customScale = v as Float },
)

private class Value(val stored: Any?, val key: Any?, val derived: Boolean = false)

private class Entry(val hudClass: Class<out Hud>, val values: Map<String, Value>)

private class Layout(val owner: ConfigManager, val huds: Map<String, Entry>)

internal fun sameValue(a: Any?, b: Any?): Boolean = when {
    a is Float && b is Float -> abs(a - b) < FLOAT_TOLERANCE
    a is Map<*, *> && b is Map<*, *> ->
        a.size == b.size && a.all { (key, value) -> b.containsKey(key) && sameValue(value, b[key]) }
    a is List<*> && b is List<*> -> a.size == b.size && a.zip(b).all { (x, y) -> sameValue(x, y) }
    a is Array<*> && b is Array<*> -> sameValue(a.asList(), b.asList())
    a != null && b != null && a.javaClass.isArray && b.javaClass.isArray -> Objects.deepEquals(a, b)
    else -> a == b
}

private fun sameLayout(a: Layout, b: Layout): Boolean {
    if (a.owner !== b.owner || a.huds.size != b.huds.size) return false
    for ((id, entry) in a.huds) {
        val other = b.huds[id] ?: return false
        if (entry.hudClass != other.hudClass || entry.values.size != other.values.size) return false
        for ((path, value) in entry.values) {
            val otherValue = other.values[path] ?: return false
            if (value.derived || otherValue.derived) continue
            if (!sameValue(value.key, otherValue.key)) return false
        }
    }
    return true
}

/** Whether a HUD went in or out of the editor's view between [a] and [b], which can make it place itself anew */
private fun viewChanged(a: Layout, b: Layout): Boolean = a.huds.any { (id, entry) ->
    val other = b.huds[id]
    other != null && entry.values.any { (path, value) -> other.values[path]?.derived != value.derived }
}

/** Whether [hud] can only have moved by itself, unlike a member of a selected group which the editor leaves out */
private fun outOfReach(hud: Hud): Boolean = HudManager.isEditorOpen && HudEditorVisibility.isOutOfReach(hud)

private fun forEachOption(tree: Tree, prefix: String = "", action: (String, Property<*>) -> Unit) {
    for ((id, child) in tree.map) {
        if (id.startsWith("reserved:")) continue
        when (child) {
            is Tree -> forEachOption(child, prefix + id + PATH_SEPARATOR, action)
            is Property<*> -> {
                val path = prefix + id
                if (child.type != Void::class.java && path !in IGNORED_OPTIONS) action(path, child)
            }
        }
    }
}

internal fun comparable(prop: Property<*>): Any? {
    val value = prop.get()
    if (value == null || WrappingUtils.isSimpleClass(prop.type)) return value
    return try {
        ObjectSerializer.INSTANCE.serialize(value, true, true)
    } catch (_: Throwable) {
        value
    }
}

private fun capture(): Layout {
    val huds = LinkedHashMap<String, Entry>()
    for (hud in HudManager.activeInstances) {
        val tree = hud.tree ?: continue
        val id = tree.id ?: continue
        val values = LinkedHashMap<String, Value>()
        val anchored = hud.isAnchored
        val hidden = outOfReach(hud)
        forEachOption(tree) { path, prop ->
            val value = prop.get()
            values[path] = if (value == null || WrappingUtils.isSimpleClass(prop.type)) {
                Value(value, value, anchored && path in DERIVED_WHEN_ANCHORED || hidden && path in POSITION_OPTIONS)
            } else {
                Value(Config.copyDefault(prop.type, value), comparable(prop), hidden && path in POSITION_OPTIONS)
            }
        }
        for (state in OWN_STATE) {
            if (state.id in values) continue
            val value = state.get(hud)
            values[OWN_STATE_PREFIX + state.id] = Value(value, value, anchored && state.id in DERIVED_WHEN_ANCHORED || hidden && state.id in POSITION_OPTIONS)
        }
        huds[id] = Entry(hud.javaClass, values)
    }
    return Layout(ConfigManager.active(), huds)
}

// the option's value type is only known at runtime
@Suppress("UNCHECKED_CAST")
private fun write(hud: Hud, entry: Entry): Boolean {
    val options = HashMap<String, Property<*>>()
    forEachOption(hud.tree) { path, prop -> options[path] = prop }
    var changed = false
    var linksDropped = false
    val anchored = hud.isAnchored
    for ((path, value) in entry.values) {
        if (value.derived && anchored) continue
        if (path.startsWith(OWN_STATE_PREFIX)) {
            val state = OWN_STATE.first { OWN_STATE_PREFIX + it.id == path }
            if (sameValue(state.get(hud), value.stored)) continue
            state.set(hud, value.stored)
        } else {
            val prop = options[path] ?: continue
            if (sameValue(comparable(prop), value.key)) continue
            // a merge link outranks the stored position, so the HUD would stay put while it is held
            if (path in POSITION_OPTIONS && !linksDropped) {
                hud.dropMergeLinks()
                linksDropped = true
            }
            (prop as Property<Any?>).setAsReferential(Config.copyDefault(prop.type, value.stored))
            bumpResetEpoch(prop)
        }
        changed = true
    }
    return changed
}

private fun revive(id: String, entry: Entry): Hud? {
    val provider = HudManager.getProvider(entry.hudClass) ?: return null
    if (provider.isReal) return null
    return try {
        provider.make(Tree.tree(id))
    } catch (e: Exception) {
        LOGGER.warn("Failed to bring back HUD {}", id, e)
        null
    }
}

private fun restore(target: Layout): List<Hud> {
    val revived = ArrayList<Hud>()
    val changedHuds = ArrayList<Hud>()
    Snapshot.withMutableSnapshot {
        for (hud in ArrayList(HudManager.activeInstances)) {
            val id = hud.tree?.id ?: continue
            if (id !in target.huds && hud.canDelete()) HudManager.removeHud(hud, delete = true)
        }
        for ((id, entry) in target.huds) {
            val existing = HudManager.instanceById(id)
            val hud = existing ?: revive(id, entry) ?: continue
            val changed = write(hud, entry)
            if (existing == null) {
                HudManager.addInstance(hud)
                HudManager.markProviderKnown(hud)
                revived.add(hud)
            } else if (changed) {
                changedHuds.add(hud)
                bumpHudUiEpoch(hud)
                hud.updateAndRecalculate()
            }
        }
    }
    // a step which only touched HUDs left out of the editor would look like it did nothing
    if (changedHuds.none(HudEditorVisibility::isInView)) HudEditorVisibility.reveal(changedHuds)
    HudManager.invalidate()
    return revived
}

/**
 * Undo and redo for the design studio, built from snapshots of every HUD's options
 *
 * Edits come from too many places to record one by one, so [poll] compares the layout against the
 * last recorded one and records a step once it has stopped changing
 */
internal class HudHistory {
    private val undoStack = ArrayDeque<Layout>()
    private val redoStack = ArrayDeque<Layout>()
    private var recorded: Layout? = null
    private var settling: Layout? = null
    private var pending: Layout? = null
    private var wasBusy = false
    private var seenView = -1

    private fun reset(now: Layout) {
        undoStack.clear()
        redoStack.clear()
        recorded = now
        settling = null
        pending = null
        wasBusy = false
    }

    private fun record(now: Layout) {
        recorded?.let(undoStack::addLast)
        if (undoStack.size > HISTORY_LIMIT) undoStack.removeFirst()
        redoStack.clear()
        recorded = now
        settling = null
        pending = null
    }

    private fun unrecorded(): Boolean = recorded?.let { !sameLayout(it, capture()) } == true

    val canUndo: Boolean get() = undoStack.isNotEmpty() || unrecorded()

    val canRedo: Boolean get() = redoStack.isNotEmpty() && !unrecorded()

    /** [busy] holds a step open while a gesture is still in progress */
    fun poll(busy: Boolean) {
        val now = capture()
        val last = recorded
        if (last == null || last.owner !== now.owner) {
            reset(now)
            return
        }
        val gestureStarted = busy && !wasBusy
        wasBusy = busy
        if (gestureStarted) {
            pending?.let(::record)
        }
        if (busy || sameLayout(last, now)) {
            if (!busy) pending = null
            // a drag still has to go back to where it started
            if (!busy) noteView(last, now)
            settling = null
            return
        }
        pending = now
        val previous = settling
        if (previous != null && sameLayout(previous, now)) record(now) else settling = now
    }

    private fun noteView(last: Layout, now: Layout) {
        val view = HudEditorVisibility.viewRevision
        if (seenView == view) return
        seenView = view
        if (viewChanged(last, now)) recorded = now
    }

    /** Takes in which HUDs are in view right now, so a move of one which just came back is compared from where it is */
    fun noteView() {
        val last = recorded ?: return
        val now = capture()
        if (last.owner === now.owner && sameLayout(last, now)) noteView(last, now)
    }

    fun begin() {
        reset(capture())
    }

    fun settle() {
        checkpoint()
        wasBusy = false
    }

    fun checkpoint() {
        val now = capture()
        val last = recorded
        if (last == null || last.owner !== now.owner) {
            reset(now)
            return
        }
        if (!sameLayout(last, now)) record(now)
    }

    /** The HUDs brought back by the step, or `null` when there was nothing to undo */
    fun undo(): List<Hud>? = step(undoStack, redoStack)

    fun redo(): List<Hud>? = step(redoStack, undoStack)

    /** Goes back as far as this history holds, at most [HISTORY_LIMIT] steps, one [redo] per step to bring it back */
    fun undoAll(): List<Hud>? {
        val now = capture()
        val last = recorded
        if (last == null || last.owner !== now.owner) {
            reset(now)
            return null
        }
        if (!sameLayout(last, now)) record(now)
        if (undoStack.isEmpty()) return null
        recorded?.let(redoStack::addLast)
        while (undoStack.size > 1) redoStack.addLast(undoStack.removeLast())
        val revived = restore(undoStack.removeLast())
        recorded = capture()
        settling = null
        pending = null
        return revived
    }

    private fun step(from: ArrayDeque<Layout>, to: ArrayDeque<Layout>): List<Hud>? {
        val now = capture()
        val last = recorded
        if (last == null || last.owner !== now.owner) {
            reset(now)
            return null
        }
        if (!sameLayout(last, now)) record(now)
        val target = from.removeLastOrNull() ?: return null
        recorded?.let(to::addLast)
        val revived = restore(target)
        recorded = capture()
        settling = null
        pending = null
        return revived
    }
}
