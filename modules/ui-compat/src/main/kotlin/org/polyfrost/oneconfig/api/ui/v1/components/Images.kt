@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import java.nio.file.Path
import org.polyfrost.design.ui.components.fromFile as kitFromFile
import org.polyfrost.design.ui.components.rememberImageBitmap as kitRememberImageBitmap

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.fromFile. This will be removed in a later release.", ReplaceWith("this.fromFile(path = path, maxBytes = maxBytes)", "org.polyfrost.design.ui.components.fromFile"))
@ExperimentalOneConfigUiApi
public fun PolyBitmap.Companion.fromFile(
    path: Path,
    maxBytes: Long = 16L shl 20,
): PolyBitmap? = this.kitFromFile(path = path, maxBytes = maxBytes)

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberImageBitmap. This will be removed in a later release.", ReplaceWith("rememberImageBitmap(path = path, maxWidth = maxWidth)", "org.polyfrost.design.ui.components.rememberImageBitmap"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberImageBitmap(
    path: Path,
    maxWidth: Int,
): ImageBitmap? = kitRememberImageBitmap(path = path, maxWidth = maxWidth)
