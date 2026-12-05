package org.polyfrost.oneconfig.internal.ui.components

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.polyfrost.oneconfig.internal.ui.shell.LocalShell
import org.polyfrost.design.ui.internal.components.scrollFade as fadeScrollEdges

@Composable
internal fun Modifier.scrollFade(state: ScrollableState): Modifier {
    val shell = LocalShell.current
    return fadeScrollEdges(state) { shell.layout.modDragging }
}
