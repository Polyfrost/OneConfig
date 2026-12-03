@file:OptIn(ExperimentalOneConfigUiApi::class)
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.Filmstrip as KitFilmstrip
import org.polyfrost.design.ui.components.FilmstripDefaults as KitFilmstripDefaults
import org.polyfrost.design.ui.components.FilmstripTile as KitFilmstripTile
import org.polyfrost.design.ui.components.MediaTile as KitMediaTile
import org.polyfrost.design.ui.components.MediaTileDefaults as KitMediaTileDefaults
import org.polyfrost.design.ui.components.SelectDot as KitSelectDot

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MediaTileDefaults.", ReplaceWith("MediaTileDefaults", "org.polyfrost.design.ui.components.MediaTileDefaults"))
@ExperimentalOneConfigUiApi
public object MediaTileDefaults {
    @JvmField
    public val aspectRatio: Float = KitMediaTileDefaults.aspectRatio

    public val selectDotSize: Dp
        get() = KitMediaTileDefaults.selectDotSize

    public val selectDotRing: Dp
        get() = KitMediaTileDefaults.selectDotRing

    @JvmField
    public val scrimAlpha: Float = KitMediaTileDefaults.scrimAlpha

    @JvmField
    public val scrimStart: Float = KitMediaTileDefaults.scrimStart

    @JvmField
    public val subtitleAlpha: Float = KitMediaTileDefaults.subtitleAlpha
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.FilmstripDefaults.", ReplaceWith("FilmstripDefaults", "org.polyfrost.design.ui.components.FilmstripDefaults"))
@ExperimentalOneConfigUiApi
public object FilmstripDefaults {
    public val tileMinWidth: Dp
        get() = KitFilmstripDefaults.tileMinWidth

    @JvmField
    public val maxTiles: Int = KitFilmstripDefaults.maxTiles

    @JvmField
    public val restAlpha: Float = KitFilmstripDefaults.restAlpha

    public val gap: Dp
        @Composable get() = KitFilmstripDefaults.gap
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.MediaTile.", ReplaceWith("MediaTile(onClick = onClick, label = label, modifier = modifier, selected = selected, onSelectedChange = onSelectedChange, selecting = selecting, title = title, subtitle = subtitle, aspectRatio = aspectRatio, enabled = enabled, shape = shape, interactionSource = interactionSource, actions = actions, badge = badge, tags = tags, image = image)", "org.polyfrost.design.ui.components.MediaTile"))
@ExperimentalOneConfigUiApi
@Composable
public fun MediaTile(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onSelectedChange: ((Boolean) -> Unit)? = null,
    selecting: Boolean = false,
    title: String? = null,
    subtitle: String? = null,
    aspectRatio: Float? = MediaTileDefaults.aspectRatio,
    enabled: Boolean = true,
    shape: Shape? = null,
    interactionSource: MutableInteractionSource? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    badge: (@Composable () -> Unit)? = null,
    tags: (@Composable RowScope.() -> Unit)? = null,
    image: @Composable BoxScope.() -> Unit,
) {
    KitMediaTile(onClick = onClick, label = label, modifier = modifier, selected = selected, onSelectedChange = onSelectedChange, selecting = selecting, title = title, subtitle = subtitle, aspectRatio = aspectRatio, enabled = enabled, shape = shape, interactionSource = interactionSource, actions = actions, badge = badge, tags = tags, image = image)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.SelectDot.", ReplaceWith("SelectDot(selected = selected, onClick = onClick, modifier = modifier, label = label, enabled = enabled, size = size)", "org.polyfrost.design.ui.components.SelectDot"))
@ExperimentalOneConfigUiApi
@Composable
public fun SelectDot(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = if (selected) layoutString("oneconfig.ui.selection.deselect", "Deselect") else layoutString("oneconfig.ui.selection.select", "Select"),
    enabled: Boolean = true,
    size: Dp = MediaTileDefaults.selectDotSize,
) {
    KitSelectDot(selected = selected, onClick = onClick, modifier = modifier, label = label, enabled = enabled, size = size)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.FilmstripTile.", ReplaceWith("FilmstripTile(selected = selected, onClick = onClick, label = label, modifier = modifier, shape = shape, interactionSource = interactionSource, content = content)", "org.polyfrost.design.ui.components.FilmstripTile"))
@ExperimentalOneConfigUiApi
@Composable
public fun FilmstripTile(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    KitFilmstripTile(selected = selected, onClick = onClick, label = label, modifier = modifier, shape = shape, interactionSource = interactionSource, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Filmstrip.", ReplaceWith("Filmstrip(count = count, index = index, onIndexChange = onIndexChange, label = label, modifier = modifier, itemKey = itemKey, tileMinWidth = tileMinWidth, maxTiles = maxTiles, aspectRatio = aspectRatio, gap = gap, tileModifier = tileModifier, shape = shape, previousLabel = previousLabel, nextLabel = nextLabel, thumbnail = thumbnail)", "org.polyfrost.design.ui.components.Filmstrip"))
@ExperimentalOneConfigUiApi
@Composable
public fun Filmstrip(
    count: Int,
    index: Int,
    onIndexChange: (Int) -> Unit,
    label: (Int) -> String,
    modifier: Modifier = Modifier,
    itemKey: ((Int) -> Any)? = null,
    tileMinWidth: Dp = FilmstripDefaults.tileMinWidth,
    maxTiles: Int = FilmstripDefaults.maxTiles,
    aspectRatio: Float = MediaTileDefaults.aspectRatio,
    gap: Dp = FilmstripDefaults.gap,
    tileModifier: (Int) -> Modifier = { Modifier },
    shape: Shape? = null,
    previousLabel: String = layoutString("oneconfig.ui.filmstrip.previous", "Earlier items"),
    nextLabel: String = layoutString("oneconfig.ui.filmstrip.next", "Later items"),
    thumbnail: @Composable BoxScope.(Int) -> Unit,
) {
    KitFilmstrip(count = count, index = index, onIndexChange = onIndexChange, label = label, modifier = modifier, itemKey = itemKey, tileMinWidth = tileMinWidth, maxTiles = maxTiles, aspectRatio = aspectRatio, gap = gap, tileModifier = tileModifier, shape = shape, previousLabel = previousLabel, nextLabel = nextLabel, thumbnail = thumbnail)
}
