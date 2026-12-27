@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toKit
import org.polyfrost.oneconfig.api.ui.v1.internal.compat.toOld
import org.polyfrost.design.ui.components.PageDots as KitPageDots
import org.polyfrost.design.ui.components.RadialMenu as KitRadialMenu
import org.polyfrost.design.ui.components.RadialMenuDefaults as KitRadialMenuDefaults
import org.polyfrost.design.ui.components.RadialMenuState as KitRadialMenuState
import org.polyfrost.design.ui.components.rememberRadialMenuState as kitRememberRadialMenuState

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.RadialMenuItem. This will be removed in a later release.", ReplaceWith("RadialMenuItem", "org.polyfrost.design.ui.components.RadialMenuItem"))
@ExperimentalOneConfigUiApi
@Immutable
public class RadialMenuItem(
    public val label: String,
    public val icon: String? = null,
    public val detail: String? = null,
    public val enabled: Boolean = true,
    public val dot: Color? = null,
    public val drawIcon: (DrawScope.(size: Size, tint: Color) -> Unit)? = null,
) 

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.RadialMenuInput. This will be removed in a later release.", ReplaceWith("RadialMenuInput", "org.polyfrost.design.ui.components.RadialMenuInput"))
@ExperimentalOneConfigUiApi
public enum class RadialMenuInput {
    Pointer,
    Steered;
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.RadialMenuSounds. This will be removed in a later release.", ReplaceWith("RadialMenuSounds", "org.polyfrost.design.ui.components.RadialMenuSounds"))
@ExperimentalOneConfigUiApi
@Immutable
public class RadialMenuSounds(
    public val open: UiSound? = UiSound.Open,
    public val highlight: UiSound? = UiSound.SliderTick,
    public val select: UiSound? = UiSound.Click,
    public val dismiss: UiSound? = UiSound.Close,
) 

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.RadialMenuDefaults. This will be removed in a later release.", ReplaceWith("RadialMenuDefaults", "org.polyfrost.design.ui.components.RadialMenuDefaults"))
@ExperimentalOneConfigUiApi
public object RadialMenuDefaults {
    public const val fadeMillis: Int = 120

    public val minDiameter: Dp
        get() = KitRadialMenuDefaults.minDiameter

    public val maxDiameter: Dp
        get() = KitRadialMenuDefaults.maxDiameter

    public const val windowShare: Float = 0.34f

    public val sounds: RadialMenuSounds
        get() = KitRadialMenuDefaults.sounds.toOld()

    public val silent: RadialMenuSounds
        get() = KitRadialMenuDefaults.silent.toOld()

    public val pixelRatio: Float
         get() = KitRadialMenuDefaults.pixelRatio

    public val glass: Boolean
        @Composable get() = KitRadialMenuDefaults.glass

    public fun hint(
        input: RadialMenuInput,
    ): String = KitRadialMenuDefaults.hint(input = input.toKit())

    public fun numberHint(
        count: Int,
    ): String = KitRadialMenuDefaults.numberHint(count = count)
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.RadialMenuState. This will be removed in a later release.", ReplaceWith("RadialMenuState", "org.polyfrost.design.ui.components.RadialMenuState"))
@ExperimentalOneConfigUiApi
@Stable
public class RadialMenuState private constructor(
    internal val kit: KitRadialMenuState,
    // the marker only tells this constructor apart from the public one
    @Suppress("UNUSED_PARAMETER") marker: Unit,
) {
    internal constructor(kit: KitRadialMenuState) : this(kit, Unit)

    public constructor() : this(KitRadialMenuState(), Unit)

    public val pointer: Offset
        get() = kit.pointer

    public val highlighted: Int
        get() = kit.highlighted

    public val closing: Boolean
        get() = kit.closing

    public val picked: Int
        get() = kit.picked

    public val instantClose: Boolean
        get() = kit.instantClose

    public fun steer(
        dx: Float,
        dy: Float,
    ) {
        kit.steer(dx = dx, dy = dy)
    }

    public fun aimAt(
        x: Float,
        y: Float,
    ) {
        kit.aimAt(x = x, y = y)
    }

    public fun highlight(
        index: Int,
    ): Boolean = kit.highlight(index = index)

    public fun step(
        delta: Int,
    ): Boolean = kit.step(delta = delta)

    public fun select(
        instant: Boolean = false,
    ): Int = kit.select(instant = instant)

    public fun dismiss(
        instant: Boolean = false,
    ) {
        kit.dismiss(instant = instant)
    }

    public fun reset() {
        kit.reset()
    }
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.rememberRadialMenuState. This will be removed in a later release.", ReplaceWith("rememberRadialMenuState()", "org.polyfrost.design.ui.components.rememberRadialMenuState"))
@ExperimentalOneConfigUiApi
@Composable
public fun rememberRadialMenuState(): RadialMenuState = kitRememberRadialMenuState().toOld()

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.RadialMenu. This will be removed in a later release.", ReplaceWith("RadialMenu(items = items, state = state, modifier = modifier, onSelect = onSelect, onDismiss = onDismiss, title = title, subtitle = subtitle, eyebrow = eyebrow, input = input, hint = hint, showNumbers = showNumbers, showCursor = showCursor, glass = glass, surfaceAlpha = surfaceAlpha, hubAlpha = hubAlpha, sounds = sounds, pixelRatio = pixelRatio, minDiameter = minDiameter, maxDiameter = maxDiameter, onScroll = onScroll, center = center, below = below, slot = slot)", "org.polyfrost.design.ui.components.RadialMenu"))
@ExperimentalOneConfigUiApi
@Composable
public fun RadialMenu(
    items: List<RadialMenuItem>,
    state: RadialMenuState,
    modifier: Modifier = Modifier,
    onSelect: ((Int) -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    title: String? = null,
    subtitle: String? = null,
    eyebrow: String? = null,
    input: RadialMenuInput = RadialMenuInput.Pointer,
    hint: String? = if (onDismiss != null || input != RadialMenuInput.Pointer) RadialMenuDefaults.hint(input) else null,
    showNumbers: Boolean = false,
    showCursor: Boolean = input == RadialMenuInput.Steered,
    glass: Boolean = RadialMenuDefaults.glass,
    surfaceAlpha: Float? = null,
    hubAlpha: Float? = null,
    sounds: RadialMenuSounds = RadialMenuDefaults.sounds,
    pixelRatio: Float = RadialMenuDefaults.pixelRatio,
    minDiameter: Dp = RadialMenuDefaults.minDiameter,
    maxDiameter: Dp = RadialMenuDefaults.maxDiameter,
    onScroll: ((Int) -> Unit)? = null,
    center: (@Composable (highlighted: RadialMenuItem?) -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    slot: (@Composable (item: RadialMenuItem, index: Int, highlighted: Boolean, tint: Color) -> Unit)? = null,
) {
    KitRadialMenu(items = items.map { it.toKit() }, state = state.toKit(), modifier = modifier, onSelect = onSelect, onDismiss = onDismiss, title = title, subtitle = subtitle, eyebrow = eyebrow, input = input.toKit(), hint = hint, showNumbers = showNumbers, showCursor = showCursor, glass = glass, surfaceAlpha = surfaceAlpha, hubAlpha = hubAlpha, sounds = sounds.toKit(), pixelRatio = pixelRatio, minDiameter = minDiameter, maxDiameter = maxDiameter, onScroll = onScroll, center = if (center == null) null else center.let { f -> { a0 -> f(a0?.toOld()) } }, below = below, slot = if (slot == null) null else slot.let { f -> { a0, a1, a2, a3 -> f(a0.toOld(), a1, a2, a3) } })
}

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.components.PageDots. This will be removed in a later release.", ReplaceWith("PageDots(count = count, index = index, modifier = modifier, framed = framed, glass = glass)", "org.polyfrost.design.ui.components.PageDots"))
@ExperimentalOneConfigUiApi
@Composable
public fun PageDots(
    count: Int,
    index: Int,
    modifier: Modifier = Modifier,
    framed: Boolean = false,
    glass: Boolean = true,
) {
    KitPageDots(count = count, index = index, modifier = modifier, framed = framed, glass = glass)
}
