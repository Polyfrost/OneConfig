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
 * Renders a user-editable list of ranges with each row being a pair of number inputs
 *
 * The annotated field must be a flat numeric array such as `int[]` or `float[]` or a `List`
 * of numbers holding each range's start then end so `{0, 10, 20, 30`} is the ranges 0-10 and 20-30
 *
 * The field must hold an even number of values
 *
 * See [RangeSliderList] for the slider variant
 */
@Option(display = Visualizer.RangeNumberListVisualizer::class)
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD)
@MustBeDocumented
public annotation class RangeNumberList(
    public val title: String,

    public val description: String = "",

    public val icon: String = "",

    public val category: String = "General",

    public val subcategory: String = "General",

    public val min: Float = 0f,

    public val max: Float = 100f,

    /**
     * Amount the arrows on each input step by
     */
    public val step: Float = 1f,

    /**
     * Maximum number of ranges the user may add and `0` means unlimited
     */
    public val maxEntries: Int = 0,

    /**
     * Allow the user to drag ranges to reorder them
     */
    public val reorderable: Boolean = true,

    /**
     * Label of the button that appends a new range
     */
    public val addText: String = "Add",

    public val formatter: KClass<out ValueFormatter> = ValueFormatter::class,

    public val fullWidth: Boolean = false,
)
