package org.polyfrost.oneconfig.internal.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import org.polyfrost.design.ui.a11y.A11yRole
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.IconButtonStyle
import org.polyfrost.design.ui.components.SearchField
import org.polyfrost.design.ui.components.TextField
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.TooltipPlacement
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.components.LocalSearchFieldFocused
import org.polyfrost.design.ui.internal.components.iconButtonLabel
import org.polyfrost.design.ui.internal.components.rememberInteractionSource
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.ui.v1.keybind.trackTextInputFocus
import org.polyfrost.oneconfig.internal.ui.LocalCloseRequest
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.ModLinks
import org.polyfrost.oneconfig.internal.ui.components.ContentSlide.SwappedPage
import org.polyfrost.oneconfig.internal.ui.navigation.currentPageTitle
import org.polyfrost.oneconfig.internal.ui.navigation.graph.HotwireAddRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.HotwireGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModsRoute
import org.polyfrost.oneconfig.internal.ui.navigation.isOn
import org.polyfrost.oneconfig.internal.ui.navigation.searchPlaceholder
import org.polyfrost.oneconfig.internal.ui.screens.ModSortControl
import org.polyfrost.oneconfig.internal.ui.screens.hotwireInfo
import org.polyfrost.oneconfig.internal.ui.screens.openHotwireScreen
import org.polyfrost.oneconfig.internal.ui.search.submenuSteps
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.LocalShellNavController
import org.polyfrost.oneconfig.internal.ui.shell.SearchFocus
import org.polyfrost.oneconfig.internal.ui.shell.ShellNavigation
import org.polyfrost.design.ui.components.Text as KitText
@Composable
fun Header(modifier: Modifier = Modifier) {
    val controller = LocalShell.current.navigation
    val closeRequest = LocalCloseRequest.current
    val backStackEntry by LocalShellNavController.current.currentBackStackEntryAsState()
    val searching = showsSettingsSearch()
    val title = remember(backStackEntry, ConfigRegistry.revision, searching) {
        if (searching) HeaderTitle(listOf(TitleSegment(translated("oneconfig.settings.results", "Search Results")))) else backStackEntry.headerTitle()
    }
    val openOriginalScreen = title?.openOriginalScreen
    // historyRevision reads snapshot state so this recomposes and re-queries the stacks whenever the
    // (plain ArrayDeque) history changes; the stacks stay the single source of truth.
    controller.historyRevision
    val configId = title?.configId
    val links = remember(configId, ConfigRegistry.revision) { configId?.let(ModLinks::of) ?: ModLinks.None }
    var titleSpace by remember { mutableIntStateOf(0) }
    var titleWidth by remember { mutableIntStateOf(0) }
    val linksWidth = with(LocalDensity.current) { modLinkButtonsWidth(links.pinned.size).roundToPx() }
    val linksFit = links.pinned.isNotEmpty() && titleWidth > 0 && titleWidth + linksWidth <= titleSpace
    val settings = showsSettingsSidebar()
    val swaps = controller.swapsPages
    val canGoBack = controller.canGoBack()
    val canGoForward = controller.canGoForward()

    Row(
        modifier = modifier.fillMaxWidth().height(36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    "left-arrow",
                    iconButtonLabel("left-arrow"),
                    { controller.back() },
                    Modifier.size(32.dp),
                    enabled = canGoBack,
                    style = IconButtonStyle.Ghost,
                    tint = LocalTheme.current.textColor,
                )
                IconButton(
                    "right-arrow",
                    iconButtonLabel("right-arrow"),
                    { controller.forward() },
                    Modifier.size(32.dp),
                    enabled = canGoForward,
                    style = IconButtonStyle.Ghost,
                    tint = LocalTheme.current.textColor,
                )
            }
            Spacer(Modifier.size(24.dp))
            Row(
                Modifier.weight(1f).onSizeChanged { titleSpace = it.width }.clipToBounds(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    title,
                    Modifier.wrapContentWidth(Alignment.Start, unbounded = true).onSizeChanged { titleWidth = it.width },
                    transitionSpec = { if (swaps) EnterTransition.None togetherWith ExitTransition.None using null else fadeIn() togetherWith fadeOut() using null }
                ) { headerTitle ->
                    SwappedPage {
                        headerTitle?.let { info ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TitleBreadcrumb(info.segments, controller)
                                TitleAuthorByline(info.authors)
                                TitleInfoTooltip(info)
                            }
                        }
                    }
                }
                if (linksFit) ModLinkButtons(links.pinned)
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Settings has its search field in the sidebar
            if (!settings) PageFilterBar()
            if (backStackEntry?.destination?.hasRoute(ModsRoute::class) == true) ModSortControl()
            val entryId = backStackEntry?.id
            val pageMenu = HeaderMenus.entriesFor(entryId)
            val modMenu = title?.configId?.takeIf { hasModHeaderMenu(it, openOriginalScreen) }
                ?.let { id -> { modHeaderMenu(id, openOriginalScreen) } }
                // a page of OneConfig's own in place of a mod's screen, with no config to offer more for
                ?: openOriginalScreen?.let { open -> { listOf(originalMenuEntry(open)) } }
            val menuLinks = if (linksFit) links.more else links.all
            withModLinks(pageMenu ?: modMenu, menuLinks)?.let { HeaderMoreButton(it) }
            IconButton("close", iconButtonLabel("close"), { closeRequest() }, Modifier.padding(start = 8.dp).size(32.dp))
        }
    }
}

/**
 * The header title and its extra info, resolved purely from the entry currently on top of the back
 * stack.
 */
private data class TitleSegment(val text: Any, val route: Any? = null)

private data class HeaderTitle(
    val segments: List<TitleSegment>,
    val authors: String? = null,
    val credits: String? = null,
    val version: String? = null,
    val openOriginalScreen: Runnable? = null,
    val configId: String? = null,
)

private fun NavBackStackEntry?.headerTitle(): HeaderTitle? {
    val entry = this ?: return null
    val destination = entry.destination

    if (destination.hasRoute(ModConfigRoute::class)) {
        val route = runCatching { entry.toRoute<ModConfigRoute>() }.getOrNull() ?: return null
        val config = ConfigRegistry.findById(route.id) ?: return null
        val tree = ConfigRegistry.findTree(route.id)
        val trail = route.submenu?.let { tree?.submenuSteps(it) }.orEmpty()
        return HeaderTitle(
            segments = listOf(TitleSegment(config.title.asRenderText(), ModConfigRoute(route.id))) +
                trail.map { step ->
                    TitleSegment(step.tree.localizedTitle().asRenderText(), ModConfigRoute(route.id, submenu = step.path))
                },
            authors = config.authors,
            credits = config.credits,
            version = config.version,
            openOriginalScreen = tree?.getMetadata<Runnable>("open_original_screen"),
            configId = route.id,
        )
    }

    if (entry.isOn(HotwireGraph)) {
        // the graph, as the sidebar opens, so going back to it from either doesn't open the page twice
        val hotwire = TitleSegment(entry.currentPageTitle() ?: "Hotwire", HotwireGraph)
        val segments = if (destination.hasRoute(HotwireAddRoute::class)) {
            listOf(hotwire, TitleSegment(translated("oneconfig.page.hotwire.add_mods", "Add mods")))
        } else {
            listOf(hotwire)
        }
        val info = hotwireInfo()
        return HeaderTitle(segments, info?.authors, info?.credits, info?.version, openHotwireScreen)
    }

    return entry.currentPageTitle()?.let { HeaderTitle(listOf(TitleSegment(it))) }
}

@Composable
private fun TitleBreadcrumb(segments: List<TitleSegment>, controller: ShellNavigation) {
    val theme = LocalTheme.current
    val style = theme.typography.display.copy(fontWeight = FontWeight.Medium)
    Row(verticalAlignment = Alignment.CenterVertically) {
        segments.forEachIndexed { index, segment ->
            val route = segment.route.takeIf { index < segments.lastIndex }
            if (index > 0) {
                KitText("/", Modifier.padding(horizontal = 6.dp), theme.textColorSecondary, style)
            }
            if (route == null) {
                KitText(segment.text.asRenderText(), color = theme.textColor, style = style, legacyFormatting = true)
            } else {
                val interactionSource = rememberInteractionSource()
                val isHovered by interactionSource.collectIsHoveredAsState()
                val color by Motion.animateColorAsState(if (isHovered) theme.textColor else theme.textColorSecondary)
                KitText(
                    segment.text.asRenderText(),
                    Modifier.control(
                        segment.text.asRenderText(),
                        { controller.navigate(route) },
                        role = A11yRole.Link,
                        indication = false,
                        interactionSource = interactionSource,
                    ),
                    color = color,
                    style = style,
                    legacyFormatting = true,
                )
            }
        }
    }
}

@Composable
private fun TitleAuthorByline(authors: String?) {
    val byline = authors?.authorByline() ?: return
    val theme = LocalTheme.current
    KitText(byline, color = theme.textColorSecondary, style = theme.typography.bodyMedium)
}

private fun String.authorByline(): String? {
    val authors = split(',')
        .mapNotNull { it.trim().takeIf(String::isNotEmpty) }
    val first = authors.firstOrNull() ?: return null
    val remaining = authors.size - 1
    return if (remaining > 0) {
        translated("oneconfig.header.byline.more", "by %s and %s more...", first, remaining)
    } else {
        translated("oneconfig.header.byline", "by %s", first)
    }
}

@Composable
private fun TitleInfoTooltip(title: HeaderTitle) {
    val version = title.version
    val authors = title.authors
    val credits = title.credits
    if (version == null && authors == null && credits == null) return
    val theme = LocalTheme.current

    TooltipBox(
        tooltip = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (authors != null) {
                    KitText(translated("oneconfig.header.author", "Author: %s", authors), color = theme.textColor, style = theme.typography.small)
                }
                if (credits != null) {
                    KitText(translated("oneconfig.header.credits", "Credits: %s", credits), color = theme.textColor, style = theme.typography.small)
                }
                if (version != null) {
                    KitText(translated("oneconfig.header.version", "Version: %s", version), color = theme.textColor, style = theme.typography.small)
                }
            }
        },
        placement = TooltipPlacement.BelowStart,
    ) {
        Box(
            modifier = Modifier.size(22.dp).focusable(),
            contentAlignment = Alignment.Center,
        ) {
            Icon("info", color = theme.textColorSecondary, modifier = Modifier.size(14.dp))
        }
    }
}

/**
 * Tells a field it lost the focus a little late
 *
 * Any press takes the focus and opening a page gives it back, which would otherwise flash the field's border on every click
 */
private class SteadyFocusSource : MutableInteractionSource {
    private val source = MutableInteractionSource()

    override val interactions: Flow<Interaction> get() = source.interactions

    override suspend fun emit(interaction: Interaction) {
        if (interaction is FocusInteraction.Unfocus) delay(FOCUS_LOSS_DELAY_MILLIS)
        source.emit(interaction)
    }

    override fun tryEmit(interaction: Interaction): Boolean = source.tryEmit(interaction)

    private companion object {
        const val FOCUS_LOSS_DELAY_MILLIS = 250L
    }
}

@Composable
// keeps the parameter order callers already use
@Suppress("ComposableParamOrder")
fun GlobalSearchBar(
    /** Replaces the page's own placeholder and stays shown while the empty field is focused */
    placeholderText: String? = null,
    /** Replaces the magnifying glass, and with it the bar fills its [modifier] at [fontSize] */
    leading: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Unspecified,
    size: ControlSize = ControlSize.ExtraLarge,
) {
    val navController = LocalShellNavController.current
    val search = LocalShell.current.search
    val backStackEntry by navController.currentBackStackEntryAsState()
    val placeholder by remember(backStackEntry) { derivedStateOf { searchPlaceholder(backStackEntry) } }

    var searchText by remember { mutableStateOf(TextFieldValue(search.query, TextRange(search.query.length))) }
    val interactionSource = remember { SteadyFocusSource() }
    var isFocused by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val searchFocused = LocalSearchFieldFocused.current

    LaunchedEffect(searchText.text) { search.update(searchText.text) }
    LaunchedEffect(search.query) {
        if (search.query != searchText.text) searchText = TextFieldValue(search.query, TextRange(search.query.length))
    }
    LaunchedEffect(isFocused) { search.updateFieldFocused(isFocused) }

    val focusManager = LocalFocusManager.current

    LaunchedEffect(search.focusRequest) {
        val request = search.focusRequest ?: return@LaunchedEffect
        withFrameNanos { }
        if (request == SearchFocus.Unfocus) {
            if (isFocused) focusManager.clearFocus()
        } else {
            if (request == SearchFocus.SelectAll) {
                searchText = searchText.copy(selection = TextRange(0, searchText.text.length))
            }
            if (!isFocused) {
                try {
                    focusRequester.requestFocus()
                } catch (_: IllegalStateException) {
                }
            }
        }
        search.consumeFocusRequest()
    }

    val fieldModifier = Modifier.trackTextInputFocus().onFocusChanged {
        isFocused = it.hasFocus
        searchFocused?.value = it.hasFocus
    }
    if (leading != null) {
        // the kit's search field has no slot for its icon, so the minimal menu's bar is a text field with its own clear button
        TextField(
            value = searchText,
            onValueChange = { searchText = it },
            modifier = modifier.then(fieldModifier),
            placeholder = placeholderText ?: placeholder,
            size = size,
            leading = leading,
            trailing = if (searchText.text.isEmpty()) null else ({
                IconButton(
                    "close",
                    translated("oneconfig.ui.search.clear", "Clear search"),
                    { searchText = TextFieldValue() },
                    Modifier.size(22.dp),
                    size = ControlSize.Compact,
                    tooltip = null,
                )
            }),
            fontSize = fontSize,
            focusRequester = focusRequester,
            interactionSource = interactionSource,
        )
        return
    }
    SearchField(
        value = searchText,
        onValueChange = { searchText = it },
        modifier = Modifier.width(256.dp).then(fieldModifier),
        placeholder = placeholderText ?: placeholder,
        size = ControlSize.Regular,
        focusRequester = focusRequester,
        interactionSource = interactionSource,
        hidePlaceholderWhenFocused = placeholderText == null,
    )
}
