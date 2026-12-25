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
 * A start and end pair within [min] and [max] edited with two number inputs
 *
 * This is [RangeSlider] without the track so it suits ranges too wide to drag across
 *
 * The annotated field holds both ends together as a two-element numeric array or list
 * such as `float[]` or `int[]` or `List<Integer>` where index 0 is the
 * start and index 1 is the end
 *
 * Values are written back in whatever container shape the field already holds so its type is preserved
 */
@Option(display = Visualizer.RangeNumberVisualizer::class)
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD)
@MustBeDocumented
public annotation class RangeNumber(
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

    public val formatter: KClass<out ValueFormatter> = ValueFormatter::class,
)
