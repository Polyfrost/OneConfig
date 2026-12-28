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

package org.polyfrost.oneconfig.api.config.v1.annotations

import org.polyfrost.oneconfig.api.config.v1.Visualizer

@Option(display = Visualizer.TextVisualizer::class)
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD)
@MustBeDocumented
public annotation class Text(
    public val title: String,

    @get:Deprecated("OneConfig auto-translates title values that are translation keys so pass the key directly")
    public val titleTranslation: Boolean = false,

    @get:Deprecated("Pass the translation key as title directly")
    public val titleKey: String = "",

    public val description: String = "",

    @get:Deprecated("OneConfig auto-translates description values that are translation keys so pass the key directly")
    public val descriptionTranslation: Boolean = false,

    @get:Deprecated("Pass the translation key as description directly")
    public val descriptionKey: String = "",

    public val icon: String = "",

    /**
     * Insert a regex expression which will be used to validate the text written in the box
     */
    public val regex: String = "",

    /**
     * Allow the text box to span multiple lines wrapping long text and accepting line breaks
     * from the enter key and pasted `\n` / `\r\n`
     */
    public val multiline: Boolean = false,

    /**
     * Hide the value behind a mask, with an eye button to reveal it. For secrets like API keys, which share codes and
     * profile exports leave out
     */
    public val secure: Boolean = false,

    /**
     * How many characters at the end stay readable, like the last four of `••••-••••-••••-abcd`. They are only
     * shown once at least as many characters stay hidden, so a short value is masked entirely
     */
    public val secureShowLast: Int = 0,

    /**
     * Characters that stay readable wherever they are, like the `-` in `••••-••••-••••-abcd`
     */
    public val secureShowChars: String = "",

    public val category: String = "General",

    @get:Deprecated("Pass the translation key as category directly")
    public val categoryKey: String = "",

    @get:Deprecated("OneConfig auto-translates category values that are translation keys so pass the key directly")
    public val categoryTranslation: Boolean = false,

    public val subcategory: String = "General",

    @get:Deprecated("Pass the translation key as subcategory directly")
    public val subcategoryKey: String = "",

    @get:TranslatedDefault("oneconfig.textinput.placeholder")
    public val placeholder: String = "oneconfig.textinput.placeholder",

    @get:Deprecated("OneConfig auto-translates placeholder values that are translation keys so pass the key directly")
    public val placeholderTranslation: Boolean = false,

    @get:Deprecated("Pass the translation key as placeholder directly")
    public val placeholderKey: String = "",

    public val fullWidth: Boolean = false,
)
