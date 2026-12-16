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

package org.polyfrost.oneconfig.api.platform.v1.internal;

import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.polyfrost.oneconfig.api.notifications.v1.Notifications;
import org.polyfrost.oneconfig.api.platform.v1.DesktopHelper;
import org.polyfrost.oneconfig.api.platform.v1.DesktopPlatform;
import org.polyfrost.oneconfig.utils.v1.ClipboardHelper;
import org.polyfrost.oneconfig.utils.v1.Multithreading;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.TimeUnit;

//? if sdl {
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDLMisc;
//?} elif >= 1.21.11
//import net.minecraft.util.Util;
//? else
//import net.minecraft.Util;

public class DesktopPlatformImpl implements DesktopPlatform {
    private static final Logger LOGGER = LogManager.getLogger("OneConfig/UI");
    private static final long XDG_OPEN_WAIT_SECONDS = 5L;

    /**
     * Opens {@code uri} on a background thread.
     */
    @Override
    public boolean browse(@NotNull URI uri) {
        if (DesktopHelper.isLinux()) {
            Multithreading.submit(() -> {
                if (!xdgOpen(uri)) browseFailed(uri);
            });
            return true;
        }

        //? if sdl {
        Multithreading.submit(() -> {
            boolean success = SDLMisc.SDL_OpenURL(uri.toString());
            if (!success) {
                LOGGER.warn("Failed to open URI {}: {}", uri, SDLError.SDL_GetError());
                browseFailed(uri);
            }
        });
        //?} else
        //Util.getPlatform().openUri(uri);

        return true;
    }

    private static boolean xdgOpen(URI uri) {
        ProcessBuilder builder = new ProcessBuilder("xdg-open", uri.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD);
        Map<String, String> env = builder.environment();
        env.remove("LD_PRELOAD");
        env.remove("LD_LIBRARY_PATH");
        try {
            Process process = builder.start();
            if (!process.waitFor(XDG_OPEN_WAIT_SECONDS, TimeUnit.SECONDS)) return true;
            int exit = process.exitValue();
            if (exit == 0) return true;
            LOGGER.warn("Failed to open URI {}: xdg-open exited with {}", uri, exit);
        } catch (IOException e) {
            LOGGER.warn("Failed to open URI {}", uri, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return true;
        }
        return false;
    }

    private static void browseFailed(URI uri) {
        Minecraft.getInstance().execute(() -> {
            try {
                ClipboardHelper.setString(uri.toString());
                Notifications.error("Couldn't open your browser", "The link was copied, paste it into your browser.");
            } catch (Throwable t) {
                LOGGER.warn("Failed to report that {} could not be opened", uri, t);
            }
        });
    }
}
