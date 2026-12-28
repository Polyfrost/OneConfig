@file:OptIn(ExperimentalOneConfigUiApi::class)
// keeps the deprecated UI kit working on top of design-ui
@file:Suppress("DEPRECATION")

package org.polyfrost.oneconfig.api.ui.v1.a11y

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.a11y.Motion as KitMotion

@Deprecated("Moved to design-ui as org.polyfrost.design.ui.a11y.Motion. This will be removed in a later release.", ReplaceWith("Motion", "org.polyfrost.design.ui.a11y.Motion"))
@ExperimentalOneConfigUiApi
public object Motion {
    public const val fast: Int = 120

    public const val standard: Int = 150

    @JvmStatic
    public val reduced: Boolean
         get() = KitMotion.reduced

    @JvmStatic
    public fun <T> spec(
        spec: AnimationSpec<T>,
    ): AnimationSpec<T> = KitMotion.spec(spec = spec)

    @JvmStatic
    public fun <T> finiteSpec(
        spec: FiniteAnimationSpec<T>,
    ): FiniteAnimationSpec<T> = KitMotion.finiteSpec(spec = spec)

    @JvmStatic
    public fun enter(
        enter: EnterTransition,
    ): EnterTransition = KitMotion.enter(enter = enter)

    @JvmStatic
    public fun exit(
        exit: ExitTransition,
    ): ExitTransition = KitMotion.exit(exit = exit)

    @JvmStatic
    public fun <T> tweenSpec(
        durationMillis: Int = standard,
    ): FiniteAnimationSpec<T> = KitMotion.tweenSpec(durationMillis = durationMillis)

    @JvmStatic
    public fun colorSpec(
        durationMillis: Int = standard,
    ): FiniteAnimationSpec<Color> = KitMotion.colorSpec(durationMillis = durationMillis)

    @JvmStatic
    public fun itemPlacementSpec(): FiniteAnimationSpec<IntOffset>? = KitMotion.itemPlacementSpec()

    @Composable
    public fun animateColorAsState(
        target: Color,
        spec: AnimationSpec<Color> = tween(standard),
        label: String = "ColorAnimation",
    ): State<Color> = KitMotion.animateColorAsState(target = target, spec = spec, label = label)

    @Composable
    public fun animateFloatAsState(
        target: Float,
        spec: AnimationSpec<Float> = tween(standard),
        label: String = "FloatAnimation",
    ): State<Float> = KitMotion.animateFloatAsState(target = target, spec = spec, label = label)

    @Composable
    public fun animateDpAsState(
        target: Dp,
        spec: AnimationSpec<Dp> = tween(standard),
        label: String = "DpAnimation",
    ): State<Dp> = KitMotion.animateDpAsState(target = target, spec = spec, label = label)

    @Composable
    public fun animateInfiniteFloat(
        initial: Float,
        target: Float,
        spec: InfiniteRepeatableSpec<Float>,
        label: String = "InfiniteAnimation",
    ): State<Float> = KitMotion.animateInfiniteFloat(initial = initial, target = target, spec = spec, label = label)
}
