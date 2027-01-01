package org.polyfrost.oneconfig.internal.ui.hud.screens.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.compose.layout.PolyAlign
import org.polyfrost.design.ui.components.NumberField
import org.polyfrost.design.ui.components.Switch
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudAnchor
import org.polyfrost.oneconfig.api.hud.v1.HudGroups
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.LegacyHudMarker
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.hud.HudPositionTarget
import org.polyfrost.oneconfig.internal.ui.hud.HudSettingTarget
import org.polyfrost.oneconfig.internal.ui.hud.HudSettingsContent
import org.polyfrost.oneconfig.internal.ui.hud.components.AlignmentPicker
import org.polyfrost.oneconfig.internal.ui.hud.hudOptionsCanReset
import org.polyfrost.oneconfig.internal.ui.hud.repairHudStaticSize
import org.polyfrost.oneconfig.internal.ui.hud.resetHudOptions
import org.polyfrost.oneconfig.internal.ui.hud.screens.HudEditorViewport
import org.polyfrost.oneconfig.internal.ui.hud.screens.beginHudMove
import org.polyfrost.oneconfig.internal.ui.hud.screens.designerSelection
import org.polyfrost.oneconfig.internal.ui.hud.screens.draggableHuds
import org.polyfrost.oneconfig.internal.ui.hud.screens.endHudMove
import org.polyfrost.oneconfig.internal.ui.hud.screens.moveHudsBy
import org.polyfrost.oneconfig.internal.ui.hud.screens.notifyHudLocked
import org.polyfrost.oneconfig.internal.ui.hud.screens.placementLabel
import org.polyfrost.oneconfig.internal.ui.hud.screens.selectionOrigin
import kotlin.math.abs

private val POSITION_SCALE_OPTIONS = listOf("locked", "useGuiScale", "customScale")
private val SIZE_OPTIONS = listOf("staticWidth", "staticW", "staticH", "alignment", "growthAnchor")
private val PADDING_OPTIONS = listOf("padLeft", "padRight", "padTop", "padBottom")

@Composable
fun Layout(hud: Hud?, query: String) {
    if (hud == null) return

    LaunchedEffect(hud) { repairHudStaticSize(hud) }

    HudSettingsContent(hud) {
        var locked by remember { mutableStateOf(hud.locked) }
        var staticWidth by remember { mutableStateOf(hud.staticWidth) }
        var staticW by remember { mutableStateOf(hud.staticW) }
        var staticH by remember { mutableStateOf(hud.staticH) }
        var alignment by remember { mutableStateOf(hud.alignment) }
        // keyed because a snap or a move to another screen third changes the anchor outside this panel
        val effectiveGrowthAnchor = hud.effectiveGrowthAnchor
        var growthAnchor by remember(effectiveGrowthAnchor) { mutableStateOf(effectiveGrowthAnchor) }
        val growthAlign = growthAnchor.toAlign() ?: PolyAlign.Center
        var padLeft by remember { mutableStateOf(hud.padLeft) }
        var padRight by remember { mutableStateOf(hud.padRight) }
        var padTop by remember { mutableStateOf(hud.padTop) }
        var padBottom by remember { mutableStateOf(hud.padBottom) }

        // opens with a field per side when the sides already differ
        var perSide by remember { mutableStateOf(padLeft != padRight || padTop != padBottom) }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val scalable = hud !is LegacyHudMarker || hud.supportsScale
            CardSection(
                if (scalable) hudPanelText("position_scale", "Position & Scale") else hudPanelText("position", "Position"), query,
                "X", "Y", hudPanelText("lock_position", "Lock position"), "Reset to default position",
                *if (scalable) arrayOf(hudPanelText("scale", "Scale"), hudPanelText("follow_gui_scale", "Follow GUI scale"), "Use Minecraft GUI Scale") else emptyArray(),
                onReset = { resetHudOptions(hud, POSITION_SCALE_OPTIONS, position = true) },
                canReset = hudOptionsCanReset(hud, POSITION_SCALE_OPTIONS, position = true),
            ) { col1 ->
                HudPositionFields(hud, col1) {
                    if (scalable) {
                        HudSettingTarget(hud, "customScale") {
                            LabeledControl(hudPanelText("scale", "Scale")) {
                                val unit = scaleBase(hud)
                                NumberField(
                                    hud.customScale * unit, { Snapshot.withMutableSnapshot { hud.customScale = it / unit } },
                                    range = HUD_SCALE_RANGE.start * unit..HUD_SCALE_RANGE.endInclusive * unit, step = 0.25f, roundToDecimals = false, fractionDigits = 2, unit = "x", width = GridCol3,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
                hud.externalPlacement?.takeIf { it.moved || it.scaled }?.let {
                    val secondary = LocalTheme.current.textColorSecondary
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(placementLabel(it), color = secondary, fontSize = PolyTheme.typography.small.fontSize)
                        if (!it.moved && it.scaled) Text(hudPanelText("reset_to_follow", "Reset position to follow it"), color = secondary, fontSize = PolyTheme.typography.small.fontSize)
                    }
                }
                HudSettingTarget(hud, "locked") {
                    SwitchRow(
                        hudPanelText("lock_position", "Lock position"),
                        locked,
                        { Snapshot.withMutableSnapshot { locked = it; hud.locked = it } },
                    )
                }
                if (hud !is LegacyHudMarker) {
                    HudSettingTarget(hud, "useGuiScale") {
                        SwitchRow(
                            hudPanelText("follow_gui_scale", "Follow GUI scale"),
                            hud.useGuiScale,
                            { Snapshot.withMutableSnapshot { setFollowGuiScale(hud, it) } },
                        )
                    }
                }
            }

            if (hud !is LegacyHudMarker) {
                CardSection(
                    hudPanelText("size_alignment", "Size & Alignment"), query, hudPanelText("static_size", "Static size"), hudPanelText("width", "Width"), hudPanelText("height", "Height"), hudPanelText("anchor", "Anchor"), hudPanelText("content_alignment", "Content alignment"),
                    "Alignment", "Growth anchor",
                    onReset = { resetHudOptions(hud, SIZE_OPTIONS) },
                    canReset = hudOptionsCanReset(hud, SIZE_OPTIONS),
                ) { col1 ->
                    RowWithFold(
                        staticWidth,
                        row = {
                            HudSettingTarget(hud, "staticWidth") {
                                SwitchRow(
                                    hudPanelText("static_size", "Static size"),
                                    staticWidth,
                                    {
                                        Snapshot.withMutableSnapshot {
                                            staticWidth = it; hud.staticWidth = it
                                            if (it) {
                                                staticW = hud.staticW
                                                staticH = hud.staticH
                                            } else {
                                                hud.updateAndRecalculate()
                                            }
                                        }
                                    },
                                )
                            }
                        },
                        folded = {
                            GridRow(
                                col1,
                                first = {
                                    HudSettingTarget(hud, "staticW") {
                                        LabeledControl(hudPanelText("width", "Width")) {
                                            NumberField(
                                                staticW, { Snapshot.withMutableSnapshot { staticW = it; hud.staticW = it } },
                                                range = 20f..2000f, roundToDecimals = false, fractionDigits = 2, unit = "px", scrub = true, width = col1, commitOnType = false,
                                                fontSize = 13.sp,
                                            )
                                        }
                                    }
                                },
                                second = {
                                    HudSettingTarget(hud, "staticH") {
                                        LabeledControl(hudPanelText("height", "Height")) {
                                            NumberField(
                                                staticH, { Snapshot.withMutableSnapshot { staticH = it; hud.staticH = it } },
                                                range = 8f..2000f, roundToDecimals = false, fractionDigits = 2, unit = "px", scrub = true, width = GridCol2, commitOnType = false,
                                                fontSize = 13.sp,
                                            )
                                        }
                                    }
                                },
                            )
                        },
                    )

                    HudSettingTarget(hud, if (staticWidth) "alignment" else "growthAnchor") {
                        LabeledControl(if (staticWidth) hudPanelText("content_alignment", "Content alignment") else hudPanelText("anchor", "Anchor")) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AlignmentPicker(if (staticWidth) alignment else growthAlign) {
                                    Snapshot.withMutableSnapshot {
                                        if (staticWidth) {
                                            alignment = it
                                            hud.alignment = it
                                        } else {
                                            growthAnchor = HudAnchor.of(it)
                                            hud.setGrowthAnchorKeepingPosition(growthAnchor)
                                        }
                                    }
                                }
                                Text(
                                    if (staticWidth) hudPanelText("content_alignment.hint", "Aligns the content inside the fixed box")
                                    else hudPanelText("anchor.hint", "Pins this corner or edge in place;\nthe HUD only grows away from it"),
                                    color = LocalTheme.current.textColorSecondary,
                                    fontSize = PolyTheme.typography.small.fontSize
                                )
                            }
                        }
                    }
                }

                CardSection(
                    hudPanelText("padding", "Padding"), query, hudPanelText("horizontal", "Horizontal"), hudPanelText("vertical", "Vertical"), hudPanelText("per_side", "Per side"), hudPanelText("left", "Left"), hudPanelText("right", "Right"), hudPanelText("top", "Top"), hudPanelText("bottom", "Bottom"),
                    onReset = { resetHudOptions(hud, PADDING_OPTIONS) },
                    canReset = hudOptionsCanReset(hud, PADDING_OPTIONS),
                ) { col1 ->
                    val perSideSwitch: @Composable () -> Unit = {
                        LabeledControl(hudPanelText("per_side", "Per side")) {
                            Switch(perSide, {
                                perSide = it
                                // leaving per side mode evens the sides out so the two fields show what is applied
                                if (!it) Snapshot.withMutableSnapshot {
                                    padRight = padLeft; hud.padRight = padLeft
                                    padBottom = padTop; hud.padBottom = padTop
                                }
                            }, stateLabel = true)
                        }
                    }

                    RowWithFold(
                        perSide,
                        row = {
                            GridRow(
                                col1,
                                first = {
                                    if (perSide) {
                                        HudSettingTarget(hud, "padLeft") { PadSpinner(hudPanelText("left", "Left"), padLeft, col1) { padLeft = it; hud.padLeft = it } }
                                    } else {
                                        PadSpinner(hudPanelText("horizontal", "Horizontal"), padLeft, col1) {
                                            padLeft = it; hud.padLeft = it
                                            padRight = it; hud.padRight = it
                                        }
                                    }
                                },
                                second = {
                                    if (perSide) {
                                        HudSettingTarget(hud, "padTop") { PadSpinner(hudPanelText("top", "Top"), padTop, GridCol2) { padTop = it; hud.padTop = it } }
                                    } else {
                                        PadSpinner(hudPanelText("vertical", "Vertical"), padTop, GridCol2) {
                                            padTop = it; hud.padTop = it
                                            padBottom = it; hud.padBottom = it
                                        }
                                    }
                                },
                                third = perSideSwitch,
                            )
                        },
                        folded = {
                            GridRow(
                                col1,
                                first = { HudSettingTarget(hud, "padRight") { PadSpinner(hudPanelText("right", "Right"), padRight, col1) { padRight = it; hud.padRight = it } } },
                                second = { HudSettingTarget(hud, "padBottom") { PadSpinner(hudPanelText("bottom", "Bottom"), padBottom, GridCol2) { padBottom = it; hud.padBottom = it } } },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun PadSpinner(label: String, value: Float, width: Dp, onChange: (Float) -> Unit) {
    LabeledControl(label) {
        NumberField(value, { Snapshot.withMutableSnapshot { onChange(it) } }, range = 0f..100f, roundToDecimals = false, fractionDigits = 2, unit = "px", width = width, fontSize = 13.sp)
    }
}

/** X and Y of the selection's top left corner, moving every selected HUD together, with [third] in the last column */
@Composable
internal fun HudPositionFields(hud: Hud, col1: Dp, third: @Composable () -> Unit) {
    HudEditorViewport.observe()
    val selection = designerSelection(hud)
    val movable = { draggableHuds(selection).ifEmpty { selection } }
    val origin = selectionOrigin(movable()) ?: Offset(hud.x, hud.y)
    val locked = draggableHuds(selection).isEmpty()
    val screenW = HudManager.guiScreenWidth
    val screenH = HudManager.guiScreenHeight
    var moving by remember { mutableStateOf(false) }
    val startMove = {
        if (!moving) {
            moving = true
            beginHudMove(movable())
        }
    }
    val endMove = {
        if (moving) {
            moving = false
            endHudMove()
        }
    }
    // pressing a locked field explains why it won't change
    val lockNotice = if (locked) {
        Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.type == PointerEventType.Press) notifyHudLocked()
                }
            }
        }
    } else {
        Modifier
    }
    GridRow(
        col1,
        first = {
            HudPositionTarget(hud, lockNotice) {
                LabeledControl("X") {
                    NumberField(
                        origin.x, { v -> selectionOrigin(movable())?.let { moveHudsBy(selection, v - it.x, 0f) } },
                        range = -screenW..screenW * 2f, roundToDecimals = false, fractionDigits = 2, unit = "px", enabled = !locked,
                        scrub = true, width = col1, onScrubStart = startMove, onEditEnd = endMove,
                        liveValue = { selectionOrigin(movable())?.x ?: origin.x }, commitOnType = false,
                        fontSize = 13.sp,
                    )
                }
            }
        },
        second = {
            HudPositionTarget(hud, lockNotice) {
                LabeledControl("Y") {
                    NumberField(
                        origin.y, { v -> selectionOrigin(movable())?.let { moveHudsBy(selection, 0f, v - it.y) } },
                        range = -screenH..screenH * 2f, roundToDecimals = false, fractionDigits = 2, unit = "px", enabled = !locked,
                        scrub = true, width = GridCol2, onScrubStart = startMove, onEditEnd = endMove,
                        liveValue = { selectionOrigin(movable())?.y ?: origin.y }, commitOnType = false,
                        fontSize = 13.sp,
                    )
                }
            }
        },
        third = third,
    )
}

internal val HUD_SCALE_RANGE = 0.25f..4f

private const val SCALE_EPSILON = 0.001f

private fun currentGuiScale(): Float {
    // the GUI scale is not a state, but it only changes along with the window or the GUI screen
    HudEditorViewport.observe()
    return Platform.compatibility().options().guiScale.takeIf { it > 0f } ?: 1f
}

internal fun scaleBase(hud: Hud, guiScale: Float = currentGuiScale()): Float =
    if (hud.useGuiScale) guiScale else hud.fixedGuiScale.takeIf { it > 0f } ?: 1f

internal fun shownScale(huds: Collection<Hud>, guiScale: Float = currentGuiScale()): Float =
    HudGroups.scalable(huds).maxOfOrNull { it.customScale * scaleBase(it, guiScale) } ?: 1f

internal fun shownScaleRange(huds: Collection<Hud>, guiScale: Float = currentGuiScale()): ClosedFloatingPointRange<Float> {
    val stored = HudGroups.scaleOf(huds)
    val unit = if (stored > 0f) shownScale(huds, guiScale) / stored else 1f
    return HudGroups.scaleRange(huds).let { it.start * unit..it.endInclusive * unit }
}

internal fun setShownScale(huds: Collection<Hud>, scale: Float, guiScale: Float = currentGuiScale()) {
    val shown = shownScale(huds, guiScale)
    if (shown > 0f) HudGroups.setScale(huds, HudGroups.scaleOf(huds) * (scale / shown))
}

private fun storedScaleFor(hud: Hud, shown: Float, guiScale: Float): Float = (shown / scaleBase(hud, guiScale)).coerceIn(HUD_SCALE_RANGE)

internal fun matchesShownScale(huds: Collection<Hud>, scale: Float, guiScale: Float = currentGuiScale()): Boolean =
    HudGroups.scalable(huds).all { abs(it.customScale - storedScaleFor(it, scale, guiScale)) < SCALE_EPSILON }

internal fun matchShownScale(huds: Collection<Hud>, scale: Float, guiScale: Float = currentGuiScale()) {
    Snapshot.withMutableSnapshot {
        for (hud in HudGroups.scalable(huds)) HudGroups.matchScale(listOf(hud), storedScaleFor(hud, scale, guiScale))
    }
}

internal fun setFollowGuiScale(hud: Hud, follow: Boolean, guiScale: Float = currentGuiScale()) {
    if (hud.useGuiScale == follow) return
    hud.changeGuiScaleMode {
        if (follow) hud.customScale = 1f else hud.fixedGuiScale = guiScale
        hud.useGuiScale = follow
    }
}
