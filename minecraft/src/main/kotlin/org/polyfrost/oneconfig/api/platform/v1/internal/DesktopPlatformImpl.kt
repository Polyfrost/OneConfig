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

package org.polyfrost.oneconfig.api.platform.v1.internal

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import org.polyfrost.oneconfig.api.platform.v1.DesktopPlatform

import java.net.URI

//? if sdl {
import org.lwjgl.sdl.SDLError
import org.lwjgl.sdl.SDLMisc
import org.polyfrost.oneconfig.utils.v1.Multithreading
import org.polyfrost.oneconfig.utils.v1.NetworkUtils

//?} elif >= 1.21.11
//import net.minecraft.util.Util
//? else
//import net.minecraft.Util

open class DesktopPlatformImpl : DesktopPlatform {

    /**
     * Opens `uri` on a background thread.
     */
    override fun browse(uri: URI): Boolean {
        //? if sdl {
        Multithreading.submit {
            val success = SDLMisc.SDL_OpenURL(uri.toString())
            if (!success) {
                LOGGER.warn("Failed to open URI {}: {}", NetworkUtils.withoutQuery(uri.toString()), SDLError.SDL_GetError())
            }
        }
        //?} else
        //Util.getPlatform().openUri(uri)

        return true
    }

    private companion object {
        // only the SDL branch logs
        private val LOGGER = LogManager.getLogger("OneConfig/UI")
    }
}
