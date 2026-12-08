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

package org.polyfrost.oneconfig.api.platform.v1

import java.nio.file.Path

@JvmDefaultWithoutCompatibility
public interface ScreenPlatform {

    /**
     * Runs an action on the thread which owns the game's UI.
     */
    public fun runOnUiThread(action: Runnable) {
        action.run()
    }

    /**
     * Whether the UI can draw frosted glass over what is behind it on the active renderer.
     */
    public fun supportsBackdropGlass(): Boolean = true

    public fun viewportWidth(): Int

    public fun viewportHeight(): Int

    public fun windowWidth(): Int

    public fun windowHeight(): Int

    public fun guiWidth(): Int

    public fun guiHeight(): Int

    public fun pixelRatio(): Float = viewportWidth().toFloat() / windowWidth()

    public fun surfaceRatio(): Float {
        val win = windowWidth()
        return if (win > 0) viewportWidth().toFloat() / win else 1f
    }

    /**
     * Return a scaling factor from the Minecraft scaled coordinate system to standard window coordinates
     *
     * These window/screen coordinates are used by mouse and input as well as resizing
     *
     * See the inverse [screenToMcScale]
     */
    public fun mcToScreenScale(): Float = Platform.compatibility().options().guiScale / surfaceRatio()

    /**
     * Return a scaling factor from the standard window coordinates to Minecraft scaled coordinate space
     *
     * These coordinates can be used in Minecraft rendering methods so they render at the correct place
     *
     * See the inverse [mcToScreenScale]
     * @implNote same as `1f / `[mcToScreenScale]
     */
    public fun screenToMcScale(): Float = surfaceRatio() / Platform.compatibility().options().guiScale

    public fun showMessage(message: String?) {
    }

    public fun narratorActive(): Boolean = false

    public fun narrate(text: String?, interrupt: Boolean) {
    }

    /**
     * Shows a screen after the given number of frames, or closes the open screen when it is null.
     *
     * With fewer than one frame, the change happens right away, except while a chat screen is open:
     * then it waits a frame so a screen opened from a chat command isn't replaced when chat closes
     * after the command.
     */
    public fun display(screen: Any?, frames: Int)

    public fun display(screen: Any?) {
        display(screen, 1)
    }

    public fun close() {
        display(null, 0)
    }

    public fun <T> current(): T?

    public fun addFileDropListener(listener: FileDropListener) {
    }

    public fun removeFileDropListener(listener: FileDropListener) {
    }

    public fun interface FileDropListener {
        public fun onFilesDropped(paths: List<@JvmSuppressWildcards Path>, windowX: Float, windowY: Float)
    }
}
