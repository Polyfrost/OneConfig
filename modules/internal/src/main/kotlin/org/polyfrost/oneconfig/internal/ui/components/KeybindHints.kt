package org.polyfrost.oneconfig.internal.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.KeyCap
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind
import org.polyfrost.oneconfig.internal.OneConfigConfig
import java.util.function.Predicate

internal val CompactKeyCapHeight = 19.dp

@Composable
internal fun ComboCaps(bind: OneConfigKeybind, height: Dp, dim: Boolean = false) {
    if (!bind.isBound) return
    ComboCaps(bind.displayName(), height, dim)
}

@Composable
internal fun ComboCaps(name: String, height: Dp, dim: Boolean = false) {
    val alpha by Motion.animateFloatAsState(if (dim) 0.6f else 1f, label = "comboCapsDim")
    Row(
        Modifier.graphicsLayer { this.alpha = alpha },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        name.split(" + ").forEach { KeyCap(it, height = height) }
    }
}

@Composable
internal fun paletteKeyHint(): String? = keybindHint("paletteKeybind") { OneConfigConfig.paletteKeybind }

/** The OneConfig keybind opens the HUD editor from inside the menu, unless it is set to close the menu instead */
@Composable
internal fun hudEditorKeyHint(): String? =
    keybindHint("oneConfigKeybind", "keybindClosesGui") { OneConfigConfig.oneConfigKeybind.takeUnless { OneConfigConfig.keybindClosesGui } }

/** The name of the keybind [read] returns, kept current while any of the OneConfig preferences [options] change */
@Composable
private fun keybindHint(vararg options: String, read: () -> OneConfigKeybind?): String? {
    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val listener = Predicate<Any?> {
            revision++
            false
        }
        @Suppress("UNCHECKED_CAST") // the callback ignores the value, so any type fits
        val props = options.mapNotNull { OneConfigConfig.INSTANCE?.tree?.getProp(it) as Property<Any?>? }
        props.forEach { it.addCallback(listener) }
        onDispose { props.forEach { it.removeCallback(listener) } }
    }
    return remember(revision) { read()?.takeIf { it.isBound }?.displayName() }
}
