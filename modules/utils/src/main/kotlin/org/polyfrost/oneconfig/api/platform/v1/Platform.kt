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

import java.util.ServiceLoader

/**
 * Contains various bridges for platform-specific methods
 *
 * Organized into a series of subclasses
 */
public object Platform {

    private var loaderPlatform: LoaderPlatform? = null
    private var screenPlatform: ScreenPlatform? = null
    private var i18nPlatform: I18nPlatform? = null
    private var compatibilityPlatform: CompatibilityPlatform? = null
    private var desktopPlatform: DesktopPlatform? = null
    private var playerPlatform: PlayerPlatform? = null

    @JvmStatic
    public fun loader(): LoaderPlatform = loaderPlatform ?: load(LoaderPlatform::class.java).also { loaderPlatform = it }

    @JvmStatic
    public fun screen(): ScreenPlatform = screenPlatform ?: load(ScreenPlatform::class.java).also { screenPlatform = it }

    @JvmStatic
    public fun i18n(): I18nPlatform = i18nPlatform ?: load(I18nPlatform::class.java).also { i18nPlatform = it }

    @JvmStatic
    public fun compatibility(): CompatibilityPlatform = compatibilityPlatform ?: load(CompatibilityPlatform::class.java).also { compatibilityPlatform = it }

    @JvmStatic
    public fun desktop(): DesktopPlatform = desktopPlatform ?: load(DesktopPlatform::class.java).also { desktopPlatform = it }

    @JvmStatic
    public fun player(): PlayerPlatform = playerPlatform ?: load(PlayerPlatform::class.java).also { playerPlatform = it }

    private fun <T> load(cls: Class<T>): T = ServiceLoader.load(cls, cls.classLoader).iterator().next()
}
