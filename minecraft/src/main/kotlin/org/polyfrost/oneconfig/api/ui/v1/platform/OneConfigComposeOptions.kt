@file:OptIn(ExperimentalOneConfigUiApi::class, ExperimentalDesignUiApi::class, InternalDesignUiApi::class)

package org.polyfrost.oneconfig.api.ui.v1.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import org.polyfrost.compose.host.ComposeOptions
import org.polyfrost.compose.host.FocusRingStyle
import org.polyfrost.compose.host.SceneKind
import org.polyfrost.compose.host.WheelHandler
import org.polyfrost.compose.minecraft.hud.HudLayer
import org.polyfrost.compose.minecraft.screen.ComposeScreen
import org.polyfrost.design.ui.ExperimentalDesignUiApi
import org.polyfrost.design.ui.InternalDesignUiApi
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.design.ui.a11y.A11y
import org.polyfrost.design.ui.a11y.Motion
import org.polyfrost.design.ui.components.releaseFeedback
import org.polyfrost.design.ui.host.LocalPolyHost
import org.polyfrost.design.ui.host.PolyFocusRing
import org.polyfrost.design.ui.host.PolyLayer
import org.polyfrost.design.ui.host.PolyRoot
import org.polyfrost.design.ui.internal.components.AnimationsMotionScale
import org.polyfrost.design.ui.internal.components.WheelGlideRouter
import org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen
import org.polyfrost.oneconfig.internal.ui.keybind.KeybindRecordingBus

object OneConfigComposeOptions : ComposeOptions() {
    override val animationScale: Float get() = AnimationsMotionScale.scaleFactor

    override val reducedMotion: Boolean get() = Motion.reduced

    @Composable
    override fun Decorate(owner: Any, content: @Composable () -> Unit) {
        val host = remember(owner) { if (owner is ComposeScreen) ScreenPolyHost(owner) else OneConfigPolyHost }
        CompositionLocalProvider(LocalPolyHost provides host) {
            PolyRoot(owner, if (owner is HudLayer) PolyLayer.Hud else PolyLayer.Screen, content = content)
        }
    }

    override fun onSceneCreated(owner: Any, kind: SceneKind) {
        if (kind == SceneKind.HudLayer) OneConfigUIScreen.stopWarmUp()
    }

    override fun onInputKind(owner: Any, keyboard: Boolean) = A11y.reportInput(keyboard)

    override fun onRemoved(owner: Any) = releaseFeedback(owner)

    override val focusRing: FocusRingStyle
        get() {
            val ring = PolyFocusRing.active ?: return FocusRingStyle.Default
            return FocusRingStyle(ring.color, ring.gapColor, ring.width, ring.gap, ring.cornerRadius)
        }

    override val isCapturingInput: Boolean get() = KeybindRecordingBus.isRecording

    override fun consumeEscape(owner: Any): Boolean = KeybindRecordingBus.consumeEscape()

    override fun consumeMouse(owner: Any, button: Int, pressed: Boolean): Boolean = KeybindRecordingBus.consumeMouse(button, pressed)

    override fun createWheelHandler(kind: SceneKind): WheelHandler = WheelGlideRouter()
}
