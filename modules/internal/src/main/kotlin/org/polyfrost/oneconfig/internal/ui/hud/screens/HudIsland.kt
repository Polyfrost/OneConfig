package org.polyfrost.oneconfig.internal.ui.hud.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import org.polyfrost.design.ui.a11y.A11yRole
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.KeyCap
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.components.backdropBlur
import org.polyfrost.design.ui.internal.components.rememberInteractionSource
import org.polyfrost.design.ui.internal.components.rememberSvgResourcePainter
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.DEFAULT_PAGE_OPACITY
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.internal.themes.surfaceOpacity
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.hud.v1.HudEditorVisibility
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.ui.v1.HudEditorLauncherButton
import org.polyfrost.oneconfig.api.ui.v1.HudEditorLauncherSlot
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.internal.OneConfigConfig
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.navigation.HudPreferencesRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModsGraph
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.ShellController
import kotlin.math.roundToInt

internal val ISLAND_WIDTH = 620.dp
private val ISLAND_EXPANDED_WIDTH = 740.dp
internal val ISLAND_TOP = 20.dp
private val ISLAND_PADDING = 6.dp
private val ISLAND_CONTROL = 28.dp
private val ISLAND_ROW = 32.dp
private val ISLAND_LABEL = TextStyle(fontSize = 12.sp)
private val ISLAND_LABEL_GAP = 6.dp
private val LAUNCHER_CONTROL = 40.dp
private val ISLAND_LEADING_WIDTH = 172.dp
private val ISLAND_PILL_RADIUS = 26.dp
private val ISLAND_PANEL_RADIUS = 20.dp
private val BRAND_BLUE_SOFT = Color(0xFF5187F1)
private val LAUNCHER_GLASS = Color(0x9911171C)
private val LAUNCHER_SHADOW = Color(0x2E000000)
private val LAUNCHER_DIM = Color(0x1F000000)
private const val DEFAULT_BRAND_ICON = "/assets/oneconfig/brand/oneconfig-icon.svg"

internal fun brandIconPath(): String = PolyTheme.brandIconOverride ?: DEFAULT_BRAND_ICON

internal class IslandDragInfo(val title: String, val x: Int, val y: Int, val shortcuts: List<Pair<String, String>>)

internal class IslandHudInfo(
    val title: String,
    val subtitle: String?,
    val hidden: Boolean,
    val canDelete: Boolean,
)

@Composable
internal fun Modifier.islandGlass(shape: Shape): Modifier {
    val theme = LocalTheme.current
    val fill = theme.surfaceOpacity(theme.pageBackground, LocalShell.current.appearance.pageOpacity, DEFAULT_PAGE_OPACITY)
    return this
        .then(
            if (theme.shadowEnabled) Modifier.shadow(16.dp, shape, clip = false, ambientColor = theme.shadowColor, spotColor = theme.shadowColor)
            else Modifier
        )
        .backdropBlur(shape)
        .background(fill, shape)
        .border(1.dp, theme.borderColor, shape)
}

@Composable
internal fun HudIslandSurface(
    expanded: Boolean,
    collapsed: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = PolyTheme.shape(if (expanded) ISLAND_PANEL_RADIUS else ISLAND_PILL_RADIUS)
    val widen by Motion.animateFloatAsState(if (expanded) 1f else 0f, tween(ISLAND_COLLAPSE_MS, easing = FastOutSlowInEasing), label = "islandWiden")
    val progress by Motion.animateFloatAsState(
        if (collapsed) 1f else 0f,
        tween(ISLAND_COLLAPSE_MS, easing = FastOutSlowInEasing),
        label = "islandCollapse",
    )
    val expandLabel = translated("oneconfig.hud.island.expand", "Show the bar")
    Layout(
        content = {
            if (progress < 1f) {
                Column(
                    Modifier
                        .layoutId(ISLAND_BAR_ID)
                        .graphicsLayer { alpha = (1f - progress * 2f).coerceIn(0f, 1f) }
                        .animateContentSize()
                        .padding(ISLAND_PADDING),
                    verticalArrangement = Arrangement.spacedBy(ISLAND_PADDING),
                    content = content,
                )
            }
            if (progress > 0f) {
                IslandPillContent(Modifier.layoutId(ISLAND_PILL_ID).graphicsLayer { alpha = (progress * 2f - 1f).coerceIn(0f, 1f) })
            }
            if (collapsed || progress > 0f) {
                Box(Modifier.layoutId(ISLAND_CATCHER_ID).control(expandLabel, onExpand, role = A11yRole.Button, indication = false))
            }
        },
        modifier = modifier
            .widthIn(max = lerp(ISLAND_WIDTH, ISLAND_EXPANDED_WIDTH, widen))
            .islandGlass(shape)
            .clip(shape)
            .then(if (interactionSource != null) Modifier.hoverable(interactionSource) else Modifier),
    ) { measurables, constraints ->
        val bar = measurables.firstOrNull { it.layoutId == ISLAND_BAR_ID }?.measure(constraints.copy(minWidth = constraints.maxWidth))
        val pill = measurables.firstOrNull { it.layoutId == ISLAND_PILL_ID }?.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val barWidth = bar?.width ?: pill?.width ?: 0
        val barHeight = bar?.height ?: pill?.height ?: 0
        val width = (barWidth + ((pill?.width ?: barWidth) - barWidth) * progress).roundToInt()
        val height = (barHeight + ((pill?.height ?: barHeight) - barHeight) * progress).roundToInt()
        val catcher = measurables.firstOrNull { it.layoutId == ISLAND_CATCHER_ID }?.measure(Constraints.fixed(width, height))
        layout(width, height) {
            bar?.place((width - bar.width) / 2, (height - bar.height) / 2)
            pill?.place((width - pill.width) / 2, (height - pill.height) / 2)
            catcher?.place(0, 0)
        }
    }
}

@Composable
private fun IslandButton(
    text: String,
    icon: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ControlStyle = ControlStyle.Secondary,
    trailing: (@Composable () -> Unit)? = null,
) {
    val shape = PolyTheme.shape(ISLAND_CONTROL / 2)
    if (icon != null) {
        TextButton(
            text, icon, onClick, modifier.height(ISLAND_CONTROL), style = style, size = ControlSize.Compact, trailing = trailing,
            labelStyle = ISLAND_LABEL, shape = shape, contentSpacing = ISLAND_LABEL_GAP,
        )
    } else {
        TextButton(
            text, onClick, modifier.height(ISLAND_CONTROL), style = style, size = ControlSize.Compact, trailing = trailing,
            labelStyle = ISLAND_LABEL, shape = shape, contentSpacing = ISLAND_LABEL_GAP,
        )
    }
}

@Composable
private fun IslandDivider() {
    Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(26.dp).background(LocalTheme.current.borderColor))
}

@Composable
private fun IslandTitle(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    Column(modifier.padding(start = 14.dp, end = 10.dp)) {
        Text(title, color = theme.textColor, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) Text(subtitle, color = theme.textColorSecondary, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun BrandMark(size: Dp, modifier: Modifier = Modifier) {
    val painter = rememberSvgResourcePainter(brandIconPath()) ?: return
    Image(painter, contentDescription = null, colorFilter = ColorFilter.tint(BRAND_BLUE_SOFT), modifier = modifier.size(size))
}

@Composable
private fun Wordmark(modifier: Modifier = Modifier) {
    val painter = rememberSvgResourcePainter(LocalTheme.current.logoPath) ?: return
    Image(painter, contentDescription = null, modifier = modifier.size(132.dp, 15.dp))
}

@Composable
private fun IslandBrand() {
    Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BrandMark(22.dp)
        Wordmark()
    }
}

@Composable
private fun IslandScaffold(
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit = { Spacer(Modifier.size(ISLAND_CONTROL)) },
    content: @Composable RowScope.() -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(ISLAND_ROW), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ISLAND_PADDING)) {
        Box(Modifier.width(ISLAND_LEADING_WIDTH), contentAlignment = Alignment.CenterStart) { leading() }
        IslandDivider()
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ISLAND_PADDING, Alignment.CenterHorizontally),
            content = content,
        )
        trailing()
    }
}

@Composable
internal fun IslandIdleRow(
    onAdd: () -> Unit,
    onPreferences: () -> Unit,
    onCollapse: () -> Unit,
) {
    IslandScaffold(
        leading = { IslandBrand() },
        trailing = { IslandIconButton("up", translated("oneconfig.hud.island.collapse", "Hide the bar"), onCollapse) },
    ) {
        IslandButton(translated("oneconfig.hud.island.add", "Add HUD"), "plus", onAdd, Modifier.weight(1f), style = ControlStyle.Primary)
        IslandHideInactiveButton(Modifier.weight(1.2f))
        IslandButton(translated("oneconfig.hud.island.preferences", "Preferences"), "cog", onPreferences, Modifier.weight(1f), style = ControlStyle.Ghost)
    }
}

@Composable
private fun IslandHideInactiveButton(modifier: Modifier = Modifier) {
    val hiding = HudEditorVisibility.hideInactive
    val count = HudEditorVisibility.hiddenCount
    val label = when {
        !hiding -> translated("oneconfig.hud.island.hide_inactive", "Hide inactive")
        count == 0 -> translated("oneconfig.hud.island.show_hidden_none", "Show hidden")
        else -> translated("oneconfig.hud.island.show_hidden", "Show %d hidden", count)
    }
    IslandButton(
        label, if (hiding) "eye-off" else "eye", { OneConfigConfig.hideInactiveInHudEditor(!hiding) }, modifier,
        style = if (hiding) ControlStyle.Secondary else ControlStyle.Ghost,
    )
}

@Composable
private fun IslandIconButton(icon: String, label: String, onClick: () -> Unit) {
    val theme = LocalTheme.current
    val source = rememberInteractionSource()
    val hovered by source.collectIsHoveredAsState()
    Box(
        Modifier
            .size(ISLAND_CONTROL)
            .clip(PolyTheme.shape(ISLAND_CONTROL / 2))
            .background(if (hovered) theme.textColor.copy(alpha = 0.08f) else Color.Transparent)
            .control(label, onClick, role = A11yRole.Button, indication = false, interactionSource = source),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, modifier = Modifier.size(16.dp), color = theme.textColorSecondary)
    }
}

@Composable
private fun IslandPillContent(modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    Row(
        modifier.padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BrandMark(20.dp)
        Icon("down", modifier = Modifier.size(14.dp), color = theme.textColorSecondary)
    }
}

@Composable
internal fun IslandHudRow(
    info: IslandHudInfo,
    onSettings: () -> Unit,
    // named after the toggle it fires
    @Suppress("ParameterNaming") onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
    onCollapse: () -> Unit,
) {
    IslandScaffold(
        leading = { IslandTitle(info.title, info.subtitle, Modifier.fillMaxWidth()) },
        trailing = { IslandIconButton("up", translated("oneconfig.hud.island.collapse", "Hide the bar"), onCollapse) },
    ) {
        IslandButton(translated("oneconfig.hud.menu.settings", "Settings"), "settings", onSettings, Modifier.weight(1f), style = ControlStyle.Primary)
        IslandButton(
            if (info.hidden) translated("oneconfig.hud.menu.show", "Show") else translated("oneconfig.hud.menu.hide", "Hide"),
            if (info.hidden) "eye-off" else "eye",
            onToggleHidden,
            Modifier.weight(1f),
            style = ControlStyle.Ghost,
        )
        if (info.canDelete) {
            IslandButton(translated("oneconfig.hud.island.remove", "Remove"), "trash", onDelete, Modifier.weight(1f), style = ControlStyle.Danger)
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
internal fun IslandDragRow(info: IslandDragInfo) {
    val theme = LocalTheme.current
    IslandScaffold(leading = { IslandTitle(info.title, "X ${info.x}  ·  Y ${info.y}", Modifier.fillMaxWidth()) }) {
        for ((key, label) in info.shortcuts) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                KeyCap(key)
                Text(label, color = theme.textColorSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun IslandFieldRow(onClose: () -> Unit, field: @Composable RowScope.() -> Unit) {
    IslandScaffold(leading = { IslandBrand() }, trailing = { IslandCloseButton(onClose) }, content = field)
}

@Composable
private fun IslandCloseButton(onClose: () -> Unit) {
    val theme = LocalTheme.current
    val source = rememberInteractionSource()
    val hovered by source.collectIsHoveredAsState()
    Box(
        Modifier
            .size(ISLAND_CONTROL)
            .clip(PolyTheme.shape(ISLAND_CONTROL / 2))
            .background(if (hovered) theme.textColor.copy(alpha = 0.08f) else Color.Transparent)
            .control(translated("oneconfig.button.close", "Close"), onClose, role = A11yRole.Button, indication = false, interactionSource = source),
        contentAlignment = Alignment.Center,
    ) {
        Icon("close", modifier = Modifier.size(18.dp), color = theme.textColor)
    }
}

internal enum class LibraryFilter { All, OnScreen }

internal val ISLAND_LIBRARY_HEIGHT = 330.dp
internal const val CHROME_LAUNCHER = "launcher"
internal val ISLAND_PANEL_TOP_INSET = 84.dp
internal const val LAUNCHER_FADE_MS = 220
internal const val LAUNCHER_INTRO_MS = 560
private val LAUNCHER_MARK_WIDTH = 68.dp
private val LAUNCHER_BUTTON_WIDTH = 176.dp
private val LAUNCHER_BUTTON_GAP = 6.dp
private val LAUNCHER_RADIUS = 10.dp
private val LAUNCHER_GAP = 20.dp
private val LAUNCHER_RISE = 16.dp
private val LAUNCHER_SLIDE = 8.dp
private val LAUNCHER_DIM_WIDTH = 620.dp
private val LAUNCHER_DIM_HEIGHT = 420.dp
private const val LAUNCHER_START_SCALE = 0.94f
private val LAUNCHER_RIM_HOVER = Color(0x8CFFFFFF)
internal const val ISLAND_COLLAPSE_MS = 280
private const val ISLAND_BAR_ID = "bar"
private const val ISLAND_PILL_ID = "pill"
private const val ISLAND_CATCHER_ID = "catcher"

@Composable
internal fun IslandLibrarySidebar(
    total: Int,
    onScreen: Int,
    mods: List<Triple<String?, String, Int>>,
    filter: LibraryFilter,
    activeModId: String?,
    otherSelected: Boolean,
    onAll: () -> Unit,
    onOnScreen: () -> Unit,
    onMod: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalTheme.current
    LazyColumn(modifier.width(168.dp).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        item { SidebarEntry("grid", translated("oneconfig.hud.island.all", "All"), total, filter == LibraryFilter.All && activeModId == null && !otherSelected, onClick = onAll) }
        item { SidebarEntry("eye", translated("oneconfig.hud.island.on_screen", "On screen"), onScreen, filter == LibraryFilter.OnScreen, onClick = onOnScreen) }
        item {
            Column {
                Box(Modifier.padding(horizontal = 10.dp, vertical = 8.dp).fillMaxWidth().height(1.dp).background(theme.borderColor))
                Text(
                    translated("oneconfig.hud.island.mods_heading", "Mods").uppercase(),
                    color = theme.textColorSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 8.dp),
                )
            }
        }
        items(mods, key = { it.first ?: "" }) { (modId, name, count) ->
            val selected = filter == LibraryFilter.All && activeModId == modId && (modId != null || otherSelected)
            SidebarEntry(null, name, count, selected, modId = modId) { onMod(modId) }
        }
    }
}

@Composable
private fun SidebarEntry(icon: String?, label: String, count: Int, selected: Boolean, modId: String? = null, onClick: () -> Unit) {
    val theme = LocalTheme.current
    val source = rememberInteractionSource()
    val hovered by source.collectIsHoveredAsState()
    val shape = theme.sideBarNavigationEntryShape
    val content = if (selected) Color.White else theme.textColor
    Row(
        Modifier
            .fillMaxWidth()
            .height(33.dp)
            .clip(shape)
            .background(
                when {
                    selected -> Accent
                    hovered -> theme.textColor.copy(alpha = 0.07f)
                    else -> Color.Transparent
                }
            )
            .control(label, onClick, role = A11yRole.Button, selected = selected, indication = false, interactionSource = source)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) Icon(icon, modifier = Modifier.size(16.dp), color = content)
        else Icon(libraryIcon(modId), modifier = Modifier.size(16.dp), color = content)
        Text(label, color = content, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(count.toString(), color = content.copy(alpha = 0.6f), fontSize = 11.sp)
    }
}

private fun libraryIcon(modId: String?): String =
    modId?.let { HudManager.iconFor(it) ?: ConfigRegistry.findById(it)?.icon } ?: "qol"

@Composable
internal fun IslandFooter(left: String, right: String?) {
    val theme = LocalTheme.current
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 4.dp, bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(left, color = theme.textColorSecondary, fontSize = 11.sp, maxLines = 1)
        if (right != null) Text(right, color = theme.textColorSecondary, fontSize = 11.sp, maxLines = 1)
    }
}

// built-in pages are opened by their internal graph route, which only open(route) takes
@Suppress("DEPRECATION")
internal fun openModsPage() = OneConfigUI.open(ModsGraph)

// built-in pages are opened by their internal graph route, which only open(route) takes
@Suppress("DEPRECATION")
internal fun openPreferencesPage() = OneConfigUI.open(HudPreferencesRoute)

private fun searchMainMenu(query: String) {
    ShellController.shared.navigation.paletteAfterNextNavigation(query)
    openModsPage()
}

/** Hands [query] to the main menu's search, which also covers mods, settings and keybinds */
@Composable
internal fun IslandMainSearchRow(query: String, onLeave: () -> Unit) {
    val theme = LocalTheme.current
    val source = rememberInteractionSource()
    val hovered by source.collectIsHoveredAsState()
    val label = translated("oneconfig.hud.island.search_main", "Search \"%s\" in the main menu", query)
    Row(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clip(theme.buttonShape)
            .background(if (hovered) theme.textColor.copy(alpha = 0.07f) else Color.Transparent)
            .control(
                label,
                {
                    onLeave()
                    searchMainMenu(query)
                },
                role = A11yRole.Button,
                indication = false,
                interactionSource = source,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon("search", modifier = Modifier.size(14.dp), color = theme.textColorSecondary)
        Text(label, color = theme.textColor, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Text(
            translated("oneconfig.hud.island.search_main_hint", "Mods, settings and keybinds"),
            color = theme.textColorSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LauncherMark(modifier: Modifier = Modifier) {
    val painter = rememberSvgResourcePainter(brandIconPath()) ?: return
    Box(modifier) {
        Image(
            painter,
            contentDescription = null,
            colorFilter = ColorFilter.tint(LAUNCHER_SHADOW),
            modifier = Modifier.width(LAUNCHER_MARK_WIDTH).offset(y = 1.dp).blur(6.dp, BlurredEdgeTreatment.Unbounded),
        )
        Image(painter, contentDescription = null, colorFilter = ColorFilter.tint(Color.White), modifier = Modifier.width(LAUNCHER_MARK_WIDTH))
    }
}

@Composable
private fun LauncherButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    rim: () -> Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val source = rememberInteractionSource()
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val active = hovered && enabled
    val shape = PolyTheme.shape(LAUNCHER_RADIUS)
    val hover by Motion.animateFloatAsState(if (active) 1f else 0f, tween(120), label = "launcherHover")
    val rimColor = lerp(LocalTheme.current.borderColor, LAUNCHER_RIM_HOVER, hover)
    val fill = hover * 0.08f
    val press by Motion.animateFloatAsState(if (pressed && enabled) 0.97f else 1f, tween(90), label = "launcherPress")
    Box(
        modifier
            .graphicsLayer {
                scaleX = press
                scaleY = press
            }
            .height(LAUNCHER_CONTROL)
            .backdropBlur(shape)
            .background(LAUNCHER_GLASS, shape)
            .drawWithContent {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(outline, Color.White.copy(alpha = fill))
                drawContent()
                val stroke = 1.dp.toPx()
                val inset = Size(size.width - stroke, size.height - stroke)
                translate(stroke / 2f, stroke / 2f) {
                    drawOutline(shape.createOutline(inset, layoutDirection, this), rimColor.copy(alpha = rimColor.alpha * rim()), style = Stroke(stroke))
                }
            }
            .clip(shape)
            .control(label, onClick, role = A11yRole.Button, enabled = enabled, indication = false, interactionSource = source),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

private fun stage(t: Float, start: Float, length: Float): Float = ((t - start) / length).coerceIn(0f, 1f)

@Composable
internal fun HudLauncher(
    onMods: () -> Unit,
    extras: List<HudEditorLauncherButton>,
    interactive: Boolean,
    intro: () -> Float,
    modifier: Modifier = Modifier,
    markModifier: Modifier = Modifier,
    buttonsModifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val rise = with(density) { LAUNCHER_RISE.toPx() }
    val slide = with(density) { LAUNCHER_SLIDE.toPx() }
    val rim = { EaseOutCubic.transform(stage(intro(), 0.15f, 0.5f)) }
    val mods = translated("oneconfig.hud.island.mods", "Mods")
    val start = extras.filter { it.slot == HudEditorLauncherSlot.Start }
    val end = extras.filter { it.slot == HudEditorLauncherSlot.End }

    @Composable
    fun SideButton(button: HudEditorLauncherButton, direction: Float) {
        LauncherButton(
            button.label,
            button.onClick,
            interactive,
            rim,
            Modifier
                .width(LAUNCHER_CONTROL)
                .graphicsLayer {
                    val t = EaseOutCubic.transform(stage(intro(), 0.2f, 0.45f))
                    alpha = t
                    translationX = slide * direction * (1f - t)
                },
        ) {
            Icon(button.icon, modifier = Modifier.size(18.dp), color = Color.White.copy(alpha = 0.85f))
        }
    }

    Layout(
        content = {
            Canvas(
                Modifier
                    .size(LAUNCHER_DIM_WIDTH, LAUNCHER_DIM_HEIGHT)
                    .graphicsLayer { alpha = EaseOutCubic.transform(stage(intro(), 0f, 0.4f)) },
            ) {
                drawRect(
                    Brush.radialGradient(
                        0f to LAUNCHER_DIM,
                        1f to Color.Transparent,
                        center = center,
                        radius = size.minDimension / 2f,
                    ),
                    size = size,
                )
            }
            LauncherMark(
                markModifier.graphicsLayer {
                    val t = intro()
                    val eased = EaseOutQuart.transform(t)
                    alpha = EaseOutCubic.transform(stage(t, 0f, 0.35f))
                    translationY = rise * (1f - eased)
                    val scale = LAUNCHER_START_SCALE + (1f - LAUNCHER_START_SCALE) * eased
                    scaleX = scale
                    scaleY = scale
                },
            )
            Layout(
                content = {
                    LauncherButton(mods, onMods, interactive, rim, Modifier.width(LAUNCHER_BUTTON_WIDTH)) {
                        Text(mods, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp), color = Color.White)
                    }
                    start.asReversed().forEach { SideButton(it, 1f) }
                    end.forEach { SideButton(it, -1f) }
                },
                modifier = buttonsModifier,
            ) { measurables, constraints ->
                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                val gap = LAUNCHER_BUTTON_GAP.roundToPx()
                val main = measurables[0].measure(loose)
                val left = measurables.subList(1, 1 + start.size).map { it.measure(loose) }
                val right = measurables.subList(1 + start.size, measurables.size).map { it.measure(loose) }
                val side = maxOf(left.sumOf { it.width + gap }, right.sumOf { it.width + gap })
                val height = (left + right + main).maxOf { it.height }
                layout(main.width + side * 2, height) {
                    main.place(side, (height - main.height) / 2)
                    var x = side
                    for (p in left) {
                        x -= gap + p.width
                        p.place(x, (height - p.height) / 2)
                    }
                    x = side + main.width
                    for (p in right) {
                        p.place(x + gap, (height - p.height) / 2)
                        x += gap + p.width
                    }
                }
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val dim = measurables[0].measure(loose)
        val mark = measurables[1].measure(loose)
        val buttons = measurables[2].measure(loose)
        val lift = if (mark.height > 0) mark.height + LAUNCHER_GAP.roundToPx() else 0
        val centerY = maxOf(lift + buttons.height / 2, dim.height / 2 + lift / 2)
        val width = maxOf(dim.width, buttons.width, mark.width)
        layout(width, centerY * 2) {
            dim.place((width - dim.width) / 2, centerY - lift / 2 - dim.height / 2)
            mark.place((width - mark.width) / 2, centerY - buttons.height / 2 - lift)
            buttons.place((width - buttons.width) / 2, centerY - buttons.height / 2)
        }
    }
}

