@file:OptIn(ExperimentalDesignUiApi::class)

package org.polyfrost.oneconfig.internal.ui.hud.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.v2.ScrollbarAdapter
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.backend.drawPoly
import org.polyfrost.compose.host.controller.ControllerButton
import org.polyfrost.compose.host.controller.Controllers
import org.polyfrost.compose.host.controller.controllerArrows
import org.polyfrost.compose.host.controller.controllerFocusScope
import org.polyfrost.compose.host.controller.controllerPan
import org.polyfrost.compose.host.controller.hidesFocusRing
import org.polyfrost.compose.host.controller.isFromController
import org.polyfrost.compose.render.RenderContext
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.a11y.A11yRole
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.EmptyState
import org.polyfrost.design.ui.components.EscapeCloses
import org.polyfrost.design.ui.components.IconButtonStyle
import org.polyfrost.design.ui.components.MenuAction
import org.polyfrost.design.ui.components.MenuEntry
import org.polyfrost.design.ui.components.PanelHeader
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.SearchField
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.UiSound
import org.polyfrost.design.ui.components.contextMenu
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.components.controllerAdjust
import org.polyfrost.design.ui.components.controllerShortcut
import org.polyfrost.design.ui.components.isControllerMode
import org.polyfrost.design.ui.components.popupSurface
import org.polyfrost.design.ui.components.rememberContextMenuState
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.components.rememberInteractionSource
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.internal.themes.Radii
import org.polyfrost.design.ui.internal.themes.Theme
import org.polyfrost.design.ui.internal.themes.accentTextOn
import org.polyfrost.design.ui.internal.themes.animateAccentColorAsState
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.design.ui.theme.fontSized
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.hud.v1.ExternalPlacement
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudAnchor
import org.polyfrost.oneconfig.api.hud.v1.HudGroup
import org.polyfrost.oneconfig.api.hud.v1.HudGroups
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.HudPreset
import org.polyfrost.oneconfig.api.hud.v1.HudResize
import org.polyfrost.oneconfig.api.hud.v1.HudSnapEdge
import org.polyfrost.oneconfig.api.notifications.v1.Notification
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.notifications.v1.NotificationsManager
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.HudEditorLauncherButtons
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeybindUtils
import org.polyfrost.oneconfig.api.ui.v1.keybind.TextInputFocus
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigDestination
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.ConfigSource
import org.polyfrost.oneconfig.internal.ui.components.*
import org.polyfrost.oneconfig.internal.ui.components.settings.asStyledLabel
import org.polyfrost.oneconfig.internal.ui.hud.HudCanvasResetMenu
import org.polyfrost.oneconfig.internal.ui.hud.components.HudPresetPart
import org.polyfrost.oneconfig.internal.ui.hud.components.HudPresetPreviewCanvas
import org.polyfrost.oneconfig.internal.ui.hud.components.HudPreviewCanvas
import org.polyfrost.oneconfig.internal.ui.hud.components.HudPreviewState
import org.polyfrost.oneconfig.internal.ui.hud.components.rememberHudPreview
import org.polyfrost.oneconfig.internal.ui.hud.hudCanvasControllerMenuEntries
import org.polyfrost.oneconfig.internal.ui.hud.hudCanvasMenuEntries
import org.polyfrost.oneconfig.internal.ui.hud.hudCanvasPasteMenuEntries
import org.polyfrost.oneconfig.internal.ui.hud.isCompatHud
import org.polyfrost.oneconfig.internal.ui.hud.libraryConfigId
import org.polyfrost.oneconfig.internal.ui.hud.libraryHudProviders
import org.polyfrost.oneconfig.internal.ui.hud.modNameFor
import org.polyfrost.oneconfig.internal.ui.hud.repairHudStaticSize
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.GroupSettings
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.Layout
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.Settings
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedLayout
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedOptions
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedSettings
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedStyle
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.SharedTab
import org.polyfrost.oneconfig.internal.ui.hud.screens.sections.Style
import org.polyfrost.oneconfig.internal.ui.hud.toggleHudVisibility
import org.polyfrost.oneconfig.internal.ui.screens.rememberHasHudOptions
import org.polyfrost.oneconfig.internal.ui.search.SearchCorpus
import org.polyfrost.oneconfig.internal.ui.search.SearchScope
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.sound.UiSoundEvent
import org.polyfrost.oneconfig.internal.ui.sound.UiSounds
import org.polyfrost.oneconfig.internal.ui.themes.*
import org.polyfrost.oneconfig.utils.v1.NetworkUtils
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.ranges.coerceAtLeast
import kotlin.ranges.coerceAtMost
import org.polyfrost.design.ui.components.IconButton as KitIconButton
import org.polyfrost.oneconfig.api.hud.v1.LegacyHudMarker as LegacyHud
private val LOGGER = LogManager.getLogger("OneConfig/HudDesignStudio")

/** How far the cursor must travel while pressing a HUD before it counts as a drag attempt */
private const val DRAG_SLOP_PX = 3f

/** Longest gap between two clicks on a HUD that still steps into its group */
private const val DOUBLE_CLICK_MS = 400L

private const val STICK_PAN_PX = 1.4f

private const val STICK_SETTLE_MS = 200L

private const val HUD_SCALE_STEP = 0.25f

private const val HUD_WIDTH_STEP = 10f

private const val WIDTH_MATCH_EPSILON = 0.01f

private const val SCALE_MOVE_EPSILON = 0.01f

private const val NUDGE_BURST_MS = 700L

private val primaryAwareSelection = object : SnapshotMutationPolicy<Set<Hud>> {
    override fun equivalent(a: Set<Hud>, b: Set<Hud>): Boolean = a == b && a.lastOrNull() === b.lastOrNull()
}

private const val READING_ROW_PX = 16f

private const val PANEL_NUDGE_PX = 24f

private const val CONTROLLER_NUDGE_PX = 4f

private val ARROW_KEYS = setOf(Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown)

private val MODIFIER_KEYS = setOf(
    Key.ShiftLeft, Key.ShiftRight, Key.CtrlLeft, Key.CtrlRight,
    Key.AltLeft, Key.AltRight, Key.MetaLeft, Key.MetaRight,
)

private enum class MoveSource {
    Stick,
    Nudge,
    Resize,
}

private var lockedHudToast: Notification? = null

/**
 * Tells the user why a HUD refused to move
 *
 * Re-uses the toast while it is still on screen so repeated attempts do not stack up identical entries
 */
internal fun notifyHudLocked() {
    lockedHudToast?.let { if (NotificationsManager.contains(it)) return }
    lockedHudToast = Notifications.info(
        translated("oneconfig.hud.locked.title", "HUD element locked"),
        translated("oneconfig.hud.locked.message", "Unlock in settings to change its position."),
    )
}

private var allHudsHiddenToast: Notification? = null

private fun notifyAllHudsHidden() {
    allHudsHiddenToast?.let { if (NotificationsManager.contains(it)) return }
    allHudsHiddenToast = Notifications.builder(
        translated("oneconfig.hud.all_hidden.title", "All HUDs hidden"),
        translated("oneconfig.hud.all_hidden.message", "Your Hide All HUDs key is on, so every HUD stays hidden once you close the editor."),
    ).action(translated("oneconfig.hud.all_hidden.show", "Show HUDs")) { HudManager.resetAllHudsKey() }.send()
}

@OptIn(ExperimentalComposeUiApi::class)
private fun Modifier.safePointerEvent(
    eventType: PointerEventType,
    pass: PointerEventPass = PointerEventPass.Main,
    onEvent: AwaitPointerEventScope.(event: PointerEvent) -> Unit,
): Modifier = onPointerEvent(eventType, pass) { event ->
    try {
        onEvent(event)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        LOGGER.error("Error while handling $eventType in the HUD Design Studio", e)
    }
}

enum class StudioCategory(val title: String, val icon: String) {
    Settings("Settings", "qol"),
    Style("Style", "paintbrush"),
    Layout("Layout", "move");
}

object HudEditorViewport {
    var screenWidth by mutableStateOf(0)
        private set
    var screenHeight by mutableStateOf(0)
        private set

    var gridEnabled by mutableStateOf(false)

    var vanillaGhostsEnabled by mutableStateOf(true)

    // observable mirror of HudManager.guiScreenWidth/Height
    private var guiWidth by mutableStateOf(0f)
    private var guiHeight by mutableStateOf(0f)

    fun update(width: Int, height: Int) {
        val gw = HudManager.guiScreenWidth
        val gh = HudManager.guiScreenHeight
        if (width == screenWidth && height == screenHeight && gw == guiWidth && gh == guiHeight) return
        Snapshot.withMutableSnapshot {
            screenWidth = width
            screenHeight = height
            guiWidth = gw
            guiHeight = gh
        }
    }

    fun observe() {
        @Suppress("UNUSED_EXPRESSION") screenWidth
        @Suppress("UNUSED_EXPRESSION") screenHeight
        @Suppress("UNUSED_EXPRESSION") guiWidth
        @Suppress("UNUSED_EXPRESSION") guiHeight
    }
}

private data class HudBounds(val x: Float, val y: Float, val width: Float, val height: Float)


/** The search field the search keybind focuses */
private enum class StudioSearch {
    Panel,
    Library,
}

private enum class ResizeCorner {
    TopLeft,
    TopRight,
    BottomLeft,
    BottomRight;

    val isLeft get() = this == TopLeft || this == BottomLeft
    val isTop get() = this == TopLeft || this == TopRight
}

private const val HUD_SIZE_BADGE_HEIGHT = HUD_BADGE_HEIGHT
private const val HANDLE_RADIUS_PX = 3.5f

private const val HUD_SIZE_BADGE_GAP = 9f
/** How far the resize handles reach past a HUD's box */
private const val SELECTION_HANDLE_REACH = 4f
private const val NUDGE_SETTLE_MS = 300L
/** How stiffly the settings panel resizes to a new tab, which a dodge alongside it shares */
private const val PANEL_RESIZE_STIFFNESS = Spring.StiffnessMediumLow
private const val DRAGGED_HUD_FILL_ALPHA = 0.10f
private const val MARQUEE_FILL_ALPHA = 0.15f

private val hiddenHudDashEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f)

private const val GROUP_MEMBER_BOX_ALPHA = 0.45f
private const val ENTERED_GROUP_BOX_ALPHA = 0.35f
private val groupHoverDashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 3f), 0f)

// locked HUDs get a dashed amber box instead of the plain white one
private val lockedHudDashEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 4f), 0f)

private const val IDLE_HUD_BOX_ALPHA = 0.2f
private const val HOVERED_HUD_BOX_ALPHA = 0.5f
private const val HIDDEN_HUD_BOX_ALPHA = 0.4f
private const val TEMPORARY_HUD_BOX_ALPHA = 0.8f

private class StudioCanvasColors(
    val idleBox: Color,
    val hoveredBox: Color,
    val enteredGroupBox: Color,
    val hiddenBox: Color,
    /** Outline of a HUD its visibility keybind is currently showing or hiding */
    val temporaryBox: Color,
    val locked: Color,
    val onLocked: Color,
    val hiddenLegacyScrim: Color,
    val anchorLine: Color,
    val anchorPickScrim: Color,
    val handleFill: Color,
    val selection: Color,
    val onSelection: Color,
)

@Composable
private fun rememberStudioCanvasColors(): StudioCanvasColors {
    val theme = LocalTheme.current
    val accent = Accent
    return remember(theme, accent) {
        StudioCanvasColors(
            idleBox = theme.onMedia.copy(alpha = IDLE_HUD_BOX_ALPHA),
            hoveredBox = theme.onMedia.copy(alpha = HOVERED_HUD_BOX_ALPHA),
            enteredGroupBox = theme.onMedia.copy(alpha = ENTERED_GROUP_BOX_ALPHA),
            hiddenBox = theme.onMedia.copy(alpha = HIDDEN_HUD_BOX_ALPHA),
            temporaryBox = accent.copy(alpha = TEMPORARY_HUD_BOX_ALPHA),
            locked = theme.warning,
            onLocked = theme.pageSurface,
            hiddenLegacyScrim = theme.scrimColor,
            anchorLine = theme.info,
            anchorPickScrim = theme.scrimColor.copy(alpha = theme.scrimColor.alpha / 2f),
            handleFill = theme.onMedia,
            selection = accent,
            onSelection = theme.accentTextOn(accent),
        )
    }
}

private const val SNAP_DISTANCE_PX = 6f



private const val CHROME_SETTINGS_PANEL = "settings-panel"
private const val CHROME_LIBRARY = "library"
private const val CHROME_LIBRARY_ICONS = "library-icons"
private const val CHROME_TOUR = "tour"
private const val CHROME_TOUR_CARD = "tour-card"
private const val SIDE_CHROME_DIM_ALPHA = 0.45f

/** An unlocked HUD press that becomes a click or drag depending on whether it moves past [DRAG_SLOP_PX] */
private class PendingPress(
    val hud: Hud,
    /** [hud] or every HUD of the group the press picked */
    val unit: Set<Hud>,
    val origin: Offset,
    val wasSelected: Boolean,
    val narrowsSelection: Boolean,
    val detachIntent: Boolean,
    val selectionBefore: Set<Hud>,
    val cyclesOnClick: Boolean,
)

private fun HudBounds.toRect() = Rect(x, y, x + width, y + height)

private fun followsAny(hud: Hud, dragged: Collection<Hud>): Boolean {
    var current = hud.effectiveAnchorParent
    var depth = 0
    while (current != null && depth <= HudManager.activeInstances.size) {
        if (current in dragged) return true
        current = current.effectiveAnchorParent
        depth++
    }
    return false
}

private fun beginHudSnap(
    snapper: HudDragSnapper,
    dragged: Collection<Hud>,
    grabbed: Hud,
    starts: Map<Hud, Pair<Float, Float>> = emptyMap(),
    refresh: Boolean = false,
) {
    fun startRect(hud: Hud): Rect? {
        val rect = hudBounds(hud)?.toRect() ?: return null
        val start = starts[hud] ?: return rect
        return rect.translate(start.first - hud.x, start.second - hud.y)
    }
    val draggedRects = dragged.mapNotNull(::startRect)
    if (refresh && snapper.startsWith(draggedRects)) return
    if (!refresh) snapper.startEdges = dragged.associateWith { it.snapEdgeX to it.snapEdgeY }
    val others = HudManager.activeInstances.filter { other ->
        other !in dragged && dragged.none { other.anchorChainContains(it) } && !followsAny(other, dragged)
    }
    snapper.begin(
        dragged = draggedRects,
        grabbed = startRect(grabbed),
        shapes = fusedShapes(others).map { shape -> shape.mapNotNull { hudBounds(it)?.toRect() } }.filter { it.isNotEmpty() } +
            (if (HudEditorViewport.vanillaGhostsEnabled) vanillaGhosts().map { listOf(it) } else emptyList()),

        screenWidth = HudManager.guiScreenWidth,
        screenHeight = HudManager.guiScreenHeight,
    )
}

/** Makes each dropped HUD grow from the edge it was snapped by so it stays on the guide when its size changes */
private fun settleSnapEdges(snapper: HudDragSnapper, starts: Map<Hud, Pair<Float, Float>>) {
    for ((hud, start) in starts) {
        if (hud.isAnchored) continue
        val bounds = hudBounds(hud) ?: continue
        val startRect = Rect(start.first, start.second, start.first + bounds.width, start.second + bounds.height)
        val startEdges = snapper.startEdges[hud] ?: (HudSnapEdge.None to HudSnapEdge.None)
        val (edgeX, edgeY) = snapper.edges(startRect, hud.effectiveGrowthAnchor, startEdges)
        hud.setSnapEdgesKeepingPosition(edgeX, edgeY)
    }
}

private fun fusedShapes(huds: List<Hud>): List<List<Hud>> {
    val seen = HashSet<Hud>()
    val out = ArrayList<List<Hud>>()
    for (hud in huds) {
        if (hud in seen) continue
        val shape = HudManager.mergeGroupOf(hud).filter { it in huds }.ifEmpty { listOf(hud) }
        seen.addAll(shape)
        out.add(shape)
    }
    return out
}

private fun touchesForMerge(a: Rect, b: Rect, diagonal: Boolean): Boolean {
    fun overlap(aMin: Float, aMax: Float, bMin: Float, bMax: Float) = minOf(aMax, bMax) - maxOf(aMin, bMin)
    fun nests(aMin: Float, aMax: Float, bMin: Float, bMax: Float) =
        (aMin >= bMin - HUD_MERGE_TOUCH && aMax <= bMax + HUD_MERGE_TOUCH) ||
            (bMin >= aMin - HUD_MERGE_TOUCH && bMax <= aMax + HUD_MERGE_TOUCH)
    val stacked = abs(a.bottom - b.top) <= HUD_MERGE_TOUCH || abs(b.bottom - a.top) <= HUD_MERGE_TOUCH
    val sideBySide = abs(a.right - b.left) <= HUD_MERGE_TOUCH || abs(b.right - a.left) <= HUD_MERGE_TOUCH
    val column = stacked && overlap(a.left, a.right, b.left, b.right) >= HUD_MERGE_TOUCH
    val row = sideBySide && overlap(a.top, a.bottom, b.top, b.bottom) >= HUD_MERGE_TOUCH
    if (column && nests(a.left, a.right, b.left, b.right)) return true
    if (row && nests(a.top, a.bottom, b.top, b.bottom)) return true
    return diagonal && (column || row || (stacked && sideBySide))
}

private fun mergePreviewTargets(dragged: Collection<Hud>): List<Hud> {
    val movers = dragged.filter { HudManager.isMergeCandidate(it) }
    if (movers.isEmpty()) return emptyList()
    val out = ArrayList<Hud>()
    for (other in HudManager.activeInstances) {
        if (other in dragged || !HudManager.isMergeCandidate(other)) continue
        val otherRect = hudBounds(other)?.toRect() ?: continue
        val hit = movers.any { mover ->
            HudManager.backgroundStylesMatch(mover, other) &&
                HudManager.mergeGroupOf(other).none { it === mover } &&
                hudBounds(mover)?.toRect()?.let {
                    touchesForMerge(it, otherRect, mover.mergeDiagonally && other.mergeDiagonally)
                } == true
        }
        if (hit) out.add(other)
    }
    return out
}

private fun mergeBlockerFor(hud: Hud): String? {
    if (hud.hidden) return null
    val rect = hudBounds(hud)?.toRect() ?: return null
    val group = HudManager.mergeGroupOf(hud)
    for (other in HudManager.activeInstances) {
        if (other === hud || other.hidden || group.any { it === other }) continue
        val otherRect = hudBounds(other)?.toRect() ?: continue
        if (!touchesForMerge(rect, otherRect, diagonal = true)) continue
        mergeBlocker(hud, rect, other, otherRect)?.let { return it }
    }
    return null
}

private fun mergeBlocker(a: Hud, ra: Rect, b: Hud, rb: Rect): String? {
    if (a is LegacyHud || b is LegacyHud || !a.canMergeBackground() || !b.canMergeBackground()) return null
    for (hud in listOf(a, b)) {
        val name = hudLabel(hud)
        when {
            !hud.mergeBackground ->
                return translated("oneconfig.hud.hint.merge_off", "%s won't merge because merging is turned off for it", name)
            !hud.showBackground || !hud.hasBackground() ->
                return translated("oneconfig.hud.hint.merge_no_background", "%s won't merge because its background is off", name)
            hud.borderEnabled ->
                return translated("oneconfig.hud.hint.merge_border", "%s won't merge because it has a border", name)
        }
    }
    if (!HudManager.backgroundStylesMatch(a, b)) {
        return translated("oneconfig.hud.hint.merge_colour", "These HUDs won't merge because their background colours are different  ·  Turn on Merge with different colours for both to join them")
    }
    if (!touchesForMerge(ra, rb, diagonal = false) && !(a.mergeDiagonally && b.mergeDiagonally)) {
        return translated("oneconfig.hud.hint.merge_diagonal", "These HUDs won't merge because their edges don't line up  ·  Turn on diagonal merging for both to join them")
    }
    return null
}


private fun fusedOutline(rects: List<Rect>): List<Pair<Offset, Offset>> {
    val out = ArrayList<Pair<Offset, Offset>>()
    fun emit(horizontal: Boolean, at: Float, from: Float, to: Float, covers: List<Pair<Float, Float>>) {
        var start = from
        for ((lo, hi) in covers.sortedBy { it.first }) {
            if (hi <= start) continue
            if (lo >= to) break
            if (lo > start) out.add(segment(horizontal, at, start, lo))
            start = maxOf(start, hi)
        }
        if (start < to) out.add(segment(horizontal, at, start, to))
    }
    for (r in rects) {
        val others = rects.filter { it !== r }
        emit(true, r.top, r.left, r.right, others.filter { abs(it.bottom - r.top) <= HUD_MERGE_TOUCH }.map { it.left to it.right })
        emit(true, r.bottom, r.left, r.right, others.filter { abs(it.top - r.bottom) <= HUD_MERGE_TOUCH }.map { it.left to it.right })
        emit(false, r.left, r.top, r.bottom, others.filter { abs(it.right - r.left) <= HUD_MERGE_TOUCH }.map { it.top to it.bottom })
        emit(false, r.right, r.top, r.bottom, others.filter { abs(it.left - r.right) <= HUD_MERGE_TOUCH }.map { it.top to it.bottom })
    }
    return out
}

private fun segment(horizontal: Boolean, at: Float, from: Float, to: Float): Pair<Offset, Offset> =
    if (horizontal) Offset(from, at) to Offset(to, at) else Offset(at, from) to Offset(at, to)


private fun selectionMeasurement(selection: Collection<Hud>, hovered: Hud?): HudMeasurement? {
    val selected = selection.mapNotNull { hudBounds(it)?.toRect() }
    if (selected.isEmpty()) return null
    val a = selected.reduce { x, y ->
        Rect(minOf(x.left, y.left), minOf(x.top, y.top), maxOf(x.right, y.right), maxOf(x.bottom, y.bottom))
    }
    val b = hovered?.takeIf { it !in selection }
        ?.let { h -> HudManager.mergeGroupOf(h).filter { it !in selection }.mapNotNull { hudBounds(it)?.toRect() } }
        ?.reduceOrNull { x, y -> Rect(minOf(x.left, y.left), minOf(x.top, y.top), maxOf(x.right, y.right), maxOf(x.bottom, y.bottom)) }
        ?: Rect(0f, 0f, HudManager.guiScreenWidth, HudManager.guiScreenHeight)

    return hudMeasurement(a, b)
}

private fun overlapArea(a: Rect, b: Rect): Float {
    val w = minOf(a.right, b.right) - maxOf(a.left, b.left)
    if (w <= 0f) return 0f
    val h = minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)
    if (h <= 0f) return 0f
    return w * h
}

/**
 * Places the canvas hint where it covers the least
 *
 * HUDs live anywhere on screen so a hint pinned to one edge sooner or later sits on top of the HUD being
 * worked on
 *
 * Every edge and corner is scored by how much a HUD or panel would cover it and the clearest one wins
 */
private fun pickHintSlot(root: IntSize, hint: IntSize, margin: Float, obstacles: List<Rect>): Offset {
    val w = hint.width.toFloat()
    val h = hint.height.toFloat()
    val centerX = (root.width - w) / 2f
    val left = margin
    val right = root.width - w - margin
    val top = margin
    val bottom = root.height - h - margin
    val slots = listOf(
        Offset(centerX, bottom),
        Offset(centerX, top),
        Offset(left, bottom),
        Offset(right, bottom),
        Offset(left, top),
        Offset(right, top),
    )
    var best = slots[0]
    var bestScore = Float.MAX_VALUE
    for ((i, slot) in slots.withIndex()) {
        var score = i.toFloat()
        for (o in obstacles) {
            val overlapX = minOf(slot.x + w, o.right) - maxOf(slot.x, o.left)
            if (overlapX <= 0f) continue
            val overlapY = minOf(slot.y + h, o.bottom) - maxOf(slot.y, o.top)
            if (overlapY <= 0f) continue
            score += overlapX * overlapY
        }
        if (score < bestScore) {
            bestScore = score
            best = slot
        }
    }
    return best
}

private const val ALIGNED_EDGE_SLOP = 0.5f

internal enum class HudAlign(val icon: String, val label: String) {
    Left("align-left", "Align left"), CenterX("align-center", "Align centre"), Right("align-right", "Align right"),
    Top("align-top", "Align top"), CenterY("align-middle", "Align middle"), Bottom("align-bottom", "Align bottom"),
}

/**
 * Lines up [units] against each other, or against the screen when there is only one
 *
 * Each unit is a single HUD or every HUD of a group, and a group moves as one block
 */
internal fun alignHuds(units: List<Collection<Hud>>, align: HudAlign) {
    val boxes = units.mapNotNull { unit -> boundsOf(unit)?.let { unit to it } }
    if (boxes.isEmpty()) return
    if (boxes.any { (unit, _) -> unit.all { it.locked } }) notifyHudLocked()
    val single = boxes.size == 1
    val x0 = if (single) 0f else boxes.minOf { it.second.x }
    val y0 = if (single) 0f else boxes.minOf { it.second.y }
    val x1 = if (single) HudManager.guiScreenWidth else boxes.maxOf { it.second.x + it.second.width }
    val y1 = if (single) HudManager.guiScreenHeight else boxes.maxOf { it.second.y + it.second.height }
    val moves = boxes.filter { (unit, _) -> !unit.all { it.locked } }.map { (unit, b) ->
        val dx = when (align) {
            HudAlign.Left -> x0 - b.x
            HudAlign.CenterX -> (x0 + x1 - b.width) / 2f - b.x
            HudAlign.Right -> x1 - b.width - b.x
            else -> 0f
        }
        val dy = when (align) {
            HudAlign.Top -> y0 - b.y
            HudAlign.CenterY -> (y0 + y1 - b.height) / 2f - b.y
            HudAlign.Bottom -> y1 - b.height - b.y
            else -> 0f
        }
        HudGroups.roots(unit).map { Triple(it, it.x + dx, it.y + dy) }
    }
    val targets = moves.flatten()
    applyHudTargets(targets)
    val edge = when (align) {
        HudAlign.Left, HudAlign.Top -> HudSnapEdge.Start
        HudAlign.CenterX, HudAlign.CenterY -> HudSnapEdge.Center
        HudAlign.Right, HudAlign.Bottom -> HudSnapEdge.End
    }
    val horizontal = align == HudAlign.Left || align == HudAlign.CenterX || align == HudAlign.Right
    val line = when (align) {
        HudAlign.Left -> x0
        HudAlign.CenterX -> (x0 + x1) / 2f
        HudAlign.Right -> x1
        HudAlign.Top -> y0
        HudAlign.CenterY -> (y0 + y1) / 2f
        HudAlign.Bottom -> y1
    }
    val fraction = when (edge) {
        HudSnapEdge.Start -> 0f
        HudSnapEdge.Center -> 0.5f
        else -> 1f
    }
    for ((hud, tx, ty) in targets) {
        if (hud.isAnchored) continue
        val b = hudBounds(hud) ?: continue
        val pos = if (horizontal) tx + b.width * fraction else ty + b.height * fraction
        if (abs(pos - line) > ALIGNED_EDGE_SLOP) continue
        if (horizontal) hud.setSnapEdgesKeepingPosition(edge, hud.snapEdgeY)
        else hud.setSnapEdgesKeepingPosition(hud.snapEdgeX, edge)
    }
}

private fun hudBounds(hud: Hud): HudBounds? {
    if (!HudManager.isPreviewing(hud) && !hud.isVisible.value) return null
    val scale = hud.effectiveScale
    if (hud is LegacyHud) {
        if (!HudManager.inWorld) return null
        val (minW, minH) = hud.minimumSize()
        val width = minW.takeIf { it > 0f }?.times(scale)
            ?: hud.renderedW.takeIf { it > 0f }
            ?: hud.staticW.takeIf { it > 0f }?.times(scale)
            ?: return null
        val height = minH.takeIf { it > 0f }?.times(scale)
            ?: hud.renderedH.takeIf { it > 0f }
            ?: hud.staticH.takeIf { it > 0f }?.times(scale)
            ?: return null
        return HudBounds(hud.x, hud.y, width, height)
    }
    val width = if (hud.staticWidth) {
        hud.staticW.takeIf { it > 0f }?.times(scale)
    } else {
        hud.renderedW.takeIf { it > 0f } ?: hud.staticW.takeIf { it > 0f }?.times(scale)
    } ?: return null
    val height = if (hud.staticWidth) {
        hud.staticH.takeIf { it > 0f }?.times(scale)
    } else {
        hud.renderedH.takeIf { it > 0f } ?: hud.staticH.takeIf { it > 0f }?.times(scale)
    } ?: return null
    return HudBounds(hud.x, hud.y, width, height)
}

/** The box around every HUD of [huds], read fresh each time since grouped HUDs change size too */
private fun boundsOf(huds: Collection<Hud>): HudBounds? {
    if (huds.size == 1) return hudBounds(huds.first())
    val box = HudGroups.bounds(huds) { hud -> hudBounds(hud)?.let { floatArrayOf(it.x, it.y, it.width, it.height) } }
        ?: return null
    return HudBounds(box[0], box[1], box[2], box[3])
}

private fun groupScalePivot(huds: Collection<Hud>): Offset? {
    val box = HudGroups.bounds(huds) ?: return null
    return Offset(
        box[0] + box[2] * screenThirdFraction(box[0] + box[2] / 2f, HudManager.guiScreenWidth),
        box[1] + box[3] * screenThirdFraction(box[1] + box[3] / 2f, HudManager.guiScreenHeight),
    )
}

private fun screenThirdFraction(center: Float, screen: Float): Float = when {
    screen <= 0f || center < screen / 3f -> 0f
    center < screen * 2f / 3f -> 0.5f
    else -> 1f
}

/**
 * The group a click on [hud] picks
 *
 * That is the outermost group it is in, or once the user has stepped into one of its groups the
 * next group down, and `null` when the click picks [hud] on its own
 */
internal fun unitGroupOf(hud: Hud, entered: HudGroup?): HudGroup? {
    val chain = HudGroups.chainOf(hud)
    if (chain.isEmpty()) return null
    val inside = if (entered == null) -1 else chain.indexOf(entered)
    return chain.getOrNull(inside + 1)
}

/** Every HUD a click on [hud] selects, with [hud] itself last so it is the one the settings panel shows */
internal fun unitOf(hud: Hud, entered: HudGroup?): Set<Hud> {
    val group = unitGroupOf(hud, entered) ?: return setOf(hud)
    val out = LinkedHashSet<Hud>()
    for (member in group.huds) if (member !== hud) out.add(member)
    out.add(hud)
    return out
}

/**
 * Whether a click on [hud] picks something that cannot move
 *
 * A locked HUD in a group only holds still inside it, so a group is held only once all of it is locked
 */
private fun unitLocked(hud: Hud, entered: HudGroup?): Boolean = unitOf(hud, entered).all { it.locked }

/** Every HUD that can be picked and moved at the level the user is working at */
private fun movableHuds(entered: HudGroup?): Set<Hud> =
    HudManager.activeInstances.filterNot { unitLocked(it, entered) }.flatMapTo(LinkedHashSet()) { unitOf(it, entered) }

private fun canvasUnits(entered: HudGroup?): List<Set<Hud>> {
    val seen = HashSet<Hud>()
    val units = ArrayList<Pair<Set<Hud>, HudBounds>>()
    for (hud in HudManager.activeInstances) {
        if (hud in seen || entered != null && hud !in entered) continue
        val unit = unitOf(hud, entered)
        seen.addAll(unit)
        val bounds = boundsOf(unit) ?: continue
        units.add(unit to bounds)
    }
    return units
        .sortedWith(compareBy({ (it.second.y / READING_ROW_PX).roundToInt() }, { it.second.x }))
        .map { it.first }
}

/** The groups whose every HUD is in [selected] at the level the user is currently picking at */
private fun selectedGroupsIn(selected: Set<Hud>, entered: HudGroup?): List<HudGroup> {
    val out = ArrayList<HudGroup>()
    for (hud in selected) {
        val group = unitGroupOf(hud, entered) ?: continue
        if (group !in out && group.huds.all { it in selected }) out.add(group)
    }
    return out
}

/** How many of [units] can be put in a group, which a HUD that keeps its own state elsewhere cannot */
private fun groupableCount(units: List<Collection<Hud>>): Int = units.count { unit -> unit.all(HudGroups::groupable) }

/** [selected] split into what a click would pick: each fully selected group as a block and every other HUD alone */
internal fun selectionUnits(selected: Set<Hud>, entered: HudGroup?): List<Collection<Hud>> {
    val groups = selectedGroupsIn(selected, entered)
    val out = ArrayList<Collection<Hud>>(groups.size + selected.size)
    for (group in groups) out.add(group.huds)
    for (hud in selected) if (groups.none { hud in it }) out.add(listOf(hud))
    return out
}

/** The nine points of a HUD box the user can pin another HUD to in reading order */
private val ANCHOR_POINTS = listOf(
    HudAnchor.TopLeft, HudAnchor.Top, HudAnchor.TopRight,
    HudAnchor.Left, HudAnchor.Center, HudAnchor.Right,
    HudAnchor.BottomLeft, HudAnchor.Bottom, HudAnchor.BottomRight,
)

private const val ANCHOR_DOT_RADIUS_PX = 5f
private const val IDLE_ANCHOR_DOT_PX = 2.5f
private const val IDLE_ANCHOR_ALPHA = 0.35f

private const val ANCHOR_HIT_RADIUS_PX = 10f
private val anchorLineDashEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)

private fun anchorFractions(hud: Hud, point: HudAnchor): Pair<Float, Float> {
    val resolved = if (point == HudAnchor.Auto) hud.effectiveGrowthAnchor else point
    val fx = when (resolved) {
        HudAnchor.TopLeft, HudAnchor.Left, HudAnchor.BottomLeft -> 0f
        HudAnchor.Top, HudAnchor.Center, HudAnchor.Bottom -> 0.5f
        else -> 1f
    }
    val fy = when (resolved) {
        HudAnchor.TopLeft, HudAnchor.Top, HudAnchor.TopRight -> 0f
        HudAnchor.Left, HudAnchor.Center, HudAnchor.Right -> 0.5f
        else -> 1f
    }
    return fx to fy
}

/** Where [point] sits on [hud]'s box in gui coordinates */
private fun anchorPointOf(hud: Hud, point: HudAnchor): Offset? {
    val b = hudBounds(hud) ?: return null
    val (fx, fy) = anchorFractions(hud, point)
    return Offset(b.x + fx * b.width, b.y + fy * b.height)
}

/** Every HUD [sources] may be anchored to excluding themselves and any already hanging off one */
private fun anchorTargetsFor(sources: List<Hud>): List<Hud> =
    HudManager.activeInstances.filter { candidate ->
        sources.none { it === candidate || candidate.anchorChainContains(it) }
    }

/** The point on [source]'s own box under the cursor while picking which point gets anchored */
private fun hitTestSelfAnchorPoint(
    source: Hud,
    screenX: Float,
    screenY: Float,
    mcToScreen: Float,
): HudAnchor? {
    var best: HudAnchor? = null
    var bestDist = ANCHOR_HIT_RADIUS_PX
    for (point in ANCHOR_POINTS) {
        val p = anchorPointOf(source, point) ?: continue
        val d = hypot(p.x * mcToScreen - screenX, p.y * mcToScreen - screenY)
        if (d >= bestDist) continue
        bestDist = d
        best = point
    }
    return best
}

private fun hitTestAnchorPoint(
    sources: List<Hud>,
    screenX: Float,
    screenY: Float,
    mcToScreen: Float,
): Pair<Hud, HudAnchor>? {
    var best: Pair<Hud, HudAnchor>? = null
    var bestDist = ANCHOR_HIT_RADIUS_PX
    for (target in anchorTargetsFor(sources)) {
        for (point in ANCHOR_POINTS) {
            val p = anchorPointOf(target, point) ?: continue
            val d = hypot(p.x * mcToScreen - screenX, p.y * mcToScreen - screenY)
            if (d >= bestDist) continue
            bestDist = d
            best = target to point
        }
    }
    return best
}

private fun DrawScope.drawHudContents(mcToScreen: Float) {
    HudManager.renderRevision.intValue
    HudManager.instancesRevision.intValue
    HudManager.revision
    drawPoly { ctx -> drawHudContents(ctx, mcToScreen) }
}

private fun drawHudContents(ctx: RenderContext, mcToScreen: Float) {
    val sk = ctx.renderer
    sk.save()
    if (mcToScreen != 1f) sk.scale(mcToScreen, mcToScreen)
    HudManager.drawMergedBackgrounds(ctx)
    sk.restore()
    for (hud in HudManager.activeInstances) {
        if (hud is LegacyHud) continue
        val root = hud.runtimeOrNull?.root ?: continue
        val bounds = hudBounds(hud) ?: continue
        val contentScale = hud.effectiveScale * mcToScreen
        sk.save()
        sk.translate(bounds.x * mcToScreen, bounds.y * mcToScreen)
        if (contentScale != 1f) sk.scale(contentScale, contentScale)
        if (hud.effectivelyHidden) sk.saveLayerAlpha(0.35f)
        try { root.render(ctx) } catch (_: Throwable) {}
        if (hud.effectivelyHidden) sk.restore()
        sk.restore()
    }
}

private fun orderedInstances(): List<Hud> = HudManager.zOrderedInstances { hud ->
    hudBounds(hud)?.let { floatArrayOf(it.x, it.y, it.width, it.height) }
}

private fun hitTestHud(hud: Hud, screenX: Float, screenY: Float): Boolean {
    val s = Platform.screen().screenToMcScale()
    val mcX = screenX * s
    val mcY = screenY * s
    val bounds = hudBounds(hud) ?: return false
    return mcX >= bounds.x && mcX <= bounds.x + bounds.width && mcY >= bounds.y && mcY <= bounds.y + bounds.height
}

/**
 * Huds under the cursor with the topmost last
 *
 * Locked huds are only considered when nothing unlocked is under the cursor
 */
private fun hudStackAt(screenX: Float, screenY: Float, entered: HudGroup?): List<Hud> {
    val stack = orderedInstances().filter { hitTestHud(it, screenX, screenY) }
    return stack.filter { !unitLocked(it, entered) }.ifEmpty { stack }
}

private fun topHudAt(screenX: Float, screenY: Float, entered: HudGroup? = null): Hud? =
    hudStackAt(screenX, screenY, entered).lastOrNull()

private fun pickHudAt(screenX: Float, screenY: Float, current: Hud?, entered: HudGroup?): Hud? {
    val stack = hudStackAt(screenX, screenY, entered)
    if (stack.isEmpty()) return null
    val index = stack.indexOfFirst { it === current }
    if (index < 0 || current == null) return stack.last()
    val unit = unitOf(current, entered)
    for (step in 1 until stack.size) {
        val next = stack[(index - step + stack.size) % stack.size]
        if (next !in unit) return next
    }
    return current
}

/** Screen-space rectangle of the whole action bar including the backdrop */
private data class HudActionBarLayout(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    fun contains(px: Float, py: Float) =
        px >= x && px <= x + width && py >= y && py <= y + height
}

private const val HUD_ACTION_BAR_ICONS = 3

private fun hudActionBarIcons(hud: Hud) =
    if (hud.canDelete()) HUD_ACTION_BAR_ICONS + 1 else HUD_ACTION_BAR_ICONS

/** Inset between the backdrop edge and the icons */
private fun actionBarPadding(gapPx: Float) = gapPx / 2f

private fun hudActionBarLayout(
    hud: Hud,
    mcToScreen: Float,
    iconPx: Float,
    gapPx: Float,
): HudActionBarLayout? = hudBounds(hud)?.let { hudActionBarLayout(it, hudActionBarIcons(hud), mcToScreen, iconPx, gapPx) }

/** The action bar for a box holding [icons] buttons, which is one HUD's box or a whole group's */
private fun hudActionBarLayout(
    bounds: HudBounds,
    icons: Int,
    mcToScreen: Float,
    iconPx: Float,
    gapPx: Float,
): HudActionBarLayout {
    val sx = bounds.x * mcToScreen
    val sy = bounds.y * mcToScreen
    val sw = bounds.width * mcToScreen
    val sh = bounds.height * mcToScreen

    // the bar lives outside the HUD box because small HUDs swallow or overlap the icons when the
    // buttons are laid out inside the bounds
    val screenW = HudEditorViewport.screenWidth.toFloat()
        .takeIf { it > 0f } ?: (HudManager.guiScreenWidth * mcToScreen)
    val screenH = HudEditorViewport.screenHeight.toFloat()
        .takeIf { it > 0f } ?: (HudManager.guiScreenHeight * mcToScreen)

    val padPx = actionBarPadding(gapPx)
    val barWidth = iconPx * icons + gapPx * (icons - 1) + padPx * 2f
    val barHeight = iconPx + padPx * 2f
    val maxLeft = (screenW - barWidth).coerceAtLeast(0f)
    val left = (sx + (sw - barWidth) / 2f).coerceIn(0f, maxLeft)

    val below = sy + sh + gapPx
    // keep clear of the size badge that is drawn above the selection box
    val above = sy - gapPx - barHeight - (HUD_SIZE_BADGE_GAP + HUD_SIZE_BADGE_HEIGHT)
    val y = when {
        below + barHeight <= screenH -> below
        above >= 0f -> above
        // no room either side so sit on the bottom edge of the HUD clamped to the screen
        else -> (sy + sh - barHeight).coerceIn(0f, (screenH - barHeight).coerceAtLeast(0f))
    }

    return HudActionBarLayout(left, y, barWidth, barHeight)
}

private fun hitTestHudActionBar(
    hud: Hud,
    screenX: Float,
    screenY: Float,
    mcToScreen: Float,
    iconPx: Float,
    gapPx: Float,
): Boolean = hudActionBarLayout(hud, mcToScreen, iconPx, gapPx)?.contains(screenX, screenY) == true

private fun hitTestHudActionBarZone(
    hud: Hud,
    screenX: Float,
    screenY: Float,
    mcToScreen: Float,
    iconPx: Float,
    gapPx: Float,
): Boolean {
    val bounds = hudBounds(hud) ?: return false
    val bar = hudActionBarLayout(bounds, hudActionBarIcons(hud), mcToScreen, iconPx, gapPx)
    return hitTestHudActionBarZone(bounds, bar, screenX, screenY, mcToScreen)
}

/**
 * The bar plus the thin corridor between it and the HUD box
 *
 * At small GUI scales the gap the cursor crosses to reach the icons is usually owned by a neighbouring
 * HUD and without claiming it the hover flips mid-travel
 */
private fun hitTestHudActionBarZone(
    bounds: HudBounds,
    bar: HudActionBarLayout,
    screenX: Float,
    screenY: Float,
    mcToScreen: Float,
): Boolean {
    if (bar.contains(screenX, screenY)) return true
    val hudLeft = bounds.x * mcToScreen
    val hudTop = bounds.y * mcToScreen
    val hudRight = hudLeft + bounds.width * mcToScreen
    val hudBottom = hudTop + bounds.height * mcToScreen

    val top: Float
    val bottom: Float
    when {
        bar.y >= hudBottom -> { top = hudBottom; bottom = bar.y }
        bar.y + bar.height <= hudTop -> { top = bar.y + bar.height; bottom = hudTop }
        // bar overlaps the box so there is no corridor to claim
        else -> return false
    }
    if (screenY < top || screenY > bottom) return false
    return screenX >= minOf(hudLeft, bar.x) && screenX <= maxOf(hudRight, bar.x + bar.width)
}

private fun hitTestHudWithActionBar(
    hud: Hud,
    screenX: Float,
    screenY: Float,
    mcToScreen: Float,
    iconPx: Float,
    gapPx: Float,
): Boolean {
    val bounds = hudBounds(hud) ?: return false
    val bar = hudActionBarLayout(bounds, hudActionBarIcons(hud), mcToScreen, iconPx, gapPx)
    return hitTestHudWithActionBar(bounds, bar, screenX, screenY, mcToScreen)
}

/**
 * The HUD box unioned with its action bar
 *
 * The bar sits outside the box with a gap in between so hover has to survive the whole span
 */
private fun hitTestHudWithActionBar(
    bounds: HudBounds,
    bar: HudActionBarLayout,
    screenX: Float,
    screenY: Float,
    mcToScreen: Float,
): Boolean {
    val left = minOf(bounds.x * mcToScreen, bar.x)
    val top = minOf(bounds.y * mcToScreen, bar.y)
    val right = maxOf((bounds.x + bounds.width) * mcToScreen, bar.x + bar.width)
    val bottom = maxOf((bounds.y + bounds.height) * mcToScreen, bar.y + bar.height)
    return screenX >= left && screenX <= right && screenY >= top && screenY <= bottom
}

private fun hitTestResizeHandle(hud: Hud, screenX: Float, screenY: Float, mcToScreen: Float): ResizeCorner? {
    if (hud.resizeAxes == HudResize.None) return null
    val bounds = hudBounds(hud) ?: return null
    return hitTestResizeHandle(bounds, screenX, screenY, mcToScreen)
}

private fun hitTestResizeHandle(bounds: HudBounds, screenX: Float, screenY: Float, mcToScreen: Float): ResizeCorner? {
    val sx = bounds.x * mcToScreen
    val sy = bounds.y * mcToScreen
    val sw = bounds.width * mcToScreen
    val sh = bounds.height * mcToScreen
    val hitSize = 14f
    fun contains(cx: Float, cy: Float): Boolean =
        screenX >= cx - hitSize / 2 && screenX <= cx + hitSize / 2 &&
            screenY >= cy - hitSize / 2 && screenY <= cy + hitSize / 2

    return when {
        contains(sx, sy) -> ResizeCorner.TopLeft
        contains(sx + sw, sy) -> ResizeCorner.TopRight
        contains(sx, sy + sh) -> ResizeCorner.BottomLeft
        contains(sx + sw, sy + sh) -> ResizeCorner.BottomRight
        else -> null
    }
}

/**
 * How far the dragged [corner] has moved from where it started, as a factor of the diagonal
 *
 * The cursor is projected onto the diagonal from the fixed corner to the dragged one because a
 * per-axis factor turns small moves on the short axis into huge jumps
 */
private fun cornerScaleFactor(corner: ResizeCorner, start: HudBounds, mouseX: Float, mouseY: Float): Float {
    val anchorX = if (corner.isLeft) start.x + start.width else start.x
    val anchorY = if (corner.isTop) start.y + start.height else start.y
    val cornerVecX = if (corner.isLeft) -start.width else start.width
    val cornerVecY = if (corner.isTop) -start.height else start.height
    val diagLenSq = cornerVecX * cornerVecX + cornerVecY * cornerVecY
    if (diagLenSq <= 0f) return 1f
    return ((mouseX - anchorX) * cornerVecX + (mouseY - anchorY) * cornerVecY) / diagLenSq
}

private fun resizeHud(
    hud: Hud,
    corner: ResizeCorner,
    startBounds: HudBounds,
    startScale: Float,
    mouseX: Float,
    mouseY: Float,
    freeResize: Boolean,
) {
    val anchorX = if (corner.isLeft) startBounds.x + startBounds.width else startBounds.x
    val anchorY = if (corner.isTop) startBounds.y + startBounds.height else startBounds.y
    val targetWidth = (if (corner.isLeft) anchorX - mouseX else mouseX - anchorX).coerceAtLeast(1f)
    val targetHeight = (if (corner.isTop) anchorY - mouseY else mouseY - anchorY).coerceAtLeast(1f)

    if (hud.resizeAxes == HudResize.Width) {
        hud.applyEditorWidth(targetWidth)
        return
    }

    if (freeResize && hud !is LegacyHud) {
        val effectiveScale = hud.effectiveScale.coerceAtLeast(0.001f)
        val (minStaticW, minStaticH) = hud.minimumSize()
        val newWidth = targetWidth.coerceAtLeast(minStaticW * effectiveScale)
        val newHeight = targetHeight.coerceAtLeast(minStaticH * effectiveScale)

        hud.staticWidth = true
        hud.staticW = newWidth / effectiveScale
        hud.staticH = newHeight / effectiveScale
        return
    }

    hud.customScale = (startScale.coerceAtLeast(0.001f) * cornerScaleFactor(corner, startBounds, mouseX, mouseY)).coerceIn(0.25f, 4f)
}

private fun DrawScope.drawSelectedHudBounds(
    bounds: HudBounds,
    mcToScreen: Float,
    showHandles: Boolean,
    badgeRadius: Dp,
    colors: StudioCanvasColors,
    showBadge: Boolean = true,
) {
    val sx = bounds.x * mcToScreen
    val sy = bounds.y * mcToScreen
    val sw = bounds.width * mcToScreen
    val sh = bounds.height * mcToScreen

    drawRect(
        color = colors.selection,
        topLeft = Offset(sx, sy),
        size = Size(sw, sh),
        style = Stroke(width = 1f)
    )

    if (showHandles) {
        listOf(
            Offset(sx, sy),
            Offset(sx + sw, sy),
            Offset(sx, sy + sh),
            Offset(sx + sw, sy + sh),
        ).forEach { corner ->
            if (badgeRadius > 0.dp) {
                drawCircle(color = colors.handleFill, radius = HANDLE_RADIUS_PX, center = corner)
                drawCircle(color = colors.selection, radius = HANDLE_RADIUS_PX, center = corner, style = Stroke(width = 1.5f))
            } else {
                val topLeft = Offset(corner.x - HANDLE_RADIUS_PX, corner.y - HANDLE_RADIUS_PX)
                val handle = Size(HANDLE_RADIUS_PX * 2, HANDLE_RADIUS_PX * 2)
                drawRect(color = colors.handleFill, topLeft = topLeft, size = handle)
                drawRect(color = colors.selection, topLeft = topLeft, size = handle, style = Stroke(width = 1f))
            }
        }

    }

    if (showBadge) {
        val badgeCenterY = (sy - HUD_SIZE_BADGE_GAP - HUD_SIZE_BADGE_HEIGHT / 2f).coerceAtLeast(HUD_SIZE_BADGE_HEIGHT / 2f)
        drawHudBadge(
            "${bounds.width.roundToInt()} × ${bounds.height.roundToInt()}",
            Offset(sx + sw / 2, badgeCenterY),
            colors.selection,
            colors.onSelection,
            badgeRadius,
        )
    }
}

internal fun placementLabel(p: ExternalPlacement): String {
    val mod = p.mod ?: translated("oneconfig.hud.placement.another_mod", "another mod")
    return when {
        p.moved && p.scaled -> translated("oneconfig.hud.placement.moved_scaled", "Moved and scaled by %s", mod)
        p.scaled -> translated("oneconfig.hud.placement.scaled", "Scaled by %s", mod)
        else -> translated("oneconfig.hud.placement.moved", "Moved by %s", mod)
    }
}

private fun DrawScope.drawHudPlacementBadge(
    label: String,
    centerX: Float,
    bottomY: Float,
    badgeRadius: Dp,
    fill: Color,
    textColor: Color,
) {
    drawHudBadge(label, Offset(centerX, bottomY + HUD_SIZE_BADGE_GAP + HUD_SIZE_BADGE_HEIGHT / 2f), fill, textColor, badgeRadius)
}

@Composable
private fun HudActionButton(
    icon: String,
    label: String,
    size: Dp,
    sound: UiSound,
    tint: Color = Color.Unspecified,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    KitIconButton(
        icon,
        label,
        onClick,
        Modifier.size(size),
        size = ControlSize.Large,
        danger = danger,
        tooltip = null,
        tint = tint,
        sound = sound,
    )
}

/** What the action bar's group button does */
private enum class GroupAction(val icon: String) {
    /** Groups everything selected along with the hovered HUD */
    Group("group"),

    /** Dissolves the hovered group */
    Ungroup("ungroup"),
}

private fun actionBarIcons(huds: Collection<Hud>, groupAction: GroupAction?): Int =
    HUD_ACTION_BAR_ICONS + (if (huds.any { it.canDelete() }) 1 else 0) + (if (groupAction != null) 1 else 0)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HudActionBar(
    huds: List<Hud>,
    layout: HudActionBarLayout,
    densityFloat: Float,
    actionIconPx: Float,
    actionBarGapPx: Float,
    chromeAlpha: Float,
    groupAction: GroupAction? = null,
    modifier: Modifier = Modifier,
    onGroupAction: () -> Unit = {},
    onDelete: () -> Unit,
    onSettings: () -> Unit,
) {
    if (huds.isEmpty()) return
    val theme = LocalTheme.current
    val shape = theme.buttonShape
    val iconSize = (actionIconPx / densityFloat).dp
    val barX = (layout.x / densityFloat).coerceAtLeast(0f)
    val barY = (layout.y / densityFloat).coerceAtLeast(0f)
    val barPadding = (actionBarPadding(actionBarGapPx) / densityFloat).dp
    val isHidden = huds.all { it.effectivelyHidden }
    val isTemporary = huds.any { it.visibilityKeyActive }
    val isLocked = huds.all { it.locked }
    Row(
        modifier = Modifier
            .padding(start = barX.dp, top = barY.dp)
            .graphicsLayer { alpha = chromeAlpha }
            .then(if (theme.shadowEnabled) Modifier.shadow(12.dp, shape, clip = false, ambientColor = theme.shadowColor, spotColor = theme.shadowColor) else Modifier)
            .popupSurface(shape)
            .padding(barPadding)
            .then(modifier),
        horizontalArrangement = Arrangement.spacedBy((actionBarGapPx / densityFloat).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HudActionButton(
            "settings",
            translated("oneconfig.hud.menu.settings", "Settings"),
            iconSize,
            sound = UiSound.HudSelect,
            onClick = onSettings,
        )
        HudActionButton(
            if (isHidden) "eye-off" else "eye",
            if (isHidden) translated("oneconfig.hud.menu.show", "Show") else translated("oneconfig.hud.menu.hide", "Hide"),
            iconSize,
            tint = if (isTemporary) Accent else Color.Unspecified,
            sound = UiSound.Click,
        ) {
            toggleHudVisibility(huds)
        }
        HudActionButton(
            if (isLocked) "lock" else "unlock",
            if (isLocked) translated("oneconfig.hud.menu.unlock", "Unlock") else translated("oneconfig.hud.menu.lock", "Lock"),
            iconSize,
            sound = UiSound.Click,
            tint = if (isLocked) Accent else Color.Unspecified,
        ) {
            Snapshot.withMutableSnapshot {
                val lock = huds.any { !it.locked }
                huds.forEach { it.locked = lock }
            }
        }
        if (groupAction != null) {
            HudActionButton(
                groupAction.icon,
                if (groupAction == GroupAction.Group) translated("oneconfig.hud.menu.group", "Group") else translated("oneconfig.hud.menu.ungroup", "Ungroup"),
                iconSize,
                sound = UiSound.Click,
                onClick = onGroupAction,
            )
        }
        if (huds.any { it.canDelete() }) {
            HudActionButton(
                "trash",
                translated("oneconfig.hud.menu.delete", "Delete HUD"),
                iconSize,
                sound = UiSound.Click,
                tint = theme.error,
                danger = true,
                onClick = onDelete,
            )
        }
    }
}

private fun pickTourHud(): Hud? {
    val visible = HudManager.activeInstances.filter { it !is LegacyHud && !it.hidden && hudBounds(it) != null }
    val mergeable = visible.filter(::canTourMerge)
    return mergeable.firstOrNull { hud -> mergeable.any { canTourMergeInto(hud, it) } }
        ?: visible.firstOrNull()
}

private fun hasTourMergePair(): Boolean {
    val mergeable = HudManager.activeInstances.filter(::canTourMerge)
    return mergeable.any { a -> mergeable.any { b -> canTourMergeInto(a, b) } }
}

private fun canTourMergeInto(mover: Hud, neighbour: Hud): Boolean =
    neighbour !== mover && HudManager.backgroundStylesMatch(mover, neighbour) &&
        HudManager.mergeGroupOf(neighbour).none { it === mover }

private fun canTourMerge(hud: Hud): Boolean =
    !hud.locked && !hud.hidden && HudManager.isMergeCandidate(hud)

private fun tourMergeHint(mcToScreen: Float): Pair<Rect, Rect>? =
    tourMergeHint(mcToScreen, stacked = true) ?: tourMergeHint(mcToScreen, stacked = false)

private fun tourMergeHint(mcToScreen: Float, stacked: Boolean): Pair<Rect, Rect>? {
    val candidates = HudManager.activeInstances.filter(::canTourMerge)
    val screenW = HudManager.guiScreenWidth
    val screenH = HudManager.guiScreenHeight
    var best: Pair<Rect, Rect>? = null
    var bestDistance = Float.MAX_VALUE
    for (mover in candidates) {
        val a = hudBounds(mover) ?: continue
        for (neighbour in candidates) {
            if (!canTourMergeInto(mover, neighbour)) continue
            val b = hudBounds(neighbour) ?: continue
            val slots = if (stacked) {
                listOf(Offset(b.x, b.y + b.height), Offset(b.x, b.y - a.height))
            } else {
                listOf(Offset(b.x + b.width, b.y), Offset(b.x - a.width, b.y))
            }
            for (slot in slots) {
                if (slot.x < 0f || slot.y < 0f || slot.x + a.width > screenW || slot.y + a.height > screenH) continue
                val distance = hypot(slot.x - a.x, slot.y - a.y)
                if (distance >= bestDistance) continue
                bestDistance = distance
                best = Rect(a.x, a.y, a.x + a.width, a.y + a.height).scaled(mcToScreen) to
                    Rect(slot.x, slot.y, slot.x + a.width, slot.y + a.height).scaled(mcToScreen)
            }
        }
    }
    return best
}

private fun Rect.scaled(factor: Float) = Rect(left * factor, top * factor, right * factor, bottom * factor)

private fun Rect.including(other: Rect) =
    Rect(minOf(left, other.left), minOf(top, other.top), maxOf(right, other.right), maxOf(bottom, other.bottom))

private fun tourMenuRect(hud: Rect, menu: IntSize, root: IntSize, gap: Float): Rect {
    val rightX = hud.right + gap
    val x = if (rightX + menu.width <= root.width - gap) rightX else hud.left - gap - menu.width
    val y = hud.top.coerceIn(gap, (root.height - menu.height - gap).coerceAtLeast(gap))
    return Rect(Offset(x.coerceAtLeast(gap), y), Size(menu.width.toFloat(), menu.height.toFloat()))
}

/** [avoid] is a rect in gui units, such as the launcher, that the new HUD goes below or above when they overlap */
private const val PLACE_GAP = 4f

private fun placeHudCentered(provider: Hud, avoid: Rect? = null): Hud? = try {
    val instance = if (provider.isReal) provider else provider.make()
    HudManager.markProviderKnown(instance)
    val (w, h) = HudGroups.estimatedSize(instance, null)
    val screenH = HudManager.guiScreenHeight
    val x = (HudManager.guiScreenWidth - w) / 2f
    var y = (screenH - h) / 2f
    if (avoid != null && x < avoid.right && x + w > avoid.left && y < avoid.bottom && y + h > avoid.top) {
        y = if (avoid.bottom + PLACE_GAP + h <= screenH) avoid.bottom + PLACE_GAP else avoid.top - PLACE_GAP - h
    }
    instance.setAbsolutePosition(x, y.coerceAtLeast(0f))
    HudManager.addInstance(instance)
    instance
} catch (e: Throwable) {
    LOGGER.error("Failed to place HUD ${provider.title}", e)
    null
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HudDesignStudio(visible: Boolean = true, showLauncher: Boolean = true) {
    HudEditorViewport.observe()
    var activeCategory by remember { mutableStateOf(StudioCategory.Settings) }
    var selectedHuds by remember { mutableStateOf<Set<Hud>>(emptySet(), primaryAwareSelection) }
    var panelOpen by remember { mutableStateOf(false) }
    var panelUserMoved by remember { mutableStateOf(false) }
    var panelDragging by remember { mutableStateOf(false) }
    var hoveredHud by remember { mutableStateOf<Hud?>(null) }
    var dragOffsetX by remember { mutableStateOf(0f) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var draggedHud by remember { mutableStateOf<Hud?>(null) }
    var draggedGroup by remember { mutableStateOf<Set<Hud>>(emptySet()) }
    var dragStarts by remember { mutableStateOf<Map<Hud, Pair<Float, Float>>>(emptyMap()) }
    // set while the current drag grabbed a whole fused shape rather than the selection itself
    var dragTookWholeMerge by remember { mutableStateOf(false) }
    var pendingPress by remember { mutableStateOf<PendingPress?>(null) }
    val dragSnapper = remember { HudDragSnapper() }
    var altHeld by remember { mutableStateOf(false) }
    var gridKeyHeld by remember { mutableStateOf(false) }
    var ghostKeyHeld by remember { mutableStateOf(false) }

    var isResizing by remember { mutableStateOf(false) }
    var resizedHud by remember { mutableStateOf<Hud?>(null) }
    var resizeCorner by remember { mutableStateOf<ResizeCorner?>(null) }
    var resizeStartBounds by remember { mutableStateOf<HudBounds?>(null) }
    var resizeStartScale by remember { mutableStateOf(1f) }
    var groupScaling by remember { mutableStateOf<HudGroups.Scaling?>(null) }
    var enteredGroup by remember { mutableStateOf<HudGroup?>(null) }
    var lastClickHud by remember { mutableStateOf<Hud?>(null) }
    val lastClickTime = remember { LongArray(1) }
    var libraryVisible by remember { mutableStateOf(false) }
    var islandSearchOpen by remember { mutableStateOf(false) }
    var islandQuery by remember { mutableStateOf("") }
    var islandSearchFocus by remember { mutableStateOf(false) }
    var libraryFilter by remember { mutableStateOf(LibraryFilter.All) }
    val launcherBounds = remember { arrayOfNulls<Rect>(2) }
    val launcherPress = remember { arrayOfNulls<Offset>(1) }
    var launcherPos by remember { mutableStateOf(Offset(OneConfigConfig.hudLauncherX, OneConfigConfig.hudLauncherY)) }
    var launcherExtent by remember { mutableStateOf(Rect.Zero) }
    val launcherMove = remember { arrayOfNulls<Offset>(2) }
    val lastMarkClick = remember { LongArray(1) }
    fun launcherBand(): Rect? {
        if (!showLauncher) return null
        val rects = launcherBounds.filterNotNull().ifEmpty { return null }
        val scale = Platform.screen().mcToScreenScale()
        return Rect(
            rects.minOf { it.left } / scale,
            rects.minOf { it.top } / scale,
            rects.maxOf { it.right } / scale,
            rects.maxOf { it.bottom } / scale,
        )
    }

    val launcherIntro = remember(HudManager.editorOpenRevision.intValue) { Animatable(if (Motion.reduced) 1f else 0f) }
    LaunchedEffect(launcherIntro) { launcherIntro.animateTo(1f, tween(LAUNCHER_INTRO_MS, easing = LinearEasing)) }
    var dragTick by remember { mutableIntStateOf(0) }
    var searchText by remember { mutableStateOf("") }
    var searchFocusTarget by remember { mutableStateOf<StudioSearch?>(null) }
    var pendingLibraryScroll by remember { mutableStateOf<String?>(null) }
    // the mod last picked from the icon column kept separate from the scroll-derived section because the
    // list clamps at its end so the final sections can never become the first visible item
    var libraryModIntent by remember { mutableStateOf<String?>(null) }
    var libraryOtherIntent by remember { mutableStateOf(false) }
    val lastLibraryPicks = remember { HashMap<Class<*>, Hud>() }
    var islandSubmitted by remember { mutableStateOf<String?>(null) }
    val libraryScrollState = rememberLazyListState()
    var librarySectionIndexes by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val chromeRects = remember { mutableStateMapOf<String, Rect>() }
    val rootCoords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    // x is a fraction of the free width so the panel keeps to its screen edge, and y is its top edge in pixels so a
    // taller tab grows it downwards until the bottom of the screen pushes it up
    var panelPos by remember { mutableStateOf(Offset(1f, 0f)) }
    var panelSearch by remember { mutableStateOf("") }
    var panelAcceptedOverlap by remember { mutableStateOf<Pair<Set<Hud>, List<Rect>>?>(null) }
    val panelInteraction = remember { MutableInteractionSource() }
    val panelHovered by panelInteraction.collectIsHoveredAsState()
    val lastNudgeAt = remember { longArrayOf(0L) }
    val panelDropPending = remember { booleanArrayOf(false) }
    var panelBoxSize by remember { mutableStateOf(IntSize.Zero) }
    var panelTargetHeight by remember { mutableStateOf<Int?>(null) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val canvasMenu = rememberContextMenuState()
    // a locked HUD currently being pressed so a far enough move can explain why it is not following
    var lockedPressHud by remember { mutableStateOf<Hud?>(null) }
    var lockedPressOrigin by remember { mutableStateOf(Offset.Zero) }
    var shortcutsOpen by remember { mutableStateOf(false) }
    var shortcutPillRect by remember { mutableStateOf<Rect?>(null) }
    val keyFocusRequester = remember { FocusRequester() }
    val cursorFocusRequester = remember { FocusRequester() }
    val panelFocusRequester = remember { FocusRequester() }
    val barFocusRequester = remember { FocusRequester() }
    val libraryFocusRequester = remember { FocusRequester() }
    val controllerMode = Controllers.isActive
    var rootHasFocus by remember { mutableStateOf(false) }
    var rootSelfFocused by remember { mutableStateOf(false) }
    var cursorFocused by remember { mutableStateOf(false) }
    var barHasFocus by remember { mutableStateOf(false) }
    var libraryHasFocus by remember { mutableStateOf(false) }
    var cursorHud by remember { mutableStateOf<Hud?>(null) }
    var pointerInUse by remember { mutableStateOf(false) }
    var heldHuds by remember { mutableStateOf<Set<Hud>>(emptySet()) }
    var heldFor by remember { mutableStateOf<Set<Hud>>(emptySet()) }
    var moveSource by remember { mutableStateOf<MoveSource?>(null) }
    var moveStarts by remember { mutableStateOf<Map<Hud, Pair<Float, Float>>>(emptyMap()) }
    var moveGrabbed by remember { mutableStateOf<Hud?>(null) }
    var moveDragged by remember { mutableStateOf<Set<Hud>>(emptySet()) }
    var widthRequest by remember { mutableStateOf<Triple<Hud, Float, Float>?>(null) }
    val stickTravel = remember { FloatArray(2) }
    var moveTicks by remember { mutableIntStateOf(0) }
    var panelFocusRequests by remember { mutableIntStateOf(0) }
    var barFocusRequests by remember { mutableIntStateOf(0) }
    var canvasFocusRequests by remember { mutableIntStateOf(0) }
    var menuFromController by remember { mutableStateOf(false) }
    val history = remember { HudHistory() }
    var pointerDown by remember { mutableStateOf(false) }
    var hudClipboard by remember { mutableStateOf<List<Hud>>(emptyList()) }
    var marqueeStart by remember { mutableStateOf<Offset?>(null) }
    var marqueeCurrent by remember { mutableStateOf<Offset?>(null) }
    var marqueeActive by remember { mutableStateOf(false) }
    var marqueeAdditive by remember { mutableStateOf(false) }
    var pressWasSecondary by remember { mutableStateOf(false) }
    var pressOnCanvas by remember { mutableStateOf(false) }
    val lastPointerPos = remember { FloatArray(2) }
    // HUDs waiting for the user to pick an anchor point and non-empty while the picker overlay is up
    var anchorPickSources by remember { mutableStateOf<List<Hud>>(emptyList()) }
    var hoveredAnchor by remember { mutableStateOf<Pair<Hud, HudAnchor>?>(null) }
    // null while the first click is still choosing which point of the HUD being anchored is pinned
    var anchorPickSelf by remember { mutableStateOf<HudAnchor?>(null) }
    var tourStep by remember { mutableStateOf<HudTourStep?>(null) }
    var tourHud by remember { mutableStateOf<Hud?>(null) }
    var tourTaskDone by remember { mutableStateOf(false) }
    var tourPreviousCategory by remember { mutableStateOf(StudioCategory.Settings) }
    var tourPreviousSelection by remember { mutableStateOf<Set<Hud>>(emptySet()) }
    var tourPreviousPanelOpen by remember { mutableStateOf(false) }
    var tourDeferred by remember { mutableStateOf(false) }
    var tourHasFocus by remember { mutableStateOf(false) }
    val tourFocusRequester = remember { FocusRequester() }
    val tourBlocksEditor = tourStep?.interactive == false
    val tourMergePairExists by remember {
        derivedStateOf { HudManager.instancesRevision.intValue.let { hasTourMergePair() } }
    }

    // the active HUD of a selection driving the settings panel resize handles action bar and keybinds
    fun primaryHud(): Hud? = selectedHuds.lastOrNull()

    /** The group selected on its own, which gets a single box with resize handles that scale the whole group */
    fun soleGroup(): HudGroup? =
        selectedGroupsIn(selectedHuds, enteredGroup).singleOrNull()?.takeIf { it.huds.size == selectedHuds.size }

    /** Steps out of the group the user went into one level, selecting it */
    fun stepOutOfGroup() {
        val entered = enteredGroup ?: return
        val member = entered.huds.firstOrNull()
        Snapshot.withMutableSnapshot {
            enteredGroup = entered.parent
            if (member != null) selectedHuds = unitOf(member, entered.parent)
        }
    }

    fun groupSelection() {
        val groups = selectedGroupsIn(selectedHuds, enteredGroup)
        val loose = selectedHuds.filter { hud -> groups.none { hud in it } }
        if (HudGroups.group(loose, groups) != null) UiSounds.play(UiSoundEvent.CLICK)
    }

    fun ungroup(groups: Collection<HudGroup>) {
        if (groups.isEmpty()) return
        if (enteredGroup?.let { entered -> groups.any { it == entered || entered in it } } == true) enteredGroup = null
        groups.forEach(HudGroups::ungroup)
        UiSounds.play(UiSoundEvent.CLICK)
    }

    fun closeLibrary() {
        libraryVisible = false
        pendingLibraryScroll = null
        libraryModIntent = null
        libraryOtherIntent = false
        libraryFilter = LibraryFilter.All
    }

    fun closeIslandSearch() {
        islandSearchOpen = false
        islandQuery = ""
        islandSubmitted = null
    }

    fun focusCanvas() {
        runCatching {
            if (!Controllers.isActive) {
                keyFocusRequester.requestFocus()
            } else if (tourStep?.interactive == false) {
                tourFocusRequester.requestFocus()
            } else if (!cursorFocusRequester.requestFocus(FocusDirection.Enter)) {
                libraryFocusRequester.requestFocus(FocusDirection.Next)
            }
        }
    }

    fun leaveIsland(close: () -> Unit) {
        val refocus = Controllers.isActive && libraryHasFocus
        close()
        if (refocus) canvasFocusRequests++
    }

    val panelHud: Hud? = if (panelOpen) primaryHud() else null
    val panelVisible = panelHud != null
    val panelGroup: HudGroup? = if (panelOpen) soleGroup() else null
    val panelHuds: List<Hud> = if (panelOpen && panelGroup == null && selectedHuds.size > 1) selectedHuds.toList() else emptyList()

    fun clearTransientEditorState() {
        canvasMenu.close()
        anchorPickSources = emptyList()
        anchorPickSelf = null
        hoveredAnchor = null
        hoveredHud = null
    }

    fun startTour() {
        Snapshot.withMutableSnapshot {
            clearTransientEditorState()
            if (tourStep == null) {
                tourPreviousCategory = activeCategory
                tourPreviousSelection = selectedHuds
                tourPreviousPanelOpen = panelOpen
            }
            tourHud = null
            tourTaskDone = false
            tourStep = HudTourStep.entries.first()
        }
        focusCanvas()
    }

    fun endTour() {
        if (tourStep == null) return
        OneConfigConfig.markHudEditorTourSeen()
        Snapshot.withMutableSnapshot {
            clearTransientEditorState()
            tourStep = null
            tourHud = null
            val restored = tourPreviousSelection.filterTo(LinkedHashSet()) { it in HudManager.activeInstances }
            selectedHuds = restored
            panelOpen = tourPreviousPanelOpen && restored.isNotEmpty()
            activeCategory = tourPreviousCategory
            tourPreviousSelection = emptySet()
        }
        if (tourHasFocus && Controllers.isActive) canvasFocusRequests++
    }

    LaunchedEffect(visible) {
        if (!visible && tourStep != null) endTour()
    }

    fun moveTour(delta: Int) {
        val step = tourStep ?: return
        if (delta > 0 && step.interactive && !tourTaskDone) return
        val next = step.offset(delta)
        if (next != null) tourStep = next else if (delta > 0) endTour()
    }

    LaunchedEffect(tourStep) {
        val step = tourStep ?: return@LaunchedEffect
        val hud = tourHud?.takeIf { it in HudManager.activeInstances && !it.hidden } ?: pickTourHud()
        Snapshot.withMutableSnapshot {
            clearTransientEditorState()
            tourHud = hud
            if (step.focus == HudTourFocus.Panel && hud != null) {
                selectedHuds = setOf(hud)
                panelOpen = true
                activeCategory = step.category
            } else {
                selectedHuds = emptySet()
                panelOpen = false
            }
            if (step.focus == HudTourFocus.Library || step.interactive) libraryVisible = true
        }
        if (step.interactive && !tourTaskDone) {
            var stillMerged = HudManager.activeInstances.filter { it.bgFused }
            snapshotFlow {
                val huds = HudManager.instancesRevision.intValue.let { HudManager.activeInstances.toList() }
                (isDragging || moveSource != null) to huds.filter { it.bgFused }
            }.first { (dragging, merged) ->
                stillMerged = stillMerged.filter { hud -> merged.any { it === hud } }
                !dragging && merged.any { hud -> stillMerged.none { it === hud } }
            }
            tourTaskDone = true
        }
    }

    val deleteHuds: (Collection<Hud>) -> Unit = { huds ->
        val removed = huds.filter { it.canDelete() }
        if (removed.isNotEmpty()) {
            Snapshot.withMutableSnapshot {
                val removedSet = removed.toSet()
                selectedHuds = selectedHuds - removedSet
                removed.forEach { hud ->
                    if (hoveredHud === hud) hoveredHud = null
                    HudManager.removeHud(hud, delete = true)
                }
            }
            UiSounds.play(UiSoundEvent.CLICK)
        }
    }

    LaunchedEffect(HudManager.editorOpenRevision.intValue) {
        try {
            history.begin()
        } catch (e: Exception) {
            LOGGER.error("Failed to record HUD history", e)
        }
        val pending = HudManager.pendingSelection
        val pendingAdd = HudManager.pendingAdd
        HudManager.pendingSelection = null
        HudManager.pendingAdd = null
        tourDeferred = pending != null || pendingAdd != null
        if (tourDeferred && tourStep != null) endTour()
        if (pendingAdd != null) {
            snapshotFlow { HudEditorViewport.screenWidth }.first { it > 0 }
            val instance = placeHudCentered(pendingAdd, launcherBand())
            if (instance != null) {
                Snapshot.withMutableSnapshot {
                    selectedHuds = setOf(instance)
                    panelOpen = true
                    closeLibrary()
                }
            }
        } else if (pending != null) {
            if (pending in HudManager.activeInstances) {
                Snapshot.withMutableSnapshot {
                    selectedHuds = unitOf(pending, null)
                    panelOpen = true
                }
            }
        }
    }

    LaunchedEffect(HudManager.editorOpenRevision.intValue) {
        if (OneConfigConfig.hudEditorTourSeen || tourDeferred) return@LaunchedEffect
        snapshotFlow { HudEditorViewport.screenWidth }.first { it > 0 }
        while (true) {
            snapshotFlow {
                tourStep == null && !isDragging && !isResizing && !pointerDown && !panelOpen && tourMergePairExists
            }.first { it }
            if (!TextInputFocus.isTyping) break
            delay(250)
        }
        if (!OneConfigConfig.hudEditorTourSeen) startTour()
    }

    DisposableEffect(Unit) {
        onDispose {
            HudDesignSession.activeSelection = emptyList()
            HudDesignSession.activeGroup = null
            HudDesignSession.enteredGroup = null
            HudDesignSession.clearCommands()
            if (moveSource != null) {
                HudManager.setMergeExclusions(emptySet())
                for (hud in moveDragged) hud.onEditorDragEnd()
            }
        }
    }

    LaunchedEffect(selectedHuds) {
        if (widthRequest?.first !in selectedHuds) widthRequest = null
        if (selectedHuds != heldFor && heldFor.isNotEmpty()) {
            heldHuds = emptySet()
            heldFor = emptySet()
        }
    }

    LaunchedEffect(selectedHuds, primaryHud(), enteredGroup, tourBlocksEditor) {
        val primary = primaryHud()
        primary?.let { repairHudStaticSize(it) }
        HudDesignSession.activeSelection = if (tourBlocksEditor) emptyList() else selectedHuds.toList()
        HudDesignSession.activeGroup = if (tourBlocksEditor) null else soleGroup()
        HudDesignSession.enteredGroup = enteredGroup
    }

    val providers = remember(HudManager.revision, HudManager.instancesRevision.intValue) { libraryHudProviders() }
    val addablePresets = HudManager.instancesRevision.intValue.let { HudGroups.presets().filter(HudGroups::canAdd) }
    fun libraryHuds() = providers.filter { it.addableToLibrary }
    fun libraryModIds(huds: List<Hud> = libraryHuds()) =
        (addablePresets.mapNotNull { it.libraryConfigId } + huds.mapNotNull { it.configId }).distinct()
    fun instancesOf(hud: Hud): List<Hud> =
        if (isCompatHud(hud)) listOfNotNull(hud.takeIf { it in HudManager.activeInstances }) else HudManager.activeInstances.filter { it::class == hud::class }
    fun isOnScreen(hud: Hud): Boolean =
        if (isCompatHud(hud)) hud in HudManager.activeInstances else HudManager.hasHudOfType(hud::class.java)
    fun isPlaced(hud: Hud): Boolean = !hud.multipleInstancesAllowed() && isOnScreen(hud)

    fun markHistoryStep() {
        try {
            history.checkpoint()
        } catch (e: Exception) {
            LOGGER.error("Failed to record HUD history", e)
        }
    }

    fun mouseGestureActive() = isDragging || isResizing || marqueeActive || pendingPress != null

    fun endMoveSession() {
        val source = moveSource ?: return
        val dropped = moveDragged
        HudManager.setMergeExclusions(emptySet())
        Snapshot.withMutableSnapshot {
            moveSource = null
            moveStarts = emptyMap()
            moveGrabbed = null
            moveDragged = emptySet()
            if (source == MoveSource.Stick) dragSnapper.end()
        }
        for (hud in dropped) hud.onEditorDragEnd()
        if (source == MoveSource.Stick) UiSounds.play(UiSoundEvent.HUD_DRAG_END)
        markHistoryStep()
    }

    fun beginMoveSession(source: MoveSource, huds: Set<Hud>, grabbed: Hud, dragged: Set<Hud> = huds) {
        endMoveSession()
        markHistoryStep()
        if (source != MoveSource.Resize) HudManager.setMergeExclusions(huds)
        for (hud in dragged) hud.onEditorDragStart()
        if (source == MoveSource.Stick) {
            beginHudSnap(dragSnapper, huds, grabbed)
            stickTravel.fill(0f)
            UiSounds.play(UiSoundEvent.HUD_DRAG_START)
        }
        Snapshot.withMutableSnapshot {
            moveSource = source
            moveGrabbed = grabbed
            moveStarts = huds.associateWith { it.x to it.y }
            moveDragged = dragged
        }
    }

    fun applyMove(from: Map<Hud, Pair<Float, Float>>, dx: Float, dy: Float) {
        val (cdx, cdy) = clampMoveFrom(from, dx, dy)
        lastNudgeAt[0] = System.currentTimeMillis()
        Snapshot.withMutableSnapshot {
            applyHudTargets(HudGroups.roots(from.keys).mapNotNull { member ->
                val (x, y) = from[member] ?: return@mapNotNull null
                Triple(member, x + cdx, y + cdy)
            })
            moveTicks++
        }
    }

    LaunchedEffect(HudManager.editorOpenRevision.intValue) {
        HudDesignSession.clearCommands()
        for (command in HudDesignSession.commands) {
            if (tourStep?.interactive == false) continue
            try {
                endMoveSession()
                when (command) {
                    is StudioCommand.Select -> {
                        val huds = command.huds
                        if (huds.isNotEmpty() && huds.all { it in HudManager.activeInstances }) {
                            Snapshot.withMutableSnapshot { selectedHuds = huds.toSet() }
                        }
                    }

                    StudioCommand.OpenSettings -> {
                        if (primaryHud() != null) {
                            Snapshot.withMutableSnapshot {
                                panelOpen = true
                                activeCategory = StudioCategory.Settings
                            }
                        }
                    }

                    StudioCommand.Copy -> {
                        Snapshot.withMutableSnapshot { hudClipboard = selectedHuds.toList() }
                        UiSounds.play(UiSoundEvent.CLICK)
                    }

                    StudioCommand.Cut -> {
                        Snapshot.withMutableSnapshot { hudClipboard = selectedHuds.toList() }
                        deleteHuds(selectedHuds)
                    }

                    StudioCommand.Paste -> {
                        if (hudClipboard.isNotEmpty()) {
                            val s = Platform.screen().screenToMcScale()
                            val pasted = duplicateHudGroup(
                                hudClipboard,
                                Offset(lastPointerPos[0] * s, lastPointerPos[1] * s),
                            )
                            if (pasted.isNotEmpty()) {
                                Snapshot.withMutableSnapshot {
                                    selectedHuds = pasted.toSet()
                                    canvasMenu.close()
                                }
                            }
                            UiSounds.play(UiSoundEvent.CLICK)
                        }
                    }

                    StudioCommand.Delete -> deleteHuds(selectedHuds)

                    StudioCommand.SelectAll -> Snapshot.withMutableSnapshot {
                        selectedHuds = movableHuds(enteredGroup)
                    }

                    StudioCommand.Lock -> {
                        val targets = selectedHuds.toList()
                        if (targets.isNotEmpty()) {
                            val lock = targets.any { !it.locked }
                            Snapshot.withMutableSnapshot {
                                targets.forEach { it.locked = lock }
                            }
                            OneConfigConfig.INSTANCE.save()
                        }
                    }

                    StudioCommand.Shortcuts -> {
                        if (!isDragging && !isResizing && pendingPress == null) shortcutsOpen = !shortcutsOpen
                    }

                    StudioCommand.Search -> {
                        if (!isDragging && !isResizing && !marqueeActive && pendingPress == null) {
                            Snapshot.withMutableSnapshot {
                                if (selectedHuds.isNotEmpty()) {
                                    panelOpen = true
                                    searchFocusTarget = StudioSearch.Panel
                                } else if (libraryVisible) {
                                    searchFocusTarget = StudioSearch.Library
                                } else {
                                    islandSearchOpen = true
                                    islandSearchFocus = true
                                }
                            }
                        }
                    }

                    StudioCommand.Undo, StudioCommand.Redo, StudioCommand.UndoAll -> {
                        if (!isDragging && !isResizing && pendingPress == null) {
                            val revived = when (command) {
                                StudioCommand.Undo -> history.undo()
                                StudioCommand.UndoAll -> history.undoAll()
                                else -> history.redo()
                            }
                            if (revived != null) {
                                Snapshot.withMutableSnapshot {
                                    val live = HudManager.activeInstances
                                    selectedHuds = selectedHuds.filterTo(LinkedHashSet()) { it in live } + revived
                                    if (hoveredHud !in live) hoveredHud = null
                                    canvasMenu.close()
                                }
                                UiSounds.play(UiSoundEvent.CLICK)
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                LOGGER.error("Failed to handle $command in the HUD Design Studio", e)
            }
        }
    }

    LaunchedEffect(visible) {
        if (visible && HudManager.allHudsHiddenByKey) notifyAllHudsHidden()
    }

    LaunchedEffect(visible) {
        var polling = true
        while (true) {
            val open = visible && HudManager.isEditorOpen
            try {
                if (open) {
                    history.poll(busy = isDragging || isResizing || pointerDown || moveSource != null)
                } else if (polling) {
                    history.settle()
                }
            } catch (e: Exception) {
                LOGGER.error("Failed to record HUD history", e)
            }
            if (!visible) break
            polling = open
            delay(250)
        }
    }

    val modNames = remember(providers) { libraryModIds(providers).associateWith { modNameFor(it) ?: it } }
    val searchHits = rememberHudSearchResults(providers, searchText)
    HudManager.instancesRevision.intValue
    val allEntries = run {
        val singles = providers.groupBy { it.configId }
        val presets = addablePresets.groupBy { it.libraryConfigId }
        (singles.keys + presets.keys).map { modId ->
            modId to presets[modId].orEmpty().map(::presetEntry) + singles[modId].orEmpty().map { HudLibraryEntry.Single(it) }
        }
    }
    val filteredEntries = searchHits?.map { (modId, entries) -> modId to entries.filter { it is HudLibraryEntry.Single || it.addable } } ?: allEntries
    val groupedEntries = if (libraryFilter == LibraryFilter.OnScreen) {
        filteredEntries.map { (modId, entries) -> modId to entries.filter { it is HudLibraryEntry.Single && isOnScreen(it.hud) } }
    } else {
        filteredEntries
    }
    val librarySections = remember(groupedEntries, modNames) {
        groupedEntries.mapNotNull { (modId, entries) ->
            entries.takeIf { it.isNotEmpty() }
                ?.let { HudLibrarySection(modId, modId?.let { id -> modNames[id] } ?: translated("oneconfig.hud.library.other", "Other"), it) }
        }
    }
    val scrolledLibraryMod by remember(librarySections, librarySectionIndexes, libraryScrollState) {
        derivedStateOf {
            val info = libraryScrollState.layoutInfo
            if (!libraryScrollState.canScrollForward && !libraryScrollState.canScrollBackward) {
                librarySections.firstOrNull()?.modId
            } else {
                val activationLine =
                    info.viewportStartOffset + (info.viewportEndOffset - info.viewportStartOffset) * 0.55f
                val activeItem = info.visibleItemsInfo.lastOrNull { it.offset <= activationLine }?.index
                    ?: libraryScrollState.firstVisibleItemIndex
                librarySections.lastOrNull { section ->
                    val index = librarySectionIndexes[librarySectionKey(section.modId)]
                    index != null && index <= activeItem
                }?.modId ?: librarySections.firstOrNull()?.modId
            }
        }
    }
    val activeLibraryMod = libraryModIntent?.takeIf { intent -> librarySections.any { it.modId == intent } }
        ?: scrolledLibraryMod

    LaunchedEffect(libraryScrollState) {
        snapshotFlow { libraryScrollState.isScrollInProgress }
            .collect { scrolling ->
                if (scrolling && pendingLibraryScroll == null) {
                    libraryModIntent = null
                    libraryOtherIntent = false
                }
            }
    }

    val densityObj = LocalDensity.current
    val actionIconPx = with(densityObj) { 24.dp.toPx() }
    val panelTopInset = with(densityObj) { ISLAND_PANEL_TOP_INSET.toPx() }
    val densityFloat = densityObj.density
    val actionBarGapPx = with(densityObj) { 8.dp.toPx() }

    /**
     * What the group button on [hud]'s action bar does
     *
     * Hovering part of a selection of several HUDs or groups offers to group them, otherwise hovering a
     * group offers to ungroup it
     */
    fun groupActionFor(hud: Hud): GroupAction? {
        val unit = unitOf(hud, enteredGroup)
        if (unit.all { it in selectedHuds } && groupableCount(selectionUnits(selectedHuds, enteredGroup)) >= 2) return GroupAction.Group
        return if (unitGroupOf(hud, enteredGroup) != null) GroupAction.Ungroup else null
    }

    /** The box the action bar for hovering [hud] hangs off, which is its whole group's when it is grouped, and the bar */
    fun hoverBar(hud: Hud, mcToScreen: Float): Pair<HudBounds, HudActionBarLayout>? {
        val unit = unitOf(hud, enteredGroup)
        val bounds = boundsOf(unit) ?: return null
        val icons = actionBarIcons(unit, groupActionFor(hud))
        return bounds to hudActionBarLayout(bounds, icons, mcToScreen, actionIconPx, actionBarGapPx)
    }

    fun Modifier.chromeRegion(key: String) = onGloballyPositioned { coords ->
        val root = rootCoords[0]?.takeIf { it.isAttached } ?: return@onGloballyPositioned
        chromeRects[key] = root.localBoundingBoxOf(coords)
    }

    fun Modifier.chromeBlocker(key: String) = this
        .chromeRegion(key)
        .safePointerEvent(PointerEventType.Press, PointerEventPass.Final) { event ->
            event.changes.forEach { if (!it.isConsumed) it.consume() }
        }
        .safePointerEvent(PointerEventType.Move, PointerEventPass.Final) { event ->
            if (event.changes.any { it.pressed }) return@safePointerEvent
            event.changes.forEach { if (!it.isConsumed) it.consume() }
        }
        .safePointerEvent(PointerEventType.Release, PointerEventPass.Final) { event ->
            event.changes.forEach { if (!it.isConsumed) it.consume() }
        }

    fun launcherCovers(hud: Hud): Boolean {
        val b = hudBounds(hud) ?: return false
        val r = Rect(b.x, b.y, b.x + b.width, b.y + b.height).scaled(Platform.screen().mcToScreenScale())
        return launcherBounds.any { it != null && it.overlaps(r) }
    }

    fun grabThroughLauncher(origin: Offset): Boolean {
        if (anchorPickSources.isNotEmpty()) return false
        val stack = hudStackAt(origin.x, origin.y, enteredGroup)
        val hud = primaryHud()?.takeIf { it in stack && !unitLocked(it, enteredGroup) }
            ?: stack.lastOrNull { it in selectedHuds && !unitLocked(it, enteredGroup) }
            ?: stack.lastOrNull()
            ?: return false
        if (unitLocked(hud, enteredGroup?.takeIf { it in HudGroups.chainOf(hud) })) return false
        val s = Platform.screen().screenToMcScale()
        Snapshot.withMutableSnapshot {
            if (enteredGroup?.let { it !in HudGroups.chainOf(hud) } == true) enteredGroup = null
            val unit = unitOf(hud, enteredGroup)
            val selectionBefore = selectedHuds
            val wasSelected = unit.all { it in selectedHuds }
            if (!wasSelected) {
                UiSounds.play(UiSoundEvent.HUD_SELECT)
                selectedHuds = unit
            }
            closeLibrary()
            hoveredHud = hud
            if (!unitLocked(hud, enteredGroup)) {
                pressOnCanvas = true
                pendingPress = PendingPress(
                    hud = hud,
                    unit = unit,
                    origin = origin,
                    wasSelected = wasSelected,
                    narrowsSelection = false,
                    detachIntent = false,
                    selectionBefore = selectionBefore,
                    cyclesOnClick = false,
                )
                dragOffsetX = origin.x * s - hud.x
                dragOffsetY = origin.y * s - hud.y
            }
        }
        return true
    }

    val launcherEdgePx = with(densityObj) { 6.dp.toPx() }

    fun launcherCentre(pos: Offset = launcherPos): Offset {
        val w = rootSize.width.toFloat()
        val h = rootSize.height.toFloat()
        val e = launcherExtent
        val m = launcherEdgePx
        fun fit(v: Float, lo: Float, hi: Float) = if (lo > hi) (lo + hi) / 2f else v.coerceIn(lo, hi)
        return Offset(fit(pos.x * w, m - e.left, w - m - e.right), fit(pos.y * h, m - e.top, h - m - e.bottom))
    }

    fun updateLauncherExtent() {
        val buttons = launcherBounds[0] ?: return
        val mark = launcherBounds[1] ?: buttons
        val c = buttons.center
        val extent = Rect(
            minOf(buttons.left, mark.left) - c.x,
            minOf(buttons.top, mark.top) - c.y,
            maxOf(buttons.right, mark.right) - c.x,
            maxOf(buttons.bottom, mark.bottom) - c.y,
        )
        val old = launcherExtent
        if (abs(extent.left - old.left) > 0.5f || abs(extent.top - old.top) > 0.5f ||
            abs(extent.right - old.right) > 0.5f || abs(extent.bottom - old.bottom) > 0.5f
        ) {
            launcherExtent = extent
        }
    }

    fun startLauncherMove(press: Offset) {
        launcherMove[0] = press
        launcherMove[1] = launcherCentre()
    }

    fun moveLauncher(pointer: Offset) {
        val press = launcherMove[0] ?: return
        val start = launcherMove[1] ?: return
        if (rootSize.width <= 0 || rootSize.height <= 0) return
        if ((pointer - press).getDistance() > DRAG_SLOP_PX) lastMarkClick[0] = 0L
        val c = start + (pointer - press)
        launcherPos = Offset(c.x / rootSize.width, c.y / rootSize.height)
    }

    fun endLauncherMove() {
        if (launcherMove[0] == null) return
        launcherMove[0] = null
        launcherMove[1] = null
        if (rootSize.width <= 0 || rootSize.height <= 0) return
        val c = launcherCentre()
        launcherPos = Offset(c.x / rootSize.width, c.y / rootSize.height)
        OneConfigConfig.setHudLauncherPosition(launcherPos.x, launcherPos.y)
    }

    fun resetLauncher() {
        launcherMove[0] = null
        launcherMove[1] = null
        launcherPos = Offset(0.5f, 0.5f)
        OneConfigConfig.setHudLauncherPosition(0.5f, 0.5f)
        UiSounds.play(UiSoundEvent.CLICK)
    }

    fun inChrome(px: Float, py: Float): Boolean {
        val point = Offset(px, py)
        return chromeRects.values.any { it.contains(point) } || shortcutPillRect?.contains(point) == true
    }

    fun panelSpace(size: IntSize = panelBoxSize) = Offset(
        (rootSize.width - size.width).toFloat().coerceAtLeast(0f),
        (rootSize.height - size.height).toFloat().coerceAtLeast(0f),
    )

    fun panelPx(pos: Offset, size: IntSize = panelBoxSize): Offset {
        val space = panelSpace(size)
        return Offset(pos.x * space.x, pos.y.coerceIn(panelTopInset.coerceAtMost(space.y), space.y))
    }

    fun movePanel(delta: Offset) {
        panelUserMoved = true
        val space = panelSpace()
        panelPos = Offset(
            if (space.x > 0f) (panelPos.x + delta.x / space.x).coerceIn(0f, 1f) else panelPos.x,
            (panelPx(panelPos).y + delta.y).coerceIn(panelTopInset.coerceAtMost(space.y), space.y),
        )
    }

    /** Recomputes the marquee selection from [marqueeStart]..[marqueeCurrent] */
    fun updateMarqueeSelection() {
        val start = marqueeStart ?: return
        val cur = marqueeCurrent ?: return
        val s = Platform.screen().screenToMcScale()
        val left = minOf(start.x, cur.x) * s
        val top = minOf(start.y, cur.y) * s
        val right = maxOf(start.x, cur.x) * s
        val bottom = maxOf(start.y, cur.y) * s
        val intersecting = HudManager.activeInstances.filter { hud ->
            if (unitLocked(hud, enteredGroup)) return@filter false
            val b = hudBounds(hud) ?: return@filter false
            b.x < right && b.x + b.width > left && b.y < bottom && b.y + b.height > top
        }.flatMapTo(LinkedHashSet()) { unitOf(it, enteredGroup) }
        selectedHuds = if (marqueeAdditive) selectedHuds + intersecting else intersecting
    }

    val cursorTarget: Set<Hud>? = when {
        !controllerMode -> null
        selectedHuds.isNotEmpty() -> selectedHuds
        else -> HudManager.instancesRevision.intValue.let {
            (cursorHud?.takeIf { it in HudManager.activeInstances } ?: canvasUnits(enteredGroup).firstOrNull()?.last())
                ?.let { unitOf(it, enteredGroup) }
        }
    }

    fun noteControllerInput() {
        if (!pointerInUse) return
        Snapshot.withMutableSnapshot {
            pointerInUse = false
            hoveredHud = null
        }
    }

    fun moveSelectionWithStick(delta: Offset) {
        noteControllerInput()
        if (tourBlocksEditor || mouseGestureActive()) return
        if (primaryHud() == null) return
        if (moveSource != MoveSource.Stick) {
            val movable = selectionUnits(selectedHuds, enteredGroup)
                .filterNot { unit -> unit.all { it.locked } }
                .flatMapTo(LinkedHashSet()) { it }
            if (movable.isEmpty()) {
                notifyHudLocked()
                return
            }
            beginMoveSession(MoveSource.Stick, movable, selectedHuds.lastOrNull { it in movable } ?: movable.last())
        }
        val hit = moveGrabbed ?: return
        val starts = moveStarts
        val s = Platform.screen().screenToMcScale()
        val (travelX, travelY) = clampMoveFrom(
            starts,
            stickTravel[0] + delta.x * STICK_PAN_PX * s,
            stickTravel[1] + delta.y * STICK_PAN_PX * s,
        )
        stickTravel[0] = travelX
        stickTravel[1] = travelY
        beginHudSnap(dragSnapper, starts.keys, hit, starts, refresh = true)
        val (snappedX, snappedY) = dragSnapper.move(
            rawDx = travelX,
            rawDy = travelY,
            threshold = SNAP_DISTANCE_PX * s,
            snapping = !altHeld,
            gridEnabled = HudEditorViewport.gridEnabled,
        )
        applyMove(starts, snappedX, snappedY)
    }

    fun nudgeSelection(dx: Float, dy: Float) {
        val grabbed = primaryHud() ?: return
        if (moveSource != MoveSource.Nudge || moveStarts.keys != selectedHuds) {
            beginMoveSession(MoveSource.Nudge, selectedHuds, grabbed)
        }
        applyMove(moveStarts.keys.associateWith { it.x to it.y }, dx, dy)
    }

    fun heldSelection(): Set<Hud> = if (selectedHuds == heldFor) heldHuds else emptySet()

    fun cycleSelection(delta: Int) {
        noteControllerInput()
        if (tourBlocksEditor) return
        val units = canvasUnits(enteredGroup)
        if (units.isEmpty()) return
        val current = primaryHud() ?: cursorHud ?: cursorTarget?.firstOrNull()
        val at = if (current == null) -1 else units.indexOfFirst { current in it }
        val next = when {
            at >= 0 -> (at + delta).mod(units.size)
            delta > 0 -> 0
            else -> units.lastIndex
        }
        endMoveSession()
        val held = heldSelection()
        val selection = held - units[next] + units[next]
        UiSounds.play(UiSoundEvent.HUD_SELECT)
        Snapshot.withMutableSnapshot {
            heldHuds = held
            heldFor = selection
            selectedHuds = selection
            closeLibrary()
        }
    }

    fun currentHeld(): Boolean {
        val current = primaryHud() ?: return false
        return heldSelection().containsAll(unitOf(current, enteredGroup))
    }

    fun toggleHeld() {
        noteControllerInput()
        if (tourBlocksEditor) return
        val current = primaryHud() ?: cursorTarget?.lastOrNull() ?: return
        val unit = unitOf(current, enteredGroup)
        val held = heldSelection()
        val selection = if (held.containsAll(unit)) held - unit else selectedHuds - unit + unit
        endMoveSession()
        UiSounds.play(UiSoundEvent.HUD_SELECT)
        Snapshot.withMutableSnapshot {
            heldHuds = selection
            heldFor = selection
            selectedHuds = selection
            closeLibrary()
        }
    }

    fun triggerResize(): HudResize {
        val single = selectedHuds.singleOrNull()
        return when {
            single == null -> if (HudGroups.scalable(selectedHuds).isEmpty()) HudResize.None else HudResize.Both
            single.resizeAxes == HudResize.Width -> HudResize.Width
            single.resizeAxes == HudResize.None || (single is LegacyHud && !single.supportsScale) -> HudResize.None
            else -> HudResize.Both
        }
    }

    fun scaleSelection(steps: Int) {
        noteControllerInput()
        if (tourBlocksEditor || selectedHuds.isEmpty() || mouseGestureActive()) return
        val movable = draggableHuds(selectedHuds, enteredGroup)
        val resized = movable.toSet()
        if (moveSource != MoveSource.Resize || moveStarts.keys != resized) endMoveSession()
        if (movable.isEmpty()) {
            notifyHudLocked()
            return
        }
        val single = selectedHuds.singleOrNull()
        val axes = triggerResize()
        if (axes == HudResize.None) return
        fun holdResize(dragged: Set<Hud> = emptySet()) {
            if (moveSource != MoveSource.Resize) {
                beginMoveSession(MoveSource.Resize, resized, single ?: movable.last(), dragged)
                return
            }
            val added = dragged - moveDragged
            if (added.isEmpty()) return
            for (hud in added) hud.onEditorDragStart()
            Snapshot.withMutableSnapshot { moveDragged = moveDragged + added }
        }
        if (single != null && axes == HudResize.Width) {
            val width = single.scaledWidth
            if (width <= 0f) return
            val pending = widthRequest?.takeIf {
                it.first === single && abs(it.third - width) < WIDTH_MATCH_EPSILON &&
                    (it.second - width) * steps > 0f && abs(it.second - width) < HUD_WIDTH_STEP * 3
            }?.second
            val base = pending ?: width
            val next = (base + steps * HUD_WIDTH_STEP).coerceAtLeast(1f)
            if (next == base) return
            holdResize()
            Snapshot.withMutableSnapshot {
                single.applyEditorWidth(next)
                widthRequest = Triple(single, next, single.scaledWidth)
            }
        } else if (single != null) {
            val next = (((single.customScale / HUD_SCALE_STEP).roundToInt() + steps) * HUD_SCALE_STEP).coerceIn(0.25f, 4f)
            if (next == single.customScale) return
            holdResize()
            Snapshot.withMutableSnapshot { single.customScale = next }
        } else {
            if (HudGroups.scalable(movable).isEmpty()) return
            val current = HudGroups.scaleOf(movable)
            val next = (((current / HUD_SCALE_STEP).roundToInt() + steps) * HUD_SCALE_STEP).coerceIn(HudGroups.scaleRange(movable))
            if (next == current || current <= 0f) return
            val pivot = groupScalePivot(movable) ?: return
            val factor = next / current
            val repositioned = movable.filterTo(HashSet()) { hud ->
                abs((hud.x - pivot.x) * (factor - 1f)) > SCALE_MOVE_EPSILON || abs((hud.y - pivot.y) * (factor - 1f)) > SCALE_MOVE_EPSILON
            }
            holdResize(repositioned)
            HudGroups.setScale(movable, next)
        }
        lastNudgeAt[0] = System.currentTimeMillis()
        moveTicks++
    }

    fun pressCursor() {
        if (selectedHuds.isEmpty()) {
            val target = cursorTarget ?: return
            UiSounds.play(UiSoundEvent.HUD_SELECT)
            Snapshot.withMutableSnapshot {
                selectedHuds = target
                closeLibrary()
            }
            return
        }
        val group = soleGroup()
        val member = primaryHud()
        if (group != null && member != null) {
            UiSounds.play(UiSoundEvent.HUD_SELECT)
            Snapshot.withMutableSnapshot {
                enteredGroup = group
                selectedHuds = unitOf(member, group)
            }
            return
        }
        panelOpen = true
        panelFocusRequests++
    }

    fun anchorPickChoices(): List<Pair<Hud, HudAnchor>> {
        val sources = anchorPickSources
        val source = sources.firstOrNull() ?: return emptyList()
        val huds = if (anchorPickSelf == null) listOf(source) else anchorTargetsFor(sources)
        return huds.flatMap { hud -> ANCHOR_POINTS.filter { anchorPointOf(hud, it) != null }.map { hud to it } }
    }

    fun currentAnchorChoice(): Pair<Hud, HudAnchor>? {
        val hot = hoveredAnchor ?: return null
        return anchorPickChoices().firstOrNull { it.first === hot.first && it.second == hot.second }
    }

    fun initialAnchorChoice(): Pair<Hud, HudAnchor>? {
        val sources = anchorPickSources
        val source = sources.firstOrNull() ?: return null
        val self = anchorPickSelf ?: return source to source.effectiveSelfAnchorPoint
        val choices = anchorPickChoices()
        val parent = source.anchorParent
        if (parent != null && sources.all { it.anchorParent === parent }) {
            choices.firstOrNull { it.first === parent && it.second == source.anchorPoint }?.let { return it }
        }
        val from = anchorPointOf(source, self) ?: return choices.firstOrNull()
        return choices.minByOrNull { choice ->
            anchorPointOf(choice.first, choice.second)?.let { (it - from).getDistance() } ?: Float.MAX_VALUE
        }
    }

    fun moveAnchorChoice(dx: Int, dy: Int) {
        val current = currentAnchorChoice()
        if (current == null) {
            hoveredAnchor = initialAnchorChoice()
            return
        }
        val from = anchorPointOf(current.first, current.second) ?: return
        var best: Pair<Hud, HudAnchor>? = null
        var bestScore = Float.MAX_VALUE
        for (choice in anchorPickChoices()) {
            if (choice.first !== current.first) continue
            val p = anchorPointOf(choice.first, choice.second) ?: continue
            val along = (p.x - from.x) * dx + (p.y - from.y) * dy
            if (along < 0.5f) continue
            val score = along + abs((p.x - from.x) * dy - (p.y - from.y) * dx) * 2f
            if (score < bestScore) {
                bestScore = score
                best = choice
            }
        }
        if (best != null) hoveredAnchor = best
    }

    fun cycleAnchorTarget(delta: Int) {
        noteControllerInput()
        if (anchorPickSelf == null) return
        val targets = anchorTargetsFor(anchorPickSources)
            .mapNotNull { hud -> hudBounds(hud)?.let { hud to it } }
            .sortedWith(compareBy({ (it.second.y / READING_ROW_PX).roundToInt() }, { it.second.x }))
            .map { it.first }
        if (targets.isEmpty()) return
        val current = currentAnchorChoice()
        val at = if (current == null) -1 else targets.indexOfFirst { it === current.first }
        val next = when {
            at >= 0 -> (at + delta).mod(targets.size)
            delta > 0 -> 0
            else -> targets.lastIndex
        }
        val point = current?.second ?: initialAnchorChoice()?.second ?: HudAnchor.Center
        hoveredAnchor = targets[next] to point
    }

    fun finishAnchorPick(picked: Pair<Hud, HudAnchor>?, remove: Boolean) {
        val self = anchorPickSelf
        when {
            remove -> anchorPickSources.forEach { it.clearAnchor() }
            picked != null -> anchorPickSources.forEach { it.anchorTo(picked.first, picked.second, self ?: HudAnchor.Auto) }
        }
        anchorPickSources = emptyList()
        anchorPickSelf = null
        hoveredAnchor = null
    }

    fun confirmAnchorChoice() {
        val choice = currentAnchorChoice()
        if (choice == null) {
            hoveredAnchor = initialAnchorChoice()
            return
        }
        Snapshot.withMutableSnapshot {
            if (anchorPickSelf == null) {
                anchorPickSelf = choice.second
                hoveredAnchor = initialAnchorChoice()
            } else {
                finishAnchorPick(choice, remove = false)
            }
        }
        UiSounds.play(UiSoundEvent.CLICK)
    }

    fun removeAnchorFromPick() {
        noteControllerInput()
        if (anchorPickSources.isEmpty()) return
        Snapshot.withMutableSnapshot { finishAnchorPick(null, remove = true) }
        UiSounds.play(UiSoundEvent.CLICK)
    }

    fun canvasMenuEntries(hit: Hud?, pasteAt: Offset, fromController: Boolean = false): List<MenuEntry> {
        val canUndo = history.canUndo
        val canRedo = history.canRedo
        val onSelectAll = {
            Snapshot.withMutableSnapshot {
                selectedHuds = movableHuds(enteredGroup)
            }
            UiSounds.play(UiSoundEvent.CLICK)
        }
        val onTour = { startTour() }
        val onShortcuts = { shortcutsOpen = true }
        return if (hit != null) {
            val targets = if (hit in selectedHuds) selectedHuds.toList() else listOf(hit)
            val targetSet = targets.toSet()
            val menuGroups = selectedGroupsIn(targetSet, enteredGroup)
            val menuUnits = selectionUnits(targetSet, enteredGroup)
            val menuLoose = targets.filter { hud -> menuGroups.none { hud in it } }
            val menuInGroup = menuGroups.any { it.parent != null } || menuLoose.any { it.group != null }
            val menuGroupable = menuLoose.filter(HudGroups::groupable)
            val addToTargets = HudGroups.all().filter { target ->
                menuGroups.none { it == target || target in it } &&
                    !(menuGroupable.all { it.groupPath == target.path } && menuGroups.all { it.parent == target })
            }.take(8)
            hudCanvasMenuEntries(
                hud = hit,
                targets = targets,
                onSettings = { settingsHud ->
                    Snapshot.withMutableSnapshot {
                        selectedHuds = if (menuUnits.size > 1) targetSet else unitOf(settingsHud, enteredGroup)
                        panelOpen = true
                    }
                    if (Controllers.isActive) panelFocusRequests++
                },
                units = menuUnits,
                onGroup = if (groupableCount(menuUnits) >= 2) {
                    { Snapshot.withMutableSnapshot { if (HudGroups.group(menuLoose, menuGroups) != null) UiSounds.play(UiSoundEvent.CLICK) } }
                } else null,
                onUngroup = if (menuGroups.isNotEmpty()) {
                    { Snapshot.withMutableSnapshot { ungroup(menuGroups) } }
                } else null,
                onRemoveFromGroup = if (menuInGroup) {
                    {
                        Snapshot.withMutableSnapshot {
                            menuLoose.forEach(HudGroups::removeFromGroup)
                            menuGroups.forEach(HudGroups::removeFromGroup)
                            if (enteredGroup?.let { entered -> targets.none { it in entered } } == true) enteredGroup = null
                        }
                        UiSounds.play(UiSoundEvent.CLICK)
                    }
                } else null,
                addToGroups = addToTargets.map { target ->
                    val add: () -> Unit = {
                        val added = Snapshot.withMutableSnapshot { HudGroups.addTo(target, menuLoose, menuGroups) }
                        if (added) UiSounds.play(UiSoundEvent.CLICK)
                    }
                    hudGroupLabel(target) to add
                },
                onCopy = { _ ->
                    Snapshot.withMutableSnapshot { hudClipboard = targets }
                    UiSounds.play(UiSoundEvent.CLICK)
                },
                onCut = { _ ->
                    Snapshot.withMutableSnapshot { hudClipboard = targets }
                    deleteHuds(targets)
                },
                onPaste = { _ ->
                    val pasted = duplicateHudGroup(hudClipboard, pasteAt)
                    if (pasted.isNotEmpty()) {
                        Snapshot.withMutableSnapshot { selectedHuds = pasted.toSet() }
                    }
                    UiSounds.play(UiSoundEvent.CLICK)
                },
                pasteEnabled = hudClipboard.any(::canDuplicateHud),
                onDuplicate = { _ ->
                    val pasted = duplicateHudGroup(targets)
                    if (pasted.isNotEmpty()) {
                        Snapshot.withMutableSnapshot { selectedHuds = pasted.toSet() }
                    }
                    UiSounds.play(UiSoundEvent.CLICK)
                },
                duplicateEnabled = targets.any(::canDuplicateHud),
                onAnchor = { _ ->
                    Snapshot.withMutableSnapshot {
                        anchorPickSources = targets
                        // one HUD chooses which of its own points is pinned while a multi-selection has no
                        // single box to pick on so each keeps its growth anchor
                        anchorPickSelf = if (targets.size == 1) null else HudAnchor.Auto
                        hoveredAnchor = if (Controllers.isActive) initialAnchorChoice() else null
                        hoveredHud = null
                        closeLibrary()
                    }
                },
                anchorEnabled = targets.isNotEmpty() && anchorTargetsFor(targets).isNotEmpty(),
                onDelete = { _ -> deleteHuds(targets) },
                onUndo = { HudDesignSession.handleUndo(true) },
                undoEnabled = canUndo,
                onRedo = { HudDesignSession.handleRedo(true) },
                redoEnabled = canRedo,
                onUndoAll = { HudDesignSession.handleUndoAll(true) },
            ) + if (fromController) hudCanvasControllerMenuEntries(onSelectAll, onTour, onShortcuts) else emptyList()
        } else {
            hudCanvasPasteMenuEntries(
                pasteEnabled = hudClipboard.any(::canDuplicateHud),
                onPaste = {
                    val pasted = duplicateHudGroup(hudClipboard, pasteAt)
                    if (pasted.isNotEmpty()) {
                        Snapshot.withMutableSnapshot { selectedHuds = pasted.toSet() }
                    }
                    UiSounds.play(UiSoundEvent.CLICK)
                },
                onSelectAll = onSelectAll,
                onUndo = { HudDesignSession.handleUndo(true) },
                undoEnabled = canUndo,
                onRedo = { HudDesignSession.handleRedo(true) },
                redoEnabled = canRedo,
                onUndoAll = { HudDesignSession.handleUndoAll(true) },
                onTour = onTour,
                onShortcuts = onShortcuts,
            )
        }
    }

    fun openCanvasMenuFromController() {
        if (tourBlocksEditor) return
        val root = rootCoords[0]?.takeIf { it.isAttached } ?: return
        endMoveSession()
        val target = cursorTarget
        if (selectedHuds.isEmpty() && target != null) {
            UiSounds.play(UiSoundEvent.HUD_SELECT)
            Snapshot.withMutableSnapshot {
                selectedHuds = target
                closeLibrary()
            }
        }
        val mcToScreen = Platform.screen().mcToScreenScale()
        val box = target?.let(::boundsOf)
        val center = box?.let { Offset((it.x + it.width / 2f) * mcToScreen, (it.y + it.height / 2f) * mcToScreen) }
            ?: Offset(rootSize.width / 2f, rootSize.height / 2f)
        val toMc = Platform.screen().screenToMcScale()
        canvasMenu.open(root.localToWindow(center), canvasMenuEntries(primaryHud(), center * toMc, fromController = true))
        menuFromController = true
    }

    val pointerModifier = Modifier
        .safePointerEvent(PointerEventType.Press) { event ->
            pressOnCanvas = false
            endMoveSession()
            if (event.changes.any { it.isConsumed }) return@safePointerEvent
            val pos = event.changes.firstOrNull()?.position ?: return@safePointerEvent
            if (inChrome(pos.x, pos.y)) return@safePointerEvent
            pressOnCanvas = true
            // while picking an anchor a left click takes the point under the cursor or cancels and a
            // right click drops the anchor
            if (anchorPickSources.isNotEmpty()) {
                val sources = anchorPickSources
                val secondary = event.buttons.isSecondaryPressed
                val mcToScreen = Platform.screen().mcToScreenScale()
                event.changes.forEach { it.consume() }
                // first click picks the point on the HUD being anchored and second the point it hangs off
                val self = anchorPickSelf
                if (!secondary && self == null) {
                    val pickedSelf = hitTestSelfAnchorPoint(sources[0], pos.x, pos.y, mcToScreen)
                    Snapshot.withMutableSnapshot {
                        if (pickedSelf != null) {
                            anchorPickSelf = pickedSelf
                        } else {
                            anchorPickSources = emptyList()
                        }
                        hoveredAnchor = null
                        pressWasSecondary = true
                    }
                    if (pickedSelf != null) UiSounds.play(UiSoundEvent.CLICK)
                    return@safePointerEvent
                }
                val picked = if (secondary) null else hitTestAnchorPoint(sources, pos.x, pos.y, mcToScreen)
                Snapshot.withMutableSnapshot {
                    finishAnchorPick(picked, remove = secondary)
                    // swallows the release that follows so it cannot fall through to selection
                    pressWasSecondary = true
                }
                if (secondary || picked != null) UiSounds.play(UiSoundEvent.CLICK)
                return@safePointerEvent
            }
            if (event.buttons.isSecondaryPressed) {
                val hit = primaryHud()?.takeIf { hitTestHud(it, pos.x, pos.y) }
                    ?: topHudAt(pos.x, pos.y, enteredGroup)
                event.changes.forEach { it.consume() }
                Snapshot.withMutableSnapshot {
                    pressWasSecondary = true
                    if (hit != null) {
                        if (enteredGroup?.let { it !in HudGroups.chainOf(hit) } == true) enteredGroup = null
                        if (hit !in selectedHuds) {
                            UiSounds.play(UiSoundEvent.HUD_SELECT)
                            selectedHuds = unitOf(hit, enteredGroup)
                        }
                        closeLibrary()
                    }
                }
                val root = rootCoords[0]?.takeIf { it.isAttached } ?: return@safePointerEvent
                val toMc = Platform.screen().screenToMcScale()
                val pasteAt = Offset(pos.x * toMc, pos.y * toMc)
                val entries = canvasMenuEntries(hit, pasteAt)
                canvasMenu.open(root.localToWindow(pos), entries)
                return@safePointerEvent
            }
            pressWasSecondary = false
            pendingPress = null
            val mcToScreen = Platform.screen().mcToScreenScale()
            val group = soleGroup()
            val groupHuds = group?.huds.orEmpty()
            val groupBounds = if (group != null) boundsOf(groupHuds) else null
            val groupHandle = groupBounds?.let { hitTestResizeHandle(it, pos.x, pos.y, mcToScreen) }
            if (groupBounds != null && groupHandle != null) {
                event.changes.forEach { it.consume() }
                if (groupHuds.all { it.locked }) {
                    notifyHudLocked()
                    return@safePointerEvent
                }
                UiSounds.play(UiSoundEvent.HUD_RESIZE_START)
                val pivotX = if (groupHandle.isLeft) groupBounds.x + groupBounds.width else groupBounds.x
                val pivotY = if (groupHandle.isTop) groupBounds.y + groupBounds.height else groupBounds.y
                Snapshot.withMutableSnapshot {
                    groupScaling = HudGroups.scaling(groupHuds, pivotX, pivotY)
                    isResizing = true
                    resizedHud = null
                    resizeCorner = groupHandle
                    resizeStartBounds = groupBounds
                    closeLibrary()
                    canvasMenu.close()
                }
                return@safePointerEvent
            }
            val singleSelection = selectedHuds.size == 1 && group == null
            val selected = if (singleSelection) primaryHud() else null
            if (selected != null && !selected.locked) {
                val handle = hitTestResizeHandle(selected, pos.x, pos.y, mcToScreen)
                val bounds = hudBounds(selected)
                if (handle != null && bounds != null) {
                    event.changes.forEach { it.consume() }
                    UiSounds.play(UiSoundEvent.HUD_RESIZE_START)
                    Snapshot.withMutableSnapshot {
                        selected.pinCorner(
                            when (handle) {
                                ResizeCorner.TopLeft -> HudAnchor.BottomRight
                                ResizeCorner.TopRight -> HudAnchor.BottomLeft
                                ResizeCorner.BottomLeft -> HudAnchor.TopRight
                                ResizeCorner.BottomRight -> HudAnchor.TopLeft
                            }
                        )
                        isResizing = true
                        resizedHud = selected
                        resizeCorner = handle
                        resizeStartBounds = bounds
                        resizeStartScale = selected.customScale
                        hoveredHud = selected
                        closeLibrary()
                        canvasMenu.close()
                    }
                    return@safePointerEvent
                }
            }
            // clicks inside the bar belong to its buttons so never select or drag the HUD behind it
            if (hoveredHud?.let { hoverBar(it, mcToScreen)?.second?.contains(pos.x, pos.y) } == true) {
                canvasMenu.close()
                return@safePointerEvent
            }
            val s = Platform.screen().screenToMcScale()
            val actionPressed = KeybindUtils.isActionModifierPressed(event.keyboardModifiers)
            val shift = event.keyboardModifiers.isShiftPressed
            val held = if (actionPressed || shift) null else {
                val stack = hudStackAt(pos.x, pos.y, enteredGroup)
                primaryHud()?.takeIf { it in stack && !unitLocked(it, enteredGroup) }
                    ?: stack.lastOrNull { it in selectedHuds && !unitLocked(it, enteredGroup) }
            }
            var hit = held ?: pickHudAt(pos.x, pos.y, primaryHud(), enteredGroup)
            if (hit == null && !actionPressed && !shift || hit != null && enteredGroup?.let { it !in HudGroups.chainOf(hit) } == true) {
                enteredGroup = null
            }
            val now = System.currentTimeMillis()
            val lastHud = lastClickHud
            val sameTarget = hit != null && lastHud != null && (lastHud === hit ||
                unitGroupOf(hit, enteredGroup)?.let { it == unitGroupOf(lastHud, enteredGroup) } == true)
            val doubleClick = sameTarget && !actionPressed && !shift && now - lastClickTime[0] <= DOUBLE_CLICK_MS
            val stepInto = if (doubleClick) unitGroupOf(hit, enteredGroup) else null
            if (stepInto != null) {
                enteredGroup = stepInto
                val members = orderedInstances().filter { it in stepInto && hitTestHud(it, pos.x, pos.y) }
                hit = members.lastOrNull { !unitLocked(it, stepInto) } ?: members.lastOrNull() ?: hit
            }
            lastClickHud = if (doubleClick) null else hit
            lastClickTime[0] = now
            if (hit != null && unitLocked(hit, enteredGroup)) {
                event.changes.forEach { it.consume() }
                if (hit !in selectedHuds) UiSounds.play(UiSoundEvent.HUD_SELECT)
                Snapshot.withMutableSnapshot {
                    val unit = unitOf(hit, enteredGroup)
                    selectedHuds = if (actionPressed) selectedHuds + unit else unit
                    closeLibrary()
                    lockedPressHud = hit
                    lockedPressOrigin = pos
                }
                return@safePointerEvent
            }
            if (hit != null) event.changes.forEach { it.consume() }
            Snapshot.withMutableSnapshot {
                if (hit != null) {
                    val unit = unitOf(hit, enteredGroup)
                    val selectionBefore = selectedHuds
                    val wasSelected = stepInto == null && unit.all { it in selectedHuds }
                    val newSelection = when {
                        actionPressed -> if (wasSelected) selectedHuds - unit else selectedHuds + unit
                        shift -> if (wasSelected) selectedHuds else selectedHuds + unit
                        else -> if (wasSelected) selectedHuds else unit
                    }
                    selectedHuds = newSelection
                    closeLibrary()
                    pendingPress = PendingPress(
                        hud = hit,
                        unit = unit,
                        origin = pos,
                        wasSelected = wasSelected,
                        narrowsSelection = wasSelected && !actionPressed && !shift && newSelection.size > unit.size,
                        detachIntent = actionPressed && hit.bgFused && !hit.locked,
                        selectionBefore = selectionBefore,
                        cyclesOnClick = held != null && stepInto == null && !actionPressed && !shift,
                    )
                    dragOffsetX = pos.x * s - hit.x
                    dragOffsetY = pos.y * s - hit.y
                    hoveredHud = hit
                } else {
                    selectedHuds = if (actionPressed || shift) selectedHuds else emptySet()
                    marqueeStart = pos
                    marqueeCurrent = pos
                    marqueeActive = true
                    marqueeAdditive = actionPressed || shift
                    canvasMenu.close()
                }
            }
        }
        .safePointerEvent(PointerEventType.Move) { event ->
            val pos = event.changes.firstOrNull()?.position ?: return@safePointerEvent
            lastPointerPos[0] = pos.x
            lastPointerPos[1] = pos.y
            val alt = event.keyboardModifiers.isAltPressed
            if (alt != altHeld) altHeld = alt
            if (anchorPickSources.isNotEmpty()) {
                if (Controllers.isActive && (Controllers.isDispatching || pos.x < 0f || pos.y < 0f || pos.x > size.width || pos.y > size.height)) {
                    return@safePointerEvent
                }
                val mcToScreen = Platform.screen().mcToScreenScale()
                val source = anchorPickSources[0]
                val hit = if (anchorPickSelf == null) {
                    hitTestSelfAnchorPoint(source, pos.x, pos.y, mcToScreen)?.let { source to it }
                } else {
                    hitTestAnchorPoint(anchorPickSources, pos.x, pos.y, mcToScreen)
                }
                if (hit != hoveredAnchor) hoveredAnchor = hit
                return@safePointerEvent
            }
            val press = pendingPress
            if (press != null) {
                if (event.changes.none { it.pressed }) {
                    pendingPress = null
                } else {
                    if ((pos - press.origin).getDistance() <= DRAG_SLOP_PX) return@safePointerEvent
                    if (press.detachIntent && press.hud !in selectedHuds) selectedHuds = press.selectionBefore + press.unit
                    if (press.hud !in selectedHuds || press.unit.all { it.locked }) return@safePointerEvent
                    UiSounds.play(UiSoundEvent.HUD_DRAG_START)
                    val movable = selectionUnits(selectedHuds, enteredGroup)
                        .filterNot { unit -> unit.all { it.locked } }
                        .flatMapTo(LinkedHashSet()) { it }
                    // grabbing an unselected HUD drags the whole fused shape while grabbing an already selected
                    // one pulls it back out of that shape
                    val detach = press.wasSelected || press.detachIntent

                    val dragSet = if (detach) {
                        movable
                    } else {
                        movable + HudManager.mergeGroupOf(press.hud).filter { !it.locked }
                    }
                    endMoveSession()
                    HudManager.setMergeExclusions(if (detach) dragSet else emptySet())
                    for (hud in dragSet) hud.onEditorDragStart()
                    beginHudSnap(dragSnapper, dragSet, press.hud)
                    Snapshot.withMutableSnapshot {
                        pendingPress = null
                        dragTookWholeMerge = !detach && dragSet.size > movable.size
                        isDragging = true
                        draggedHud = press.hud
                        draggedGroup = dragSet
                        dragStarts = dragSet.associateWith { it.x to it.y }
                    }
                }
            }
            if (isResizing) {
                if (event.changes.none { it.pressed }) {
                    Snapshot.withMutableSnapshot {
                        resizedHud?.unpinCorner()
                        isResizing = false
                        resizedHud = null
                        groupScaling = null
                        resizeCorner = null
                        resizeStartBounds = null
                    }
                    return@safePointerEvent
                }
                val corner = resizeCorner ?: return@safePointerEvent
                val bounds = resizeStartBounds ?: return@safePointerEvent
                val s = Platform.screen().screenToMcScale()
                val scaling = groupScaling
                if (scaling != null) {
                    val factor = cornerScaleFactor(corner, bounds, pos.x * s, pos.y * s)
                    Snapshot.withMutableSnapshot { scaling.apply(factor) }
                    return@safePointerEvent
                }
                val hit = resizedHud ?: return@safePointerEvent
                Snapshot.withMutableSnapshot {
                    resizeHud(
                        hud = hit,
                        corner = corner,
                        startBounds = bounds,
                        startScale = resizeStartScale,
                        mouseX = pos.x * s,
                        mouseY = pos.y * s,
                        freeResize = event.keyboardModifiers.isShiftPressed,
                    )
                }
            } else if (isDragging) {
                if (event.changes.none { it.pressed }) {
                    val dropped = draggedGroup
                    HudManager.setMergeExclusions(emptySet())
                    Snapshot.withMutableSnapshot {
                        settleSnapEdges(dragSnapper, dragStarts.filterKeys { it in draggedGroup })
                        isDragging = false
                        draggedHud = null
                        draggedGroup = emptySet()
                        dragStarts = emptyMap()
                        dragTookWholeMerge = false
                        dragSnapper.end()
                    }
                    for (hud in dropped) hud.onEditorDragEnd()
                    return@safePointerEvent
                }
                val s = Platform.screen().screenToMcScale()
                val hit = draggedHud ?: return@safePointerEvent
                val starts = dragStarts
                val start = starts[hit] ?: return@safePointerEvent
                beginHudSnap(dragSnapper, draggedGroup, hit, starts, refresh = true)
                val (dx, dy) = dragSnapper.move(
                    rawDx = pos.x * s - dragOffsetX - start.first,
                    rawDy = pos.y * s - dragOffsetY - start.second,
                    threshold = SNAP_DISTANCE_PX * s,
                    snapping = !event.keyboardModifiers.isAltPressed,
                    gridEnabled = HudEditorViewport.gridEnabled,
                )
                Snapshot.withMutableSnapshot {
                    dragTick++
                    applyHudTargets(HudGroups.roots(draggedGroup).mapNotNull { member ->
                        val ms = starts[member] ?: return@mapNotNull null
                        Triple(member, ms.first + dx, ms.second + dy)
                    })
                }
            } else if (marqueeActive) {
                if (event.changes.none { it.pressed }) {
                    Snapshot.withMutableSnapshot {
                        marqueeActive = false
                        marqueeStart = null
                        marqueeCurrent = null
                    }
                    return@safePointerEvent
                }
                Snapshot.withMutableSnapshot {
                    marqueeCurrent = pos
                    updateMarqueeSelection()
                }
            } else {
                if (lockedPressHud != null) {
                    if (event.changes.none { it.pressed }) {
                        lockedPressHud = null
                    } else if ((pos - lockedPressOrigin).getDistance() > DRAG_SLOP_PX) {
                        // no toast because the canvas hint already says the same thing under the pointer
                        lockedPressHud = null
                    }
                }
                if (Controllers.isActive) {
                    if (Controllers.isDispatching || pos.x < 0f || pos.y < 0f || pos.x > size.width || pos.y > size.height) {
                        return@safePointerEvent
                    }
                    pointerInUse = true
                }
                if (!pressOnCanvas && event.changes.any { it.pressed }) return@safePointerEvent
                if (inChrome(pos.x, pos.y)) {
                    hoveredHud = null
                    return@safePointerEvent
                }
                val hit = topHudAt(pos.x, pos.y, enteredGroup)
                val mcToScreen = Platform.screen().mcToScreenScale()
                val hovered = hoveredHud
                // over the bar or on the way to it the hover must stick even over another HUD or the
                // icons swap out from under the cursor
                val hoveredBar = hovered?.let { hoverBar(it, mcToScreen) }
                val overActionBar = hoveredBar?.let { (bounds, bar) ->
                    hitTestHudActionBarZone(bounds, bar, pos.x, pos.y, mcToScreen)
                } == true
                val inExpandedZone = hoveredBar?.let { (bounds, bar) ->
                    hitTestHudWithActionBar(bounds, bar, pos.x, pos.y, mcToScreen)
                } == true
                val next = when {
                    overActionBar -> hovered
                    hit != null && hovered != null && hit !== hovered &&
                        unitGroupOf(hit, enteredGroup)?.let { it == unitGroupOf(hovered, enteredGroup) } == true -> hovered
                    hit != null -> hit
                    inExpandedZone -> hovered
                    else -> null
                }
                if (next !== hoveredHud) hoveredHud = next
            }
        }
        .safePointerEvent(PointerEventType.Release) { event ->
            lockedPressHud = null
            if (marqueeActive) {
                Snapshot.withMutableSnapshot {
                    marqueeActive = false
                    marqueeStart = null
                    marqueeCurrent = null
                }
                return@safePointerEvent
            }
            val wasResizing = isResizing
            val wasResizedHud = resizedHud
            Snapshot.withMutableSnapshot {
                wasResizedHud?.unpinCorner()
                isResizing = false
                resizedHud = null
                groupScaling = null
                resizeCorner = null
                resizeStartBounds = null
            }
            if (wasResizing) {
                UiSounds.play(UiSoundEvent.HUD_RESIZE_END)
                Snapshot.withMutableSnapshot {
                    if (wasResizedHud != null) selectedHuds = unitOf(wasResizedHud, enteredGroup)
                    closeLibrary()
                }
                return@safePointerEvent
            }
            val click = pendingPress
            if (click != null) {
                val narrowsSelection = click.narrowsSelection && click.hud in selectedHuds
                val next = if (click.cyclesOnClick && !narrowsSelection) {
                    pickHudAt(click.origin.x, click.origin.y, click.hud, enteredGroup)?.takeIf { it !== click.hud }
                } else {
                    null
                }
                if (!click.wasSelected || narrowsSelection || next != null) UiSounds.play(UiSoundEvent.HUD_SELECT)
                Snapshot.withMutableSnapshot {
                    pendingPress = null
                    if (narrowsSelection) selectedHuds = click.unit
                    if (next != null) {
                        if (enteredGroup?.let { it !in HudGroups.chainOf(next) } == true) enteredGroup = null
                        selectedHuds = unitOf(next, enteredGroup)
                        hoveredHud = next
                        lastClickHud = next
                    }
                }
                return@safePointerEvent
            }
            val wasDragging = isDragging
            val wasDraggedHud = draggedHud
            val wasDraggedGroup = draggedGroup
            val wasCluster = dragTookWholeMerge
            HudManager.setMergeExclusions(emptySet())
            Snapshot.withMutableSnapshot {
                if (wasDragging) settleSnapEdges(dragSnapper, dragStarts.filterKeys { it in wasDraggedGroup })
                isDragging = false
                draggedHud = null
                draggedGroup = emptySet()
                dragStarts = emptyMap()
                dragTookWholeMerge = false
                dragSnapper.end()
            }
            if (wasDragging) for (hud in wasDraggedGroup) hud.onEditorDragEnd()
            if (!wasDragging || wasDraggedHud == null) {
                // skip releases of presses that were already handled
                if (event.changes.any { it.isConsumed } || pressWasSecondary || !pressOnCanvas) return@safePointerEvent
                val pos = event.changes.firstOrNull()?.position ?: return@safePointerEvent
                if (inChrome(pos.x, pos.y)) return@safePointerEvent
                val mcToScreen = Platform.screen().mcToScreenScale()
                if (hoveredHud?.let { hoverBar(it, mcToScreen)?.second?.contains(pos.x, pos.y) } == true) {
                    return@safePointerEvent
                }
                val hit = pickHudAt(pos.x, pos.y, primaryHud(), enteredGroup)
                if (hit != null) {
                    if (hit !in selectedHuds) UiSounds.play(UiSoundEvent.HUD_SELECT)
                    Snapshot.withMutableSnapshot {
                        selectedHuds = unitOf(hit, enteredGroup)
                        closeLibrary()
                    }
                }
            } else {
                UiSounds.play(UiSoundEvent.HUD_DRAG_END)
                Snapshot.withMutableSnapshot {
                    // a shape dragged as a whole leaves only the grabbed HUD selected so grabbing it again
                    // pulls that one out instead of moving the shape a second time
                    if (wasCluster) selectedHuds = unitOf(wasDraggedHud, enteredGroup)
                    else if (wasDraggedGroup.isNotEmpty()) selectedHuds = wasDraggedGroup
                    closeLibrary()
                }
            }
        }

    LaunchedEffect(selectedHuds, primaryHud()) {
        primaryHud()?.let { cursorHud = it }
        endMoveSession()
        if (selectedHuds.isNotEmpty()) focusCanvas()
    }

    LaunchedEffect(visible) {
        if (!visible || TextInputFocus.isTyping) return@LaunchedEffect
        focusCanvas()
    }

    LaunchedEffect(controllerMode) {
        if (controllerMode) {
            Snapshot.withMutableSnapshot {
                hoveredHud = null
                pointerInUse = false
            }
        } else {
            endMoveSession()
        }
        if (!visible || TextInputFocus.isTyping) return@LaunchedEffect
        withFrameNanos { }
        if (!rootHasFocus || rootSelfFocused) focusCanvas()
    }

    LaunchedEffect(moveTicks) {
        val source = moveSource ?: return@LaunchedEffect
        delay(if (source == MoveSource.Stick) STICK_SETTLE_MS else NUDGE_BURST_MS)
        endMoveSession()
    }

    LaunchedEffect(cursorFocused) {
        if (!cursorFocused) endMoveSession()
    }

    LaunchedEffect(panelFocusRequests) {
        if (panelFocusRequests == 0) return@LaunchedEffect
        snapshotFlow { panelOpen && primaryHud() != null }.first { it }
        withFrameNanos { }
        withFrameNanos { }
        runCatching { panelFocusRequester.requestFocus(FocusDirection.Next) }
    }

    LaunchedEffect(barFocusRequests) {
        if (barFocusRequests == 0) return@LaunchedEffect
        withFrameNanos { }
        runCatching { barFocusRequester.requestFocus(FocusDirection.Next) }
    }

    LaunchedEffect(canvasFocusRequests) {
        if (canvasFocusRequests == 0) return@LaunchedEffect
        withFrameNanos { }
        focusCanvas()
    }

    LaunchedEffect(menuFromController) {
        if (!menuFromController) return@LaunchedEffect
        snapshotFlow { canvasMenu.isOpen }.first { !it }
        menuFromController = false
        withFrameNanos { }
        if (Controllers.isActive && !rootHasFocus) focusCanvas()
    }

    val chromeAlpha by Motion.animateFloatAsState(
        if (isDragging) (OneConfigConfig.hudDragUiOpacity / 100f).coerceIn(0f, 1f) else 1f,
        label = "hudDragChromeAlpha",
    )

    val marqueeAnimEnabled = OneConfigConfig.marqueeSelectionAnim
    val marqueeAnimDuration = OneConfigConfig.marqueeSelectionAnimDuration.toInt().coerceAtLeast(1)
    val marqueeAlpha by Motion.animateFloatAsState(
        if (marqueeActive) 1f else 0f,
        tween(if (marqueeAnimEnabled) marqueeAnimDuration else 0),
        label = "marqueeAlpha",
    )

    var lastMarqueeStart by remember { mutableStateOf<Offset?>(null) }
    var lastMarqueeCurrent by remember { mutableStateOf<Offset?>(null) }

    if (marqueeStart != null && marqueeCurrent != null) {
        lastMarqueeStart = marqueeStart
        lastMarqueeCurrent = marqueeCurrent
    }

    val theme = LocalTheme.current
    val badgeRadius = hudBadgeRadius()
    val canvasColors = rememberStudioCanvasColors()
    val marqueeShape = PolyTheme.shape(Radii.SM)

    fun hudScreenBox(hud: Hud): Rect? {
        val b = hudBounds(hud) ?: return null
        val mcToScreen = Platform.screen().mcToScreenScale()
        return Rect(b.x * mcToScreen, b.y * mcToScreen, (b.x + b.width) * mcToScreen, (b.y + b.height) * mcToScreen)
    }

    fun panelProtectedRects(): List<Rect> {
        val mcToScreen = Platform.screen().mcToScreenScale()
        return selectedHuds.mapNotNull { hud ->
            val box = hudScreenBox(hud) ?: return@mapNotNull null
            val bar = hudActionBarLayout(hud, mcToScreen, actionIconPx, actionBarGapPx)
            Rect(
                minOf(box.left - SELECTION_HANDLE_REACH, bar?.x ?: Float.MAX_VALUE),
                minOf(box.top - HUD_SIZE_BADGE_GAP - HUD_SIZE_BADGE_HEIGHT, bar?.y ?: Float.MAX_VALUE),
                maxOf(box.right + SELECTION_HANDLE_REACH, bar?.let { it.x + it.width } ?: -Float.MAX_VALUE),
                maxOf(box.bottom + SELECTION_HANDLE_REACH, bar?.let { it.y + it.height } ?: -Float.MAX_VALUE),
            )
        }
    }

    fun panelEndSize() = IntSize(panelBoxSize.width, panelTargetHeight ?: panelBoxSize.height)

    fun panelCoverage(pos: Offset, rects: List<Rect>): Float {
        val size = panelEndSize()
        val panel = Rect(panelPx(pos, size), size.toSize())
        return rects.sumOf { overlapArea(it, panel).toDouble() }.toFloat()
    }

    fun panelDodgeTarget(rects: List<Rect>): Offset? {
        val covered = panelCoverage(panelPos, rects)
        if (covered <= 0f) return null
        val space = panelSpace()
        if (space.x <= 0f) return null
        // it only ever moves sideways so the tabs stay at the height the user is used to
        val xs = if (panelUserMoved) {
            val size = panelEndSize()
            val top = panelPx(panelPos, size).y
            val band = rects.filter { it.bottom > top && it.top < top + size.height }
            listOf(band.minOf { it.left } - panelBoxSize.width, band.maxOf { it.right })
                .map { (it / space.x).coerceIn(0f, 1f) }
                .sortedBy { abs(it - panelPos.x) }
        } else {
            listOf(if (panelPos.x < 0.5f) 1f else 0f)
        }
        val candidates = xs.map { Offset(it, panelPos.y) }
        // with no clear spot it only moves when that hides clearly less
        return candidates.firstOrNull { panelCoverage(it, rects) <= 0f }
            ?: candidates.minBy { panelCoverage(it, rects) }.takeIf { panelCoverage(it, rects) < covered * 0.75f }
    }

    // once the bottom of the screen pushes the panel up it keeps that top so it grows downwards from there
    LaunchedEffect(panelBoxSize, rootSize) {
        if (panelBoxSize.height == 0) return@LaunchedEffect
        val maxTop = panelSpace().y
        if (panelPos.y > maxTop) panelPos = panelPos.copy(y = maxTop)
    }

    var panelEverPlaced by remember { mutableStateOf(false) }
    var panelSettled by remember { mutableStateOf(false) }
    val panelProtected = if (panelVisible) panelProtectedRects() else emptyList()
    val panelHeld = isDragging || isResizing || marqueeActive || pendingPress != null || moveSource == MoveSource.Stick
    // cleared on open rather than close so the exit animation keeps what it was showing
    LaunchedEffect(panelVisible) {
        if (panelVisible) panelSearch = ""
    }
    LaunchedEffect(panelBoxSize, panelTargetHeight) {
        if (panelBoxSize.height == panelTargetHeight) panelTargetHeight = null
    }
    LaunchedEffect(panelVisible, panelProtected, panelEndSize(), rootSize, panelHeld, panelHovered, panelDragging) {
        if (!panelVisible) {
            panelSettled = false
            return@LaunchedEffect
        }
        if (panelBoxSize.width == 0 || rootSize.width == 0) return@LaunchedEffect
        if (!panelSettled) {
            // placed straight away when it appears since the cursor and any press were aimed before it was there
            if (!panelUserMoved && panelProtected.isNotEmpty()) {
                val selectionX = panelProtected.map { it.center.x }.average()
                panelPos = panelPos.copy(x = if (selectionX < rootSize.width / 2.0) 0f else 1f)
            }
            panelDodgeTarget(panelProtected)?.let { panelPos = it }
            panelSettled = true
            panelEverPlaced = true
            return@LaunchedEffect
        }
        // the cursor can briefly outrun the panel while it is dragged so dragging it counts on its own
        if (panelDragging) return@LaunchedEffect
        if (panelHeld) {
            panelDropPending[0] = true
            return@LaunchedEffect
        }
        if (panelHovered && !panelDropPending[0] && panelTargetHeight == null) return@LaunchedEffect
        if (panelAcceptedOverlap == (selectedHuds to panelProtected)) return@LaunchedEffect
        val sinceNudge = System.currentTimeMillis() - lastNudgeAt[0]
        if (sinceNudge < NUDGE_SETTLE_MS) delay(NUDGE_SETTLE_MS - sinceNudge)
        val target = panelDodgeTarget(panelProtected)
        if (target != null) {
            // moves with the tab resize's spring, settling to about a pixel since x is a fraction
            val spec = if (panelTargetHeight != null) spring(stiffness = PANEL_RESIZE_STIFFNESS, visibilityThreshold = 0.001f) else tween<Float>(200)
            animate(panelPos.x, target.x, animationSpec = Motion.spec(spec)) { value, _ -> panelPos = panelPos.copy(x = value) }
        }
        panelDropPending[0] = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
            .onGloballyPositioned { rootCoords[0] = it }
            .focusRequester(keyFocusRequester)
            .focusProperties { canFocus = !controllerMode }
            .onFocusChanged {
                rootHasFocus = it.hasFocus
                rootSelfFocused = it.isFocused
            }
            .focusable()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        pointerDown = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }
                    }
                }
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.isFromController) noteControllerInput()
                false
            }
            .onKeyEvent { keyEvent ->
                when (keyEvent.key) {
                    Key.AltLeft, Key.AltRight -> altHeld = keyEvent.type == KeyEventType.KeyDown
                    Key.G -> if (keyEvent.type == KeyEventType.KeyUp) gridKeyHeld = false
                    Key.V -> if (keyEvent.type == KeyEventType.KeyUp) ghostKeyHeld = false
                }
                if (keyEvent.type != KeyEventType.KeyDown) return@onKeyEvent false
                if (keyEvent.key !in ARROW_KEYS && keyEvent.key !in MODIFIER_KEYS) endMoveSession()
                if (tourBlocksEditor) {
                    when (keyEvent.key) {
                        Key.DirectionRight, Key.Enter -> moveTour(1)
                        Key.DirectionLeft -> moveTour(-1)
                    }
                    return@onKeyEvent keyEvent.key != Key.Escape
                }
                if (keyEvent.isFromController && !cursorFocused) {
                    if (keyEvent.key == Key.Escape && libraryHasFocus && (libraryVisible || islandSearchOpen)) {
                        leaveIsland {
                            Snapshot.withMutableSnapshot {
                                closeLibrary()
                                closeIslandSearch()
                            }
                        }
                        return@onKeyEvent true
                    }
                    if (keyEvent.key == Key.Escape && runCatching { cursorFocusRequester.requestFocus(FocusDirection.Enter) }.getOrDefault(false)) {
                        return@onKeyEvent true
                    }
                    if (keyEvent.key in ARROW_KEYS) return@onKeyEvent false
                }
                if (keyEvent.isFromController && cursorFocused && anchorPickSources.isNotEmpty()) {
                    when (keyEvent.key) {
                        Key.Enter, Key.NumPadEnter -> confirmAnchorChoice()
                        Key.DirectionLeft -> moveAnchorChoice(-1, 0)
                        Key.DirectionRight -> moveAnchorChoice(1, 0)
                        Key.DirectionUp -> moveAnchorChoice(0, -1)
                        Key.DirectionDown -> moveAnchorChoice(0, 1)
                        else -> null
                    }?.let { return@onKeyEvent true }
                }
                if (cursorFocused && (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter)) {
                    pressCursor()
                    return@onKeyEvent true
                }
                if (keyEvent.key == Key.Escape && (libraryVisible || islandSearchOpen)) {
                    Snapshot.withMutableSnapshot {
                        closeLibrary()
                        closeIslandSearch()
                    }
                    return@onKeyEvent true
                }
                if (keyEvent.key == Key.Escape && anchorPickSources.isNotEmpty()) {
                    Snapshot.withMutableSnapshot {
                        // step back to picking the point on the HUD before dropping the pick entirely
                        val self = anchorPickSelf
                        if (self != null && anchorPickSources.size == 1) {
                            anchorPickSelf = null
                        } else {
                            anchorPickSources = emptyList()
                            anchorPickSelf = null
                        }
                        val source = anchorPickSources.firstOrNull()
                        hoveredAnchor = when {
                            !keyEvent.isFromController || source == null -> null
                            self != null && self in ANCHOR_POINTS -> source to self
                            else -> initialAnchorChoice()
                        }
                    }
                    return@onKeyEvent true
                }
                if (keyEvent.key == Key.Escape && enteredGroup != null) {
                    stepOutOfGroup()
                    return@onKeyEvent true
                }
                if (keyEvent.key == Key.Escape && (selectedHuds.isNotEmpty() || panelOpen)) {
                    Snapshot.withMutableSnapshot {
                        selectedHuds = emptySet()
                        panelOpen = false
                    }
                    return@onKeyEvent true
                }
                if (keyEvent.key == Key.V && !TextInputFocus.isTyping &&
                    !keyEvent.isCtrlPressed && !keyEvent.isMetaPressed && !keyEvent.isAltPressed
                ) {
                    if (!ghostKeyHeld) {
                        ghostKeyHeld = true
                        HudEditorViewport.vanillaGhostsEnabled = !HudEditorViewport.vanillaGhostsEnabled
                    }
                    return@onKeyEvent true

                }
                if (keyEvent.key == Key.G && !TextInputFocus.isTyping &&

                    !keyEvent.isCtrlPressed && !keyEvent.isMetaPressed && !keyEvent.isAltPressed
                ) {
                    if (!gridKeyHeld) {
                        gridKeyHeld = true
                        HudEditorViewport.gridEnabled = !HudEditorViewport.gridEnabled
                    }
                    return@onKeyEvent true
                }
                if (selectedHuds.isEmpty()) return@onKeyEvent false
                val key = keyEvent.key
                primaryHud() ?: return@onKeyEvent false
                val step = if (keyEvent.isShiftPressed) 10f else if (keyEvent.isFromController) CONTROLLER_NUDGE_PX else 1f
                val (dx, dy) = when (key) {
                    Key.DirectionLeft -> -step to 0f
                    Key.DirectionRight -> step to 0f
                    Key.DirectionUp -> 0f to -step
                    Key.DirectionDown -> 0f to step
                    else -> return@onKeyEvent false
                }
                if (mouseGestureActive()) return@onKeyEvent true
                if (selectionUnits(selectedHuds, enteredGroup).any { unit -> unit.all { it.locked } }) {
                    notifyHudLocked()
                    return@onKeyEvent true
                }
                nudgeSelection(dx, dy)
                true

            }
            .then(pointerModifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    // read in the draw scope so the cached outlines redraw on viewport changes
                    HudEditorViewport.observe()
                    drawContent()
                    val mcToScreen = Platform.screen().mcToScreenScale()
                    if (HudEditorViewport.gridEnabled) drawHudGrid(HUD_GRID_SIZE, mcToScreen)
                    if (HudEditorViewport.vanillaGhostsEnabled) drawVanillaGhosts(vanillaGhosts(), mcToScreen, canvasColors.handleFill, badgeRadius)
                    val fusedIdle = HashSet<Hud>()
                    for (shape in fusedShapes(HudManager.activeInstances.toList())) {
                        if (shape.size < 2) continue
                        val idle = shape.filter { !it.locked && !it.hidden && it !in selectedHuds && !(isDragging && it in draggedGroup) }
                        if (idle.size < shape.size) continue
                        fusedIdle.addAll(shape)
                        val hovered = shape.any { it === hoveredHud }
                        val color = if (hovered) canvasColors.hoveredBox else canvasColors.idleBox
                        for ((from, to) in fusedOutline(shape.mapNotNull { hudBounds(it)?.toRect() })) {
                            drawLine(color, from * mcToScreen, to * mcToScreen, strokeWidth = 1f)
                        }
                    }
                    val selectedGroups = selectedGroupsIn(selectedHuds, enteredGroup)
                    val soleGroup = soleGroup()
                    val hoveredGroup = hoveredHud?.let { unitGroupOf(it, enteredGroup) }
                    for (hud in HudManager.activeInstances) {
                        if (hud in fusedIdle) continue
                        val bounds = hudBounds(hud) ?: continue
                        val resizable = hud.resizeAxes != HudResize.None
                        val sx = bounds.x * mcToScreen
                        val sy = bounds.y * mcToScreen
                        val sw = bounds.width * mcToScreen
                        val sh = bounds.height * mcToScreen
                        val isSelected = hud in selectedHuds
                        val isPrimary = hud === primaryHud()
                        val isHovered = hud === hoveredHud && hoveredGroup == null
                        // every HUD carried by the drag reads as being dragged so a fused shape shows the
                        // whole shape moving
                        val isBeingDragged = isDragging && (hud === draggedHud || hud in draggedGroup)
                        val singleSelection = selectedHuds.size == 1

                        if (isSelected || isHovered) {
                            hud.externalPlacement?.takeIf { it.moved || it.scaled }?.let {
                                drawHudPlacementBadge(placementLabel(it), sx + sw / 2, sy + sh, badgeRadius, canvasColors.locked, canvasColors.onLocked)
                            }
                        }

                        if (!hud.locked && selectedGroups.any { hud in it }) {
                            if (isBeingDragged) {
                                drawRect(
                                    color = canvasColors.selection.copy(alpha = DRAGGED_HUD_FILL_ALPHA),
                                    topLeft = Offset(sx, sy),
                                    size = Size(sw, sh),
                                )
                            }
                            drawRect(
                                color = canvasColors.selection.copy(alpha = GROUP_MEMBER_BOX_ALPHA),
                                topLeft = Offset(sx, sy),
                                size = Size(sw, sh),
                                style = Stroke(width = 1f),
                            )
                            continue
                        }

                        if (hud.locked) {
                            // no selection handles because a locked HUD can be neither moved nor resized
                            if (isSelected || isHovered) {
                                drawRect(
                                    color = canvasColors.locked,
                                    topLeft = Offset(sx, sy),
                                    size = Size(sw, sh),
                                    style = Stroke(width = 1f, pathEffect = lockedHudDashEffect)
                                )
                            }
                            continue
                        }

                        if (isBeingDragged) {
                            drawRect(
                                color = canvasColors.selection.copy(alpha = DRAGGED_HUD_FILL_ALPHA),
                                topLeft = Offset(sx, sy),
                                size = Size(sw, sh),
                            )
                            drawSelectedHudBounds(bounds, mcToScreen, resizable && singleSelection, badgeRadius, canvasColors, showBadge = singleSelection && hud === draggedHud)
                        } else if (isSelected) {
                            drawSelectedHudBounds(
                                bounds,
                                mcToScreen,
                                showHandles = isPrimary && singleSelection,
                                badgeRadius = badgeRadius,
                                colors = canvasColors,
                                showBadge = singleSelection,
                            )
                        } else if (hud.effectivelyHidden) {
                            if (hud is LegacyHud) {
                                drawRect(
                                    color = canvasColors.hiddenLegacyScrim,
                                    topLeft = Offset(sx, sy),
                                    size = Size(sw, sh),
                                )
                            }
                            drawRect(
                                color = if (isHovered) canvasColors.hoveredBox else if (hud.visibilityKeyActive) canvasColors.temporaryBox else canvasColors.hiddenBox,
                                topLeft = Offset(sx, sy),
                                size = Size(sw, sh),
                                style = Stroke(width = 1f, pathEffect = hiddenHudDashEffect)
                            )
                        } else {
                            drawRect(
                                color = if (isHovered) canvasColors.hoveredBox else if (hud.visibilityKeyActive) canvasColors.temporaryBox else canvasColors.idleBox,
                                topLeft = Offset(sx, sy),
                                size = Size(sw, sh),
                                style = Stroke(width = 1f)
                            )
                        }
                    }
                    if (anchorPickSources.isEmpty()) {
                        for (hud in HudManager.activeInstances) {
                            val parent = hud.anchorParent ?: continue
                            if (hud === hoveredHud || (isDragging && hud in draggedGroup)) continue
                            val from = anchorPointOf(hud, hud.effectiveSelfAnchorPoint) ?: continue
                            val to = anchorPointOf(parent, hud.effectiveAnchorPoint) ?: continue
                            drawLine(
                                color = canvasColors.anchorLine.copy(alpha = canvasColors.anchorLine.alpha * IDLE_ANCHOR_ALPHA),
                                start = from * mcToScreen,
                                end = to * mcToScreen,
                                strokeWidth = 1f,
                                pathEffect = anchorLineDashEffect,
                            )
                            drawCircle(canvasColors.anchorLine, radius = IDLE_ANCHOR_DOT_PX, center = from * mcToScreen)
                        }
                    }
                    enteredGroup?.let { boundsOf(it.huds) }?.let { b ->
                        drawRect(
                            color = canvasColors.enteredGroupBox,
                            topLeft = Offset(b.x * mcToScreen, b.y * mcToScreen),
                            size = Size(b.width * mcToScreen, b.height * mcToScreen),
                            style = Stroke(width = 1f, pathEffect = groupHoverDashEffect),
                        )
                    }
                    if (hoveredGroup != null && hoveredGroup !in selectedGroups) {
                        boundsOf(hoveredGroup.huds)?.let { b ->
                            drawRect(
                                color = canvasColors.hoveredBox,
                                topLeft = Offset(b.x * mcToScreen, b.y * mcToScreen),
                                size = Size(b.width * mcToScreen, b.height * mcToScreen),
                                style = Stroke(width = 1f, pathEffect = groupHoverDashEffect),
                            )
                        }
                    }
                    for (group in selectedGroups) {
                        val members = group.huds
                        val b = boundsOf(members) ?: continue
                        val alone = group == soleGroup
                        if (members.all { it.locked }) {
                            drawRect(
                                color = canvasColors.locked,
                                topLeft = Offset(b.x * mcToScreen, b.y * mcToScreen),
                                size = Size(b.width * mcToScreen, b.height * mcToScreen),
                                style = Stroke(width = 1f, pathEffect = lockedHudDashEffect),
                            )
                            continue
                        }
                        drawSelectedHudBounds(b, mcToScreen, showHandles = alone, badgeRadius = badgeRadius, colors = canvasColors, showBadge = alone)
                    }
                    // hovering an anchored HUD traces the link back to the point it hangs off
                    hoveredHud?.let { hovered ->
                        val parent = hovered.effectiveAnchorParent
                        val from = if (parent == null) null else anchorPointOf(hovered, hovered.effectiveSelfAnchorPoint)
                        val to = if (parent == null) null else anchorPointOf(parent, hovered.effectiveAnchorPoint)
                        if (from != null && to != null) {
                            drawLine(
                                color = canvasColors.anchorLine,
                                start = from * mcToScreen,
                                end = to * mcToScreen,
                                strokeWidth = 1.5f,
                                pathEffect = anchorLineDashEffect,
                            )
                            drawCircle(canvasColors.anchorLine, radius = ANCHOR_DOT_RADIUS_PX, center = to * mcToScreen)
                        }
                    }

                    if (isDragging || moveSource == MoveSource.Stick) {
                        val dragged = if (isDragging) draggedGroup else moveStarts.keys
                        val targets = mergePreviewTargets(dragged)
                        if (targets.isNotEmpty()) {
                            val shape = (dragged.filter { HudManager.isMergeCandidate(it) } +
                                targets.flatMap { HudManager.mergeGroupOf(it) }).distinct()
                            for ((from, to) in fusedOutline(shape.mapNotNull { hudBounds(it)?.toRect() })) {
                                drawLine(canvasColors.selection, from * mcToScreen, to * mcToScreen, strokeWidth = 2f)
                            }
                        }
                        drawHudDragFeedback(dragSnapper.result, mcToScreen, badgeRadius)
                    }
                    if (controllerMode && cursorFocused && selectedHuds.isEmpty()) {
                        cursorTarget?.let(::boundsOf)?.let { b ->
                            drawRect(
                                color = canvasColors.hoveredBox,
                                topLeft = Offset(b.x * mcToScreen, b.y * mcToScreen),
                                size = Size(b.width * mcToScreen, b.height * mcToScreen),
                                style = Stroke(width = 2f),
                            )
                        }
                    }
                    if (altHeld && !isDragging
 && !isResizing && !marqueeActive && anchorPickSources.isEmpty() && !tourBlocksEditor) {
                        selectionMeasurement(selectedHuds, hoveredHud)?.let { drawHudMeasurement(it, mcToScreen, badgeRadius) }
                    }

                    if (anchorPickSources.isNotEmpty()) {
                        drawRect(color = canvasColors.anchorPickScrim, size = size)
                        val hotAnchor = hoveredAnchor
                        val self = anchorPickSelf
                        val source = anchorPickSources[0]
                        // step one shows the points on the HUD being anchored and step two keeps its chosen
                        // point on screen so it is clear what gets pinned where
                        if (self == null || anchorPickSources.size == 1) {
                            val b = hudBounds(source)
                            if (b != null) {
                                drawRect(
                                    color = Accent.copy(alpha = 0.5f),
                                    topLeft = Offset(b.x * mcToScreen, b.y * mcToScreen),
                                    size = Size(b.width * mcToScreen, b.height * mcToScreen),
                                    style = Stroke(width = 1f),
                                )
                            }
                            for (point in ANCHOR_POINTS) {
                                if (self != null && point != self) continue
                                val p = anchorPointOf(source, point) ?: continue
                                val center = p * mcToScreen
                                val hot = self == point ||
                                    (hotAnchor?.first === source && hotAnchor.second == point)
                                val radius = if (hot) ANCHOR_DOT_RADIUS_PX + 2f else ANCHOR_DOT_RADIUS_PX
                                drawCircle(canvasColors.handleFill, radius = radius, center = center)
                                drawCircle(
                                    color = if (hot) Accent else canvasColors.anchorLine,
                                    radius = radius - 2f,
                                    center = center,
                                )
                            }
                        }
                        val targets = if (self == null) emptyList() else anchorTargetsFor(anchorPickSources)
                        for (target in targets) {
                            val b = hudBounds(target) ?: continue
                            drawRect(
                                color = canvasColors.anchorLine.copy(alpha = 0.5f),
                                topLeft = Offset(b.x * mcToScreen, b.y * mcToScreen),
                                size = Size(b.width * mcToScreen, b.height * mcToScreen),
                                style = Stroke(width = 1f),
                            )
                            for (point in ANCHOR_POINTS) {
                                val p = anchorPointOf(target, point) ?: continue
                                val center = p * mcToScreen
                                val hot = hotAnchor?.first === target && hotAnchor.second == point
                                val radius = if (hot) ANCHOR_DOT_RADIUS_PX + 2f else ANCHOR_DOT_RADIUS_PX
                                drawCircle(canvasColors.handleFill, radius = radius, center = center)
                                drawCircle(
                                    color = if (hot) Accent else canvasColors.anchorLine,
                                    radius = radius - 2f,
                                    center = center,
                                )
                            }
                        }
                    }

                    val renderStart = if (marqueeActive) marqueeStart else lastMarqueeStart
                    val renderCurrent = if (marqueeActive) marqueeCurrent else lastMarqueeCurrent
                    if (marqueeAlpha > 0f && renderStart != null && renderCurrent != null) {
                        val left = minOf(renderStart.x, renderCurrent.x)
                        val top = minOf(renderStart.y, renderCurrent.y)
                        val w = abs(renderCurrent.x - renderStart.x)
                        val h = abs(renderCurrent.y - renderStart.y)
                        if (w > 0f && h > 0f) {
                            val outline = marqueeShape.createOutline(Size(w, h), layoutDirection, this)
                            translate(left, top) {
                                drawOutline(
                                    outline,
                                    color = canvasColors.selection.copy(alpha = canvasColors.selection.alpha * MARQUEE_FILL_ALPHA * marqueeAlpha),
                                )
                                drawOutline(
                                    outline,
                                    color = canvasColors.selection.copy(alpha = canvasColors.selection.alpha * marqueeAlpha),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            }
                        }
                    }
                }
        )

        if (controllerMode) {
            val target = cursorTarget
            val selecting = selectedHuds.isNotEmpty() && !tourBlocksEditor
            val triggerAxes = if (selecting) triggerResize() else HudResize.None
            val widthOnly = triggerAxes == HudResize.Width
            val picking = anchorPickSources.isNotEmpty()
            val bumpersEnabled = !tourBlocksEditor && if (picking) anchorPickSelf != null else target != null
            Box(Modifier.fillMaxSize().controllerFocusScope(picking)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layout { measurable, constraints ->
                            val mcToScreen = Platform.screen().mcToScreenScale()
                            val box = target?.let(::boundsOf)
                            val w = ((box?.width ?: 0f) * mcToScreen).roundToInt().coerceAtLeast(1)
                            val h = ((box?.height ?: 0f) * mcToScreen).roundToInt().coerceAtLeast(1)
                            val placeable = measurable.measure(Constraints.fixed(w, h))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                if (box == null) {
                                    placeable.place(constraints.maxWidth / 2, constraints.maxHeight / 2)
                                } else {
                                    placeable.place((box.x * mcToScreen).roundToInt(), (box.y * mcToScreen).roundToInt())
                                }
                            }
                        }
                        .focusRequester(cursorFocusRequester)
                        .onFocusChanged { cursorFocused = it.isFocused }
                        .then(if (target == null) Modifier.hidesFocusRing() else Modifier)
                        .then(if (selecting || picking) Modifier.controllerArrows() else Modifier)
                        .controllerShortcut(ControllerButton.LEFT_BUMPER, "oneconfig.hud.controller.previous", "Previous HUD", enabled = bumpersEnabled) {
                            if (anchorPickSources.isNotEmpty()) cycleAnchorTarget(-1) else cycleSelection(-1)
                        }
                        .controllerShortcut(ControllerButton.RIGHT_BUMPER, "oneconfig.hud.controller.next", "Next HUD", enabled = bumpersEnabled) {
                            if (anchorPickSources.isNotEmpty()) cycleAnchorTarget(1) else cycleSelection(1)
                        }
                        .controllerShortcut(
                            ControllerButton.LEFT_TRIGGER,
                            if (widthOnly) "oneconfig.hud.controller.narrower" else "oneconfig.hud.controller.smaller",
                            if (widthOnly) "Narrower" else "Smaller",
                            enabled = triggerAxes != HudResize.None && !picking,
                        ) {
                            scaleSelection(-1)
                        }
                        .controllerShortcut(
                            ControllerButton.RIGHT_TRIGGER,
                            if (widthOnly) "oneconfig.hud.controller.wider" else "oneconfig.hud.controller.bigger",
                            if (widthOnly) "Wider" else "Bigger",
                            enabled = triggerAxes != HudResize.None && !picking,
                        ) {
                            scaleSelection(1)
                        }
                        .controllerShortcut(
                            ControllerButton.Y,
                            if (picking) "oneconfig.hud.menu.remove_anchor" else "oneconfig.hud.controller.actions",
                            if (picking) "Remove anchor" else "HUD actions",
                            enabled = if (picking) anchorPickSources.any { it.isAnchored } else selecting,
                        ) {
                            noteControllerInput()
                            if (anchorPickSources.isNotEmpty()) removeAnchorFromPick() else barFocusRequests++
                        }
                        .controllerShortcut(ControllerButton.X, "oneconfig.controller.options", "Options", enabled = !tourBlocksEditor && !picking) {
                            noteControllerInput()
                            openCanvasMenuFromController()
                        }
                        .controllerShortcut(
                            ControllerButton.START,
                            if (currentHeld()) "oneconfig.hud.controller.deselect" else "oneconfig.hud.controller.keep_selected",
                            if (currentHeld()) "Deselect" else "Keep selected",
                            enabled = !tourBlocksEditor && target != null && !picking,
                        ) {
                            toggleHeld()
                        }
                        .controllerShortcut(
                            ControllerButton.LEFT_STICK,
                            if (HudEditorViewport.gridEnabled) "oneconfig.hud.controller.hide_grid" else "oneconfig.hud.controller.show_grid",
                            if (HudEditorViewport.gridEnabled) "Hide grid" else "Show grid",
                            enabled = !tourBlocksEditor,
                        ) {
                            noteControllerInput()
                            HudEditorViewport.gridEnabled = !HudEditorViewport.gridEnabled
                        }
                        .controllerShortcut(
                            ControllerButton.RIGHT_STICK,
                            if (HudEditorViewport.vanillaGhostsEnabled) "oneconfig.hud.controller.hide_vanilla" else "oneconfig.hud.controller.show_vanilla",
                            if (HudEditorViewport.vanillaGhostsEnabled) "Hide vanilla outlines" else "Show vanilla outlines",
                            enabled = !tourBlocksEditor,
                        ) {
                            noteControllerInput()
                            HudEditorViewport.vanillaGhostsEnabled = !HudEditorViewport.vanillaGhostsEnabled
                        }
                        .controllerPan(enabled = selecting && !picking) { moveSelectionWithStick(it) }
                        .focusable(),
                )
            }
        }

        // hover-only or the bar would show for every locked HUD at once and linger over a selected HUD
        val actionBarTarget = if (controllerMode && !pointerInUse) primaryHud()?.takeIf { !isDragging && !tourBlocksEditor } else hoveredHud
        val actionBar = actionBarTarget?.let { hoverBar(it, Platform.screen().mcToScreenScale()) }
        if (actionBarTarget != null && actionBar != null && actionBar.first.width > 0f && actionBar.first.height > 0f) {
            val unit = unitOf(actionBarTarget, enteredGroup)
            val groupAction = groupActionFor(actionBarTarget)
            key(actionBarTarget, groupAction) {
                HudActionBar(
                    huds = unit.toList(),
                    layout = actionBar.second,
                    densityFloat = densityFloat,
                    actionIconPx = actionIconPx,
                    actionBarGapPx = actionBarGapPx,
                    chromeAlpha = chromeAlpha,
                    groupAction = groupAction,
                    modifier = if (controllerMode) {
                        Modifier
                            .focusRequester(barFocusRequester)
                            .onFocusChanged { barHasFocus = it.hasFocus }
                            .focusGroup()
                    } else {
                        Modifier
                    },
                    onGroupAction = {
                        val refocus = Controllers.isActive && barHasFocus
                        Snapshot.withMutableSnapshot {
                            when (groupAction) {
                                GroupAction.Group -> groupSelection()
                                GroupAction.Ungroup -> unitGroupOf(actionBarTarget, enteredGroup)?.let { ungroup(listOf(it)) }
                                null -> {}
                            }
                        }
                        if (refocus) barFocusRequests++
                    },
                    onDelete = {
                        val refocus = Controllers.isActive && barHasFocus
                        deleteHuds(unit)
                        if (refocus) canvasFocusRequests++
                    },
                ) {
                    Snapshot.withMutableSnapshot {
                        val inLargerSelection = selectedHuds.size > unit.size && selectedHuds.containsAll(unit)
                        if (!inLargerSelection) selectedHuds = unit
                        panelOpen = true
                    }
                    if (Controllers.isActive) panelFocusRequests++
                }
            }
        }

        // one line of guidance for the gestures the canvas cannot show on its own
        val hintText = when {
            controllerMode && anchorPickSources.isNotEmpty() && anchorPickSelf == null ->
                translated("oneconfig.hud.hint.anchor_self_controller", "Use the d-pad to pick the point on this HUD that gets anchored  ·  Press A to confirm  ·  Press B to cancel")
            controllerMode && anchorPickSources.size > 1 ->
                translated("oneconfig.hud.hint.anchor_target_multi_controller", "Use the d-pad to pick the point to anchor them to  ·  Bumpers switch HUD  ·  Press A to anchor  ·  Press B to cancel")
            controllerMode && anchorPickSources.isNotEmpty() ->
                translated("oneconfig.hud.hint.anchor_target_controller", "Use the d-pad to pick the point to anchor it to  ·  Bumpers switch HUD  ·  Press A to anchor  ·  Press B to go back")
            anchorPickSources.isNotEmpty() && anchorPickSelf == null ->
                translated("oneconfig.hud.hint.anchor_self", "Click the point on this HUD that gets anchored  ·  Esc to cancel")
            anchorPickSources.size > 1 ->
                translated("oneconfig.hud.hint.anchor_target_multi", "Click the point to anchor them to  ·  Right click to remove the anchor  ·  Esc to cancel")
            anchorPickSources.isNotEmpty() ->
                translated("oneconfig.hud.hint.anchor_target", "Click the point to anchor it to  ·  Right click to remove the anchor  ·  Esc to go back")
            isDragging -> null
            controllerMode && enteredGroup != null ->
                translated("oneconfig.hud.hint.group_editing_controller", "Editing inside a group  ·  Press B to step out")
            controllerMode && cursorFocused && cursorTarget == null ->
                translated("oneconfig.hud.hint.empty_controller", "No HUDs on screen  ·  Add one from the library, or press X to undo")
            controllerMode && selectedHuds.isNotEmpty() && selectionUnits(selectedHuds, enteredGroup).all { unit -> unit.all { it.locked } } ->
                translated("oneconfig.hud.hint.locked", "This HUD is locked  ·  Use the lock button above it to move or resize it")
            lockedPressHud != null || hoveredHud?.let { unitLocked(it, enteredGroup) } == true ->
                translated("oneconfig.hud.hint.locked", "This HUD is locked  ·  Use the lock button above it to move or resize it")
            hoveredHud?.let { unitGroupOf(it, enteredGroup) != null } == true ->
                translated("oneconfig.hud.hint.group", "Drag to move the group  ·  Drag a corner to scale it  ·  Double-click to edit inside it")
            enteredGroup != null && hoveredHud == null ->
                translated("oneconfig.hud.hint.group_editing", "Editing inside a group  ·  Esc to step out")
            hoveredHud?.let { it.bgFused && !unitLocked(it, enteredGroup) } == true ->
                translated("oneconfig.hud.hint.merged", "Drag to move the merged HUDs together  ·  Hold %s and drag to pull this one out", hudActionKeyName)
            else -> (hoveredHud ?: selectedHuds.singleOrNull())?.let(::mergeBlockerFor)
        }
        val shortcutsKey = hudShortcutsKeyName()
        val shortcutPill = hintText == null && !shortcutsOpen && tourStep == null && !isResizing && !marqueeActive &&
            pendingPress == null && anchorPickSources.isEmpty() && !isDragging && !controllerMode
        val hintShown = hintText != null || shortcutPill
        var lastHint by remember { mutableStateOf<String?>(null) }
        if (hintShown) lastHint = hintText
        if (!shortcutPill || lastHint != null) shortcutPillRect = null
        var hintSize by remember { mutableStateOf(IntSize.Zero) }
        var hintSlot by remember { mutableStateOf(Offset.Zero) }
        // no slide the first time round when the hint has nowhere to slide from
        val hintPlaced = hintSlot != Offset.Zero
        val hintMargin = with(densityObj) { 16.dp.toPx() }
        // the action bar floats above the hovered HUD so keep that strip clear as well
        val actionBarStrip = with(densityObj) { 40.dp.toPx() }
        if (hintShown && rootSize.width > 0 && hintSize.width > 0) {
            val mcToScreen = Platform.screen().mcToScreenScale()
            val obstacles = ArrayList<Rect>(HudManager.activeInstances.size + chromeRects.size)
            for (hud in HudManager.activeInstances) {
                val b = hudBounds(hud) ?: continue
                val top = b.y * mcToScreen - if (hud === hoveredHud) actionBarStrip else 0f
                obstacles.add(
                    Rect(b.x * mcToScreen, top, (b.x + b.width) * mcToScreen, (b.y + b.height) * mcToScreen)
                )
            }
            obstacles.addAll(chromeRects.values)
            hintSlot = pickHintSlot(rootSize, hintSize, hintMargin, obstacles)
        }
        val hintSpec = tween<Float>(durationMillis = if (hintPlaced) 160 else 0)
        val hintCenterX by Motion.animateFloatAsState(hintSlot.x + hintSize.width / 2f, hintSpec, label = "hintCenterX")
        val hintY by Motion.animateFloatAsState(hintSlot.y, hintSpec, label = "hintY")
        val hintWidth by Motion.animateFloatAsState(hintSize.width.toFloat(), hintSpec, label = "hintWidth")
        AnimatedVisibility(
            visible = hintShown,
            modifier = Modifier.align(Alignment.TopStart)
                .offset { IntOffset((hintCenterX - hintWidth / 2f).roundToInt(), hintY.roundToInt()) },
            enter = Motion.enter(fadeIn()),
            exit = Motion.exit(fadeOut()),
        ) {
            val hint = lastHint
            Box(
                modifier = Modifier
                    .then(if (hintWidth > 0f) Modifier.width(with(densityObj) { hintWidth.toDp() }) else Modifier)
                    .then(
                        if (hint != null) Modifier else Modifier
                            .onGloballyPositioned { coords ->
                                val root = rootCoords[0]?.takeIf { it.isAttached } ?: return@onGloballyPositioned
                                if (shortcutPill) shortcutPillRect = root.localBoundingBoxOf(coords)
                            }
                            .control(
                                translated("oneconfig.hud.shortcuts.pill", "Keyboard shortcuts"),
                                { shortcutsOpen = true },
                                shape = theme.backgroundShape,
                                indication = false,
                            )
                    )
                    .background(theme.popupBackground, theme.backgroundShape)
                    .border(1.dp, theme.borderColor, theme.backgroundShape)
                    .clip(theme.backgroundShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .wrapContentWidth(unbounded = true)
                        .onSizeChanged { hintSize = it }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (hint != null) {
                        Text(hint, color = theme.textColorSecondary, fontSize = PolyTheme.typography.small.fontSize, maxLines = 1)
                    } else {
                        HudShortcutsPill(shortcutsKey)
                    }
                }
            }
        }

        val islandExpanded = libraryVisible || islandSearchOpen
        val launcherReachable = showLauncher && !islandExpanded &&
            !isDragging && !isResizing && !marqueeActive && tourStep == null
        val launcherShown = launcherReachable && hoveredHud?.let(::launcherCovers) != true
        LaunchedEffect(launcherReachable) {
            if (!launcherReachable) {
                chromeRects.remove(CHROME_LAUNCHER)
                endLauncherMove()
            }
        }
        val launcherAlpha by Motion.animateFloatAsState(
            if (launcherShown) 1f else 0f,
            tween(durationMillis = LAUNCHER_FADE_MS),
            label = "launcherAlpha",
        )
        if (launcherReachable || launcherAlpha > 0.01f) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .offset {
                        val c = launcherCentre()
                        IntOffset((c.x - rootSize.width / 2f).roundToInt(), (c.y - rootSize.height / 2f).roundToInt())
                    }
                    .graphicsLayer { alpha = launcherAlpha },
            ) {
                DisposableEffect(Unit) { onDispose { chromeRects.remove(CHROME_LAUNCHER) } }
                HudLauncher(
                    onMods = { if (launcherShown) openModsPage() },
                    extras = HudEditorLauncherButtons.all(),
                    interactive = launcherShown,
                    intro = { launcherIntro.value },
                    markModifier = Modifier
                        .onGloballyPositioned { coords ->
                            rootCoords[0]?.takeIf { it.isAttached }?.let { launcherBounds[1] = it.localBoundingBoxOf(coords) }
                            updateLauncherExtent()
                        }
                        .safePointerEvent(PointerEventType.Press, PointerEventPass.Initial) { event ->
                            if (!launcherShown || !event.buttons.isPrimaryPressed || anchorPickSources.isNotEmpty()) return@safePointerEvent
                            val local = event.changes.firstOrNull()?.position ?: return@safePointerEvent
                            val origin = launcherBounds[1]?.topLeft ?: return@safePointerEvent
                            val press = origin + local
                            if (topHudAt(press.x, press.y, enteredGroup) != null) return@safePointerEvent
                            event.changes.forEach { it.consume() }
                            val now = System.currentTimeMillis()
                            if (now - lastMarkClick[0] <= DOUBLE_CLICK_MS) {
                                lastMarkClick[0] = 0L
                                resetLauncher()
                            } else {
                                lastMarkClick[0] = now
                                startLauncherMove(press)
                            }
                        }
                        .safePointerEvent(PointerEventType.Move, PointerEventPass.Initial) { event ->
                            if (launcherMove[0] == null) return@safePointerEvent
                            if (event.changes.none { it.pressed }) {
                                endLauncherMove()
                                return@safePointerEvent
                            }
                            val local = event.changes.firstOrNull()?.position ?: return@safePointerEvent
                            val origin = launcherBounds[1]?.topLeft ?: return@safePointerEvent
                            moveLauncher(origin + local)
                            event.changes.forEach { it.consume() }
                        }
                        .safePointerEvent(PointerEventType.Release, PointerEventPass.Initial) { event ->
                            if (launcherMove[0] == null) return@safePointerEvent
                            endLauncherMove()
                            event.changes.forEach { it.consume() }
                        },
                    buttonsModifier = Modifier
                        .onGloballyPositioned { coords ->
                            rootCoords[0]?.takeIf { it.isAttached }?.let { launcherBounds[0] = it.localBoundingBoxOf(coords) }
                            updateLauncherExtent()
                        }
                        .safePointerEvent(PointerEventType.Press, PointerEventPass.Initial) { event ->
                            val local = event.changes.firstOrNull()?.position ?: return@safePointerEvent
                            val origin = launcherBounds[0]?.topLeft ?: return@safePointerEvent
                            val plain = !event.keyboardModifiers.isShiftPressed && !KeybindUtils.isActionModifierPressed(event.keyboardModifiers)
                            launcherPress[0] = if (event.buttons.isPrimaryPressed && plain) origin + local else null
                        }
                        .safePointerEvent(PointerEventType.Move, PointerEventPass.Initial) { event ->
                            val local = event.changes.firstOrNull()?.position ?: return@safePointerEvent
                            val origin = launcherBounds[0]?.topLeft ?: return@safePointerEvent
                            if (launcherMove[0] != null) {
                                if (event.changes.none { it.pressed }) {
                                    endLauncherMove()
                                    return@safePointerEvent
                                }
                                moveLauncher(origin + local)
                                event.changes.forEach { it.consume() }
                                return@safePointerEvent
                            }
                            val press = launcherPress[0] ?: return@safePointerEvent
                            if (event.changes.none { it.pressed }) {
                                launcherPress[0] = null
                                return@safePointerEvent
                            }
                            if ((origin + local - press).getDistance() <= DRAG_SLOP_PX) return@safePointerEvent
                            launcherPress[0] = null
                            if (!launcherReachable) return@safePointerEvent
                            if (!grabThroughLauncher(press)) {
                                startLauncherMove(press)
                                moveLauncher(origin + local)
                            }
                            event.changes.forEach { it.consume() }
                        }
                        .safePointerEvent(PointerEventType.Release, PointerEventPass.Initial) { event ->
                            if (launcherMove[0] == null) return@safePointerEvent
                            endLauncherMove()
                            event.changes.forEach { it.consume() }
                        }
                        .then(if (launcherReachable) Modifier.chromeBlocker(CHROME_LAUNCHER) else Modifier),
                )
            }
        }

        Box(
            modifier = Modifier.align(Alignment.TopStart)
                .offset {
                    val pos = panelPx(panelPos)
                    IntOffset(pos.x.roundToInt(), pos.y.roundToInt())
                }
                // results only grow down to the bottom of the screen and scroll from there so typing never pushes
                // the panel up and moves the field being typed in
                .then(
                    if (panelSearch.isBlank()) Modifier
                    else Modifier.heightIn(max = with(densityObj) { (rootSize.height - panelPx(panelPos).y).toDp() })
                )
                .onSizeChanged { panelBoxSize = it }
                .hoverable(panelInteraction)
                .then(if (controllerMode) Modifier.focusRequester(panelFocusRequester).focusGroup() else Modifier)
        ) {
        val panelContentHud = remember { mutableStateOf<Hud?>(null) }
        val panelContentGroup = remember { mutableStateOf<HudGroup?>(null) }
        val panelContentHuds = remember { mutableStateOf<List<Hud>>(emptyList()) }
        if (panelHud != null) {
            panelContentHud.value = panelHud
            panelContentGroup.value = panelGroup
            panelContentHuds.value = panelHuds
        }
        val panelSlidePx = (if (panelPos.x < 0.5f) -1 else 1) * with(densityObj) { 24.dp.roundToPx() }
        AnimatedVisibility(
            visible = panelHud != null,
            enter = Motion.enter(slideInHorizontally(initialOffsetX = { panelSlidePx }) + fadeIn()),
            exit = Motion.exit(slideOutHorizontally(targetOffsetX = { panelSlidePx }) + fadeOut()),
        ) {
            DisposableEffect(Unit) { onDispose { chromeRects.remove(CHROME_SETTINGS_PANEL) } }
            // inside the slide so it never clips, and hidden until first placed so it never flashes at the top left
            Box(modifier = Modifier.graphicsLayer { alpha = if (panelEverPlaced) chromeAlpha else 0f }) {
                DesignStudioPanel(
                    modifier = Modifier.chromeBlocker(CHROME_SETTINGS_PANEL),
                    selectedHud = panelContentHud.value,
                    selectedGroup = panelContentGroup.value,
                    sharedHuds = panelContentHuds.value,
                    onStepOut = if (enteredGroup != null) ({ stepOutOfGroup() }) else null,
                    onOpenGroupMember = { members ->
                        Snapshot.withMutableSnapshot {
                            enteredGroup = panelGroup
                            selectedHuds = members
                        }
                    },
                    activeCategory = activeCategory,
                    onCategoryChange = { activeCategory = it },
                    searchFocusRequested = searchFocusTarget == StudioSearch.Panel,
                    onSearchFocused = { searchFocusTarget = null },
                    onBack = {
                        Snapshot.withMutableSnapshot {
                            panelOpen = false
                            selectedHuds = emptySet()
                        }
                        if (Controllers.isActive) canvasFocusRequests++
                    },
                    onDragPanel = {
                        panelDragging = true
                        movePanel(it)
                    },
                    onTabResize = { from, to ->
                        panelTargetHeight = (panelBoxSize.height + to.height - from.height).coerceAtMost(rootSize.height)
                    },
                    onDragPanelEnd = {
                        panelDragging = false
                        val rects = panelProtectedRects()
                        panelAcceptedOverlap = if (panelCoverage(panelPos, rects) > 0f) selectedHuds to rects else null
                    },
                    searchText = panelSearch,
                    onSearchChange = { panelSearch = it },
                )
            }
        }
        }

        fun islandTitle(hud: Hud): String {
            val unit = unitOf(hud, enteredGroup)
            return if (unit.size > 1) translated("oneconfig.hud.island.group_title", "%d HUDs", unit.size) else hudLabel(hud)
        }

        fun collapseIsland() {
            Snapshot.withMutableSnapshot {
                HudDesignSession.islandCollapsed = true
            }
        }

        fun addOrSelectFromLibrary(hud: Hud) {
            if (isPlaced(hud) || (libraryFilter == LibraryFilter.OnScreen && isOnScreen(hud))) {
                val instances = instancesOf(hud)
                if (instances.isEmpty()) return
                val current = primaryHud()?.takeIf { it in instances } ?: lastLibraryPicks[hud::class.java]?.takeIf { it in instances }
                val existing = instances[(instances.indexOf(current) + 1) % instances.size]
                UiSounds.play(UiSoundEvent.HUD_SELECT)
                Snapshot.withMutableSnapshot {
                    lastLibraryPicks[hud::class.java] = existing
                    selectedHuds = unitOf(existing, null)
                    closeLibrary()
                }
                return
            }
            val instance = placeHudCentered(hud, launcherBand()) ?: return
            UiSounds.play(UiSoundEvent.HUD_SELECT)
            Snapshot.withMutableSnapshot {
                selectedHuds = setOf(instance)
                panelOpen = true
                closeLibrary()
            }
        }

        fun addPresetFromLibrary(preset: HudPreset, naturalSize: (Hud) -> Pair<Float, Float>?) {
            val group = HudGroups.addPreset(preset, naturalSize) ?: return
            UiSounds.play(UiSoundEvent.HUD_SELECT)
            Snapshot.withMutableSnapshot {
                selectedHuds = group.huds.toSet()
                panelOpen = true
                closeLibrary()
            }
        }

        // the island follows the selection only, since the pointer crosses HUDs on its way to Add HUD
        val islandTarget = primaryHud()?.takeIf { it in HudManager.activeInstances }
        val draggingHud = draggedHud?.takeIf { isDragging }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = ISLAND_TOP, start = 16.dp, end = 16.dp)
                .then(
                    if (controllerMode) {
                        Modifier
                            .focusRequester(libraryFocusRequester)
                            .onFocusChanged { libraryHasFocus = it.hasFocus }
                            .focusGroup()
                    } else {
                        Modifier
                    },
                ),
        ) {
            DisposableEffect(Unit) { onDispose { chromeRects.remove(CHROME_LIBRARY) } }
            HudIslandSurface(
                expanded = islandExpanded,
                collapsed = HudDesignSession.islandCollapsed && !islandExpanded,
                onExpand = { HudDesignSession.islandCollapsed = false },
                modifier = Modifier.chromeBlocker(CHROME_LIBRARY),
            ) {
                when {
                    libraryVisible -> {
                        EscapeCloses { leaveIsland { closeLibrary() } }
                        IslandFieldRow(onClose = { leaveIsland { closeLibrary() } }) {
                            SearchBar(
                                searchText,
                                { searchText = it },
                                translated("oneconfig.hud.library.search", "Search HUDs..."),
                                searchFocusTarget == StudioSearch.Library,
                                { searchFocusTarget = null },
                                Modifier.weight(1f),
                            )
                        }
                        val sidebarMods = remember(allEntries, modNames) {
                            allEntries.filter { (_, entries) -> entries.isNotEmpty() }.map { (modId, entries) ->
                                Triple(
                                    modId,
                                    modId?.let { id -> modNames[id] ?: modNameFor(id) ?: id } ?: translated("oneconfig.hud.library.other", "Other"),
                                    entries.size,
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth().height(ISLAND_LIBRARY_HEIGHT), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IslandLibrarySidebar(
                                total = sidebarMods.sumOf { it.third },
                                onScreen = providers.count(::isOnScreen),
                                mods = sidebarMods,
                                filter = libraryFilter,
                                activeModId = libraryModIntent,
                                otherSelected = libraryOtherIntent,
                                onAll = {
                                    Snapshot.withMutableSnapshot {
                                        libraryFilter = LibraryFilter.All
                                        libraryModIntent = null
                                        libraryOtherIntent = false
                                        pendingLibraryScroll = null
                                    }
                                },
                                onOnScreen = {
                                    Snapshot.withMutableSnapshot {
                                        libraryFilter = LibraryFilter.OnScreen
                                        libraryModIntent = null
                                        libraryOtherIntent = false
                                        pendingLibraryScroll = null
                                    }
                                },
                                onMod = { modId ->
                                    Snapshot.withMutableSnapshot {
                                        libraryFilter = LibraryFilter.All
                                        if (librarySections.none { it.modId == modId }) searchText = ""
                                        libraryModIntent = modId
                                        libraryOtherIntent = modId == null
                                        pendingLibraryScroll = librarySectionKey(modId)
                                    }
                                },
                                modifier = Modifier.fillMaxHeight(),
                            )
                            HudLibraryPanel(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                embedded = true,
                                isPlaced = ::isPlaced,
                                searchText = searchText,
                                onSearchChange = { searchText = it },
                                searchFocusRequested = false,
                                onSearchFocused = {},
                                onClose = { leaveIsland { closeLibrary() } },
                                sections = librarySections,
                                suggestEvergreenHud = providers.isEmpty(),
                                activeModId = activeLibraryMod,
                                scrollState = libraryScrollState,
                                onSectionIndexesChanged = { librarySectionIndexes = it },
                                pendingScroll = pendingLibraryScroll,
                                onScrollComplete = { target, interrupted ->
                                    if (pendingLibraryScroll == target) {
                                        pendingLibraryScroll = null
                                        if (interrupted) {
                                            libraryModIntent = null
                                            libraryOtherIntent = false
                                        }
                                    }
                                },
                                onDragStart = { hud, sx, sy, hudLocalOffX, hudLocalOffY ->
                                    try {
                                        val instance = if (hud.isReal) hud else hud.make()
                                        HudManager.markProviderKnown(instance)
                                        val s = Platform.screen().screenToMcScale()
                                        val effScale = instance.effectiveScale
                                        val offX = hudLocalOffX * effScale
                                        val offY = hudLocalOffY * effScale
                                        val cursorX = if (lastPointerPos[0] > 0f) lastPointerPos[0] else sx
                                        val cursorY = if (lastPointerPos[1] > 0f) lastPointerPos[1] else sy
                                        val initX = cursorX * s - offX
                                        val initY = cursorY * s - offY
                                        instance.setAbsolutePosition(initX, initY)
                                        HudManager.addInstance(instance)
                                        UiSounds.play(UiSoundEvent.HUD_DRAG_START)
                                        instance.onEditorDragStart()
                                        beginHudSnap(dragSnapper, setOf(instance), instance)
                                        Snapshot.withMutableSnapshot {
                                            dragOffsetX = offX
                                            dragOffsetY = offY
                                            isDragging = true
                                            draggedHud = instance
                                            draggedGroup = setOf(instance)
                                            dragStarts = mapOf(instance to (initX to initY))
                                            selectedHuds = setOf(instance)
                                            hoveredHud = instance
                                            closeLibrary()
                                        }
                                    } catch (_: Throwable) {}
                                },
                                onCardClick = ::addOrSelectFromLibrary,
                                onPresetDragStart = { preset, naturalSize, sx, sy, localX, localY ->
                                    try {
                                        val huds = HudGroups.addPreset(preset, naturalSize)?.huds ?: return@HudLibraryPanel
                                        val box = HudGroups.bounds(huds) ?: return@HudLibraryPanel
                                        val s = Platform.screen().screenToMcScale()
                                        val cursorX = if (lastPointerPos[0] > 0f) lastPointerPos[0] else sx
                                        val cursorY = if (lastPointerPos[1] > 0f) lastPointerPos[1] else sy
                                        val startPositions = huds.associateWith { it.x to it.y }
                                        HudGroups.moveFrom(huds, startPositions, cursorX * s - localX - box[0], cursorY * s - localY - box[1])
                                        val grabbed = HudGroups.roots(huds).firstOrNull() ?: huds.first()
                                        val dragged = huds.toSet()
                                        UiSounds.play(UiSoundEvent.HUD_DRAG_START)
                                        for (hud in dragged) hud.onEditorDragStart()
                                        beginHudSnap(dragSnapper, dragged, grabbed)
                                        Snapshot.withMutableSnapshot {
                                            dragOffsetX = cursorX * s - grabbed.x
                                            dragOffsetY = cursorY * s - grabbed.y
                                            isDragging = true
                                            draggedHud = grabbed
                                            draggedGroup = dragged
                                            dragStarts = dragged.associateWith { it.x to it.y }
                                            selectedHuds = dragged
                                            hoveredHud = grabbed
                                            closeLibrary()
                                        }
                                    } catch (e: Throwable) {
                                        LOGGER.error("Failed to drag HUD preset ${preset.id} out of the library", e)
                                    }
                                },
                                onPresetClick = ::addPresetFromLibrary,
                            )
                        }
                        IslandFooter(
                            if (controllerMode) {
                                translated("oneconfig.hud.island.library_hint_controller", "Press A on a HUD to add it to the middle of the screen")
                            } else {
                                translated("oneconfig.hud.island.library_hint", "Click a HUD to add it, or drag it where you want it")
                            },
                            if (providers.any(::isPlaced)) translated("oneconfig.hud.island.placed_hint", "Faded HUDs are on screen and can only be added once") else null,
                        )
                    }

                    islandSearchOpen -> {
                        EscapeCloses { leaveIsland { closeIslandSearch() } }
                        IslandFieldRow(onClose = { leaveIsland { closeIslandSearch() } }) {
                            SearchBar(
                                islandQuery,
                                {
                                    if (it != islandQuery) islandSubmitted = null
                                    islandQuery = it
                                },
                                translated("oneconfig.hud.island.search_placeholder", "Search HUDs, mods and settings"),
                                islandSearchFocus,
                                { islandSearchFocus = false },
                                Modifier.weight(1f),
                                onSubmit = { islandSubmitted = islandQuery },
                            )
                        }
                        IslandSearchResults(
                            islandQuery,
                            providers,
                            ::hudLabel,
                            submittedQuery = islandSubmitted,
                            onSubmitHandled = { islandSubmitted = null },
                            onHud = { hud ->
                                closeIslandSearch()
                                addOrSelectFromLibrary(hud)
                            },
                            onHudMod = { hud ->
                                closeIslandSearch()
                                val existing = hud.takeIf { it in HudManager.activeInstances } ?: instancesOf(hud).firstOrNull()
                                if (existing == null) {
                                    addOrSelectFromLibrary(hud)
                                } else {
                                    UiSounds.play(UiSoundEvent.HUD_SELECT)
                                    Snapshot.withMutableSnapshot {
                                        selectedHuds = unitOf(existing, null)
                                    }
                                }
                            },
                            onPreset = { preset ->
                                Snapshot.withMutableSnapshot {
                                    closeIslandSearch()
                                    libraryFilter = LibraryFilter.All
                                    libraryModIntent = null
                                    libraryOtherIntent = false
                                    searchText = preset.name
                                    libraryVisible = true
                                    searchFocusTarget = StudioSearch.Library
                                }
                            },
                            modifier = Modifier.heightIn(max = 360.dp),
                        )
                    }

                    draggingHud != null -> {
                        dragTick
                        val bounds = boundsOf(draggedGroup.ifEmpty { setOf(draggingHud) })
                        IslandDragRow(
                            IslandDragInfo(
                                islandTitle(draggingHud),
                                bounds?.x?.roundToInt() ?: 0,
                                bounds?.y?.roundToInt() ?: 0,
                                listOf(
                                    translated("oneconfig.hud.island.alt", "Alt") to translated("oneconfig.hud.island.stop_snapping", "Stop snapping"),
                                    "G" to if (HudEditorViewport.gridEnabled) {
                                        translated("oneconfig.hud.island.hide_grid", "Hide grid")
                                    } else {
                                        translated("oneconfig.hud.island.show_grid", "Show grid")
                                    },
                                    "V" to if (HudEditorViewport.vanillaGhostsEnabled) {
                                        translated("oneconfig.hud.island.hide_vanilla", "Hide vanilla HUD")
                                    } else {
                                        translated("oneconfig.hud.island.show_vanilla", "Show vanilla HUD")
                                    },
                                ),
                            ),
                        )
                    }

                    islandTarget != null -> {
                        val unit = unitOf(islandTarget, enteredGroup)
                        val mod = islandTarget.configId?.let(::modNameFor)
                        IslandHudRow(
                            IslandHudInfo(
                                title = islandTitle(islandTarget),
                                subtitle = mod,
                                hidden = unit.all { it.hidden },
                                canDelete = unit.any { it.canDelete() },
                            ),
                            onSettings = {
                                Snapshot.withMutableSnapshot {
                                    val inLargerSelection = selectedHuds.size > unit.size && selectedHuds.containsAll(unit)
                                    if (!inLargerSelection) selectedHuds = unit
                                    panelOpen = true
                                }
                                if (Controllers.isActive) panelFocusRequests++
                            },
                            onToggleHidden = {
                                Snapshot.withMutableSnapshot {
                                    val hide = unit.any { !it.hidden }
                                    unit.forEach { it.hidden = hide }
                                }
                            },
                            onDelete = {
                                leaveIsland {
                                    deleteHuds(unit)
                                }
                            },
                            onCollapse = { leaveIsland(::collapseIsland) },
                        )
                    }

                    else -> {
                        IslandIdleRow(
                            onAdd = {
                                Snapshot.withMutableSnapshot {
                                    closeIslandSearch()
                                    libraryVisible = true
                                    searchFocusTarget = StudioSearch.Library
                                }
                            },
                            onSearch = {
                                Snapshot.withMutableSnapshot {
                                    islandSearchOpen = true
                                    islandSearchFocus = true
                                }
                            },
                            onPreferences = ::openPreferencesPage,
                            onCollapse = { leaveIsland(::collapseIsland) },
                        )
                    }
                }
            }
        }

        var lastTourStep by remember { mutableStateOf(HudTourStep.entries.first()) }
        if (shortcutsOpen) HudShortcutsDialog { shortcutsOpen = false }

        tourStep?.let { lastTourStep = it }
        AnimatedVisibility(
            visible = tourStep != null,
            modifier = Modifier.fillMaxSize(),
            enter = Motion.enter(fadeIn()),
            exit = Motion.exit(fadeOut()),
        ) {
            DisposableEffect(Unit) {
                onDispose {
                    chromeRects.remove(CHROME_TOUR)
                    chromeRects.remove(CHROME_TOUR_CARD)
                }
            }
            LaunchedEffect(tourBlocksEditor, tourStep == null) {
                if (!tourBlocksEditor) chromeRects.remove(CHROME_TOUR)
                if (tourStep == null) chromeRects.remove(CHROME_TOUR_CARD)
            }
            LaunchedEffect(tourBlocksEditor, controllerMode, tourHasFocus) {
                if (!tourBlocksEditor || !controllerMode || tourHasFocus) return@LaunchedEffect
                withFrameNanos { }
                runCatching { tourFocusRequester.requestFocus() }
            }
            val mcToScreen = Platform.screen().mcToScreenScale()
            val tourHudRect = tourHud?.let { hudBounds(it) }?.let { b ->
                Rect(b.x, b.y, b.x + b.width, b.y + b.height).scaled(mcToScreen)
            }
            var tourMenuSize by remember { mutableStateOf(IntSize.Zero) }
            val tourMenuGap = with(densityObj) { 8.dp.toPx() }
            val tourMenuRect = if (lastTourStep.focus == HudTourFocus.AnchorMenu && tourHudRect != null) {
                tourMenuRect(tourHudRect, tourMenuSize, rootSize, tourMenuGap)
            } else {
                null
            }
            val focusRect = when (lastTourStep.focus) {
                HudTourFocus.None -> null
                HudTourFocus.Library -> chromeRects[CHROME_LIBRARY]
                HudTourFocus.Panel -> chromeRects[CHROME_SETTINGS_PANEL]
                HudTourFocus.Hud -> tourHudRect
                HudTourFocus.AnchorMenu -> tourHudRect?.let { hudRect ->
                    tourMenuRect?.takeIf { tourMenuSize != IntSize.Zero }?.let { hudRect.including(it) } ?: hudRect
                }
            }
            val previewHud = tourHud
            if (tourStep?.focus == HudTourFocus.AnchorMenu && previewHud != null && tourMenuRect != null) {
                HudCanvasResetMenu(
                    hud = previewHud,
                    expanded = true,
                    offset = IntOffset(tourMenuRect.left.roundToInt(), tourMenuRect.top.roundToInt()),
                    onDismiss = {},
                    targets = listOf(previewHud),
                    preview = true,
                    onMeasured = { tourMenuSize = it },
                )
            }
            val tourTask = if (!lastTourStep.interactive) {
                null
            } else when {
                tourTaskDone -> tourString("${lastTourStep.id}.task_done")
                !tourMergePairExists -> tourString("${lastTourStep.id}.task_add")
                else -> tourString("${lastTourStep.id}.task")
            }
            val mergeHint by remember {
                derivedStateOf {
                    if (tourStep?.interactive == true && !tourTaskDone && !isDragging) {
                        HudEditorViewport.observe()
                        HudManager.instancesRevision.intValue.let {
                            tourMergeHint(Platform.screen().mcToScreenScale())
                        }
                    } else {
                        null
                    }
                }
            }
            val libraryRect = listOfNotNull(chromeRects[CHROME_LIBRARY], chromeRects[CHROME_LIBRARY_ICONS])
                .reduceOrNull { a, b -> a.including(b) }
            HudTourOverlay(
                step = lastTourStep,
                focus = focusRect,
                task = tourTask,
                taskDone = tourTaskDone,
                dragHint = mergeHint,
                avoid = libraryRect,
                modifier = Modifier
                    .onFocusChanged { tourHasFocus = it.hasFocus }
                    .then(if (tourBlocksEditor) Modifier.chromeBlocker(CHROME_TOUR).controllerFocusScope() else Modifier),
                cardModifier = if (tourStep != null) Modifier.chromeBlocker(CHROME_TOUR_CARD) else Modifier,
                nextModifier = Modifier.focusRequester(tourFocusRequester),
                onBack = { moveTour(-1) },
                onNext = { moveTour(1) },
                onSkip = { endTour() },
            )
        }
    }
}

internal fun canDuplicateHud(hud: Hud?): Boolean =
    hud != null && hud.isReal && (HudManager.getProvider(hud::class.java)?.multipleInstancesAllowed() == true)

internal fun duplicateHud(
    copied: Hud?,
    anchor: Hud? = null,
    offset: Float = 32f,
    mcPosition: Offset? = null,
): Hud? {
    if (copied == null) return null
    val provider = HudManager.getProvider(copied::class.java) ?: return null
    if (!provider.multipleInstancesAllowed()) return null
    val fresh = try {
        provider.make()
    } catch (e: Exception) {
        LOGGER.warn("Failed to duplicate HUD {}", copied.title, e)
        return null
    }
    Snapshot.withMutableSnapshot {
        fresh.tree.overwrite(detachedValues(copied.tree), true, false, null)
        fresh.hidden = copied.hidden
        fresh.locked = copied.locked
        fresh.staticWidth = copied.staticWidth
        fresh.staticW = copied.staticW
        fresh.staticH = copied.staticH
        fresh.customScale = copied.customScale
        if (mcPosition != null) {
            val sw = HudManager.guiScreenWidth
            val sh = HudManager.guiScreenHeight
            val w = copied.scaledWidth
            val h = copied.scaledHeight
            fresh.renderedW = w
            fresh.renderedH = h
            fresh.setAbsolutePosition(
                (mcPosition.x - w / 2f).coerceIn(0f, maxOf(0f, sw - w)),
                (mcPosition.y - h / 2f).coerceIn(0f, maxOf(0f, sh - h)),
            )
        } else {
            val source = anchor ?: copied
            fresh.setAbsolutePosition(source.x + offset, source.y + offset)
        }
    }
    HudManager.addInstance(fresh)
    HudManager.markProviderKnown(fresh)
    HudManager.invalidate()
    return fresh
}

@Suppress("UNCHECKED_CAST")
private fun detachedValues(tree: Tree): Tree {
    val out = Tree(tree.id, null, null, null)
    for ((key, node) in tree.map) {
        when (node) {
            is Tree -> out.put(detachedValues(node))
            is Property<*> -> {
                if (node.type == Void::class.java) continue
                val value = node.get() ?: continue
                out.put(Properties.simple(key, null, null, Config.copyDefault(node.type, value), node.type as Class<Any?>))
            }
        }
    }
    return out
}

internal fun duplicateHudGroup(
    clipboard: List<Hud>,
    mcPosition: Offset? = null,
): List<Hud> {
    if (clipboard.isEmpty()) return emptyList()
    val viable = clipboard.filter(::canDuplicateHud)
    if (viable.isEmpty()) return emptyList()
    val sw = HudManager.guiScreenWidth
    val sh = HudManager.guiScreenHeight
    val groupBounds = viable.mapNotNull { hud -> hudBounds(hud) }
    if (groupBounds.isEmpty()) return emptyList()
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    for (b in groupBounds) {
        if (b.x < minX) minX = b.x
        if (b.y < minY) minY = b.y
        if (b.x + b.width > maxX) maxX = b.x + b.width
        if (b.y + b.height > maxY) maxY = b.y + b.height
    }
    val groupW = maxX - minX
    val groupH = maxY - minY
    val target = if (mcPosition != null) {
        Offset(
            (mcPosition.x - groupW / 2f).coerceIn(0f, maxOf(0f, sw - groupW)),
            (mcPosition.y - groupH / 2f).coerceIn(0f, maxOf(0f, sh - groupH)),
        )
    } else {
        Offset(minX + 32f, minY + 32f)
    }
    val groupPaths = HudGroups.pathsForCopies(viable)
    val pasted = mutableListOf<Hud>()
    val pastedFrom = mutableListOf<Hud>()
    for ((i, hud) in viable.withIndex()) {
        if (!canDuplicateHud(hud)) continue
        val bounds = hudBounds(hud) ?: continue
        val dx = bounds.x - minX
        val dy = bounds.y - minY
        val fresh = duplicateHud(hud, mcPosition = Offset.Zero) ?: continue
        val w = bounds.width
        val h = bounds.height
        fresh.renderedW = w
        fresh.renderedH = h
        val nx = (target.x + dx).coerceIn(0f, maxOf(0f, sw - w))
        val ny = (target.y + dy).coerceIn(0f, maxOf(0f, sh - h))
        Snapshot.withMutableSnapshot {
            fresh.groupPath = groupPaths[i]
            fresh.setAbsolutePosition(nx, ny)
        }
        pasted.add(fresh)
        pastedFrom.add(hud)
    }
    Snapshot.withMutableSnapshot { HudGroups.remapCopies(pastedFrom, pasted) }
    return pasted
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HudDragLayer(modifier: Modifier = Modifier) {
    val badgeRadius = hudBadgeRadius()
    val canvasColors = rememberStudioCanvasColors()
    HudEditorViewport.observe()
    val shellLayout = LocalShell.current.layout
    var hoveredHud by remember { mutableStateOf<Hud?>(null) }
    var draggedHud by remember { mutableStateOf<Hud?>(null) }
    var isDragging by remember { mutableStateOf(false) }
    var dragOffsetX by remember { mutableStateOf(0f) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    val dragSnapper = remember { HudDragSnapper() }
    var dragSet by remember { mutableStateOf<Set<Hud>>(emptySet()) }
    var dragStarts by remember { mutableStateOf<Map<Hud, Pair<Float, Float>>>(emptyMap()) }
    var lockedPressHud by remember { mutableStateOf<Hud?>(null) }
    var lockedPressOrigin by remember { mutableStateOf(Offset.Zero) }

    val densityObj = LocalDensity.current
    val densityFloat = densityObj.density
    val actionIconPx = with(densityObj) { 24.dp.toPx() }
    val actionBarGapPx = with(densityObj) { 8.dp.toPx() }

    fun endDrag() {
        val dropped = if (isDragging) dragSet else emptySet()
        Snapshot.withMutableSnapshot {
            if (dropped.isNotEmpty()) settleSnapEdges(dragSnapper, dragStarts.filterKeys { it in dropped })
            isDragging = false
            draggedHud = null
            dragSnapper.end()
            dragSet = emptySet()
            dragStarts = emptyMap()
            shellLayout.markHudDragging(false)
        }
        for (hud in dropped) hud.onEditorDragEnd()
    }

    fun overShell(px: Float, py: Float) = shellLayout.shellBounds?.contains(Offset(px, py)) == true

    /** The box the action bar for hovering [hud] hangs off and the bar, which is its whole group's when it is grouped */
    fun hoverBar(hud: Hud, mcToScreen: Float): Pair<HudBounds, HudActionBarLayout>? {
        val unit = unitOf(hud, null)
        val bounds = boundsOf(unit) ?: return null
        return bounds to hudActionBarLayout(bounds, actionBarIcons(unit, null), mcToScreen, actionIconPx, actionBarGapPx)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .safePointerEvent(PointerEventType.Press) { event ->
                if (event.changes.any { it.isConsumed }) return@safePointerEvent
                if (event.buttons.isSecondaryPressed) return@safePointerEvent
                val pos = event.changes.firstOrNull()?.position ?: return@safePointerEvent
                if (overShell(pos.x, pos.y)) return@safePointerEvent
                if (!isDragging) {
                    val actionTarget = hoveredHud
                    if (actionTarget != null &&
                        hoverBar(actionTarget, Platform.screen().mcToScreenScale())?.second?.contains(pos.x, pos.y) == true
                    ) return@safePointerEvent
                }
                val s = Platform.screen().screenToMcScale()
                val hit = orderedInstances().lastOrNull { !unitLocked(it, null) && hitTestHud(it, pos.x, pos.y) }
                val unit = hit?.let { unitOf(it, null) }
                if (hit == null || unit == null) {
                    orderedInstances().lastOrNull { hitTestHud(it, pos.x, pos.y) }?.let {
                        Snapshot.withMutableSnapshot {
                            lockedPressHud = it
                            lockedPressOrigin = pos
                        }
                    }
                    return@safePointerEvent
                }
                UiSounds.play(UiSoundEvent.HUD_DRAG_START)
                for (member in unit) member.onEditorDragStart()
                beginHudSnap(dragSnapper, unit, hit)
                Snapshot.withMutableSnapshot {
                    dragOffsetX = pos.x * s - hit.x
                    dragOffsetY = pos.y * s - hit.y
                    isDragging = true
                    draggedHud = hit
                    dragSet = unit
                    dragStarts = unit.associateWith { it.x to it.y }
                    hoveredHud = hit
                    shellLayout.markHudDragging(true)
                }
            }
            .safePointerEvent(PointerEventType.Move) { event ->
                val pos = event.changes.firstOrNull()?.position ?: return@safePointerEvent
                if (isDragging) {
                    if (event.changes.none { it.pressed }) {
                        endDrag()
                        return@safePointerEvent
                    }
                    val s = Platform.screen().screenToMcScale()
                    val hit = draggedHud ?: return@safePointerEvent
                    val start = dragStarts[hit] ?: return@safePointerEvent
                    beginHudSnap(dragSnapper, dragSet, hit, dragStarts, refresh = true)
                    val (dx, dy) = dragSnapper.move(
                        rawDx = pos.x * s - dragOffsetX - start.first,
                        rawDy = pos.y * s - dragOffsetY - start.second,
                        threshold = SNAP_DISTANCE_PX * s,
                        snapping = !event.keyboardModifiers.isAltPressed,
                        gridEnabled = HudEditorViewport.gridEnabled,
                    )
                    Snapshot.withMutableSnapshot {
                        HudGroups.moveFrom(dragSet, dragStarts, dx, dy)
                    }
                } else {
                    if (lockedPressHud != null) {
                        if (event.changes.none { it.pressed }) {
                            lockedPressHud = null
                        } else if ((pos - lockedPressOrigin).getDistance() > DRAG_SLOP_PX) {
                            lockedPressHud = null
                            notifyHudLocked()
                        }
                    }
                    // locked HUDs are hoverable so their lock toggle stays reachable but they never steal
                    // the hover from an unlocked HUD
                    val hit = if (overShell(pos.x, pos.y)) null else topHudAt(pos.x, pos.y)
                    val hovered = hoveredHud
                    val mcToScreen = Platform.screen().mcToScreenScale()
                    val hoveredBar = hovered?.let { hoverBar(it, mcToScreen) }
                    val overActionBar = hoveredBar?.let { (bounds, bar) ->
                        hitTestHudActionBarZone(bounds, bar, pos.x, pos.y, mcToScreen)
                    } == true
                    val inExpandedZone = hoveredBar?.let { (bounds, bar) ->
                        hitTestHudWithActionBar(bounds, bar, pos.x, pos.y, mcToScreen)
                    } == true
                    val next = when {
                        overShell(pos.x, pos.y) -> null
                        overActionBar -> hovered
                        hit != null -> hit
                        inExpandedZone -> hovered
                        else -> null
                    }
                    if (next !== hoveredHud) hoveredHud = next
                }
            }
            .safePointerEvent(PointerEventType.Release) {
                lockedPressHud = null
                if (isDragging) UiSounds.play(UiSoundEvent.HUD_DRAG_END)
                endDrag()
            }
            .drawWithContent {
                // HUD contents go under the children because the action bar is a child of this Box and
                // drawing it first would put it behind every HUD painted here
                HudEditorViewport.observe()
                val mcToScreen = Platform.screen().mcToScreenScale()
                drawHudContents(mcToScreen)
                if (HudEditorViewport.gridEnabled) drawHudGrid(HUD_GRID_SIZE, mcToScreen)
                for (hud in HudManager.activeInstances) {
                    val bounds = hudBounds(hud) ?: continue
                    val sx = bounds.x * mcToScreen
                    val sy = bounds.y * mcToScreen
                    val sw = bounds.width * mcToScreen
                    val sh = bounds.height * mcToScreen
                    val isBeingDragged = isDragging && hud in dragSet
                    val isHovered = hud === hoveredHud
                    if (hud.locked && !isBeingDragged) {
                        if (isHovered) {
                            drawRect(
                                color = canvasColors.locked,
                                topLeft = Offset(sx, sy),
                                size = Size(sw, sh),
                                style = Stroke(width = 1f, pathEffect = lockedHudDashEffect)
                            )
                        }
                        continue
                    }
                    if (isBeingDragged) {
                        drawRect(
                            color = canvasColors.selection.copy(alpha = DRAGGED_HUD_FILL_ALPHA),
                            topLeft = Offset(sx, sy),
                            size = Size(sw, sh),
                        )
                        drawSelectedHudBounds(bounds, mcToScreen, showHandles = false, badgeRadius = badgeRadius, colors = canvasColors)
                    } else if (hud.hidden) {
                        if (hud is LegacyHud) {
                            drawRect(
                                color = canvasColors.hiddenLegacyScrim,
                                topLeft = Offset(sx, sy),
                                size = Size(sw, sh),
                            )
                        }
                        drawRect(
                            color = if (isHovered) canvasColors.hoveredBox else canvasColors.hiddenBox,
                            topLeft = Offset(sx, sy),
                            size = Size(sw, sh),
                            style = Stroke(width = 1f, pathEffect = hiddenHudDashEffect)
                        )
                    } else {
                        drawRect(
                            color = if (isHovered) canvasColors.hoveredBox else canvasColors.idleBox,
                            topLeft = Offset(sx, sy),
                            size = Size(sw, sh),
                            style = Stroke(width = 1f)
                        )
                    }
                }
                if (isDragging) drawHudDragFeedback(dragSnapper.result, mcToScreen, badgeRadius)
                drawContent()
            }
    ) {
        val actionBarTarget = hoveredHud
        if (actionBarTarget != null && !isDragging) {
            val mcToScreen = Platform.screen().mcToScreenScale()
            val unit = unitOf(actionBarTarget, null)
            val bar = hoverBar(actionBarTarget, mcToScreen)
            val bounds = bar?.first
            val layout = bar?.second
            // HudDragLayer is composed outside OneConfigInterface's Theme scope so provide one for the
            // icons since IconButton reads LocalTheme
            if (bounds != null && bounds.width > 0f && bounds.height > 0f && layout != null) Theme {
                HudActionBar(
                    huds = unit.toList(),
                    layout = layout,
                    densityFloat = densityFloat,
                    actionIconPx = actionIconPx,
                    actionBarGapPx = actionBarGapPx,
                    chromeAlpha = 1f,
                    onDelete = {
                        val removed = unit.filter { it.canDelete() }
                        if (removed.isNotEmpty()) {
                            Snapshot.withMutableSnapshot {
                                hoveredHud = null
                                if (removed.any { it === draggedHud }) {
                                    draggedHud = null
                                    isDragging = false
                                    shellLayout.markHudDragging(false)
                                }
                                removed.forEach { HudManager.removeHud(it, delete = true) }
                            }
                        }
                    },
                ) {
                    HudManager.pendingSelection = actionBarTarget
                    HudManager.openEditor()
                }
            }
        }
    }
}

@Composable
private fun DesignStudioPanel(
    modifier: Modifier = Modifier,
    selectedHud: Hud?,
    selectedGroup: HudGroup?,
    /** Several HUDs which are not one group, which the panel shows the settings they share for */
    sharedHuds: List<Hud>,
    /** Steps out of the group being edited inside, or `null` when not editing inside one */
    onStepOut: (() -> Unit)?,
    onOpenGroupMember: (Set<Hud>) -> Unit,
    activeCategory: StudioCategory,
    onCategoryChange: (StudioCategory) -> Unit,
    searchFocusRequested: Boolean,
    onSearchFocused: () -> Unit,
    onBack: () -> Unit,
    onDragPanel: (Offset) -> Unit,
    onDragPanelEnd: () -> Unit,
    onTabResize: (from: IntSize, to: IntSize) -> Unit,
    searchText: String,
    onSearchChange: (String) -> Unit,
) {
    val theme = LocalTheme.current
    val legacyHasOptions = rememberHasHudOptions(selectedHud?.takeIf { it is LegacyHud }?.tree)
    val shared = selectedGroup == null && sharedHuds.size > 1
    val sharing = selectedGroup?.huds ?: sharedHuds.takeIf { shared }
    val categories = remember(selectedHud, selectedGroup, sharedHuds, legacyHasOptions) {
        StudioCategory.entries.filter {
            when {
                sharing != null -> it != StudioCategory.Style || SharedOptions.anyShared(SharedTab.Style, sharing)
                // hide settings tab for legacy HUDs that would leave it empty
                it == StudioCategory.Settings -> selectedHud !is LegacyHud || legacyHasOptions || selectedHud.hasVisibilityKeyMode()
                it == StudioCategory.Style -> selectedHud !is LegacyHud
                else -> true
            }
        }
    }
    val shownCategory = activeCategory.takeIf { it in categories } ?: categories.first()
    LaunchedEffect(shownCategory) { onCategoryChange(shownCategory) }
    val query = searchText.trim()
    val view: Any? = selectedGroup ?: if (shared) "shared" else selectedHud
    val instancesRevision = HudManager.instancesRevision.intValue
    val titleText = remember(selectedHud, selectedGroup, sharedHuds, instancesRevision) {
        when {
            selectedGroup != null -> hudGroupLabel(selectedGroup)
            shared -> "${sharedHuds.size} HUDs"
            else -> selectedHud?.let { localizedLabel(it.title) }
        }
    }
    val title = remember(titleText) { titleText?.asStyledLabel() }
    val subtitle = remember(selectedHud, selectedGroup, sharedHuds, titleText, instancesRevision) {
        val text = when {
            selectedGroup != null -> {
                val count = selectedGroup.huds.size
                val ancestors = generateSequence(selectedGroup.parent) { it.parent }.toList().asReversed()
                (ancestors.map(::hudGroupLabel) + "Group · $count HUD${if (count == 1) "" else "s"}").joinToString(" › ")
            }
            shared -> "Shared settings"
            else -> selectedHud?.let { hud ->
                val modName = hud.configId?.let(::modNameFor)?.takeIf { it != titleText }
                (HudGroups.chainOf(hud).map(::hudGroupLabel) + listOfNotNull(modName)).joinToString(" › ").ifEmpty { null }
            }
        }
        text?.asStyledLabel()
    }
    Box(
        modifier = Modifier
            .width(500.dp)
            .padding(16.dp)
            .then(modifier)
            .studioSurface(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val titleInteraction = remember { MutableInteractionSource() }
            val titleHovered by titleInteraction.collectIsHoveredAsState()
            var titleDragging by remember { mutableStateOf(false) }
            val handleAlpha by Motion.animateFloatAsState(if (titleHovered || titleDragging) 1f else 0.65f, label = "panelHandleAlpha")
            PanelHeader(
                title ?: AnnotatedString(translated("oneconfig.hud", "HUD")),
                modifier = Modifier
                    .fillMaxWidth()
                    .hoverable(titleInteraction)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { titleDragging = true },
                            onDragEnd = {
                                titleDragging = false
                                onDragPanelEnd()
                            },
                            onDragCancel = {
                                titleDragging = false
                                onDragPanelEnd()
                            },
                        ) { change, dragAmount ->
                            change.consume()
                            onDragPanel(dragAmount)
                        }
                    }
                    .padding(start = StudioPanelGutter, top = StudioPanelGutter, end = StudioPanelGutter, bottom = 12.dp),
                subtitle = subtitle,
                onClose = onBack,
                closeLabel = translated("oneconfig.button.close", "Close"),
                leading = {
                    // sized to the icon's dots rather than its padded box so they line up with the tabs below
                    Box(
                        modifier = Modifier
                            .size(10.5.dp, 15.dp)
                            .controllerAdjust(enabled = isControllerMode(), step = PANEL_NUDGE_PX) { delta ->
                                onDragPanel(delta)
                                onDragPanelEnd()
                            },
                    ) {
                        Icon(
                            "dots-grid",
                            color = theme.textColor,
                            modifier = Modifier
                                .requiredSize(28.dp)
                                .graphicsLayer { alpha = handleAlpha },
                        )
                    }
                },
                actions = {
                    if (onStepOut != null) KitIconButton("left-arrow", translated("oneconfig.hud.step_out", "Back"), onStepOut)
                },
            )
            var searchOpen by remember { mutableStateOf(false) }
            var focusSearch by remember { mutableStateOf(false) }
            LaunchedEffect(searchFocusRequested) {
                if (searchFocusRequested) searchOpen = true
            }
            // 0 shows the tabs and 1 the whole field, which grows out of the search button in between
            val searchProgress by animateFloatAsState(
                if (searchOpen) 1f else 0f,
                tween(if (Motion.reduced) Motion.standard else 220, easing = FastOutSlowInEasing),
            )
            Box(modifier = Modifier.fillMaxWidth().padding(start = StudioPanelGutter, end = StudioPanelGutter, bottom = 16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        // gone before the growing field reaches them and back once the shrinking one has passed
                        .graphicsLayer {
                            alpha = if (Motion.reduced) 1f - searchProgress
                            else ((0.3f - searchProgress) / 0.25f).coerceIn(0f, 1f)
                        },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (categories.size > 1) {
                        TabStrip(
                            categories.map { StripTab(it, translated("oneconfig.hud.tab.${it.name.lowercase()}", it.title)) },
                            shownCategory,
                            onCategoryChange,
                            Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    SearchToggle(Modifier.fillMaxHeight().aspectRatio(1f).graphicsLayer { alpha = if (searchProgress > 0f) 0f else 1f }) {
                        searchOpen = true
                        focusSearch = true
                    }
                }
                if (searchProgress > 0f) BoxWithConstraints(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                    SearchBar(
                        searchText,
                        onSearchChange,
                        translated("oneconfig.hud.panel.search", "Search settings..."),
                        focusRequested = focusSearch || searchFocusRequested,
                        onFocused = {
                            focusSearch = false
                            onSearchFocused()
                        },
                        modifier = Modifier
                            .width(if (Motion.reduced) maxWidth else lerp(maxHeight, maxWidth, searchProgress))
                            .fillMaxHeight()
                            .clip(theme.shapes.field)
                            .graphicsLayer { if (Motion.reduced) alpha = searchProgress },
                        onDismiss = {
                            onSearchChange("")
                            searchOpen = false
                        },
                        showClear = searchProgress >= 1f,
                    )
                }
            }
            Box(modifier = Modifier.weight(1f, fill = false).padding(bottom = StudioPanelGutter)) {
                AnimatedContent(
                    targetState = shownCategory,
                    // keeps the sliding tabs inside the panel instead of drawing over its edges
                    modifier = Modifier.clipToBounds(),
                    transitionSpec = {
                        ContentSlide.tabSwitch(forward = targetState.ordinal > initialState.ordinal) using SizeTransform { from, to ->
                            onTabResize(from, to)
                            Motion.finiteSpec(spring(stiffness = PANEL_RESIZE_STIFFNESS, visibilityThreshold = IntSize.VisibilityThreshold))
                        }
                    },
                ) { category ->
                    val panelScrollState = key(view) { rememberScrollState() }
                    ScrollContainer(panelScrollState) {
                        SectionStack(Modifier.fillMaxWidth().padding(start = StudioPanelGutter)) {
                            // like the main config screen, a search spans every category rather than only the open one
                            categories.forEach {
                                if (query.isNotEmpty() || it == category) when (it) {
                                    StudioCategory.Settings -> when {
                                        selectedGroup != null -> GroupSettings(selectedGroup, query, onOpenGroupMember)
                                        shared -> SharedSettings(sharedHuds, query)
                                        else -> Settings(selectedHud, query)
                                    }
                                    StudioCategory.Style -> when {
                                        selectedGroup != null -> SharedStyle(selectedGroup.huds, query, selectedGroup)
                                        shared -> SharedStyle(sharedHuds, query)
                                        else -> Style(selectedHud, query)
                                    }
                                    StudioCategory.Layout -> when {
                                        selectedGroup != null -> SharedLayout(selectedGroup.huds, query, selectedGroup)
                                        shared -> SharedLayout(sharedHuds, query)
                                        else -> Layout(selectedHud, query)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchToggle(modifier: Modifier, onClick: () -> Unit) {
    KitIconButton(
        "search",
        translated("oneconfig.hud.panel.search_button", "Search settings"),
        onClick,
        modifier,
        style = IconButtonStyle.Framed,
        tooltip = null,
    )
}

@Composable
private fun rememberHudSearchResults(providers: List<Hud>, query: String): List<Pair<String?, List<HudLibraryEntry>>>? {
    var results by remember { mutableStateOf<List<Pair<String?, List<HudLibraryEntry>>>?>(null) }
    LaunchedEffect(providers, query, SearchCorpus.revision) {
        results = if (query.isBlank()) null
        else withContext(Dispatchers.Default) {
            val known = providers.toHashSet()
            SearchCorpus.searchGrouped(query, setOf(SearchScope.Huds)) { libraryEntryOf(it.payload)?.configId }
                .map { (modId, documents) ->
                    modId to documents.mapNotNull { document ->
                        libraryEntryOf(document.payload)?.takeIf { it !is HudLibraryEntry.Single || it.hud in known }
                    }
                }
                .filter { (_, entries) -> entries.isNotEmpty() }
        }
    }
    return results.takeUnless { query.isBlank() }
}

private fun libraryEntryOf(payload: Any?): HudLibraryEntry? = when (payload) {
    is Hud -> HudLibraryEntry.Single(payload)
    is HudPreset -> presetEntry(payload)
    else -> null
}

/** One mod's worth of addable HUDs as shown in the continuous library list */
private val Hud.addableToLibrary: Boolean
    get() = multipleInstancesAllowed() || !HudManager.hasHudOfType(this::class.java)

private val StudioPanelGutter = 16.dp
private val FILTER_BAR_RADIUS = 2.dp

/** The blurred page tinted card the editor's panel, HUD library and mod list float on, like the main screen's page */
@Composable
private fun Modifier.studioSurface(): Modifier {
    return islandGlass(LocalTheme.current.backgroundShape)
}

/** Stacks sections 8dp apart, leaving out the empty ones a search lays out so they add no gap */
@Composable
private fun SectionStack(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val gap = 8.dp.roundToPx()
        val shown = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }.filter { it.height > 0 }
        val height = shown.sumOf { it.height } + gap * (shown.size - 1).coerceAtLeast(0)
        layout(constraints.maxWidth, height.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var y = 0
            for (placeable in shown) {
                placeable.place(0, y)
                y += placeable.height + gap
            }
        }
    }
}

private class HudLibrarySection(val modId: String?, val title: String, val entries: List<HudLibraryEntry>)

private sealed interface HudLibraryEntry {
    data class Single(val hud: Hud) : HudLibraryEntry
    data class Preset(val preset: HudPreset, val members: List<Hud>) : HudLibraryEntry
}

private fun presetEntry(preset: HudPreset) =
    HudLibraryEntry.Preset(preset, HudGroups.providersOf(preset))

private val HudLibraryEntry.configId: String?
    get() = when (this) {
        is HudLibraryEntry.Single -> hud.configId
        is HudLibraryEntry.Preset -> preset.libraryConfigId
    }

private val HudLibraryEntry.addable: Boolean
    get() = when (this) {
        is HudLibraryEntry.Single -> hud.addableToLibrary
        is HudLibraryEntry.Preset -> HudGroups.canAdd(preset)
    }

private val HudLibraryEntry.Preset.alwaysRedraw: Boolean get() = members.any { it.alwaysRedraw }

/** Map key for a section since the catch-all section has no mod id */
private fun librarySectionKey(modId: String?): String = modId ?: ""

private fun libraryIconFor(modId: String?): String =
    modId?.let { HudManager.iconFor(it) ?: ConfigRegistry.findById(it)?.icon } ?: "qol"

private val LIBRARY_HEADER_HEIGHT = 16.dp

private data class HudLibraryRowKey(val section: String, val first: HudLibraryEntry)
private data class HudLibraryRow(val entries: List<HudLibraryEntry>, val height: Int, val widths: List<Int>)

private data class HudLibraryItem(
    val section: HudLibrarySection,
    val row: HudLibraryRow?,
    val height: Int,
    val bottomPadding: Dp = 0.dp,
) {
    val key: Any = row?.let { HudLibraryRowKey(librarySectionKey(section.modId), it.entries.first()) }
        ?: "header:${librarySectionKey(section.modId)}"
}

private data class HudPreviewGeometry(
    val size: DpSize,
    val scale: Float,
    val cardSize: DpSize,
    val parts: List<HudPresetPart> = emptyList(),
)

private data class HudLibraryLayout(
    val items: List<HudLibraryItem>,
    val sectionIndexes: Map<String, Int>,
    val measured: Boolean,
    val previews: Map<Hud, HudPreviewState>,
    val geometry: Map<HudLibraryEntry, HudPreviewGeometry>,
)

private data class HudLibraryScrollMetrics(
    val itemOffsets: List<Int>,
    val contentHeight: Int,
)

private fun hudLibraryScrollMetrics(
    items: List<HudLibraryItem>,
    spacing: Int,
): HudLibraryScrollMetrics {
    val offsets = ArrayList<Int>()
    var height = 0
    items.forEach { item ->
        offsets.add(height)
        height += item.height + spacing
    }
    if (offsets.isNotEmpty()) height -= spacing
    return HudLibraryScrollMetrics(offsets, height)
}

private class HudLibraryScrollbarAdapter(
    private val state: LazyListState,
    private val metrics: HudLibraryScrollMetrics,
    viewportHeight: Int,
) : ScrollbarAdapter {
    override val contentSize = metrics.contentHeight.toDouble()
    override val viewportSize = viewportHeight.toDouble()
    private val maxOffset get() = (contentSize - viewportSize).coerceAtLeast(0.0)

    override val scrollOffset
        get() = ((metrics.itemOffsets.getOrNull(state.firstVisibleItemIndex) ?: 0).toDouble() +
            state.firstVisibleItemScrollOffset).coerceIn(0.0, maxOffset)

    override suspend fun scrollTo(scrollOffset: Double) {
        if (metrics.itemOffsets.isEmpty()) return
        val target = scrollOffset.coerceIn(0.0, maxOffset).roundToInt()
        val index = metrics.itemOffsets.binarySearch(target).let { if (it >= 0) it else (-it - 2) }
        state.scrollToItem(index, target - metrics.itemOffsets[index])
    }
}

@Composable
private fun HudLibraryHeader(section: HudLibrarySection, active: Boolean) {
    val theme = LocalTheme.current
    val textColor by Motion.animateColorAsState(
        if (active) theme.textColor else theme.textColorSecondary,
        tween(150),
        label = "libraryHeaderText",
    )
    Row(
        modifier = Modifier.fillMaxWidth().height(LIBRARY_HEADER_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(libraryIconFor(section.modId), modifier = Modifier.size(16.dp), color = theme.textColorSecondary)
        Text(
            section.title,
            color = textColor,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val ROW_HEIGHT_TOLERANCE = 0.6f
private const val MAX_CARD_STRETCH = 1.35f

private fun packHudLibraryRows(
    entries: List<HudLibraryEntry>,
    sizes: Map<HudLibraryEntry, IntSize>,
    availableWidth: Int,
    spacing: Int,
): List<HudLibraryRow> {
    val rows = ArrayList<MutableList<HudLibraryEntry>>()
    val rowWidths = ArrayList<Int>()
    val rowHeights = ArrayList<Int>()
    for (entry in entries.filter { it in sizes }.sortedByDescending { sizes.getValue(it).height }) {
        val size = sizes.getValue(entry)
        val index = rows.indices.firstOrNull {
            rowWidths[it] + spacing + size.width <= availableWidth && size.height >= rowHeights[it] * ROW_HEIGHT_TOLERANCE
        }
        if (index == null) {
            rows.add(mutableListOf(entry))
            rowWidths.add(size.width)
            rowHeights.add(size.height)
        } else {
            rows[index].add(entry)
            rowWidths[index] += spacing + size.width
        }
    }
    return rows.mapIndexed { i, row ->
        val natural = row.map { sizes.getValue(it).width }
        val stretch = ((availableWidth - spacing * (row.size - 1)).toFloat() / natural.sum()).coerceIn(1f, MAX_CARD_STRETCH)
        HudLibraryRow(row, rowHeights[i], natural.map { (it * stretch).toInt() })
    }
}

@Composable
private fun rememberHudLibraryLayout(sections: List<HudLibrarySection>, maxCardWidth: Dp): HudLibraryLayout {
    val density = LocalDensity.current
    // Create preview state up front for packing, only visible cards are composed
    val previews = HashMap<Hud, HudPreviewState>()
    val providers = sections.flatMap { it.entries }.flatMapTo(LinkedHashSet()) { entry ->
        when (entry) {
            is HudLibraryEntry.Single -> listOf(entry.hud)
            is HudLibraryEntry.Preset -> entry.members
        }
    }
    for (hud in providers) {
        if (hud !is LegacyHud) previews[hud] = key(hud) { rememberHudPreview(hud) }
    }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = PolyTheme.typography.caption.fontSize, fontFamily = LocalTheme.current.typography.family).fontSized(density)
    // Preview dimensions can arrive after composition, repack only when sizes or layout inputs change
    return remember(sections, previews, maxCardWidth, density, textMeasurer, labelStyle) {
        derivedStateOf {
            val sizes = HashMap<HudLibraryEntry, IntSize>()
            val geometry = HashMap<HudLibraryEntry, HudPreviewGeometry>()
            fun textWidth(text: String) = with(density) { textMeasurer.measure(text, labelStyle).size.width.toDp() }
            for (section in sections) {
                for (entry in section.entries) {
                    val built = when (entry) {
                        is HudLibraryEntry.Single -> singleGeometry(entry.hud, previews, maxCardWidth, density.density) { textWidth(hudLabel(entry.hud)) }
                        is HudLibraryEntry.Preset -> presetGeometry(entry, previews, maxCardWidth, density.density) {
                            textWidth(entry.preset.name) + textWidth(presetCountLabel(entry)) + PRESET_LABEL_EXTRA
                        }
                    } ?: continue
                    geometry[entry] = built
                    sizes[entry] = with(density) { IntSize(built.cardSize.width.roundToPx(), built.cardSize.height.roundToPx()) }
                }
            }
            val items = with(density) {
                buildList {
                    sections.forEachIndexed { sectionIndex, section ->
                        add(HudLibraryItem(section, null, LIBRARY_HEADER_HEIGHT.roundToPx()))
                        val (presets, singles) = section.entries.partition { it is HudLibraryEntry.Preset }
                        val rows = packHudLibraryRows(presets, sizes, maxCardWidth.roundToPx(), 10.dp.roundToPx()) +
                            packHudLibraryRows(singles, sizes, maxCardWidth.roundToPx(), 10.dp.roundToPx())
                        rows.forEachIndexed { rowIndex, row ->
                            val padding = if (rowIndex == rows.lastIndex && sectionIndex < sections.lastIndex) 6.dp else 0.dp
                            add(HudLibraryItem(section, row, row.height + padding.roundToPx(), padding))
                        }
                    }
                }
            }
            val indexes = items.mapIndexedNotNull { index, item ->
                if (item.row == null) librarySectionKey(item.section.modId) to index else null
            }.toMap()
            HudLibraryLayout(items, indexes, previews.values.all { it.measured }, previews, geometry)
        }
    }.value
}

private fun singleGeometry(
    hud: Hud,
    previews: Map<Hud, HudPreviewState>,
    maxCardWidth: Dp,
    density: Float,
    labelWidth: () -> Dp,
): HudPreviewGeometry? {
    val (naturalW, naturalH) = if (hud is LegacyHud) {
        val (minW, minH) = hud.minimumSize()
        (if (minW > 0f) minW else LEGACY_PREVIEW_FALLBACK_SIZE) to
                (if (minH > 0f) minH else LEGACY_PREVIEW_FALLBACK_SIZE)
    } else previews.getValue(hud).let { it.naturalWidth to it.naturalHeight }
    if (naturalW <= 0f || naturalH <= 0f) return null
    val scale = previewScaleFor(naturalW, naturalH, maxCardWidth, density)
    val size = previewCardSize(naturalW, naturalH, scale, maxCardWidth, density, hud is LegacyHud)
    val cardSize = if (hud is LegacyHud) size else {
        DpSize(
            maxOf(size.width, labelWidth() + PREVIEW_CARD_PADDING * 2).coerceAtMost(maxCardWidth),
            size.height + HUD_LABEL_HEIGHT,
        )
    }
    return HudPreviewGeometry(size, scale, cardSize)
}

private fun presetGeometry(
    entry: HudLibraryEntry.Preset,
    previews: Map<Hud, HudPreviewState>,
    maxCardWidth: Dp,
    density: Float,
    labelWidth: () -> Dp,
): HudPreviewGeometry? {
    val states = entry.members.map { previews.getValue(it) }
    if (states.any { !it.measured }) return null
    val scales = entry.members.map { it.effectiveScale }
    val sizes = states.indices.map {
        if (states[it].ready) states[it].naturalWidth * scales[it] to states[it].naturalHeight * scales[it]
        else HudGroups.estimatedSize(entry.members[it], null)
    }
    val positions = HudGroups.presetLayout(entry.preset, entry.members, sizes)
    val left = positions.minOf { it.first }
    val top = positions.minOf { it.second }
    val width = positions.indices.maxOf { positions[it].first + sizes[it].first } - left
    val height = positions.indices.maxOf { positions[it].second + sizes[it].second } - top
    val scale = previewScaleFor(width, height, maxCardWidth, density)
    val size = previewCardSize(width, height, scale, maxCardWidth, density, false)
    val cardSize = DpSize(
        maxOf(size.width, labelWidth() + PREVIEW_CARD_PADDING * 2).coerceAtMost(maxCardWidth),
        size.height + HUD_LABEL_HEIGHT,
    )
    val parts = states.indices.map { HudPresetPart(states[it], positions[it].first - left, positions[it].second - top, scales[it]) }
    return HudPreviewGeometry(size, scale, cardSize, parts)
}

@Composable
private fun HudLibraryPanel(
    modifier: Modifier = Modifier,
    searchText: String,
    onSearchChange: (String) -> Unit,
    searchFocusRequested: Boolean,
    onSearchFocused: () -> Unit,
    onClose: () -> Unit,
    sections: List<HudLibrarySection>,
    suggestEvergreenHud: Boolean,
    activeModId: String?,
    scrollState: LazyListState,
    onSectionIndexesChanged: (Map<String, Int>) -> Unit,
    pendingScroll: String?,
    onScrollComplete: (target: String, interrupted: Boolean) -> Unit,
    onDragStart: (Hud, Float, Float, Float, Float) -> Unit = { _, _, _, _, _ -> },
    onCardClick: (Hud) -> Unit = {},
    onPresetDragStart: (HudPreset, (Hud) -> Pair<Float, Float>?, Float, Float, Float, Float) -> Unit = { _, _, _, _, _, _ -> },
    onPresetClick: (HudPreset, (Hud) -> Pair<Float, Float>?) -> Unit = { _, _ -> },
    embedded: Boolean = false,
    isPlaced: (Hud) -> Boolean = { false },
) {
    val theme = LocalTheme.current
    Column(
        modifier = if (embedded) {
            Modifier.then(modifier).padding(top = 6.dp)
        } else {
            Modifier
                .size(401.dp, 481.dp)
                // the mod icon column normally supplies the gap to the screen edge
                .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = if (suggestEvergreenHud) 16.dp else 0.dp)
                .then(modifier)
                .studioSurface()
                .padding(vertical = StudioPanelGutter)
        },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!embedded) PanelHeader(
            translated("oneconfig.hud.library.title", "HUDs"),
            modifier = Modifier.fillMaxWidth().padding(horizontal = StudioPanelGutter),
            onClose = if (suggestEvergreenHud) null else onClose,
            closeLabel = translated("oneconfig.button.close", "Close"),
            actions = if (suggestEvergreenHud) null else {
                { SearchBar(searchText, onSearchChange, translated("oneconfig.hud.library.search", "Search HUDs..."), searchFocusRequested, onSearchFocused) }
            },
        )
        if (suggestEvergreenHud) {
            EvergreenHudSuggestion(Modifier.fillMaxWidth().weight(1f).padding(horizontal = StudioPanelGutter))
            return@Column
        }
        if (!embedded) Text(
            translated("oneconfig.hud.library.hint", "Click to add  ·  Drag to place it yourself"),
            modifier = Modifier.padding(horizontal = StudioPanelGutter),
            color = theme.textColorSecondary,
            fontSize = PolyTheme.typography.caption.fontSize,
        )
        Box(Modifier.fillMaxWidth().weight(1f)) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val maxCardWidth = maxWidth - StudioPanelGutter * 2
                val density = LocalDensity.current
                val (items, sectionIndexes, previewsMeasured, previews, geometry) = rememberHudLibraryLayout(sections, maxCardWidth)
                val completeScroll by rememberUpdatedState(onScrollComplete)
                val metrics = remember(items, density) {
                    with(density) {
                        hudLibraryScrollMetrics(items, 10.dp.roundToPx())
                    }
                }
                val scrollbarAdapter = remember(scrollState, metrics, constraints.maxHeight) {
                    HudLibraryScrollbarAdapter(scrollState, metrics, constraints.maxHeight)
                }
                SideEffect { onSectionIndexesChanged(sectionIndexes) }
                LaunchedEffect(pendingScroll, sectionIndexes, previewsMeasured, searchText, metrics, constraints.maxHeight) {
                    val target = pendingScroll ?: return@LaunchedEffect
                    if (!previewsMeasured) return@LaunchedEffect
                    val index = sectionIndexes[librarySectionKey(target)]
                    if (index == null) {
                        if (searchText.isEmpty()) completeScroll(target, false)
                        return@LaunchedEffect
                    }
                    try {
                        snapshotFlow { scrollState.layoutInfo.totalItemsCount }.first { it == metrics.itemOffsets.size }
                        val maxOffset = (metrics.contentHeight - constraints.maxHeight).coerceAtLeast(0)
                        val targetOffset = metrics.itemOffsets[index].coerceAtMost(maxOffset)
                        val distance = targetOffset - scrollbarAdapter.scrollOffset
                        if (Motion.reduced) scrollbarAdapter.scrollTo(targetOffset.toDouble())
                        else scrollState.animateScrollBy(distance.toFloat())
                    } catch (cancelled: CancellationException) {
                        if (currentCoroutineContext().isActive) completeScroll(target, true)
                        throw cancelled
                    }
                    completeScroll(target, false)
                }
                ScrollContainer(scrollState, Modifier.fillMaxSize(), gutter = StudioPanelGutter, adapter = scrollbarAdapter) {
                    LazyColumn(
                        state = scrollState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = StudioPanelGutter),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (sections.isEmpty()) {
                            item(key = "empty") {
                                EmptyState(
                                    title = translated("oneconfig.hud.library.empty", "No HUDs found"),
                                    modifier = Modifier.fillParentMaxWidth(),
                                    icon = "search",
                                )
                            }
                        }
                        items.forEach { libraryItem ->
                            item(key = libraryItem.key, contentType = if (libraryItem.row == null) "header" else "cards") {
                                val row = libraryItem.row
                                if (row == null) {
                                    HudLibraryHeader(libraryItem.section, active = libraryItem.section.modId == activeModId)
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .padding(bottom = libraryItem.bottomPadding)
                                            .height(with(density) { row.height.toDp() }),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        row.entries.forEachIndexed { i, entry ->
                                            key(entry) {
                                                val entryGeometry = geometry.getValue(entry)
                                                val cardModifier = Modifier.width(with(density) { row.widths[i].toDp() }).fillMaxHeight()
                                                when (entry) {
                                                    is HudLibraryEntry.Preset -> {
                                                        val natural = { hud: Hud -> previews[hud]?.takeIf { it.ready }?.let { it.naturalWidth to it.naturalHeight } }
                                                        PresetCardContent(
                                                            entry,
                                                            entryGeometry,
                                                            { sx, sy, lx, ly -> onPresetDragStart(entry.preset, natural, sx, sy, lx, ly) },
                                                            { onPresetClick(entry.preset, natural) },
                                                            cardModifier,
                                                        )
                                                    }
                                                    is HudLibraryEntry.Single -> if (entry.hud is LegacyHud) {
                                                        LegacyHudCardContent(entry.hud, entryGeometry, onDragStart, onCardClick, cardModifier, isPlaced(entry.hud))
                                                    } else {
                                                        ComposeHudCardContent(entry.hud, previews.getValue(entry.hud), entryGeometry, onDragStart, onCardClick, cardModifier, isPlaced(entry.hud))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EvergreenHudSuggestion(modifier: Modifier) {
    EmptyState(
        title = translated("oneconfig.hud.library.none_installed", "No HUDs installed"),
        modifier = modifier,
        icon = "hud",
        text = translated(
            "oneconfig.hud.library.evergreen_body",
            "Install EvergreenHUD for FPS, CPS, coordinates, ping, and many more HUDs.",
        ),
        action = {
            TextButton(
                text = translated("oneconfig.hud.library.evergreen_action", "Get EvergreenHUD"),
                icon = "external-link",
                onClick = { NetworkUtils.browseLink("https://modrinth.com/mod/evergreenhud") },
                style = ControlStyle.Primary,
                size = ControlSize.Compact,
            )
        },
    )
}

@Composable
private fun ModIconColumn(
    modifier: Modifier = Modifier,
    modIds: List<String>,
    activeModId: String?,
    libraryVisible: Boolean,
    onModClick: (String) -> Unit,
) {
    Column(
        modifier = modifier
            .studioSurface()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        modIds.forEach { modId ->
            ModFilterIcon(
                iconName = libraryIconFor(modId),
                label = remember(modId) { modNameFor(modId) ?: modId },
                selected = activeModId == modId && libraryVisible,
            ) { onModClick(modId) }
        }
    }
}

private const val PREVIEW_SCALE = 2f

private fun libraryCardMenu(configId: String?, addLabel: String, onAdd: () -> Unit): List<MenuEntry> = buildList {
    add(MenuAction(addLabel, onAdd, icon = "plus"))
    val config = ConfigRegistry.findById(configId ?: return@buildList) ?: return@buildList
    val onOpen = config.onOpen
    if (onOpen == null && config.source != ConfigSource.OC) return@buildList
    add(
        MenuAction(
            translated("oneconfig.hud.library.mod_settings", "Open mod settings"),
            { if (onOpen != null) onOpen() else OneConfigUI.open(OneConfigDestination.ModConfig(OneConfigPages.modConfig(configId))) },
            icon = "settings",
        ),
    )
}

@Composable
private fun BoxScope.HudCardAddOverlay(visible: Boolean) {
    val theme = LocalTheme.current
    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.matchParentSize(),
        enter = Motion.enter(fadeIn(Motion.tweenSpec())),
        exit = Motion.exit(fadeOut(Motion.tweenSpec())),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(theme.scrimColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon("plus", modifier = Modifier.size(20.dp), color = theme.onMedia)
        }
    }
}

private val PREVIEW_CARD_PADDING = 12.dp
private val HUD_LABEL_HEIGHT = 20.dp
private val PRESET_ICON_SIZE = 12.dp
private val PRESET_LABEL_GAP = 4.dp
private val PRESET_LABEL_EXTRA = PRESET_ICON_SIZE + PRESET_LABEL_GAP * 2

private fun presetCountLabel(entry: HudLibraryEntry.Preset): String =
    translated("oneconfig.hud.library.preset_count", "%d HUDs", entry.members.size)

private fun hudLabel(hud: Hud): String = localizedLabel(hud.title) ?: hud.title
private val PREVIEW_MAX_CARD_HEIGHT = 160.dp
private const val LEGACY_PREVIEW_FALLBACK_SIZE = 48f

private fun previewScaleFor(naturalW: Float, naturalH: Float, maxCardWidth: Dp, density: Float): Float {
    if (naturalW <= 0f || naturalH <= 0f) return PREVIEW_SCALE
    val availableW = (maxCardWidth - PREVIEW_CARD_PADDING * 2).value.coerceAtLeast(0f)
    val availableH = (PREVIEW_MAX_CARD_HEIGHT - PREVIEW_CARD_PADDING * 2).value
    return minOf(PREVIEW_SCALE, availableW * density / naturalW, availableH * density / naturalH)
        .coerceAtLeast(0.05f)
}

private fun previewCardSize(naturalW: Float, naturalH: Float, scale: Float, maxCardWidth: Dp, density: Float, legacy: Boolean): DpSize {
    val width = (naturalW * scale / density).dp + PREVIEW_CARD_PADDING * 2
    val height = (naturalH * scale / density).dp + PREVIEW_CARD_PADDING * 2
    return DpSize(
        (if (legacy) width.coerceAtLeast(72.dp) else width).coerceAtMost(maxCardWidth),
        if (legacy) height.coerceAtLeast(72.dp) else height,
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun HudLibraryCard(
    label: String,
    menu: () -> List<MenuEntry>,
    dragArea: DpSize,
    previewScale: Float,
    onDragStart: (Float, Float, Float, Float) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placed: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current.density
    val theme = LocalTheme.current
    val shape = theme.buttonShape

    var isHovered by remember { mutableStateOf(false) }
    val backgroundColor by animateAccentColorAsState(
        isHovered,
        if (isHovered) Accent else theme.popupBackground,
        animationSpec = tween(150)
    )
    var pressPos by remember { mutableStateOf<Offset?>(null) }
    var dragStarted by remember { mutableStateOf(false) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = modifier
            .onSizeChanged { cardSize = it }
            .background(backgroundColor, shape)
            .border(1.dp, theme.borderColor, shape)
            .contextMenu { menu() }
            .safePointerEvent(PointerEventType.Enter) { isHovered = true }
            .safePointerEvent(PointerEventType.Exit) {
                isHovered = false
                if (!dragStarted) pressPos = null
            }
            .safePointerEvent(PointerEventType.Press) { event ->
                if (event.buttons.isSecondaryPressed) return@safePointerEvent
                val pos = event.changes.firstOrNull()?.position
                if (pos != null) {
                    pressPos = pos
                    dragStarted = false
                }
            }
            .safePointerEvent(PointerEventType.Move) { event ->
                val pos = event.changes.firstOrNull()?.position ?: return@safePointerEvent
                val start = pressPos ?: return@safePointerEvent
                if (!placed && !dragStarted && event.changes.any { it.pressed }) {
                    val dx = pos.x - start.x
                    val dy = pos.y - start.y
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist > 8f) {
                        dragStarted = true
                        val paddingPx = PREVIEW_CARD_PADDING.value * density
                        val insetX = (cardSize.width - dragArea.width.value * density) / 2f + paddingPx
                        val insetY = (cardSize.height - dragArea.height.value * density) / 2f + paddingPx
                        val hudLocalX = ((start.x - insetX) / previewScale).coerceAtLeast(0f)
                        val hudLocalY = ((start.y - insetY) / previewScale).coerceAtLeast(0f)
                        onDragStart(pos.x, pos.y, hudLocalX, hudLocalY)
                        pressPos = null
                        isHovered = false
                    }
                }
            }
            .safePointerEvent(PointerEventType.Release) {
                pressPos = null
                dragStarted = false
            }
            .control(
                label,
                { if (!dragStarted) onClick() },
                role = A11yRole.Button,
                shape = shape,
                indication = false,
                sound = null,
            )
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.matchParentSize().graphicsLayer { alpha = if (placed) PLACED_CARD_ALPHA else 1f }, contentAlignment = Alignment.Center) {
            content()
        }
        if (placed) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(14.dp).background(theme.success, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon("tick", modifier = Modifier.size(10.dp), color = Color.White)
            }
        } else {
            HudCardAddOverlay(isHovered)
        }
    }
}

private const val PLACED_CARD_ALPHA = 0.55f

@Composable
private fun LegacyHudCardContent(
    hud: Hud,
    geometry: HudPreviewGeometry,
    onDragStart: (Hud, Float, Float, Float, Float) -> Unit,
    onCardClick: (Hud) -> Unit,
    modifier: Modifier,
    placed: Boolean = false,
) {
    val label = localizedLabel(hud.title) ?: translated("oneconfig.hud.legacy", "Legacy HUD")
    HudLibraryCard(
        label,
        { libraryCardMenu(hud.configId, translated("oneconfig.hud.library.add", "Add to screen")) { onCardClick(hud) } },
        geometry.size,
        geometry.scale,
        { sx, sy, lx, ly -> onDragStart(hud, sx, sy, lx, ly) },
        { onCardClick(hud) },
        modifier,
        placed,
    ) {
        Text(
            label,
            color = LocalTheme.current.textColor.copy(0.85f),
            fontSize = PolyTheme.typography.small.fontSize,
            modifier = Modifier.padding(PREVIEW_CARD_PADDING),
        )
    }
}

@Composable
private fun ComposeHudCardContent(
    hud: Hud,
    preview: HudPreviewState,
    geometry: HudPreviewGeometry,
    onDragStart: (Hud, Float, Float, Float, Float) -> Unit,
    onCardClick: (Hud) -> Unit,
    modifier: Modifier,
    placed: Boolean = false,
) {
    val (size, previewScale) = geometry
    val label = hudLabel(hud)
    HudLibraryCard(
        label,
        { libraryCardMenu(hud.configId, translated("oneconfig.hud.library.add", "Add to screen")) { onCardClick(hud) } },
        DpSize(size.width, size.height + HUD_LABEL_HEIGHT),
        previewScale,
        { sx, sy, lx, ly -> onDragStart(hud, sx, sy, lx, ly) },
        { onCardClick(hud) },
        modifier,
        placed,
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                HudPreviewCanvas(
                    preview,
                    previewScale,
                    hud.alwaysRedraw,
                    modifier = Modifier.size(size).padding(PREVIEW_CARD_PADDING),
                )
            }
            Text(
                label,
                modifier = Modifier.height(HUD_LABEL_HEIGHT).padding(horizontal = PREVIEW_CARD_PADDING),
                color = LocalTheme.current.textColorSecondary,
                fontSize = PolyTheme.typography.caption.fontSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PresetCardContent(
    entry: HudLibraryEntry.Preset,
    geometry: HudPreviewGeometry,
    onDragStart: (Float, Float, Float, Float) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val theme = LocalTheme.current
    val preset = entry.preset
    HudLibraryCard(
        preset.name,
        { libraryCardMenu(entry.configId, translated("oneconfig.hud.library.add_preset", "Add all to screen"), onClick) },
        DpSize(geometry.size.width, geometry.size.height + HUD_LABEL_HEIGHT),
        geometry.scale,
        onDragStart,
        onClick,
        modifier,
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                HudPresetPreviewCanvas(
                    geometry.parts,
                    geometry.scale,
                    entry.alwaysRedraw,
                    modifier = Modifier.size(geometry.size).padding(PREVIEW_CARD_PADDING),
                )
            }
            Row(
                Modifier.height(HUD_LABEL_HEIGHT).padding(horizontal = PREVIEW_CARD_PADDING),
                horizontalArrangement = Arrangement.spacedBy(PRESET_LABEL_GAP, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(preset.icon ?: "group", modifier = Modifier.size(PRESET_ICON_SIZE), color = theme.textColorSecondary)
                Text(
                    preset.name,
                    modifier = Modifier.weight(1f, fill = false),
                    color = theme.textColor,
                    fontSize = PolyTheme.typography.caption.fontSize,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    presetCountLabel(entry),
                    color = theme.textColorSecondary,
                    fontSize = PolyTheme.typography.caption.fontSize,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ModFilterIcon(iconName: String, label: String, selected: Boolean, onClick: () -> Unit) {
    val interactionSource = rememberInteractionSource()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val theme = LocalTheme.current
    val barShape = PolyTheme.shape(FILTER_BAR_RADIUS)
    val iconAlpha by Motion.animateFloatAsState(
        if (selected) 1f else if (isHovered) 0.8f else 0.7f,
        label = "modFilterIconAlpha",
    )

    Box(
        modifier = Modifier
            .size(36.dp)
            .drawWithContent {
                drawContent()
                if (selected) {
                    val barHeight = 24.dp.toPx()
                    val outline = barShape.createOutline(Size(4.dp.toPx(), barHeight), layoutDirection, this)
                    translate(-8.dp.toPx(), (size.height - barHeight) / 2f) {
                        drawOutline(outline, color = Accent)
                    }
                }
            }
            .control(
                label = label,
                onClick = onClick,
                selected = selected,
                indication = false,
                interactionSource = interactionSource,
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            iconName,
            modifier = Modifier.size(32.dp).graphicsLayer { alpha = iconAlpha },
            color = theme.textColor.copy(alpha = 1f),
        )
    }
}


@Composable
private fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    focusRequested: Boolean = false,
    onFocused: () -> Unit = {},
    modifier: Modifier = Modifier.width(181.dp),
    onDismiss: (() -> Unit)? = null,
    showClear: Boolean = true,
    onSubmit: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    // a dismissable field closes once it is left empty and unfocused
    var hadFocus by remember { mutableStateOf(false) }
    LaunchedEffect(isFocused) {
        if (isFocused) hadFocus = true
        else if (hadFocus && value.isEmpty()) onDismiss?.invoke()
    }
    val focusRequester = remember { FocusRequester() }
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    val current = field.copy(text = value)
    LaunchedEffect(focusRequested) {
        if (!focusRequested) return@LaunchedEffect
        field = current.copy(selection = TextRange(0, value.length))
        try {
            focusRequester.requestFocus()
        } catch (_: IllegalStateException) {
        }
        onFocused()
    }
    SearchField(
        value = current,
        onValueChange = {
            field = it
            if (it.text != value) onValueChange(it.text)
        },
        // clears the text first then dismisses the field so escape only closes the studio after both
        modifier = modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || event.key != Key.Escape) return@onPreviewKeyEvent false
            when {
                value.isNotEmpty() -> onValueChange("")
                onDismiss != null -> onDismiss()
                else -> return@onPreviewKeyEvent false
            }
            true
        },
        placeholder = placeholder,
        onSubmit = onSubmit,
        clearable = showClear,
        size = ControlSize.Regular,
        focusRequester = focusRequester,
        interactionSource = interactionSource,
        onDismiss = onDismiss,
    )
}
