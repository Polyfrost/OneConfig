package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.pickerBridge

/**
 * Something a [TilePicker] can show, identified by a stable [id] and searched by its [displayName] and [id].
 * The [id] must not be blank or start or end with whitespace.
 */
@ExperimentalOneConfigUiApi
public interface PickerEntry {
    public val id: String
    public val displayName: String
}

/** Draws the icon of one tile. [alpha] is below 1 while the tile is dimmed, for example when the picker is full. */
@ExperimentalOneConfigUiApi
public typealias PickerTileIcon<T> = @Composable (entry: T, modifier: Modifier, alpha: Float) -> Unit

/**
 * A searchable grid of icon tiles for picking entries, with the header, search field and result grid
 * all included.
 *
 * The picker holds no selection of its own: pass the current [selected] ids and update them from
 * [onToggle], for example with [toggleEntry]. [maxEntries] of `0` or less is unlimited and `1` behaves like
 * a radio group. Selected ids missing from [entries] still count toward [maxEntries] but have no tile, so
 * give players another way to remove them. The [modifier] supplies the surrounding chrome, minus [gutter] of side padding, so the
 * picker fits a dropdown, a panel or a whole screen.
 *
 * [entries] is filtered again only when a different list is passed, so pass a new list instead of
 * mutating the old one.
 *
 * The `*Key` strings are translation keys. A string that is not a known key is shown as it is.
 * [header] replaces the default title row.
 */
@ExperimentalOneConfigUiApi
@Composable
public fun <T : PickerEntry> TilePicker(
    entries: List<T>,
    selected: List<String>,
    onToggle: (String) -> Unit,
    icon: PickerTileIcon<T>,
    modifier: Modifier = Modifier,
    maxEntries: Int = 0,
    onClose: (() -> Unit)? = null,
    autoFocusSearch: Boolean = true,
    cellSize: Dp = 44.dp,
    gridMaxHeight: Dp = 300.dp,
    gutter: Dp = 12.dp,
    titleKey: String? = "oneconfig.picker.title",
    searchPlaceholderKey: String = "oneconfig.picker.search",
    emptyKey: String = "oneconfig.picker.empty",
    header: @Composable (ColumnScope.() -> Unit)? = null,
) {
    pickerBridge().TilePicker(
        entries, selected, onToggle, icon, modifier, maxEntries, onClose, autoFocusSearch,
        cellSize, gridMaxHeight, gutter, titleKey, searchPlaceholderKey, emptyKey, header,
    )
}

/**
 * Returns [selected] with [id] added, or removed when it is already there. Blank and duplicate ids are
 * dropped. With [maxEntries] of `1` the new id replaces the old one, and a full list ignores additions.
 * A [maxEntries] of `0` or less is unlimited.
 */
@ExperimentalOneConfigUiApi
public fun toggleEntry(selected: List<String>, id: String, maxEntries: Int): List<String> {
    val current = selected.map(String::trim).filter(String::isNotEmpty).distinct()
    val trimmed = id.trim()
    if (trimmed.isEmpty()) return current
    if (trimmed in current) return current - trimmed
    if (maxEntries == 1) return listOf(trimmed)
    if (maxEntries > 0 && current.size >= maxEntries) return current
    return current + trimmed
}
