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

/**
 * Renders a user-editable list of numbers with each row being a number input with stepper arrows
 *
 * The annotated field must be a numeric array such as `int[]` or `float[]` or
 * `double[]` or `long[]` or a `List` of numbers
 *
 * Entries are stored in the element type of the field
 *
 * For list fields the type is taken from the entries already present and falls back to
 * `Integer` when [min]/[max]/[step] are whole numbers
 *
 * This is the list counterpart of [Number]
 *
 * See [SliderList] for the slider variant
 */
@Option(display = Visualizer.NumberListVisualizer::class)
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD)
@MustBeDocumented
public annotation class NumberList(
    public val title: String,

    @get:Deprecated("OneConfig auto-translates title values that are translation keys so pass the key directly")
    public val titleTranslation: Boolean = false,

    public val description: String = "",

    @get:Deprecated("OneConfig auto-translates description values that are translation keys so pass the key directly")
    public val descriptionTranslation: Boolean = false,

    public val icon: String = "",

    public val category: String = "General",

    @get:Deprecated("OneConfig auto-translates category values that are translation keys so pass the key directly")
    public val categoryTranslation: Boolean = false,

    public val subcategory: String = "General",

    @get:Deprecated("Translation keys will be translated by default")
    public val subcategoryTranslation: Boolean = false,

    public val min: Float = 0f,

    public val max: Float = 100f,

    /**
     * Amount each press of the stepper arrows changes the entry by and `0` picks a sensible default
     */
    public val step: Float = 0f,

    /**
     * Maximum number of entries the user may add and `0` means unlimited
     */
    public val maxEntries: Int = 0,

    /**
     * Allow the user to drag entries to reorder them
     */
    public val reorderable: Boolean = true,

    /**
     * Label of the button that appends a new entry
     */
    public val addText: String = "Add",

    @get:Deprecated("OneConfig auto-translates addText values that are translation keys so pass the key directly")
    public val addTextTranslation: Boolean = false,

    public val formatter: KClass<out ValueFormatter> = ValueFormatter::class,

    public val fullWidth: Boolean = false,
)
