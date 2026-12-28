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

import org.polyfrost.oneconfig.api.config.v1.ValueFormatter
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import kotlin.reflect.KClass

@Option(display = Visualizer.NumberVisualizer::class)
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD)
@MustBeDocumented
public annotation class Number(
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

    public val category: String = "General",

    @get:Deprecated("OneConfig auto-translates category values that are translation keys so pass the key directly")
    public val categoryTranslation: Boolean = false,

    @get:Deprecated("Pass the translation key as category directly")
    public val categoryKey: String = "",

    public val subcategory: String = "General",

    @get:Deprecated("Translation keys will be translated by default")
    public val subcategoryTranslation: Boolean = false,

    @get:Deprecated("Pass the translation key as subcategory directly")
    public val subcategoryKey: String = "",

    public val unit: String = "",

    @get:Deprecated("OneConfig auto-translates unit values that are translation keys so pass the key directly")
    public val unitTranslation: Boolean = false,

    @get:Deprecated("Pass the translation key as unit directly")
    public val unitKey: String = "",

    public val min: Float = -10f,

    public val max: Float = 100f,

    @get:TranslatedDefault("oneconfig.numberinput.placeholder")
    public val placeholder: String = "oneconfig.numberinput.placeholder",

    @get:Deprecated("OneConfig auto-translates placeholder values that are translation keys so pass the key directly")
    public val placeholderTranslation: Boolean = false,

    @get:Deprecated("Pass the translation key as placeholder directly")
    public val placeholderKey: String = "",

    public val formatter: KClass<out ValueFormatter> = ValueFormatter::class,
)
