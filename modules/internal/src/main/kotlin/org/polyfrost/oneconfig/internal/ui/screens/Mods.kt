package org.polyfrost.oneconfig.internal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.v2.ScrollbarAdapter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositeShader
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.polyfrost.compose.host.controller.ControllerButton
import org.polyfrost.design.ui.a11y.A11yRole
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.Card
import org.polyfrost.design.ui.components.Confirm
import org.polyfrost.design.ui.components.ControlSize
import org.polyfrost.design.ui.components.Divider
import org.polyfrost.design.ui.components.EmptyState
import org.polyfrost.design.ui.components.IconButton
import org.polyfrost.design.ui.components.IconButtonDefaults
import org.polyfrost.design.ui.components.IconButtonStyle
import org.polyfrost.design.ui.components.InteractionStateSource
import org.polyfrost.design.ui.components.MenuAction
import org.polyfrost.design.ui.components.MenuEntry
import org.polyfrost.design.ui.components.MenuSeparator
import org.polyfrost.design.ui.components.ScrollContainer
import org.polyfrost.design.ui.components.SectionChevron
import org.polyfrost.design.ui.components.SectionHeader
import org.polyfrost.design.ui.components.TooltipBox
import org.polyfrost.design.ui.components.TooltipPlacement
import org.polyfrost.design.ui.components.contextMenu
import org.polyfrost.design.ui.components.control
import org.polyfrost.design.ui.components.controllerShortcut
import org.polyfrost.design.ui.components.hiddenUntilHover
import org.polyfrost.design.ui.components.keyNavigable
import org.polyfrost.design.ui.components.rememberGridReorderState
import org.polyfrost.design.ui.components.reorderAutoScroll
import org.polyfrost.design.ui.components.reorderContainer
import org.polyfrost.design.ui.components.reorderOverlay
import org.polyfrost.design.ui.components.reorderableItem
import org.polyfrost.design.ui.internal.components.Icon
import org.polyfrost.design.ui.internal.components.accentSheen
import org.polyfrost.design.ui.internal.components.canRenderIcon
import org.polyfrost.design.ui.internal.components.glassHover
import org.polyfrost.design.ui.internal.components.polyGlassSurface
import org.polyfrost.design.ui.internal.components.rememberInteractionSource
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.AccentBrush
import org.polyfrost.design.ui.internal.themes.AccentEnd
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.design.ui.internal.themes.concentric
import org.polyfrost.design.ui.internal.themes.contrastRatio
import org.polyfrost.design.ui.internal.themes.cornerRadiusOrNull
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.ui.v1.ModCardTypes
import org.polyfrost.oneconfig.api.ui.v1.ModToggles
import org.polyfrost.oneconfig.api.ui.v1.ModsPageDecorator
import org.polyfrost.oneconfig.api.ui.v1.ModsPageDecorators
import org.polyfrost.oneconfig.api.ui.v1.ReadOnlyModToggle
import org.polyfrost.oneconfig.api.ui.v1.menu.ModCardMenuContributors
import org.polyfrost.oneconfig.internal.ui.api.ConfigData
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.ConfigSource
import org.polyfrost.oneconfig.internal.ui.api.HotwireBridge
import org.polyfrost.oneconfig.internal.ui.api.ModCardTypeCollapseStore
import org.polyfrost.oneconfig.internal.ui.api.ModFavorites
import org.polyfrost.oneconfig.internal.ui.api.ModGridEntry
import org.polyfrost.oneconfig.internal.ui.api.ModHidden
import org.polyfrost.oneconfig.internal.ui.api.ModOrder
import org.polyfrost.oneconfig.internal.ui.api.ModSortStore
import org.polyfrost.oneconfig.internal.ui.api.PropertyModToggle
import org.polyfrost.oneconfig.internal.ui.api.ThirdPartyModCategories
import org.polyfrost.oneconfig.internal.ui.api.buildModGridEntries
import org.polyfrost.oneconfig.internal.ui.api.modCardOrder
import org.polyfrost.oneconfig.internal.ui.api.modFavoriteAt
import org.polyfrost.oneconfig.internal.ui.api.modGroupBounds
import org.polyfrost.oneconfig.internal.ui.components.ModToggleFlips
import org.polyfrost.oneconfig.internal.ui.components.StripTab
import org.polyfrost.oneconfig.internal.ui.components.TabStrip
import org.polyfrost.oneconfig.internal.ui.components.Text
import org.polyfrost.oneconfig.internal.ui.components.asRenderText
import org.polyfrost.oneconfig.internal.ui.components.localizedLabel
import org.polyfrost.oneconfig.internal.ui.components.rememberModEnabled
import org.polyfrost.oneconfig.internal.ui.components.scrollFade
import org.polyfrost.oneconfig.internal.ui.components.settings.identitySet
import org.polyfrost.oneconfig.internal.ui.components.settings.resetTree
import org.polyfrost.oneconfig.internal.ui.components.translated
import org.polyfrost.oneconfig.internal.ui.navigation.graph.HotwireGraph
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.search.searchMatches
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.oneconfig.internal.ui.shell.PageGutter
import org.polyfrost.oneconfig.internal.ui.shell.ShellNavigation
import org.polyfrost.oneconfig.internal.ui.shell.pageSearchQuery
import org.polyfrost.oneconfig.internal.ui.shell.rememberRestorableLazyGridState
import org.polyfrost.oneconfig.utils.v1.ClipboardHelper
import kotlin.math.roundToInt

enum class ModCategory(
    val title: String,
    val icon: String?,
    val configCategory: Config.Category?,
    val favoritesOnly: Boolean = false,
    val hiddenOnly: Boolean = false,
) {
    All("All", null, null),
    Favorited("Favorites", "star", null, favoritesOnly = true),
    Hypixel("Hypixel", "hypixel", Config.Category.HYPIXEL),
    Performance("Performance", "lightning-01", Config.Category.PERFORMANCE),
    Visuals("Visuals", "paintbrush", Config.Category.VISUALS),
    HUD("HUD", "hud", Config.Category.HUD),
    Utility("Utility", "settings", Config.Category.UTILITY),
    QoL("Quality of Life", "qol", Config.Category.QOL),
    Other("Other", null, Config.Category.OTHER),
    Hidden("Hidden", "eye-off", null, hiddenOnly = true);

    val label: String get() = translated("oneconfig.mods.category.${name.lowercase()}", title)

    fun holds(mod: ConfigData): Boolean = when {
        ModHidden.isHidden(mod.id) != hiddenOnly -> false
        favoritesOnly -> ModFavorites.isFavorite(mod.id)
        configCategory != null -> mod.category == configCategory
        else -> true
    }
}

@Composable
fun Mods() {
    DecoratedModsPage(ModsPageDecorators.all(), 0)
}

@Composable
private fun DecoratedModsPage(decorators: List<ModsPageDecorator>, index: Int) {
    val decorator = decorators.getOrNull(index) ?: return ModsPage()
    decorator.Decorate { DecoratedModsPage(decorators, index + 1) }
}

@Composable
private fun ModsPage() {
    var activeCategory by remember { mutableStateOf(ModCategory.All) }

    Column(verticalArrangement = Arrangement.spacedBy(19.dp)) {
        val cards = ConfigRegistry.modCardConfigs
        val counts = remember(cards, ConfigRegistry.revision, HudManager.revision, ThirdPartyModCategories.revision, ModFavorites.revision, ModHidden.revision) {
            ModCategory.entries.associateWith { category -> cards.count { category.holds(it) } }
        }
        val tabs = ModCategory.entries.filter {
            when {
                it == ModCategory.All || it.favoritesOnly || activeCategory == it -> true
                else -> counts.getValue(it) > 0
            }
        }.map { StripTab(it, it.label, counts.getValue(it)) }
        TabStrip(
            tabs,
            activeCategory,
            { activeCategory = it },
            Modifier.padding(horizontal = PageGutter),
        )
        ModsGrid(activeCategory)
    }
}

@Composable
fun ColumnScope.ModsGrid(category: ModCategory) {
    val registryRevision = ConfigRegistry.revision
    val hudRevision = HudManager.revision
    val categoryRevision = ThirdPartyModCategories.revision
    val favoriteRevision = ModFavorites.revision
    val hiddenRevision = ModHidden.revision
    val orderRevision = ModOrder.revision
    val sortMode = ModSortStore.selectedId
    val enabledStates = remember { mutableStateMapOf<String, Boolean>() }
    val stateSorted = sortMode == ModSortStore.ENABLED_FIRST || sortMode == ModSortStore.DISABLED_FIRST
    val stateKey: Any? = if (stateSorted) enabledStates.toMap() else null
    if (stateSorted) {
        LaunchedEffect(registryRevision) {
            while (true) {
                for (mod in ConfigRegistry.modCardConfigs) {
                    val on = runCatching { mod.toggle?.isEnabled() }.getOrNull() ?: continue
                    if (enabledStates[mod.id] != on) enabledStates[mod.id] = on
                }
                delay(STATE_SORT_POLL_MS)
            }
        }
    }
    val typeRevision = ModCardTypes.revision
    val toggleRevision = if (stateSorted) ModToggles.revision else 0
    val collapseRevision = ModCardTypeCollapseStore.revision
    val query = pageSearchQuery().trim()
    val filtered = remember(
        registryRevision, hudRevision, category, categoryRevision, favoriteRevision, hiddenRevision, orderRevision,
        typeRevision, sortMode, query, stateKey, toggleRevision,
    ) {
        ConfigRegistry.modCardConfigs
            .filter(category::holds)
            .filter { query.isEmpty() || it.matchesFilter(query) }
            .sortedWith(modCardOrder())
    }
    if (filtered.isEmpty() && query.isNotEmpty()) {
        Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(translated("oneconfig.mods.empty.filter", "No mods match \"%s\"", query), icon = "filter")
        }
        return
    }
    if (filtered.isEmpty() && (category.favoritesOnly || category.hiddenOnly)) {
        Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
            if (category.hiddenOnly) {
                EmptyState(
                    translated("oneconfig.mods.empty.hidden", "No hidden mods"),
                    icon = "eye-off",
                    text = translated("oneconfig.mods.empty.hidden.text", "Mods you hide from their card show up here."),
                )
            } else {
                EmptyState(
                    translated("oneconfig.mods.empty.favorites", "No favorite mods"),
                    icon = "star",
                    text = translated("oneconfig.mods.empty.favorites.text", "Star a mod on its card to keep it here."),
                )
            }
        }
        return
    }

    // mutated live while dragging so the grid re-lays out under the pointer
    val flat = remember(filtered, collapseRevision) {
        buildModGridEntries(filtered, ModCardTypeCollapseStore::isCollapsed)
    }
    val entries = remember(flat) { flat.toMutableStateList() }

    val gridState = rememberRestorableLazyGridState("mods")
    val navigation = LocalShell.current.navigation
    val density = LocalDensity.current
    val windowSize = LocalWindowInfo.current.containerSize
    // Only enable placement animations after the grid has been laid out for the current size
    var animateItems by remember(windowSize, density) { mutableStateOf(false) }
    val movedKey = remember { arrayOfNulls<Any>(1) }
    val reorderState = rememberGridReorderState(
        lazyState = gridState,
        onMove = { from, to ->
            movedKey[0] = entries[from].key
            entries.add(to, entries.removeAt(from))
        },
        onDragEnd = {
            val index = entries.indexOfFirst { it.key == movedKey[0] }
            movedKey[0] = null
            if (index >= 0) commitDrop(entries, index)
        },
        dropRange = { index -> modGroupBounds(entries, index) },
        onClick = { key -> entries.cardData(key)?.let { openModCard(it, navigation) } },
        crossAxisPadding = PageGutter,
    )
    val dropFavorite = reorderState.draggingKey
        ?.let { key -> entries.indexOfFirst { it.key == key } }
        ?.takeIf { it >= 0 }
        ?.let { index -> modFavoriteAt(entries, index, ModFavorites::isFavorite) }
    // the dragged card's index no longer applies once the list is rebuilt
    DisposableEffect(entries) {
        onDispose {
            movedKey[0] = null
            reorderState.cancel()
        }
    }

    // The overlay card is drawn as a sibling of the grid, but the page pane that wraps the nav host
    // clips its content, so it would be cut off at the pane edge. Drop that clip for as long as an
    // overlay card exists (dragging and the settle-back animation) so it can be seen in full.
    val overlayActive = reorderState.overlayKey != null
    val layout = LocalShell.current.layout
    DisposableEffect(overlayActive) {
        layout.markModDragging(overlayActive)
        onDispose { if (overlayActive) layout.markModDragging(false) }
    }

    // override scroll to stay in place instead of following the first visible item
    DisposableEffect(favoriteRevision) {
        gridState.requestScrollToItem(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
        onDispose { }
    }

    val focusManager = LocalFocusManager.current
    val gridLines = remember(flat) { modGridLines(flat, MOD_GRID_COLUMNS) }
    val cardHeight = with(density) { ModCardHeight.roundToPx() }
    val headerHeight = with(density) { ModHeaderHeightEstimate.roundToPx() }
    val scrollbarAdapter = remember(gridState, gridLines, cardHeight, headerHeight) { ModGridScrollbarAdapter(gridState, gridLines, cardHeight, headerHeight) }
    ScrollContainer(
        gridState,
        gutter = PageGutter,
        adapter = scrollbarAdapter,
        modifier = Modifier
            .weight(1f)
            // see overlayActive above: the overlay card has to be able to leave the grid while it exists
            .then(if (overlayActive) Modifier else Modifier.clipToBounds())
            // cards and their buttons consume their clicks, so only a click on empty space unfocuses the search field
            .pointerInput(focusManager) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (waitForUpOrCancellation() != null) focusManager.clearFocus()
                }
            }
            .reorderContainer(reorderState)
            .reorderAutoScroll(reorderState),
    ) {
        CompositionLocalProvider(LocalModEnabledStates provides enabledStates) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(MOD_GRID_COLUMNS),
            verticalArrangement = Arrangement.spacedBy(ModGridSpacing),
            horizontalArrangement = Arrangement.spacedBy(ModGridSpacing),
            contentPadding = PaddingValues(horizontal = PageGutter),
            modifier = Modifier.fillMaxSize().scrollFade(gridState).onGloballyPositioned {
                animateItems = true
            },
        ) {
            itemsIndexed(
                entries,
                key = { _, entry -> entry.key },
                contentType = { _, entry -> if (entry is ModGridEntry.Header) HEADER_CONTENT_TYPE else CARD_CONTENT_TYPE },
                span = { _, entry -> if (entry is ModGridEntry.Header) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
            ) { index, entry ->
                when (entry) {
                    is ModGridEntry.Header -> ModTypeHeader(
                        entry,
                        modifier = if (animateItems) Modifier.animateItem(placementSpec = Motion.itemPlacementSpec()) else Modifier,
                        onToggle = { ModCardTypeCollapseStore.toggle(entry.type.id) },
                    )

                    is ModGridEntry.Card -> {
                        val mod = entry.data
                        val dragging = reorderState.draggingKey == mod.id
                        val outlineAlpha = Motion.animateFloatAsState(if (dragging) 1f else 0f)
                        val favoriteSlot = if (dragging) dropFavorite == true else ModFavorites.isFavorite(mod.id)
                        ModCard(
                            mod,
                            modifier = Modifier
                                .then(
                                    if (animateItems) {
                                        Modifier.animateItem(
                                            placementSpec = if (dragging) null else Motion.itemPlacementSpec(),
                                        )
                                    } else {
                                        Modifier
                                    },
                                )
                                .dropSlotOutline(favoriteSlot) { outlineAlpha.value }
                                .reorderableItem(reorderState, mod.id, index),
                            hoverHint = reorderState.overlayKey == null,
                        )
                    }
                }
            }
        }
        }
        // drawn over the grid so it passes above the other cards
        val draggedId = reorderState.overlayKey
        val dragged = remember(entries, draggedId) { draggedId?.let(entries::cardData) }
        if (dragged != null) {
            ModCard(
                dragged,
                modifier = Modifier.reorderOverlay(reorderState),
                favorite = dropFavorite ?: ModFavorites.isFavorite(dragged.id),
                interactive = false,
            )
        }
    }
}

private val LocalModEnabledStates = staticCompositionLocalOf<MutableMap<String, Boolean>?> { null }

@Composable
private fun ModTypeHeader(entry: ModGridEntry.Header, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    val secondary = LocalTheme.current.textColorSecondary
    val title = localizedLabel(entry.type.title) ?: entry.type.title
    val icon = remember(entry.type.icon) { entry.type.icon?.takeIf(::canRenderIcon) }
    SectionHeader(
        title,
        modifier,
        onToggle = onToggle,
        contentPadding = PaddingValues(0.dp),
        title = { _, _ ->
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Divider(Modifier.weight(1f))
                icon?.let { Icon(it, color = secondary, modifier = Modifier.size(14.dp)) }
                Text(title, color = secondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                if (!entry.expanded && entry.cardCount > 0) {
                    Text("(${entry.cardCount})", color = secondary, fontSize = 11.sp)
                }
                SectionChevron(entry.expanded)
                Divider(Modifier.weight(1f))
            }
        },
    )
}

private fun ConfigData.matchesFilter(query: String): Boolean =
    listOfNotNull(title.asRenderText(), id, description, authors).any { searchMatches(it, query, 0) }

private fun List<ModGridEntry>.cardData(key: Any): ConfigData? =
    firstNotNullOfOrNull { (it as? ModGridEntry.Card)?.data?.takeIf { mod -> mod.id == key } }

private fun openModCard(mod: ConfigData, navigation: ShellNavigation) {
    val onOpen = mod.onOpen
    when {
        // Hotwire's card would open its own screen, but OneConfig has a page for it
        mod.id == "hotwire" && HotwireBridge.instance != null -> navigation.navigate(HotwireGraph)
        onOpen != null -> onOpen()
        mod.source == ConfigSource.OC -> navigation.navigate(ModConfigRoute(mod.id))
    }
}

private fun modCardMenu(mod: ConfigData, navigation: ShellNavigation): List<MenuEntry> {
    val toggle = mod.toggle
    val favorite = ModFavorites.isFavorite(mod.id)
    val hidden = ModHidden.isHidden(mod.id)
    val tree = ConfigRegistry.findTree(mod.id)
    val resettable = mod.source == ConfigSource.OC && tree != null && tree.getMetadata<Boolean>("ui_only") != true
    val hasHud = HudManager.providers().any { it.configId == mod.id } || HudManager.instances().any { it.configId == mod.id }
    val contributed = ModCardMenuContributors.entriesFor(mod.id)
    return buildList {
        add(
            MenuAction(
                translated("oneconfig.mods.menu.open", "Open settings"),
                { openModCard(mod, navigation) },
                icon = "settings",
                enabled = mod.onOpen != null || mod.source == ConfigSource.OC,
            ),
        )
        add(
            MenuAction(
                if (favorite) translated("oneconfig.mods.menu.unfavorite", "Remove from favorites")
                else translated("oneconfig.mods.menu.favorite", "Add to favorites"),
                { ModFavorites.toggle(mod.id) },
                icon = if (favorite) "star-filled" else "star",
            ),
        )
        add(
            MenuAction(
                if (hidden) translated("oneconfig.mods.menu.show", "Show mod") else translated("oneconfig.mods.menu.hide", "Hide mod"),
                { ModHidden.toggle(mod.id) },
                icon = if (hidden) "eye" else "eye-off",
            ),
        )
        if (toggle != null) {
            val on = toggle.isEnabled()
            add(
                MenuAction(
                    if (on) translated("oneconfig.mods.menu.disable", "Disable") else translated("oneconfig.mods.menu.enable", "Enable"),
                    {
                        if (!on && toggle.needsSetup()) {
                            openModCard(mod, navigation)
                        } else {
                            toggle.setEnabled(!on)
                            ModToggleFlips.count++
                        }
                    },
                    icon = if (on) "x-circle" else "check-circle",
                    enabled = toggle !is ReadOnlyModToggle,
                    disabledReason = (toggle as? ReadOnlyModToggle)?.lockedReason?.takeIf { it.isNotBlank() }
                        ?: translated("oneconfig.mods.toggle.locked", "This mod is switched on and off somewhere else."),
                ),
            )
        }
        if (hasHud || resettable) add(MenuSeparator)
        if (hasHud) {
            add(MenuAction(translated("oneconfig.mods.menu.hud_editor", "Open HUD editor"), { HudManager.openEditor() }, icon = "hud"))
        }
        if (resettable) {
            add(
                MenuAction(
                    translated("oneconfig.mods.menu.reset", "Reset to defaults"),
                    { confirmReset(mod, tree) },
                    icon = "refresh",
                    danger = true,
                ),
            )
        }
        add(MenuSeparator)
        add(MenuAction(translated("oneconfig.mods.menu.copy_id", "Copy mod id"), { ClipboardHelper.setString(mod.id) }, icon = "copy", detail = mod.id))
        if (contributed.isNotEmpty()) {
            add(MenuSeparator)
            addAll(contributed)
        }
    }
}

internal fun confirmReset(mod: ConfigData, tree: Tree) {
    val ownSwitch = (mod.toggle as? PropertyModToggle)?.property
    Confirm.ask(
        title = translated("oneconfig.mods.menu.reset.title", "Reset %s?", mod.title.asRenderText()),
        text = translated("oneconfig.mods.menu.reset.text", "Every setting of this mod goes back to its default. This can't be undone."),
        confirmLabel = translated("oneconfig.mods.menu.reset.confirm", "Reset settings"),
        onConfirm = { resetTree(tree, identitySet().also { seen -> ownSwitch?.let(seen::add) }) },
        icon = "refresh",
    )
}

/** Persists the arrangement and the favorite state after a card is dropped at [index] */
private fun commitDrop(entries: List<ModGridEntry>, index: Int) {
    val dropped = (entries.getOrNull(index) as? ModGridEntry.Card)?.data ?: return
    if (modFavoriteAt(entries, index, ModFavorites::isFavorite) != ModFavorites.isFavorite(dropped.id)) {
        ModFavorites.toggle(dropped.id)
    }
    if (ModSortStore.alphabetical) return
    val group = entries.slice(modGroupBounds(entries, index)).filterIsInstance<ModGridEntry.Card>().map { it.data.id }
    val shown = ConfigRegistry.modCardConfigs.sortedWith(modCardOrder()).map { it.id }
    val members = group.toSet()
    if (shown.filter { it in members } == group) return
    ModOrder.reorder(group, shown)
    ModSortStore.select(ModSortStore.CUSTOM)
}

/** Dashed outline on the dragged card's slot, in the favorite color while it would land as a [favorite] */
@Composable
private fun Modifier.dropSlotOutline(favorite: Boolean, alpha: () -> Float): Modifier {
    val theme = LocalTheme.current
    val shape = theme.modCardShape
    val color = if (favorite) theme.favoriteColor else theme.textColorSecondary
    return drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
        val stroke = Stroke(1.5.dp.toPx(), pathEffect = dash)
        onDrawBehind {
            val a = alpha()
            if (a == 0f) return@onDrawBehind
            drawOutline(outline, color.copy(alpha = 0.08f * a))
            drawOutline(outline, color.copy(alpha = 0.6f * a), style = stroke)
        }
    }
}

private const val HEADER_CONTENT_TYPE = "header"
private const val CARD_CONTENT_TYPE = "card"

private const val MOD_GRID_COLUMNS = 4
private val ModGridSpacing = 19.dp
private val ModCardHeight = 140.dp
private val ModHeaderHeightEstimate = 16.dp

private class ModGridLines(val firstItem: IntArray, val header: BooleanArray, val lineOfItem: IntArray) {
    val size: Int get() = firstItem.size
}

private fun modGridLines(entries: List<ModGridEntry>, columns: Int): ModGridLines {
    val firstItem = ArrayList<Int>()
    val header = ArrayList<Boolean>()
    val lineOfItem = IntArray(entries.size)
    var slot = columns
    entries.forEachIndexed { index, entry ->
        if (entry is ModGridEntry.Header) {
            firstItem.add(index)
            header.add(true)
            slot = columns
        } else {
            if (slot >= columns) {
                firstItem.add(index)
                header.add(false)
                slot = 0
            }
            slot++
        }
        lineOfItem[index] = firstItem.size - 1
    }
    return ModGridLines(firstItem.toIntArray(), header.toBooleanArray(), lineOfItem)
}

private class ModGridScrollbarAdapter(
    private val state: LazyGridState,
    private val lines: ModGridLines,
    private val cardHeight: Int,
    private val headerHeight: Int,
) : ScrollbarAdapter {
    private var measuredHeaderHeight = -1
    private var measuredCardHeight = -1

    private fun measure() {
        for (item in state.layoutInfo.visibleItemsInfo) {
            when (item.contentType) {
                HEADER_CONTENT_TYPE -> measuredHeaderHeight = item.size.height
                CARD_CONTENT_TYPE -> measuredCardHeight = item.size.height
            }
        }
    }

    private fun lineHeight(line: Int): Int {
        val card = if (measuredCardHeight >= 0) measuredCardHeight else cardHeight
        return if (!lines.header[line]) card else if (measuredHeaderHeight >= 0) measuredHeaderHeight else headerHeight
    }

    private fun lineOffset(line: Int, spacing: Int): Int {
        var offset = 0
        for (i in 0 until line) offset += lineHeight(i) + spacing
        return offset
    }

    override val viewportSize: Double
        get() = state.layoutInfo.viewportSize.height.toDouble()

    override val contentSize: Double
        get() {
            val info = state.layoutInfo
            val spacing = info.mainAxisItemSpacing
            measure()
            val total = (lineOffset(lines.size, spacing) - spacing).coerceAtLeast(0)
            return (total + info.beforeContentPadding + info.afterContentPadding).toDouble()
        }

    override val scrollOffset: Double
        get() {
            val line = lines.lineOfItem.getOrNull(state.firstVisibleItemIndex) ?: return 0.0
            measure()
            val offset = lineOffset(line, state.layoutInfo.mainAxisItemSpacing) + state.firstVisibleItemScrollOffset
            return offset.toDouble().coerceIn(0.0, maxOffset)
        }

    private val maxOffset: Double get() = (contentSize - viewportSize).coerceAtLeast(0.0)

    override suspend fun scrollTo(scrollOffset: Double) {
        if (lines.size == 0) return
        val target = scrollOffset.coerceIn(0.0, maxOffset).roundToInt()
        measure()
        val spacing = state.layoutInfo.mainAxisItemSpacing
        var line = 0
        var start = 0
        while (line < lines.size - 1) {
            val next = start + lineHeight(line) + spacing
            if (next > target) break
            start = next
            line++
        }
        state.scrollToItem(lines.firstItem[line], target - start)
    }
}

private val ModCardFooterHeight = 36.dp

private val ModCardNameSize = 14.sp

private val ModCardGlowHeight = 50.dp

private val ModCardInsetFooterInset = 6.dp

private val ModCardToggleDot = 6.dp
private val ModCardToggleRing = 12.dp
private val ModCardToggleGlow = 5.dp
private val ModCardToggleUnavailable = Color(0xFF4F505B)

private const val ModCardToggleRingDarken = 0.42f
private val ModCardToggleRingShade = Color(0xFF181600)

private const val ReadOnlyTogglePollMs = 250L
private const val STATE_SORT_POLL_MS = 250L

/**
 * [hoverHint] faintly shows an empty star on hover, and a card that is not [interactive] lets clicks and scrolling
 * pass through
 */
@Composable
fun ModCard(
    mod: ConfigData,
    modifier: Modifier = Modifier,
    favorite: Boolean = ModFavorites.isFavorite(mod.id),
    hoverHint: Boolean = true,
    interactive: Boolean = true,
) {
    val interactionSource = remember { InteractionStateSource() }
    val footerInteractions = rememberInteractionSource()
    val theme = LocalTheme.current

    val toggleRevision = ModToggles.revision
    val toggle = remember(mod, toggleRevision) { mod.toggle }
    var enabled by rememberModEnabled(toggle)
    val enabledStates = LocalModEnabledStates.current
    if (interactive && enabledStates != null) {
        LaunchedEffect(mod.id, enabled) { enabledStates[mod.id] = enabled }
    }
    val locked = toggle is ReadOnlyModToggle
    if (toggle is ReadOnlyModToggle) {
        LaunchedEffect(toggle) {
            while (true) {
                enabled = toggle.isEnabled()
                delay(ReadOnlyTogglePollMs)
            }
        }
    }
    val footerAccent by Motion.animateFloatAsState(if (enabled) 1f else 0f)
    val insetFooter = theme.insetModFooter
    val insetFooterShape = theme.modCardShape.concentric(ModCardInsetFooterInset)
    val footerTextColor by Motion.animateColorAsState(
        if (enabled) (if (insetFooter && contrastRatio(theme.textColor, Accent) >= 3f) theme.textColor else theme.accentTextColor) else theme.textColor.copy(alpha = 0.75f)
    )
    val glowStrength by Motion.animateFloatAsState(if (enabled) 0.5f else 0f)
    val navigation = LocalShell.current.navigation
    val open = { openModCard(mod, navigation) }

    val flip = {
        if (toggle != null) {
            if (!enabled && toggle.needsSetup()) {
                open()
            } else {
                toggle.setEnabled(!enabled)
                enabled = toggle.isEnabled()
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth().height(ModCardHeight)
            .then(
                if (interactive) {
                    // cards never take focus, otherwise they slide in from off screen when scrolled back into view
                    Modifier
                        .keyNavigable()
                        .contextMenu { modCardMenu(mod, navigation) }
                        .controllerShortcut(
                            ControllerButton.Y,
                            if (enabled) "oneconfig.controller.turn_off" else "oneconfig.controller.turn_on",
                            if (enabled) "Turn off" else "Turn on",
                            enabled = toggle != null && !locked,
                            onPress = flip,
                        )
                } else {
                    Modifier
                },
            ),
        onClick = if (interactive) ({ openModCard(mod, navigation) }) else null,
        label = mod.title.asRenderText(),
        interactionSource = interactionSource,
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val preview = if (LocalShell.current.warming) null else mod.preview
                val icon = remember(mod.icon) { mod.icon?.takeIf(::canRenderIcon) }
                if (preview != null) {
                    preview(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp))
                } else if (icon != null) {
                    Icon(icon, color = theme.textColor, modifier = Modifier.size(48.dp))
                } else {
                    Text(
                        remember(mod.title) { mod.title.asRenderText() },
                        theme.typography.titleSmall,
                        color = theme.textColor,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .then(
                        if (insetFooter) {
                            Modifier
                                .padding(start = 5.dp, end = 5.dp, bottom = 5.dp)
                                .glassHover(insetFooterShape, pull = 0.75.dp)
                                .polyGlassSurface(insetFooterShape)
                                .clip(insetFooterShape)
                        } else {
                            Modifier
                        },
                    )
                    .fillMaxWidth()
                    .heightIn(min = ModCardFooterHeight)
                    .background(theme.textColor.copy(alpha = 0.08f * (1f - footerAccent)))
                    .background(AccentBrush, alpha = footerAccent)
                    .accentSheen(alpha = footerAccent)
                    .then(
                        if (toggle != null && interactive && !locked) {
                            Modifier
                                .focusProperties { canFocus = false }
                                .control(
                                    mod.title.asRenderText(),
                                    flip,
                                    role = A11yRole.Switch,
                                    checked = enabled,
                                    indication = false,
                                    interactionSource = footerInteractions,
                                )
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    mod.title,
                    color = footerTextColor,
                    fontSize = ModCardNameSize,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (LocalTheme.current.shadowEnabled && !insetFooter) {
            val vignetteColor = theme.textColor
            Box(
                Modifier.fillMaxSize().drawWithCache {
                    val vignette = Brush.radialGradient(
                        colors = listOf(
                            vignetteColor.copy(alpha = 0f),
                            vignetteColor.copy(alpha = 0.04f),
                            vignetteColor.copy(alpha = 0.08f)
                        ),
                        center = size.center,
                        radius = size.minDimension * 0.9f
                    )
                    val glowHeight = ModCardGlowHeight.toPx().coerceAtMost(size.height)
                    val glowTop = size.height - glowHeight
                    val glow = ShaderBrush(
                        CompositeShader(
                            LinearGradientShader(Offset.Zero, Offset(size.width, 0f), listOf(Accent, AccentEnd)),
                            LinearGradientShader(
                                Offset(0f, glowTop), Offset(0f, size.height),
                                listOf(Accent.copy(0f), Accent.copy(0.2f), Accent.copy(0.4f)),
                                listOf(0f, 0.4f, 1f),
                            ),
                            BlendMode.DstIn,
                        )
                    )
                    onDrawBehind {
                        drawRect(vignette)
                        drawRect(
                            glow,
                            topLeft = Offset(0f, glowTop),
                            size = Size(size.width, glowHeight),
                            alpha = glowStrength,
                        )
                    }
                }
            )
        }
        Row(Modifier.padding(CardToggleInset)) {
            FavoriteStar(
                mod = mod,
                favorite = favorite,
                cardInteractions = interactionSource,
                hoverHint = hoverHint,
                interactive = interactive,
            )
            HideToggle(
                mod = mod,
                cardInteractions = interactionSource,
                interactive = interactive,
            )
        }
        Box(Modifier.align(Alignment.TopEnd).padding(11.dp)) {
            TooltipBox(
                when {
                    toggle is ReadOnlyModToggle -> toggle.lockedReason?.takeIf { it.isNotBlank() }
                        ?: translated("oneconfig.mods.toggle.locked", "This mod is switched on and off somewhere else.")
                    toggle != null -> translated("oneconfig.mods.toggle.available", "This mod can be toggled on and off.")
                    else -> translated("oneconfig.mods.toggle.unavailable", "This mod doesn't support being toggled.")
                },
                placement = TooltipPlacement.AboveCenter,
            ) {
                if (locked) {
                    Icon(
                        "lock",
                        color = if (enabled) Accent else theme.textColor.copy(alpha = 0.6f),
                        modifier = Modifier.size(ModCardToggleRing),
                    )
                } else Box(Modifier.size(ModCardToggleRing), contentAlignment = Alignment.Center) {
                    val shade = ModCardToggleRingShade
                    val unavailable = ModCardToggleUnavailable
                    val ringStart = if (toggle != null) lerp(Accent, shade, ModCardToggleRingDarken) else unavailable.copy(alpha = 0.5f)
                    val ringEnd = if (toggle != null) lerp(AccentEnd, shade, ModCardToggleRingDarken) else ringStart
                    val ring = lerp(ringStart, ringEnd, 0.5f)
                    val dot = unavailable
                    // drawn around one centre, since laying the dot out inside the ring lands it on a pixel boundary off-centre
                    Box(
                        Modifier.fillMaxSize().drawWithCache {
                            val glowRadius = (ModCardToggleRing / 2 + ModCardToggleGlow).toPx()
                            val inner = size.minDimension / 2f / glowRadius
                            val glow = Brush.radialGradient(
                                inner to ring.copy(alpha = 0.41f),
                                inner + (1f - inner) * 0.4f to ring.copy(alpha = 0.25f),
                                inner + (1f - inner) * 0.8f to ring.copy(alpha = 0.09f),
                                1f to Color.Transparent,
                                center = size.center, radius = glowRadius,
                            )
                            val dotSize = ModCardToggleDot.toPx()
                            val dotInset = (size.minDimension - dotSize) / 2f
                            val ringOutline = theme.circleShape.createOutline(size, layoutDirection, this)
                            val dotOutline = theme.circleShape.createOutline(Size(dotSize, dotSize), layoutDirection, this)
                            val ringBrush = Brush.linearGradient(listOf(ringStart, ringEnd), Offset.Zero, Offset(size.width, size.height))
                            val dotBrush = Brush.linearGradient(listOf(Accent, AccentEnd), Offset.Zero, Offset(dotSize, dotSize))
                            onDrawBehind {
                                if (toggle != null) drawCircle(glow, radius = glowRadius)
                                drawOutline(ringOutline, ringBrush)
                                translate(dotInset, dotInset) {
                                    if (toggle != null) {
                                        drawOutline(dotOutline, dotBrush)
                                    } else {
                                        drawOutline(dotOutline, dot)
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteStar(
    mod: ConfigData,
    favorite: Boolean,
    cardInteractions: InteractionStateSource,
    hoverHint: Boolean,
    interactive: Boolean,
    modifier: Modifier = Modifier,
) {
    val theme = LocalTheme.current
    val cardHovered = cardInteractions.hovered
    val color by Motion.animateColorAsState(if (favorite) theme.favoriteColor else theme.textColor)
    val glow by Motion.animateFloatAsState(if (favorite) 1f else 0f)
    val glowColor = theme.favoriteColor
    CardCornerToggle(
        icon = if (favorite) "star-filled" else "star",
        label = if (favorite) translated("oneconfig.mods.menu.unfavorite", "Remove from favorites")
        else translated("oneconfig.mods.menu.favorite", "Add to favorites"),
        color = color,
        shown = favorite || hoverHint && cardHovered,
        emphasized = favorite,
        interactive = interactive,
        modifier = modifier.drawWithCache {
            val radius = (CardToggleIconSize / 2 + ModCardToggleGlow).toPx()
            val inner = (CardToggleIconSize / 2).toPx() / radius * FavoriteGlowCore
            val brush = Brush.radialGradient(
                inner to glowColor.copy(alpha = 0.41f),
                inner + (1f - inner) * 0.4f to glowColor.copy(alpha = 0.25f),
                inner + (1f - inner) * 0.8f to glowColor.copy(alpha = 0.09f),
                1f to Color.Transparent,
                center = size.center, radius = radius,
            )
            onDrawBehind { if (glow > 0f) drawCircle(brush, radius = radius, alpha = glow) }
        },
        shape = cardCornerShape(),
    ) { ModFavorites.toggle(mod.id) }
}

private const val FavoriteGlowCore = 0.6f

@Composable
private fun HideToggle(
    mod: ConfigData,
    cardInteractions: InteractionStateSource,
    interactive: Boolean,
    modifier: Modifier = Modifier,
) {
    val hidden = ModHidden.isHidden(mod.id)
    val cardHovered = cardInteractions.hovered
    CardCornerToggle(
        icon = if (hidden) "eye-off" else "eye",
        label = if (hidden) translated("oneconfig.mods.menu.show", "Show mod") else translated("oneconfig.mods.menu.hide", "Hide mod"),
        color = LocalTheme.current.textColor,
        shown = hidden || cardHovered,
        emphasized = hidden,
        interactive = interactive,
        modifier = modifier,
    ) { ModHidden.toggle(mod.id) }
}

@Composable
private fun CardCornerToggle(
    icon: String,
    label: String,
    color: Color,
    shown: Boolean,
    emphasized: Boolean,
    interactive: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = IconButtonDefaults.shape(IconButtonStyle.Ghost),
    onClick: () -> Unit,
) {
    val source = remember { InteractionStateSource() }
    val hovered = source.hovered
    val emphasis by Motion.animateFloatAsState(if (emphasized || hovered) 1f else CardToggleHintAlpha)
    val toggleModifier = modifier
        .size(CardToggleSize)
        .hiddenUntilHover(shown)
        .focusProperties { canFocus = false }
        .graphicsLayer { alpha = emphasis }
    if (!interactive) {
        Box(toggleModifier, contentAlignment = Alignment.Center) {
            Icon(icon, color = color, modifier = Modifier.size(CardToggleIconSize))
        }
        return
    }
    IconButton(
        icon,
        label,
        onClick,
        toggleModifier,
        size = ControlSize.Large,
        tooltip = null,
        tint = color,
        interactionSource = source,
        shape = shape,
    )
}

@Composable
private fun cardCornerShape(): Shape {
    val theme = LocalTheme.current
    val base = IconButtonDefaults.shape(IconButtonStyle.Ghost)
    val outer = theme.modCardShape.cornerRadiusOrNull() ?: return base
    val button = theme.buttonShape.cornerRadiusOrNull() ?: return base
    val inner = minOf(button, CardToggleSize / 4)
    val corner = (outer - CardToggleInset).coerceAtLeast(inner)
    return remember(corner, inner) { RoundedCornerShape(topStart = corner, topEnd = inner, bottomEnd = inner, bottomStart = inner) }
}


private val CardToggleInset = 4.dp
private val CardToggleSize = 24.dp
private val CardToggleIconSize = 18.dp
private const val CardToggleHintAlpha = 0.6f
