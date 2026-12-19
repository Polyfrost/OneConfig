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

package org.polyfrost.oneconfig.api.platform.v1;

import java.util.ServiceLoader;

/**
 * Contains various bridges for platform-specific methods
 * <p>
 * Organized into a series of subclasses
 */
public final class Platform {
    private Platform() {
    }

    private static LoaderPlatform loaderPlatform;
    private static ScreenPlatform screenPlatform;
    private static I18nPlatform i18nPlatform;
    private static CompatibilityPlatform compatibilityPlatform;
    private static DesktopPlatform desktopPlatform;
    private static PlayerPlatform playerPlatform;

    public static LoaderPlatform loader() {
        if (loaderPlatform == null) {
            loaderPlatform = load(LoaderPlatform.class);
        }
        return loaderPlatform;
    }

    public static ScreenPlatform screen() {
        if (screenPlatform == null) {
            screenPlatform = load(ScreenPlatform.class);
        }
        return screenPlatform;
    }

    public static I18nPlatform i18n() {
        if (i18nPlatform == null) {
            i18nPlatform = load(I18nPlatform.class);
        }
        return i18nPlatform;
    }

    public static CompatibilityPlatform compatibility() {
        if (compatibilityPlatform == null) {
            compatibilityPlatform = load(CompatibilityPlatform.class);
        }
        return compatibilityPlatform;
    }

    public static DesktopPlatform desktop() {
        if (desktopPlatform == null) {
            desktopPlatform = load(DesktopPlatform.class);
        }
        return desktopPlatform;
    }

    public static PlayerPlatform player() {
        if (playerPlatform == null) {
            playerPlatform = load(PlayerPlatform.class);
        }
        return playerPlatform;
    }

    private static <T> T load(Class<T> cls) {
        return ServiceLoader.load(cls, cls.getClassLoader()).iterator().next();
    }

}
