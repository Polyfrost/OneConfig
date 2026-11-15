package org.polyfrost.oneconfig.internal.ui.hud.screens.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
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
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.LegacyHudMarker
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.settings.RangeSeparatorWidth
import org.polyfrost.oneconfig.internal.ui.components.settings.formatSpinnerValue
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

private const val MIN_BOX_WIDTH = 20f
private const val MIN_BOX_HEIGHT = 8f

private val POSITION_SCALE_OPTIONS = listOf("locked", "useGuiScale", "customScale")
private val SIZE_OPTIONS = listOf("staticWidth", "staticW", "staticH", "alignment", "growthAnchor")
private val SIZE_LIMIT_OPTIONS = listOf("minW", "maxW", "minH", "maxH", "fitContent", "alignment", "growthAnchor")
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
                                NumberField(
                                    hud.customScale, { Snapshot.withMutableSnapshot { hud.customScale = it } },
                                    range = 0.25f..4f, step = 0.25f, roundToDecimals = false, fractionDigits = 2, unit = "x", width = GridCol3,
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
                if (hud.supportsSizeLimits) SizeLimitsCard(hud, query, growthAlign) {
                    Snapshot.withMutableSnapshot {
                        growthAnchor = HudAnchor.of(it)
                        hud.setGrowthAnchorKeepingPosition(growthAnchor)
                    }
                } else CardSection(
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
                                                range = MIN_BOX_WIDTH..2000f, roundToDecimals = false, fractionDigits = 2, unit = "px", scrub = true, width = col1, commitOnType = false,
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
                                                range = MIN_BOX_HEIGHT..2000f, roundToDecimals = false, fractionDigits = 2, unit = "px", scrub = true, width = GridCol2, commitOnType = false,
                                                fontSize = 13.sp,
                                            )
                                        }
                                    }
                                },
                            )
                        },
                    )

                    HudSettingTarget(hud, if (staticWidth) "alignment" else "growthAnchor") {
                        AlignmentRow(
                            if (staticWidth) hudPanelText("content_alignment", "Content alignment") else hudPanelText("anchor", "Anchor"),
                            if (staticWidth) hudPanelText("content_alignment.hint", "Aligns the content inside the HUD box")
                            else hudPanelText("anchor.hint", "Pins this corner or edge in place;\nthe HUD only grows away from it"),
                            if (staticWidth) alignment else growthAlign,
                        ) {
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

/** Keeps [hud] the same size on screen */
private fun setFollowGuiScale(hud: Hud, follow: Boolean) {
    if (hud.useGuiScale == follow) return
    val gui = Platform.compatibility().options().guiScale.takeIf { it > 0f } ?: 1f
    if (follow) hud.customScale *= hud.fixedGuiScale / gui else hud.fixedGuiScale = gui
    hud.useGuiScale = follow
}

@Composable
private fun SizeLimitsCard(hud: Hud, query: String, growthAlign: PolyAlign, onGrowthAnchor: (PolyAlign) -> Unit) {
    CardSection(
        hudPanelText("size_alignment", "Size & Alignment"), query, hudPanelText("width", "Width"), hudPanelText("height", "Height"), hudPanelText("min_width", "Min width"), hudPanelText("max_width", "Max width"), hudPanelText("min_height", "Min height"), hudPanelText("max_height", "Max height"),
        hudPanelText("scale_to_fit", "Scale content to fit"), hudPanelText("anchor", "Anchor"), hudPanelText("content_alignment", "Content alignment"), "Alignment", "Growth anchor",
        onReset = { resetHudOptions(hud, SIZE_LIMIT_OPTIONS) },
        canReset = hudOptionsCanReset(hud, SIZE_LIMIT_OPTIONS),
    ) { col1 ->
        // the limits are read from the HUD every time so a canvas resize drag is reflected right away
        SizeRangeRow(hud, col1, hudPanelText("width", "Width"), "minW", "maxW", MIN_BOX_WIDTH, hud.minW, hud.maxW, { hud.minW = it }, { hud.maxW = it })
        SizeRangeRow(hud, col1, hudPanelText("height", "Height"), "minH", "maxH", MIN_BOX_HEIGHT, hud.minH, hud.maxH, { hud.minH = it }, { hud.maxH = it })

        if (hud.maxW > 0f || hud.maxH > 0f) {
            HudSettingTarget(hud, "fitContent") {
                SwitchRow(hudPanelText("scale_to_fit", "Scale content to fit"), hud.fitContent) {
                    Snapshot.withMutableSnapshot { hud.fitContent = it }
                }
            }
        }

        if (hud.hasSizeLimits) {
            HudSettingTarget(hud, "alignment") {
                AlignmentRow(
                    hudPanelText("content_alignment", "Content alignment"),
                    hudPanelText("content_alignment.hint", "Aligns the content inside the HUD box"),
                    hud.alignment,
                ) { Snapshot.withMutableSnapshot { hud.alignment = it } }
            }
        }

        if (!(hud.isFixedW && hud.isFixedH)) {
            HudSettingTarget(hud, "growthAnchor") {
                AlignmentRow(
                    hudPanelText("anchor", "Anchor"),
                    hudPanelText("anchor.hint", "Pins this corner or edge in place;\nthe HUD only grows away from it"),
                    growthAlign,
                    onGrowthAnchor,
                )
            }
        }
    }
}

@Composable
private fun AlignmentRow(label: String, hint: String, value: PolyAlign, onChange: (PolyAlign) -> Unit) {
    LabeledControl(label) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AlignmentPicker(value, onChange)
            Text(
                hint,
                color = LocalTheme.current.textColorSecondary,
                fontSize = PolyTheme.typography.small.fontSize
            )
        }
    }
}

/**
 * One axis' size limits as a minimum and maximum, where 0 is no limit and reads as None
 *
 * Giving both ends the same value pins the axis to that size. A limit below [floor] is raised to it.
 */
@Composable
private fun SizeRangeRow(
    hud: Hud,
    col1: Dp,
    label: String,
    minId: String,
    maxId: String,
    floor: Float,
    min: Float,
    max: Float,
    onMin: (Float) -> Unit,
    onMax: (Float) -> Unit,
) {
    val none: (Float) -> String = { if (it <= 0f) hudPanelText("none", "None") else formatSpinnerValue(it, 1f) }
    val aboveFloor: (Float) -> Float = { if (it <= 0f) 0f else it.coerceAtLeast(floor) }
    GridRow(
        col1,
        wide = {
            LabeledControl(label) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HudSettingTarget(hud, minId) {
                        NumberField(
                            min, { v -> Snapshot.withMutableSnapshot { onMin(aboveFloor(v)); hud.updateAndRecalculate() } },
                            range = 0f..2000f, roundToDecimals = false, format = none, unit = "px", scrub = true, width = GridCol3, label = hudPanelText("min", "Min"),
                            fontSize = 13.sp,
                        )
                    }
                    Box(Modifier.width(RangeSeparatorWidth), contentAlignment = Alignment.Center) {
                        Text("-", color = LocalTheme.current.textColorSecondary, fontSize = 13.sp)
                    }
                    HudSettingTarget(hud, maxId) {
                        NumberField(
                            max, { v -> Snapshot.withMutableSnapshot { onMax(aboveFloor(v)); hud.updateAndRecalculate() } },
                            range = 0f..2000f, roundToDecimals = false, format = none, unit = "px", scrub = true, width = GridCol3, label = hudPanelText("max", "Max"),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        },
    )
}
