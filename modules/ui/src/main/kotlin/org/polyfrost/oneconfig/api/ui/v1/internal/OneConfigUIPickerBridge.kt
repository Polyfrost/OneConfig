package org.polyfrost.oneconfig.api.ui.v1.internal

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.PickerEntry
import org.polyfrost.oneconfig.api.ui.v1.components.PickerTileIcon

@ExperimentalOneConfigUiApi
@InternalOneConfigUiApi
public interface OneConfigUIPickerBridge {
    @Composable
    public fun <T : PickerEntry> TilePicker(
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
    )
}

@ExperimentalOneConfigUiApi
private val loadedPickerBridge: OneConfigUIPickerBridge? by lazy {
    loadBridge(OneConfigUIPickerBridge::class.java, "OneConfig pickers cannot be used")
}

@ExperimentalOneConfigUiApi
internal fun pickerBridge(): OneConfigUIPickerBridge =
    loadedPickerBridge ?: error("No OneConfigUIPickerBridge is available; OneConfig pickers cannot be used")
