@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import org.polyfrost.design.ui.components.ShortcutHint as KitShortcutHint
import org.polyfrost.design.ui.components.ShortcutKeys as KitShortcutKeys
import org.polyfrost.design.ui.components.ShortcutSheet as KitShortcutSheet
import org.polyfrost.design.ui.components.ShortcutSheetDefaults as KitShortcutSheetDefaults
import org.polyfrost.design.ui.components.ShortcutSheetDialog as KitShortcutSheetDialog
import org.polyfrost.design.ui.components.ShortcutSheetPanel as KitShortcutSheetPanel
import org.polyfrost.design.ui.components.shortcutKeys as kitShortcutKeys

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShortcutInput. This will be removed in a later release.", ReplaceWith("ShortcutInput", "org.polyfrost.design.ui.components.ShortcutInput"))
@ExperimentalOneConfigUiApi
public sealed interface ShortcutInput {
    @Immutable
    public class Key(
        public val label: String,
    ) : ShortcutInput 

    public object Arrows : ShortcutInput

    @Immutable
    public class Mouse(
        public val gesture: MouseGesture,
        public val label: String,
    ) : ShortcutInput 

    @Immutable
    public class Label(
        public val text: String,
    ) : ShortcutInput 
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.Shortcut. This will be removed in a later release.", ReplaceWith("Shortcut", "org.polyfrost.design.ui.components.Shortcut"))
@ExperimentalOneConfigUiApi
@Immutable
public class Shortcut(
    public val description: String,
    public val inputs: List<ShortcutInput>,
) {
    public constructor(description: String, vararg keys: String) : this(description, keys.map { ShortcutInput.Key(it) })
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShortcutGroup. This will be removed in a later release.", ReplaceWith("ShortcutGroup", "org.polyfrost.design.ui.components.ShortcutGroup"))
@ExperimentalOneConfigUiApi
@Immutable
public class ShortcutGroup(
    public val title: String?,
    public val shortcuts: List<Shortcut>,
) 

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShortcutSheetDensity. This will be removed in a later release.", ReplaceWith("ShortcutSheetDensity", "org.polyfrost.design.ui.components.ShortcutSheetDensity"))
@ExperimentalOneConfigUiApi
public enum class ShortcutSheetDensity {
    Comfortable,
    Compact;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShortcutSheetDefaults. This will be removed in a later release.", ReplaceWith("ShortcutSheetDefaults", "org.polyfrost.design.ui.components.ShortcutSheetDefaults"))
@ExperimentalOneConfigUiApi
public object ShortcutSheetDefaults {
    public val rowMinHeight: Dp
        get() = KitShortcutSheetDefaults.rowMinHeight

    public val compactKeyHeight: Dp
        get() = KitShortcutSheetDefaults.compactKeyHeight

    public val dialogWidth: Dp
        get() = KitShortcutSheetDefaults.dialogWidth

    public const val dividerAlpha: Float = 0.5f

    public val title: String
         get() = KitShortcutSheetDefaults.title
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.shortcutKeys. This will be removed in a later release.", ReplaceWith("shortcutKeys(name = name)", "org.polyfrost.design.ui.components.shortcutKeys"))
@ExperimentalOneConfigUiApi
public fun shortcutKeys(
    name: String,
): List<ShortcutInput> = kitShortcutKeys(name = name).map { it.toOld() }

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShortcutKeys. This will be removed in a later release.", ReplaceWith("ShortcutKeys(inputs = inputs, modifier = modifier, density = density)", "org.polyfrost.design.ui.components.ShortcutKeys"))
@ExperimentalOneConfigUiApi
@Composable
public fun ShortcutKeys(
    inputs: List<ShortcutInput>,
    modifier: Modifier = Modifier,
    density: ShortcutSheetDensity = ShortcutSheetDensity.Comfortable,
) {
    KitShortcutKeys(inputs = inputs.map { it.toKit() }, modifier = modifier, density = density.toKit())
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShortcutSheet. This will be removed in a later release.", ReplaceWith("ShortcutSheet(groups = groups, modifier = modifier, columns = columns, density = density, columnGap = columnGap)", "org.polyfrost.design.ui.components.ShortcutSheet"))
@ExperimentalOneConfigUiApi
@Composable
public fun ShortcutSheet(
    groups: List<ShortcutGroup>,
    modifier: Modifier = Modifier,
    columns: Int = 1,
    density: ShortcutSheetDensity = ShortcutSheetDensity.Comfortable,
    columnGap: Dp = OneConfigTheme.current.spacing.xxl * 2,
) {
    KitShortcutSheet(groups = groups.map { it.toKit() }, modifier = modifier, columns = columns, density = density.toKit(), columnGap = columnGap)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShortcutSheetPanel. This will be removed in a later release.", ReplaceWith("ShortcutSheetPanel(groups = groups, modifier = modifier, title = title, columns = columns, density = density)", "org.polyfrost.design.ui.components.ShortcutSheetPanel"))
@ExperimentalOneConfigUiApi
@Composable
public fun ShortcutSheetPanel(
    groups: List<ShortcutGroup>,
    modifier: Modifier = Modifier,
    title: String? = null,
    columns: Int = 1,
    density: ShortcutSheetDensity = ShortcutSheetDensity.Compact,
) {
    KitShortcutSheetPanel(groups = groups.map { it.toKit() }, modifier = modifier, title = title, columns = columns, density = density.toKit())
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShortcutSheetDialog. This will be removed in a later release.", ReplaceWith("ShortcutSheetDialog(groups = groups, onDismiss = onDismiss, modifier = modifier, title = title, columns = columns, width = width, closeLabel = closeLabel)", "org.polyfrost.design.ui.components.ShortcutSheetDialog"))
@ExperimentalOneConfigUiApi
@Composable
public fun ShortcutSheetDialog(
    groups: List<ShortcutGroup>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = ShortcutSheetDefaults.title,
    columns: Int = 2,
    width: Dp = ShortcutSheetDefaults.dialogWidth,
    closeLabel: String = layoutString("oneconfig.ui.shortcuts.close", "Close"),
) {
    KitShortcutSheetDialog(groups = groups.map { it.toKit() }, onDismiss = onDismiss, modifier = modifier, title = title, columns = columns, width = width, closeLabel = closeLabel)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.ShortcutHint. This will be removed in a later release.", ReplaceWith("ShortcutHint(label = label, inputs = inputs, modifier = modifier)", "org.polyfrost.design.ui.components.ShortcutHint"))
@ExperimentalOneConfigUiApi
@Composable
public fun ShortcutHint(
    label: String,
    inputs: List<ShortcutInput>,
    modifier: Modifier = Modifier,
) {
    KitShortcutHint(label = label, inputs = inputs.map { it.toKit() }, modifier = modifier)
}
