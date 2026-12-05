package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ModalDialog(
    onDismiss: () -> Unit,
    width: Dp,
    height: Dp,
    padding: PaddingValues,
    spacing: Dp,
    dismissOnScrim: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalDialog(
        onDismiss,
        if (height.isSpecified) Modifier.height(height) else Modifier,
        width,
        dismissOnScrim = dismissOnScrim,
        padding = padding,
        spacing = spacing,
        scrollBody = false,
        content = content,
    )
}
