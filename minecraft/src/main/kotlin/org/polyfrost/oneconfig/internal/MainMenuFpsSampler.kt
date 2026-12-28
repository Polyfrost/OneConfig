/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.internal

import net.minecraft.client.Minecraft
//~ if = 1.8.9 'LevelLoadingScreen' -> 'ReceivingLevelScreen'
import net.minecraft.client.gui.screens.LevelLoadingScreen
import net.minecraft.client.gui.screens.TitleScreen
import org.polyfrost.oneconfig.api.event.v1.EventManager
import org.polyfrost.oneconfig.api.event.v1.events.FramebufferRenderEvent
import org.polyfrost.oneconfig.api.event.v1.events.MainMenuFpsEvent
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.compose.host.ComposeHost
import org.polyfrost.compose.minecraft.screen.ComposeScreen
import org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import kotlin.math.max
import kotlin.math.min

class MainMenuFpsSampler private constructor() {

    private var started = false
    private var lastTickNanos = 0L
    private var elapsedNanos = 0L
    private var settledNanos = 0L
    private var fpsSum = 0L
    private var sampleCount = 0

    private fun tick(): Boolean {
        val screen: Any? = Platform.screen().current<Any>()
        val mc = Minecraft.getInstance()
        val now = System.nanoTime()
        var gap = min(now - lastTickNanos, MAX_TICK_GAP_NANOS)
        lastTickNanos = now

        if (started && mc.level != null) return finish()

        if (!mc.isWindowActive) {
            setSampling(false) // don't fight power saving while nobody is looking
            elapsedNanos = 0L
            fpsSum = 0L
            sampleCount = 0
            settledNanos = 0L
            return false
        }

        if (!started) {
            if (screen !is TitleScreen || hasOverlay()) return false
            started = true
            elapsedNanos = 0L
            gap = 0L
        }
        //~ if = 1.8.9 'LevelLoadingScreen' -> 'ReceivingLevelScreen'
        val representative = !OneConfigUIScreen.warmBusy() && !hasOverlay() && screen !is LevelLoadingScreen &&
            (screen !is ComposeScreen || screen.javaClass.name.startsWith(POLYPLUS_PACKAGE))
        setSampling(representative)
        if (!representative) {
            settledNanos = 0L
            return false
        }
        if (settledNanos < FPS_SETTLE_NANOS) {
            settledNanos += gap
            return false
        }
        elapsedNanos += gap
        fpsSum += max(0, Platform.compatibility().fps())
        sampleCount++

        if (elapsedNanos / 1_000_000L >= MainMenuFpsEvent.WINDOW_MILLIS) return finish()
        return false
    }

    private object PolyPlusSampler {
        val IS_SAMPLING: MethodHandle? = find()

        private fun find(): MethodHandle? {
            try {
                val owner = Class.forName(POLYPLUS_PACKAGE + "client.features.AdaptiveBlurDefaults", false, MainMenuFpsSampler::class.java.classLoader)
                return MethodHandles.publicLookup().findStatic(owner, "isSampling", MethodType.methodType(Boolean::class.javaPrimitiveType))
            } catch (_: Throwable) {
                return null
            }
        }
    }

    private fun finish(): Boolean {
        setSampling(false)
        if (sampleCount == 0) {
            started = false
            return false
        }
        EventManager.INSTANCE.post(MainMenuFpsEvent(fpsSum.toFloat() / sampleCount, sampleCount, elapsedNanos / 1_000_000L))
        return true
    }

    companion object {
        private const val POLYPLUS_PACKAGE = "org.polyfrost.polyplus."

        private const val MAX_TICK_GAP_NANOS = 250L * 1_000_000L

        private const val FPS_SETTLE_NANOS = 2_000L * 1_000_000L

        @Volatile private var sampling = false

        private const val SAMPLING_FRAMERATE = 260

        private var framerateRequest: AutoCloseable? = null

        private fun setSampling(value: Boolean) {
            sampling = value
            val request = framerateRequest
            if (value && request == null) {
                framerateRequest = ComposeHost.requestFramerate(SAMPLING_FRAMERATE)
            } else if (!value && request != null) {
                try {
                    request.close()
                } catch (e: Exception) {
                    throw IllegalStateException(e)
                } finally {
                    framerateRequest = null
                }
            }
        }

        @JvmStatic
        fun isSampling(): Boolean = sampling

        @JvmStatic
        fun isAnySampling(): Boolean {
            if (sampling) return true
            val polyPlus = PolyPlusSampler.IS_SAMPLING ?: return false
            try {
                // Kotlin compiles this as a call that returns an object, which invokeExact would reject
                return polyPlus.invoke() == true
            } catch (_: Throwable) {
                return false
            }
        }

        @JvmStatic
        fun isMainMenu(screen: Any?): Boolean = !hasOverlay() && (screen is TitleScreen || (screen is ComposeScreen && screen.javaClass.name.startsWith(POLYPLUS_PACKAGE)))

        @JvmStatic
        fun hasOverlay(): Boolean {
            //? if >= 26.2 {
            return Minecraft.getInstance().gui.overlay() != null
            //?} else if > 1.12.2 {
            /*return Minecraft.getInstance().overlay != null
            *///?} else
            //return false
        }

        @JvmStatic
        fun init() {
            val sampler = MainMenuFpsSampler()
            EventHandler.ofRemoving(FramebufferRenderEvent.End::class.java) { _ -> sampler.tick() }.register()
        }
    }
}
