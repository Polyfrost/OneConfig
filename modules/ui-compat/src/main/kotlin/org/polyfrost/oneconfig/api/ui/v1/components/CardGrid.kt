@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.CardGrid as KitCardGrid

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.CardGrid. This will be removed in a later release.", ReplaceWith("CardGrid(items = items, key = key, modifier = modifier, minCellWidth = minCellWidth, state = state, group = group, content = content)", "org.polyfrost.design.ui.components.CardGrid"))
@ExperimentalOneConfigUiApi
@Composable
public fun <T> CardGrid(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    minCellWidth: Dp = 180.dp,
    state: LazyGridState = rememberLazyGridState(),
    group: ((T) -> String)? = null,
    content: @Composable (T) -> Unit,
) {
    KitCardGrid(items = items, key = key, modifier = modifier, minCellWidth = minCellWidth, state = state, group = group, content = content)
}
