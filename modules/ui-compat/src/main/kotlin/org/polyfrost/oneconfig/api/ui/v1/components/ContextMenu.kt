@file:JvmMultifileClass
@file:JvmName("MenuKt")
@file:OptIn(ExperimentalOneConfigUiApi::class, InternalOneConfigUiApi::class, ExperimentalVersionOverloading::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.MappedList
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.ContextMenu as KitContextMenu
import org.polyfrost.design.ui.components.ContextMenuRoot as KitContextMenuRoot
import org.polyfrost.design.ui.components.ContextMenuState as KitContextMenuState
import org.polyfrost.design.ui.components.contextMenu as kitContextMenu
import org.polyfrost.design.ui.components.rememberContextMenuState as kitRememberContextMenuState

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ContextMenu. This will be removed in a later release.", ReplaceWith("ContextMenu(expanded = expanded, offset = offset, onDismiss = onDismiss, modifier = modifier, content = content)", "org.polyfrost.design.ui.components.ContextMenu"))
@ExperimentalOneConfigUiApi
@Composable
public fun ContextMenu(
    expanded: Boolean,
    offset: IntOffset,
    onDismiss: () -> Unit,
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    KitContextMenu(expanded = expanded, offset = offset, onDismiss = onDismiss, modifier = modifier, content = content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ContextMenu. This will be removed in a later release.", ReplaceWith("ContextMenu(expanded = expanded, offset = offset, onDismiss = onDismiss, entries = entries, modifier = modifier)", "org.polyfrost.design.ui.components.ContextMenu"))
@ExperimentalOneConfigUiApi
@Composable
public fun ContextMenu(
    expanded: Boolean,
    offset: IntOffset,
    onDismiss: () -> Unit,
    entries: List<MenuEntry>,
    @IntroducedAt("1.8.0") modifier: Modifier = Modifier,
) {
    KitContextMenu(expanded = expanded, offset = offset, onDismiss = onDismiss, entries = entries.map { it.toKit() }, modifier = modifier)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ContextMenuState. This will be removed in a later release.", ReplaceWith("ContextMenuState", "org.polyfrost.design.ui.components.ContextMenuState"))
@ExperimentalOneConfigUiApi
public class ContextMenuState private constructor(
    internal val kit: KitContextMenuState,
    // the marker only tells this constructor apart from the public one
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    internal constructor(kit: KitContextMenuState) : this(kit, Unit)

    public val isOpen: Boolean
         get() = kit.isOpen

    public fun open(
        at: Offset,
        entries: List<MenuEntry>,
    ) {
        kit.open(at = at, entries = MappedList(entries) { it.toKit() })
    }

    public fun close() {
        kit.close()
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberContextMenuState. This will be removed in a later release.", ReplaceWith("rememberContextMenuState(popupSounds = popupSounds)", "org.polyfrost.design.ui.components.rememberContextMenuState"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberContextMenuState(
    popupSounds: Boolean = false,
): ContextMenuState = kitRememberContextMenuState(popupSounds = popupSounds).toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ContextMenuRoot. This will be removed in a later release.", ReplaceWith("ContextMenuRoot(content = content)", "org.polyfrost.design.ui.components.ContextMenuRoot"))
@InternalOneConfigUiApi
@ExperimentalOneConfigUiApi
@Composable
public fun ContextMenuRoot(
    content: @Composable () -> Unit,
) {
    KitContextMenuRoot(content = content)
}

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun ContextMenuHost(content: @Composable () -> Unit) {
    ContextMenuRoot(content)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.contextMenu. This will be removed in a later release.", ReplaceWith("this.contextMenu(enabled = enabled, onOpened = onOpened, popupSounds = popupSounds, entries = entries)", "org.polyfrost.design.ui.components.contextMenu"))
@ExperimentalOneConfigUiApi
public fun Modifier.contextMenu(
    enabled: Boolean = true,
    onOpened: (() -> Unit)? = null,
    popupSounds: Boolean = false,
    entries: () -> List<MenuEntry>,
): Modifier = this.kitContextMenu(enabled = enabled, onOpened = onOpened, popupSounds = popupSounds, entries = { MappedList(entries()) { it.toKit() } })

@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@ExperimentalOneConfigUiApi
@Composable
public fun Modifier.contextMenu(items: () -> List<MenuAction>): Modifier = contextMenu(true, null, entries = items)
