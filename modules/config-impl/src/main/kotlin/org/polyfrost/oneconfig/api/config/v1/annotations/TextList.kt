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
 * Renders a user-editable list of text inputs
 *
 * The annotated field must be `String[]`
 *
 * Unlike [DraggableList] the entries are not a fixed set
 *
 * The user types each value and can add and remove rows
 *
 * The property value is the list of entries in display order
 */
@Option(display = Visualizer.TextListVisualizer::class)
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD)
@MustBeDocumented
public annotation class TextList(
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

    @get:TranslatedDefault("oneconfig.textinput.placeholder")
    public val placeholder: String = "oneconfig.textinput.placeholder",

    @get:Deprecated("OneConfig auto-translates placeholder values that are translation keys so pass the key directly")
    public val placeholderTranslation: Boolean = false,

    /**
     * Insert a regex expression which will be used to validate each entry
     *
     * Entries that do not match are highlighted and are not written to the property
     */
    public val regex: String = "",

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

    public val fullWidth: Boolean = false,
)
