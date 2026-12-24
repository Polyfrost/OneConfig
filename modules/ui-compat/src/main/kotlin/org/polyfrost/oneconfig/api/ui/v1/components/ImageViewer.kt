@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.components.ImageViewer as KitImageViewer

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ImageViewer. This will be removed in a later release.", ReplaceWith("ImageViewer(count = count, index = index, onIndexChange = onIndexChange, modifier = modifier, onDismiss = onDismiss, thumbnail = thumbnail, thumbnailLabel = thumbnailLabel, itemKey = itemKey, tileModifier = tileModifier, tileShape = tileShape, filmstripPreviousLabel = filmstripPreviousLabel, filmstripNextLabel = filmstripNextLabel, image = image)", "org.polyfrost.design.ui.components.ImageViewer"))
@ExperimentalOneConfigUiApi
@Composable
public fun ImageViewer(
    count: Int,
    index: Int,
    onIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    thumbnail: (@Composable BoxScope.(Int) -> Unit)? = null,
    thumbnailLabel: (Int) -> String = { layoutString("oneconfig.ui.image.thumbnail", "Image %s", it + 1) },
    itemKey: ((Int) -> Any)? = null,
    tileModifier: (Int) -> Modifier = { Modifier },
    tileShape: Shape? = null,
    filmstripPreviousLabel: String = layoutString("oneconfig.ui.filmstrip.previous", "Earlier items"),
    filmstripNextLabel: String = layoutString("oneconfig.ui.filmstrip.next", "Later items"),
    image: @Composable (Int) -> Unit,
) {
    KitImageViewer(count = count, index = index, onIndexChange = onIndexChange, modifier = modifier, onDismiss = onDismiss, thumbnail = thumbnail, thumbnailLabel = thumbnailLabel, itemKey = itemKey, tileModifier = tileModifier, tileShape = tileShape, filmstripPreviousLabel = filmstripPreviousLabel, filmstripNextLabel = filmstripNextLabel, image = image)
}
