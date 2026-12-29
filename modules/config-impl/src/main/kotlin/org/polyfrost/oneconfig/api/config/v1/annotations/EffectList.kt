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

/**
 * Renders a searchable selector for status effects (potion effects)
 *
 * The annotated field must be a `String[]` or `List<String>` containing
 * namespaced effect registry IDs for example `minecraft:speed`
 *
 * Selected entries are ordered and can be removed and may be reordered
 *
 * Use [maxEntries] with a value of `1` for a single-effect selector
 */
@Option(display = Visualizer.EffectListVisualizer::class)
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD)
@MustBeDocumented
public annotation class EffectList(
    public val title: String,

    public val description: String = "",

    public val icon: String = "",

    public val category: String = "General",

    public val subcategory: String = "General",

    /**
     * Maximum number of selected effects and `0` means unlimited
     */
    public val maxEntries: Int = 0,

    /**
     * Allow the user to drag selected effects into a different order
     */
    public val reorderable: Boolean = true,

    /**
     * Label of the button that opens the effect selector
     */
    @get:TranslatedDefault("oneconfig.effectlist.add")
    public val addText: String = "oneconfig.effectlist.add",

    public val fullWidth: Boolean = false,
)
