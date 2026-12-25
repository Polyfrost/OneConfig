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
 * Renders a searchable selector for Minecraft items
 *
 * The annotated field must be a `String[]` or `List<String>` containing
 * namespaced item registry IDs for example `minecraft:diamond`
 *
 * Selected entries are ordered and can be removed and may be reordered
 *
 * Use [maxEntries] with a value of `1` for a single-item selector
 */
@Option(display = Visualizer.ItemListVisualizer::class)
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD)
@MustBeDocumented
public annotation class ItemList(
    public val title: String,

    @get:Deprecated("No longer needed because OneConfig translates known keys automatically")
    public val titleTranslation: Boolean = false,

    public val description: String = "",

    @get:Deprecated("No longer needed because OneConfig translates known keys automatically")
    public val descriptionTranslation: Boolean = false,

    public val icon: String = "",

    public val category: String = "General",

    @get:Deprecated("No longer needed because OneConfig translates known keys automatically")
    public val categoryTranslation: Boolean = false,

    public val subcategory: String = "General",

    @get:Deprecated("No longer needed because OneConfig translates known keys automatically")
    public val subcategoryTranslation: Boolean = false,

    /**
     * Maximum number of selected items and `0` means unlimited
     */
    public val maxEntries: Int = 0,

    /**
     * Allow the user to drag selected items into a different order
     */
    public val reorderable: Boolean = true,

    /**
     * Label of the button that opens the item selector
     */
    @get:TranslatedDefault("oneconfig.itemlist.add")
    public val addText: String = "oneconfig.itemlist.add",

    @get:Deprecated("No longer needed because OneConfig translates known keys automatically")
    public val addTextTranslation: Boolean = false,

    public val fullWidth: Boolean = false,
)
