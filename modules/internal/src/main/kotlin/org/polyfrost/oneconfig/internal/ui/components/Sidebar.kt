package org.polyfrost.oneconfig.internal.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.launch
import org.polyfrost.compose.host.controller.focusEntry
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.AnchoredPopupButton
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.NavItem
import org.polyfrost.design.ui.components.NavItemDefaults
import org.polyfrost.design.ui.components.NavItemState
import org.polyfrost.design.ui.components.Placement
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.SectionHeader
import org.polyfrost.design.ui.components.SectionHeaderDefaults
import org.polyfrost.design.ui.components.TooltipPlacement
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.components.accentGradientFill
import org.polyfrost.design.ui.internal.components.fadingEdges
import org.polyfrost.design.ui.internal.components.rememberAccentBrandTint
import org.polyfrost.design.ui.internal.components.rememberInteractionSource
import org.polyfrost.design.ui.internal.components.rememberSvgResourcePainter
import org.polyfrost.design.ui.internal.components.rightBorder
import org.polyfrost.design.ui.internal.components.shellTransition
import org.polyfrost.design.ui.internal.components.topBorder
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.DEFAULT_SIDEBAR_OPACITY
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.internal.themes.surfaceOpacity
import org.polyfrost.design.ui.theme.PolyTheme
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.notifications.v1.NotificationsManager
import org.polyfrost.oneconfig.api.ui.v1.components.NotificationsCenterPanel
import org.polyfrost.oneconfig.api.ui.v1.components.PlayerHead
import org.polyfrost.oneconfig.internal.ui.navigation.accountPage
import org.polyfrost.oneconfig.internal.ui.navigation.currentPage
import org.polyfrost.oneconfig.internal.ui.navigation.inSettings
import org.polyfrost.oneconfig.internal.ui.navigation.isOn
import org.polyfrost.oneconfig.internal.ui.navigation.pageRoute
import org.polyfrost.oneconfig.internal.ui.navigation.settingsRoute
import org.polyfrost.oneconfig.internal.ui.navigation.sidebarSections
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.LocalShellNavController
import org.polyfrost.oneconfig.internal.ui.shell.ShellController

internal val SidebarWidth = 264.dp

private object SidebarCollapse {
    private val collapsed = mutableStateMapOf<String, Boolean>()

    fun isCollapsed(id: String): Boolean = collapsed[id] == true

    fun toggle(id: String) {
        collapsed[id] = !isCollapsed(id)
    }
}

@Composable
fun Sidebar(background: Boolean = true) {
    val shell = LocalShell.current
    val appearance = shell.appearance
    val settings = showsSettingsSidebar()
    var focusedFor by remember { mutableStateOf(settings) }
    // Settings has its search field here and other pages in the header, and the one that goes away can take the focus with it
    LaunchedEffect(settings) {
        if (settings != focusedFor) {
            focusedFor = settings
            shell.navigation.instantSearch()
        }
    }
    Column(
        modifier = Modifier.fillMaxHeight()
            .width(SidebarWidth)
            .then(if (background) Modifier.background(LocalTheme.current.surfaceOpacity(LocalTheme.current.sidebarBackground, appearance.sidebarOpacity, DEFAULT_SIDEBAR_OPACITY)).rightBorder(LocalTheme.current.borderColor, 1f) else Modifier),
    ) {
        if (settings) SettingsNavigation(Modifier.fillMaxSize()) else MainNavigation()
    }
}

@Composable
private fun MainNavigation() {
    Column(Modifier.fillMaxSize()) {
        Navigation(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TopOptionsSection()
            }
            Account()
        }
    }
}

@Composable
private fun Navigation(modifier: Modifier = Modifier) {
    val scroll = rememberScrollState()
    val overflow = remember { NavOverflow() }
    val scope = rememberCoroutineScope()
    val selectedFocus = remember { FocusRequester() }
    Column(
        modifier = modifier.fillMaxWidth()
            .padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (LocalShell.current.layout.options.branding) Branding()
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).padding(bottom = 12.dp)) {
            ScrollContainer(
                scroll,
                Modifier.fillMaxWidth().weight(1f, fill = false)
                    .leavesFocusOnPress()
                    .onGloballyPositioned { overflow.viewportBottom = it.positionInRoot().y + it.size.height },
                fadingEdges = true,
            ) {
                CompositionLocalProvider(LocalNavOverflow provides overflow, LocalSidebarSelection provides selectedFocus) {
                    Box(Modifier.focusEntry(selectedFocus).padding(start = (SidebarWidth - SidebarEntryWidth) / 2, top = 4.dp, bottom = 4.dp)) { NavigationEntries() }
                }
            }
            Box(Modifier.fillMaxWidth().height(MoreRowHeight)) {
                val hidden = if (scroll.canScrollForward) overflow.hidden() else 0
                if (hidden > 0) {
                    val source = rememberInteractionSource()
                    val hovered by source.collectIsHoveredAsState()
                    val label = translated("oneconfig.sidebar.more", "+%s more", hidden)
                    Text(
                        label,
                        modifier = Modifier.padding(start = 26.dp, top = 6.dp)
                            .control(
                                label,
                                {
                                    scope.launch {
                                        if (Motion.reduced) scroll.scrollTo(scroll.maxValue) else scroll.animateScrollTo(scroll.maxValue)
                                    }
                                },
                                indication = false,
                                interactionSource = source,
                            )
                            .pointerHoverIcon(PointerIcon.Hand),
                        color = LocalTheme.current.textColorSecondary.copy(alpha = if (hovered) 1f else 0.7f),
                        fontSize = LocalTheme.current.typography.caption.fontSize,
                    )
                }
            }
        }
    }
}

private val MoreRowHeight = 28.dp

internal val SidebarEntryWidth = 225.dp

private class PressTracker {
    var pressed = false
}

/** Leaves the focus on the search field when an entry is clicked, as the page it opens gives it back and its border would flash */
@Composable
internal fun Modifier.leavesFocusOnPress(): Modifier {
    val pointer = remember { PressTracker() }
    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) pointer.pressed = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }
        }
    }.focusProperties { onEnter = { if (pointer.pressed) cancelFocusChange() } }.focusGroup()
}

private class NavOverflow {
    val centers = mutableStateMapOf<Any, Float>()
    var viewportBottom by mutableFloatStateOf(0f)

    fun hidden(): Int = centers.values.count { it > viewportBottom }
}

private val LocalNavOverflow = staticCompositionLocalOf<NavOverflow?> { null }

@Composable
// only one of the branches shows the content
@Suppress("ContentSlotReused")
private fun TrackOverflow(key: Any, enabled: Boolean = true, content: @Composable () -> Unit) {
    val overflow = LocalNavOverflow.current
    if (overflow == null) {
        content()
        return
    }
    DisposableEffect(key, enabled) { onDispose { overflow.centers.remove(key) } }
    val track = if (enabled) Modifier.onGloballyPositioned { overflow.centers[key] = it.positionInRoot().y + it.size.height / 2f } else Modifier
    Box(track) { content() }
}

@Composable
private fun Branding() {
    val logoPath = LocalTheme.current.logoPath
    val logo = rememberSvgResourcePainter(logoPath) ?: return
    Image(
        painter = logo,
        contentDescription = null,
        colorFilter = rememberAccentBrandTint(logoPath),
        modifier = Modifier.size(167.dp, 19.dp).accentGradientFill()
    )
}

@Composable
private fun TopOptionsSection() {
    NavigationSection {
        NavigationEntry(
            "hud",
            translated("oneconfig.sidebar.edit_hud", "Edit HUD"),
            keyHint = hudEditorKeyHint(),
        ) {
            HudManager.openEditor()
        }
    }
}

@Composable
private fun NavigationEntries() {
    val controller = LocalShellNavController.current
    val shell = LocalShell.current

    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TrackOverflow("search") { SearchEntry() }
        sidebarSections().forEach {
            val entry by controller.currentBackStackEntryAsState()
            val id = it.id

            NavigationSection(it.title, collapsed = SidebarCollapse.isCollapsed(id), onToggle = { SidebarCollapse.toggle(id) }, trackKey = "section:$id") {
                it.entries.forEach { def ->
                    val selected = entry.isOn(def.route)

                    TrackOverflow(def.route) {
                        NavigationEntry(
                            def.icon,
                            def.label,
                            selected
                        ) {
                            shell.openPage(def.route)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchEntry() {
    val palette = LocalShell.current.palette
    NavItem(
        palette.open,
        translated("oneconfig.sidebar.search", "Search"),
        { palette.toggle() },
        Modifier.width(SidebarEntryWidth),
        icon = "search",
        trailing = keyHintTrailing(paletteKeyHint()),
    )
}

private fun keyHintTrailing(name: String?): (@Composable RowScope.(NavItemState) -> Unit)? = name?.let {
    { state ->
        Spacer(Modifier.weight(1f))
        ComboCaps(name, CompactKeyCapHeight, dim = !state.hovered && !state.selected)
    }
}

@Composable
private fun NavigationSection(title: String? = null, collapsed: Boolean? = null, onToggle: () -> Unit = {}, trackKey: Any? = null, content: @Composable () -> Unit) {
    if (collapsed != null && title != null) {
        CollapsibleSection(title, collapsed, onToggle, trackKey ?: title, content)
        return
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        title?.let {
            SectionHeader(
                it,
                Modifier.width(SidebarEntryWidth),
                contentPadding = SectionHeaderPadding,
                textStyle = SectionHeaderDefaults.labelStyle,
                color = PolyTheme.current.textColor,
            )
        }
        content()
    }
}

private val SectionHeaderPadding = PaddingValues(start = NavItemDefaults.horizontalPadding, end = 6.dp, bottom = 2.dp)

private const val SectionHeaderAlpha = 0.55f

@Composable
private fun CollapsibleSection(title: String, collapsed: Boolean, onToggle: () -> Unit, trackKey: Any, content: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.Start) {
        TrackOverflow(trackKey, enabled = collapsed) {
            SectionHeader(
                title,
                Modifier.width(SidebarEntryWidth),
                expanded = !collapsed,
                onToggle = onToggle,
                contentPadding = SectionHeaderPadding,
                textStyle = SectionHeaderDefaults.labelStyle,
                color = PolyTheme.current.textColor.copy(SectionHeaderAlpha),
            )
        }
        AnimatedVisibility(
            visible = !collapsed,
            enter = Motion.enter(expandVertically()),
            exit = Motion.exit(shrinkVertically()),
        ) {
            Column(
                Modifier.padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                content()
            }
        }
    }
}

@Composable
private fun NavigationEntry(icon: String, title: String, isSelected: Boolean = false, keyHint: String? = null, onSelect: () -> Unit) {
    val selection = LocalSidebarSelection.current
    val focus = if (isSelected && selection != null) Modifier.focusRequester(selection) else Modifier
    NavItem(isSelected, title, onSelect, Modifier.width(SidebarEntryWidth).then(focus), icon = icon, trailing = keyHintTrailing(keyHint))
}

private val LocalSidebarSelection = staticCompositionLocalOf<FocusRequester?> { null }

@Composable
private fun NotificationBell() {
    Box {
        AnchoredPopupButton(
            "bell",
            translated("oneconfig.sidebar.notifications", "Notifications"),
            placement = Placement.AboveStart,
            gap = PopupGap - BellOutset,
            size = ControlSize.Large,
        ) {
            DisposableEffect(Unit) { onDispose { NotificationsManager.markAllRead() } }
            NotificationsCenterPanel(Modifier.shellTransition())
        }
        if (NotificationsManager.unreadCount > 0) {
            Box(Modifier.align(Alignment.Center).size(BellGlyph)) {
                UnreadDot(
                    translated("oneconfig.sidebar.notifications.unread", "Unread notifications"),
                    modifier = Modifier.align(Alignment.TopEnd).offset(2.dp, (-2).dp),
                )
            }
        }
    }
}

@Composable
private fun UnreadDot(description: String, modifier: Modifier = Modifier) {
    val circle = LocalTheme.current.shapes.circle
    Box(modifier.semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(8.dp).background(Accent, circle).blur(7.dp))
        Box(Modifier.size(6.dp).background(Accent, circle))
    }
}

@Composable
private fun Account() {
    Row(
        Modifier.fillMaxWidth().height(73.dp)
            .topBorder(LocalTheme.current.borderColor, 1f)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccountHead()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val session = LocalShell.current.session
            Text(session.playerName, color = LocalTheme.current.textColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                session.versionLabel.ifBlank { "OneConfig" },
                color = LocalTheme.current.textColorSecondary,
                fontSize = LocalTheme.current.typography.caption.fontSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier.offset(x = BellOutset),
            horizontalArrangement = Arrangement.spacedBy(FooterButtonGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NotificationBell()
            SettingsButton()
        }
    }
}

@Composable
private fun AccountHead() {
    val page = accountPage()
    if (page == null) {
        PlayerHead(HeadSize, shape = LocalTheme.current.sideBarNavigationEntryShape)
        return
    }
    val route = pageRoute(page)
    val entry by LocalShellNavController.current.currentBackStackEntryAsState()
    val shell = LocalShell.current
    val source = rememberInteractionSource()
    val hovered by source.collectIsHoveredAsState()
    IconButton(
        page.title.resolve(),
        { shell.openPage(route) },
        // the badge hangs over the head's corner, so only the head itself takes up room in the row
        Modifier.requiredSize(HeadSize).wrapContentSize(unbounded = true),
        tooltipPlacement = TooltipPlacement.AboveStart,
        interactionSource = source,
        frameSize = HeadFrame,
    ) {
        Box(Modifier.size(HeadFrame), contentAlignment = Alignment.Center) {
            PlayerHead(HeadSize, shape = LocalTheme.current.sideBarNavigationEntryShape)
            HeadBadge(page.icon, highlighted = hovered || entry.isOn(route), Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun HeadBadge(icon: String, highlighted: Boolean, modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    val circle = theme.shapes.circle
    Box(
        modifier.size(HeadBadgeSize)
            .background(if (highlighted) Accent else theme.sidebarBackground.copy(alpha = 1f), circle)
            .border(1.dp, theme.borderColor, circle),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, color = if (highlighted) Color.White else theme.textColor, modifier = Modifier.size(HeadBadgeIconSize))
    }
}

@Composable
private fun SettingsButton() {
    val entry by LocalShellNavController.current.currentBackStackEntryAsState()
    val shell = LocalShell.current
    IconButton(
        "cog",
        translated("oneconfig.pagegroup.settings", "Settings"),
        { shell.openPage(settingsRoute()) },
        size = ControlSize.Large,
        selected = entry.currentPage()?.inSettings == true,
        tooltipPlacement = TooltipPlacement.AboveCenter,
    )
}

internal fun ShellController.openPage(route: Any) {
    if (navigation.currentRoute != route) {
        navigation.navigate(route)
        return
    }
    search.clear()
    navigation.instantSearch()
}

private val HeadSize = 38.dp

private val HeadFrame = 50.dp

private val HeadBadgeSize = 22.dp

private val HeadBadgeIconSize = 13.dp

private val PopupGap = 12.dp

private val FooterButtonGap = 4.dp

private val BellGlyph = 18.dp

private val BellOutset = (ControlSize.Large.height - BellGlyph) / 2
