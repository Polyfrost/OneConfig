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

import org.jetbrains.annotations.ApiStatus;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public interface I18nPlatform {
    @ApiStatus.Internal
    Pattern PLACEHOLDER = Pattern.compile("\\{([^{}]+)}");

    /**
     * Return a translatable component-like object for the current platform
     */
    default Object translate(String key, Object... args) {
        return translate(key, key, args);
    }
    /**
     * Return a translatable component-like object for the current platform
     */
    Object translate(String key, String fallback, Object... args);

    /**
     * Resolve a translation key using the currently selected language
     */
    default String translateString(String key, Object... args) {
        return key;
    }

    default String translateNamed(String key, String fallback, Map<String, ?> values) {
        return PLACEHOLDER.matcher(fallback).replaceAll(match -> {
            String name = match.group(1);
            return Matcher.quoteReplacement(values.containsKey(name) ? String.valueOf(values.get(name)) : match.group());
        });
    }

    /**
     * Return true when the currently loaded language has a value for {@code key}
     */
    default boolean hasTranslation(String key) {
        return false;
    }

    /**
     * Return the given component with all formatting codes removed
     */
    String getUnformattedText(Object component);
}
