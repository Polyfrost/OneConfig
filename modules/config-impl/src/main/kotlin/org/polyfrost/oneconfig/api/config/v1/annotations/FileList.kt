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
 * Renders a user-editable list of file (or directory) pickers
 *
 * The annotated field must be `String[]` or a `List<String>` with each entry holding one path
 *
 * This is the list counterpart of [File]
 *
 * Rows can be added and removed and dragged into a different order
 *
 * The property value is the list of paths in display order
 */
@Option(display = Visualizer.FileListVisualizer::class)
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD)
@MustBeDocumented
public annotation class FileList(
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

    /**
     * The file extensions to filter the dialog by such as `{".png", ".jpg"`}
     *
     * Entries may be written as `".png"` or `"png"` or `"*.png"` and they are all
     * normalised to the `*.ext` form `TinyFdApi` expects
     *
     * Leave empty to allow any file
     */
    public val types: Array<String> = [],

    /**
     * A human-readable description for the [types] filter such as `"Images"`
     */
    public val filterName: String = "",

    /**
     * Select directories instead of files
     *
     * When `true` the [types] value is ignored
     */
    public val directory: Boolean = false,

    @get:TranslatedDefault("oneconfig.filepicker.placeholder")
    public val placeholder: String = "oneconfig.filepicker.placeholder",

    @get:Deprecated("OneConfig auto-translates placeholder values that are translation keys so pass the key directly")
    public val placeholderTranslation: Boolean = false,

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
