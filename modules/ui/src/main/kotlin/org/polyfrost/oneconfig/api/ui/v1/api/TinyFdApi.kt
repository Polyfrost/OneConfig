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

package org.polyfrost.oneconfig.api.ui.v1.api

import java.nio.file.Path

/**
 * API for native file dialogs and message boxes
 *
 * Backed by TinyFD before Minecraft 26.3 and by SDL from then on
 *
 * Every method blocks the calling thread until the dialog is closed so call them from a background thread
 * File dialogs leave the render thread free meanwhile whereas message boxes on Minecraft 26.3 and above
 * block it until they are closed
 */
// public API that mods already use, so it keeps its shape
@Suppress("unused")
public interface TinyFdApi {

    /**
     * Open a save file selection prompt
     *
     * Same as [openFileSelector] but says save instead of open
     */
    public fun openSaveSelector(title: String?, defaultFilePath: String?, filterPatterns: Array<String>?, filterDescription: String?): Path?

    /**
     * Open a file selection prompt
     *
     * @param title             the title of the prompt
     * @param defaultFilePath   the path to the default file to select
     * @param filterPatterns    the file extensions to filter by such as new String[]{"*.png", "*.jpg"}
     * @param filterDescription the description for said filter such as "Images"
     * @return the selected file or null if the user cancelled
     */
    public fun openFileSelector(title: String?, defaultFilePath: String?, filterPatterns: Array<String>?, filterDescription: String?): Path?

    /**
     * Open a multi file selection prompt
     *
     * Same as [openFileSelector] but allows the user to select multiple files
     */
    public fun openMultiFileSelector(title: String?, defaultFilePath: String?, filterPatterns: Array<String>?, filterDescription: String?): Array<Path>?

    /**
     * Open a folder selection prompt
     *
     * Same as [openFileSelector] but allows the user to select a folder
     */
    public fun openFolderSelector(title: String?, defaultFolderPath: String?): Path?

    /**
     * Shows a message box
     *
     * @param message      the message which may contain \n and \t
     * @param dialog       the type of message box to show
     * - [OK_DIALOG]
     * - [OK_CANCEL_DIALOG]
     * - [YES_NO_DIALOG]
     * - [YES_NO_CANCEL_DIALOG]
     * @param icon         the icon to use
     * - [QUESTION_ICON]
     * - [ERROR_ICON]
     * - [WARNING_ICON]
     * - [INFO_ICON]
     * @param defaultValue the default value to return if the user closes the dialog without clicking a button
     * @return true if the user clicked the "ok" or "yes" button false for "cancel" or "no"
     */
    public fun showMessageBox(title: String?, message: String?, dialog: String, icon: String?, defaultValue: Boolean): Boolean

    /**
     * Shows a notification
     *
     * @param icon the icon to use
     * - [QUESTION_ICON]
     * - [ERROR_ICON]
     * - [WARNING_ICON]
     * - [INFO_ICON]
     * @return 0 if the user clicked the "ok" button 1 for "cancel"
     */
    public fun showNotification(title: String, message: String, icon: String?): Int

    public companion object {
        @JvmStatic
        public fun getInstance(): TinyFdApi = TinyFdHolder.INSTANCE

        public const val QUESTION_ICON: String = "question"
        public const val ERROR_ICON: String = "error"
        public const val WARNING_ICON: String = "warning"
        public const val INFO_ICON: String = "info"

        public const val OK_DIALOG: String = "ok"
        public const val OK_CANCEL_DIALOG: String = "okcancel"
        public const val YES_NO_DIALOG: String = "yesno"
        public const val YES_NO_CANCEL_DIALOG: String = "yesnocancel"
    }
}
