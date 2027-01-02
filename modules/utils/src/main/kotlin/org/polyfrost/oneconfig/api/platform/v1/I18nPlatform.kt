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

@JvmDefaultWithoutCompatibility
public interface I18nPlatform {
    /**
     * Return a translatable component-like object for the current platform
     */
    public fun translate(key: String, vararg args: Any?): Any = translate(key, key, *args)
    /**
     * Return a translatable component-like object for the current platform
     */
    public fun translate(key: String, fallback: String?, vararg args: Any?): Any

    /**
     * Resolve a translation key using the currently selected language
     */
    public fun translateString(key: String, vararg args: Any?): String = key

    /**
     * Return true when the currently loaded language has a value for `key`
     */
    public fun hasTranslation(key: String): Boolean = false

    /**
     * Return the given component with all formatting codes removed, or an empty string for null
     */
    public fun getUnformattedText(component: Any?): String
}
