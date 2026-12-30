package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.components.PickerEntry
import org.polyfrost.oneconfig.api.ui.v1.components.PickerTileIcon
import org.polyfrost.oneconfig.internal.ui.components.picker.TilePicker as InternalTilePicker

class OneConfigUIPickerBridgeImpl : OneConfigUIPickerBridge {
    @Composable
    override fun <T : PickerEntry> TilePicker(
        entries: List<T>,
        selected: List<String>,
        onToggle: (String) -> Unit,
        icon: PickerTileIcon<T>,
        modifier: Modifier,
        maxEntries: Int,
        onClose: (() -> Unit)?,
        autoFocusSearch: Boolean,
        cellSize: Dp,
        gridMaxHeight: Dp,
        gutter: Dp,
        titleKey: String?,
        searchPlaceholderKey: String,
        emptyKey: String,
        header: @Composable (ColumnScope.() -> Unit)?,
    ) = InternalTilePicker(
        entries, selected, onToggle, icon, modifier, maxEntries, onClose, autoFocusSearch,
        cellSize, gridMaxHeight, gutter, titleKey, searchPlaceholderKey, emptyKey, header,
    )
}
