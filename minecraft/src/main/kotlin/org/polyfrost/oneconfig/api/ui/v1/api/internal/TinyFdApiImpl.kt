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

package org.polyfrost.oneconfig.api.ui.v1.api.internal

import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.Locale
import java.util.concurrent.CompletableFuture
import net.minecraft.client.Minecraft
import org.lwjgl.system.MemoryStack
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi.Companion.ERROR_ICON
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi.Companion.WARNING_ICON
import org.slf4j.Logger
import org.slf4j.LoggerFactory

//? if sdl {
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi.Companion.OK_CANCEL_DIALOG
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi.Companion.YES_NO_CANCEL_DIALOG
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi.Companion.YES_NO_DIALOG
import java.nio.file.InvalidPathException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.LockSupport
import java.util.regex.Pattern
import kotlin.math.min
import org.lwjgl.sdl.SDL_DialogFileCallback
import org.lwjgl.sdl.SDL_DialogFileFilter
import org.lwjgl.sdl.SDL_MessageBoxButtonData
import org.lwjgl.sdl.SDL_MessageBoxData

import org.lwjgl.sdl.SDLDialog.SDL_FILEDIALOG_OPENFILE
import org.lwjgl.sdl.SDLDialog.SDL_FILEDIALOG_OPENFOLDER
import org.lwjgl.sdl.SDLDialog.SDL_FILEDIALOG_SAVEFILE
import org.lwjgl.sdl.SDLDialog.SDL_PROP_FILE_DIALOG_FILTERS_POINTER
import org.lwjgl.sdl.SDLDialog.SDL_PROP_FILE_DIALOG_LOCATION_STRING
import org.lwjgl.sdl.SDLDialog.SDL_PROP_FILE_DIALOG_MANY_BOOLEAN
import org.lwjgl.sdl.SDLDialog.SDL_PROP_FILE_DIALOG_NFILTERS_NUMBER
import org.lwjgl.sdl.SDLDialog.SDL_PROP_FILE_DIALOG_TITLE_STRING
import org.lwjgl.sdl.SDLDialog.SDL_PROP_FILE_DIALOG_WINDOW_POINTER
import org.lwjgl.sdl.SDLDialog.SDL_ShowFileDialogWithProperties
import org.lwjgl.sdl.SDLError.SDL_GetError
import org.lwjgl.sdl.SDLEvents.SDL_EVENT_KEY_DOWN
import org.lwjgl.sdl.SDLEvents.SDL_EVENT_MOUSE_BUTTON_DOWN
import org.lwjgl.sdl.SDLEvents.SDL_EVENT_MOUSE_MOTION
import org.lwjgl.sdl.SDLEvents.SDL_EVENT_MOUSE_WHEEL
import org.lwjgl.sdl.SDLEvents.SDL_EVENT_TEXT_INPUT
import org.lwjgl.sdl.SDLEvents.SDL_PumpEvents
import org.lwjgl.sdl.SDLEvents.SDL_SetEventEnabled
import org.lwjgl.sdl.SDLHints.SDL_GetHint
import org.lwjgl.sdl.SDLHints.SDL_HINT_VIDEO_MINIMIZE_ON_FOCUS_LOSS
import org.lwjgl.sdl.SDLHints.SDL_ResetHint
import org.lwjgl.sdl.SDLHints.SDL_SetHint
import org.lwjgl.sdl.SDLMessageBox.SDL_MESSAGEBOX_BUTTON_ESCAPEKEY_DEFAULT
import org.lwjgl.sdl.SDLMessageBox.SDL_MESSAGEBOX_BUTTON_RETURNKEY_DEFAULT
import org.lwjgl.sdl.SDLMessageBox.SDL_MESSAGEBOX_ERROR
import org.lwjgl.sdl.SDLMessageBox.SDL_MESSAGEBOX_INFORMATION
import org.lwjgl.sdl.SDLMessageBox.SDL_MESSAGEBOX_WARNING
import org.lwjgl.sdl.SDLMessageBox.SDL_ShowMessageBox
import org.lwjgl.sdl.SDLProperties.SDL_CreateProperties
import org.lwjgl.sdl.SDLProperties.SDL_DestroyProperties
import org.lwjgl.sdl.SDLProperties.SDL_SetBooleanProperty
import org.lwjgl.sdl.SDLProperties.SDL_SetNumberProperty
import org.lwjgl.sdl.SDLProperties.SDL_SetPointerProperty
import org.lwjgl.sdl.SDLProperties.SDL_SetStringProperty
import org.lwjgl.sdl.SDLVideo.SDL_RaiseWindow
import org.lwjgl.system.MemoryUtil.NULL
import org.lwjgl.system.MemoryUtil.memFree
import org.lwjgl.system.MemoryUtil.memGetAddress
import org.lwjgl.system.MemoryUtil.memUTF8
import org.lwjgl.system.Pointer.POINTER_SIZE

//?} else {
/*import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi.Companion.INFO_ICON
import org.polyfrost.oneconfig.api.ui.v1.api.TinyFdApi.Companion.OK_DIALOG
import org.polyfrost.oneconfig.internal.ui.keybind.minecraftOrNull
import java.util.concurrent.locks.ReentrantLock
import org.lwjgl.PointerBuffer
import org.lwjgl.glfw.GLFW.GLFW_AUTO_ICONIFY
import org.lwjgl.glfw.GLFW.GLFW_FALSE
import org.lwjgl.glfw.GLFW.glfwGetWindowAttrib
import org.lwjgl.glfw.GLFW.glfwSetWindowAttrib
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.tinyfd.TinyFileDialogs
*///?}

class TinyFdApiImpl : TinyFdApi {
    //? if sdl {
    private val nextRequest = AtomicLong()
    private val pending = ConcurrentHashMap<Long, CompletableFuture<List<String>>>()
    private var openDialogs: Int = 0

    // shared by every dialog and never freed as SDL may still be returning from it on its own thread after the
    // result has been handed over
    private val callback = SDL_DialogFileCallback.create { userdata, filelist, _ ->
        dialogClosed()
        val result = pending.remove(userdata) ?: return@create
        try {
            if (filelist == NULL) error(SDL_GetError().orEmpty())
            val files = ArrayList<String>()
            // the list ends with a null pointer
            while (true) {
                val file = memGetAddress(filelist + files.size.toLong() * POINTER_SIZE)
                if (file == NULL) break
                files.add(memUTF8(file))
            }
            result.complete(files)
        } catch (t: Throwable) {
            result.completeExceptionally(t)
        }
    }

    private fun showFileDialog(type: Int, title: String?, defaultPath: String?, filterPatterns: Array<String>?, filterDescription: String?, many: Boolean): List<String> {
        val location = location(defaultPath)
        val pattern = pattern(filterPatterns)
        // SDL may read these at any point until it invokes the callback
        val filters = if (pattern == null) null else SDL_DialogFileFilter.calloc(1)
            .name(memUTF8(filterDescription.orEmpty().ifEmpty { pattern }))
            .pattern(memUTF8(pattern))
        val request = nextRequest.incrementAndGet()
        val result = CompletableFuture<List<String>>()
        pending[request] = result
        try {
            // SDL dialogs must be opened from its main thread, the render thread (also the process main thread on macOS
            // due to -XstartOnFirstThread), but they return right away and hand the result to the callback later
            onRenderThread {
                holdFullscreen()
                val props = SDL_CreateProperties()
                dialogOpened()
                try {
                    // without a parent window macOS opens the dialog with runModal which blocks until it is closed
                    SDL_SetPointerProperty(props, SDL_PROP_FILE_DIALOG_WINDOW_POINTER, Minecraft.getInstance().window.handle())
                    SDL_SetStringProperty(props, SDL_PROP_FILE_DIALOG_TITLE_STRING, title)
                    SDL_SetStringProperty(props, SDL_PROP_FILE_DIALOG_LOCATION_STRING, location)
                    SDL_SetBooleanProperty(props, SDL_PROP_FILE_DIALOG_MANY_BOOLEAN, many)
                    if (filters != null) {
                        SDL_SetPointerProperty(props, SDL_PROP_FILE_DIALOG_FILTERS_POINTER, filters.address())
                        SDL_SetNumberProperty(props, SDL_PROP_FILE_DIALOG_NFILTERS_NUMBER, filters.remaining().toLong())
                    }
                    SDL_ShowFileDialogWithProperties(type, callback, request, props)
                } catch (t: Throwable) {
                    dialogClosed()
                    pending.remove(request)
                    result.completeExceptionally(t)
                } finally {
                    SDL_DestroyProperties(props)
                }
            }
            return await(result)
        } finally {
            if (filters != null) {
                memFree(filters.name())
                memFree(filters.pattern())
                filters.free()
            }
            onRenderThread(::releaseFullscreen)
        }
    }

    // SDL keeps delivering input to the parent window behind its dialogs on macOS and Linux even though they look modal
    @Synchronized
    private fun dialogOpened() {
        if (openDialogs++ == 0) setInputEnabled(false)
    }

    @Synchronized
    private fun dialogClosed() {
        if (--openDialogs != 0) return
        setInputEnabled(true)
        // SDL tries to reactivate the game once a dialog closes on macOS but it can still end up without focus
        // Scheduled for later as SDL only makes that attempt after the callback that got us here returns
        val minecraft = Minecraft.getInstance()
        minecraft.schedule {
            SDL_RaiseWindow(minecraft.window.handle())
            // the cursor position Minecraft knows about is from before the dialog as motion was blocked meanwhile
            //? if > 1.8.9
            minecraft.mouseHandler.resyncMousePosition()
        }
    }

    override fun openFileSelector(title: String?, defaultFilePath: String?, filterPatterns: Array<String>?, filterDescription: String?): Path? = open("open file selector", null) { firstPath(showFileDialog(SDL_FILEDIALOG_OPENFILE, title, defaultFilePath, filterPatterns, filterDescription, false)) }

    override fun openSaveSelector(title: String?, defaultFilePath: String?, filterPatterns: Array<String>?, filterDescription: String?): Path? = open("open save selector", null) { firstPath(showFileDialog(SDL_FILEDIALOG_SAVEFILE, title, defaultFilePath, filterPatterns, filterDescription, false)) }

    override fun openMultiFileSelector(title: String?, defaultFilePath: String?, filterPatterns: Array<String>?, filterDescription: String?): Array<Path> = open("open multi file selector", emptyArray<Path>()) {
        showFileDialog(SDL_FILEDIALOG_OPENFILE, title, defaultFilePath, filterPatterns, filterDescription, true).map { Paths.get(it) }.toTypedArray()
    }

    override fun openFolderSelector(title: String?, defaultFolderPath: String?): Path? = open("open folder selector", null) { firstPath(showFileDialog(SDL_FILEDIALOG_OPENFOLDER, title, defaultFolderPath, null, null, false)) }

    override fun showMessageBox(title: String?, message: String?, dialog: String, icon: String?, defaultValue: Boolean): Boolean = open("show message box", defaultValue) { messageBox(title, message, dialog, icon, defaultValue) }

    override fun showNotification(title: String, message: String, icon: String?): Int {
        // SDL has no system notifications
        return open("show notification", 1) {
            if (ERROR_ICON == icon || WARNING_ICON == icon) Notifications.error(title, message)
            else Notifications.info(title, message)
            0
        }
    }
    //?} else {
    /*override fun openFileSelector(title: String?, defaultFilePath: String?, filterPatterns: Array<String>?, filterDescription: String?): Path? = open("open file selector", null) {
        MemoryStack.stackPush().use { stack ->
            val result = TinyFileDialogs.tinyfd_openFileDialog(sanitizeText(title), sanitizePath(defaultFilePath), filters(stack, filterPatterns), sanitizeText(filterDescription), false)
            firstPath(result)
        }
    }

    override fun openSaveSelector(title: String?, defaultFilePath: String?, filterPatterns: Array<String>?, filterDescription: String?): Path? = open("open save selector", null) {
        MemoryStack.stackPush().use { stack ->
            val result = TinyFileDialogs.tinyfd_saveFileDialog(sanitizeText(title), sanitizePath(defaultFilePath), filters(stack, filterPatterns), sanitizeText(filterDescription))
            firstPath(result)
        }
    }

    override fun openMultiFileSelector(title: String?, defaultFilePath: String?, filterPatterns: Array<String>?, filterDescription: String?): Array<Path> = open("open multi file selector", emptyArray<Path>()) {
        MemoryStack.stackPush().use { stack ->
            val result = TinyFileDialogs.tinyfd_openFileDialog(sanitizeText(title), sanitizePath(defaultFilePath), filters(stack, filterPatterns), sanitizeText(filterDescription), true)
                ?: return@open emptyArray<Path>()
            result.split('|').filter { it.isNotEmpty() }.map { Paths.get(it) }.toTypedArray()
        }
    }

    override fun openFolderSelector(title: String?, defaultFolderPath: String?): Path? = open("open folder selector", null) {
        firstPath(TinyFileDialogs.tinyfd_selectFolderDialog(sanitizeText(title), sanitizePath(defaultFolderPath).orEmpty()))
    }

    override fun showMessageBox(title: String?, message: String?, dialog: String, icon: String?, defaultValue: Boolean): Boolean = open("show message box", defaultValue) {
        messageBox(sanitizeText(title), sanitizeText(message), dialog, icon, if (defaultValue) 1 else 0) != 0
    }

    override fun showNotification(title: String, message: String, icon: String?): Int = open("show notification", 1, takesFocus = false) {
        if (TinyFileDialogs.tinyfd_notifyPopup(sanitizeText(title), sanitizeText(message), icon.orEmpty()) == 1) 0 else 1
    }
    *///?}

    companion object {
        private val LOGGER = LoggerFactory.getLogger("OneConfig/Dialogs")
        private val OS = System.getProperty("os.name", "").lowercase(Locale.ROOT)
        private val WINDOWS = OS.contains("win")

        private var fullscreenHolds = 0
        private var restoreMinimizeOnFocusLoss: () -> Unit = {}

        private fun holdFullscreen() {
            if (!WINDOWS) return
            if (fullscreenHolds == 0) restoreMinimizeOnFocusLoss = disableMinimizeOnFocusLoss()
            fullscreenHolds++
        }

        private fun releaseFullscreen() {
            if (!WINDOWS) return
            if (--fullscreenHolds == 0) restoreMinimizeOnFocusLoss()
        }

        // Minecraft#execute queues the task when called from inside another one and the caller would then wait on itself
        private fun onRenderThread(task: Runnable) {
            val minecraft = Minecraft.getInstance()
            if (minecraft.isSameThread) task.run()
            else minecraft.execute(task)
        }

        //? if sdl {
        private val EXTENSION = Pattern.compile("[A-Za-z0-9_.-]+")

        // releases still go through so anything held down when a dialog opens doesn't get stuck
        private val BLOCKED_INPUT = intArrayOf(
            SDL_EVENT_MOUSE_MOTION, SDL_EVENT_MOUSE_BUTTON_DOWN, SDL_EVENT_MOUSE_WHEEL, SDL_EVENT_KEY_DOWN, SDL_EVENT_TEXT_INPUT
        )

        private fun disableMinimizeOnFocusLoss(): () -> Unit {
            val previous = SDL_GetHint(SDL_HINT_VIDEO_MINIMIZE_ON_FOCUS_LOSS)
            SDL_SetHint(SDL_HINT_VIDEO_MINIMIZE_ON_FOCUS_LOSS, "0")
            return {
                if (previous == null) SDL_ResetHint(SDL_HINT_VIDEO_MINIMIZE_ON_FOCUS_LOSS)
                else SDL_SetHint(SDL_HINT_VIDEO_MINIMIZE_ON_FOCUS_LOSS, previous)
            }
        }

        private fun <T> open(description: String, fallback: T, dialog: () -> T): T {
            try {
                return dialog()
            } catch (t: Throwable) {
                LOGGER.error("Failed to {}", description, t)
                try {
                    Notifications.error("Unable to open dialog", "See the log for details.")
                } catch (t2: Throwable) {
                    LOGGER.error("Failed to notify about the dialog failure", t2)
                }
                return fallback
            }
        }

        private fun setInputEnabled(enabled: Boolean) {
            for (type in BLOCKED_INPUT) SDL_SetEventEnabled(type, enabled)
        }

        private fun <T> await(result: CompletableFuture<T>): T {
            if (Minecraft.getInstance().isSameThread) {
                // the result arrives through events this thread has to pump and on Windows the dialog also waits for it to
                // handle the messages sent to its owner window so blocking outright would never return
                while (!result.isDone) {
                    SDL_PumpEvents()
                    LockSupport.parkNanos(10_000_000L)
                }
            }
            return result.join()
        }

        private fun messageBox(title: String?, message: String?, dialog: String, icon: String?, defaultValue: Boolean): Boolean {
            val result = CompletableFuture<Boolean>()
            // unlike file dialogs these are synchronous and SDL requires them on the main thread which is the render thread
            // so it stays blocked until the message box is closed
            onRenderThread {
                holdFullscreen()
                try {
                    MemoryStack.stackPush().use { stack ->
                        // the first button accepts and every other one declines
                        val labels = when (dialog) {
                            OK_CANCEL_DIALOG -> arrayOf("OK", "Cancel")
                            YES_NO_DIALOG -> arrayOf("Yes", "No")
                            YES_NO_CANCEL_DIALOG -> arrayOf("Yes", "No", "Cancel")
                            else -> arrayOf("OK")
                        }
                        val returnButton = if (defaultValue) 0 else min(1, labels.size - 1)
                        val buttons = SDL_MessageBoxButtonData.calloc(labels.size, stack)
                        for (i in labels.indices) {
                            val flags = (if (i == returnButton) SDL_MESSAGEBOX_BUTTON_RETURNKEY_DEFAULT else 0) or
                                (if (i == labels.size - 1) SDL_MESSAGEBOX_BUTTON_ESCAPEKEY_DEFAULT else 0)
                            buttons[i].set(flags, if (i == 0) 1 else 0, stack.UTF8(labels[i]))
                        }
                        val flags = when (icon) {
                            ERROR_ICON -> SDL_MESSAGEBOX_ERROR
                            WARNING_ICON -> SDL_MESSAGEBOX_WARNING
                            else -> SDL_MESSAGEBOX_INFORMATION
                        }
                        val pressed = stack.mallocInt(1)
                        val shown = SDL_ShowMessageBox(SDL_MessageBoxData.calloc(stack)
                            .flags(flags)
                            .window(Minecraft.getInstance().window.handle())
                            .title(stack.UTF8(title.orEmpty()))
                            .message(stack.UTF8(message.orEmpty()))
                            .buttons(buttons), pressed)
                        if (!shown) error(SDL_GetError().orEmpty())
                        // -1 when closed without picking a button
                        result.complete(if (pressed[0] < 0) defaultValue else pressed[0] == 1)
                    }
                } catch (t: Throwable) {
                    result.completeExceptionally(t)
                } finally {
                    releaseFullscreen()
                }
            }
            return result.join()
        }

        private fun firstPath(files: List<String>): Path? = files.firstOrNull()?.let { Paths.get(it) }

        // SDL fails the whole dialog on anything but extensions separated by semicolons
        @JvmStatic
        internal fun pattern(filterPatterns: Array<String>?): String? {
            if (filterPatterns == null) return null
            val extensions = ArrayList<String>()
            for (filterPattern in filterPatterns) {
                val extension = filterPattern.replaceFirst(Regex("^\\*?\\."), "")
                if (extension == "*") return null
                if (EXTENSION.matcher(extension).matches()) {
                    extensions.add(extension)
                } else {
                    LOGGER.warn("Ignoring unsupported file filter {}", filterPattern)
                }
            }
            return if (extensions.isEmpty()) null else extensions.joinToString(";")
        }

        // SDL treats a location without a trailing separator as a file to preselect inside its parent folder
        @JvmStatic
        internal fun location(defaultPath: String?): String? {
            if (defaultPath.isNullOrEmpty()) return null
            try {
                val path = Paths.get(defaultPath).toAbsolutePath()
                val location = path.toString()
                val folder = Files.isDirectory(path) || defaultPath.endsWith("/") || defaultPath.endsWith("\\")
                return if (folder && !location.endsWith(File.separator)) location + File.separator else location
            } catch (_: InvalidPathException) {
                return null
            }
        }
        //?} else {
        /*private val MAC = OS.contains("mac") || OS.contains("darwin")

        private const val SHELL_METACHARACTERS = "'\"`\$\\\r\u0000"

        // passing this as the title displays nothing and instead reports whether a graphical backend is available
        // without one tinyfd falls back to a console prompt that writes to stdout and blocks on stdin forever
        private const val QUERY_TITLE = "tinyfd_query"

        // tinyfd keeps its state in globals including the buffers it returns results out of
        // having two dialogs open at once corrupts them and crashes the JVM inside native code
        // every call into tinyfd is made while holding this lock so at most one dialog is open at a time and callers that
        // arrive meanwhile wait their turn
        private val DIALOG_LOCK = ReentrantLock(true)

        // guarded by DIALOG_LOCK
        private var graphicalBackend: Boolean? = null

        // description is what the dialog does for logging such as "open file selector"
        // fallback is returned if no dialog can be shown or it failed
        private fun <T> open(description: String, fallback: T, takesFocus: Boolean = true, dialog: () -> T): T {
            val hold = WINDOWS && takesFocus && minecraftOrNull()?.window != null
            if (hold) CompletableFuture.runAsync(::holdFullscreen) { onRenderThread(it) }.join()
            DIALOG_LOCK.lock()
            try {
                if (noGraphicalBackend()) return fallback
                return dialog()
            } catch (t: Throwable) {
                LOGGER.error("Failed to {}", description, t)
                return fallback
            } finally {
                DIALOG_LOCK.unlock()
                if (hold) onRenderThread(::releaseFullscreen)
            }
        }

        private fun disableMinimizeOnFocusLoss(): () -> Unit {
            val window = Platform.compatibility().windowHandle()
            val previous = glfwGetWindowAttrib(window, GLFW_AUTO_ICONIFY)
            glfwSetWindowAttrib(window, GLFW_AUTO_ICONIFY, GLFW_FALSE)
            return { glfwSetWindowAttrib(window, GLFW_AUTO_ICONIFY, previous) }
        }

        // must be called while holding DIALOG_LOCK
        private fun hasGraphicalBackend(): Boolean {
            graphicalBackend?.let { return it }

            var available: Boolean
            var backend: String?
            try {
                available = messageBox(QUERY_TITLE, "", OK_DIALOG, INFO_ICON, 1) != 0
                // the backend the query selected such as "applescript" or "basicinput" for the console
                // fallback and only meaningful directly after a call
                backend = TinyFileDialogs.tinyfd_getGlobalChar("tinyfd_response")
            } catch (t: Throwable) {
                LOGGER.error("Failed to query the tinyfd dialog backend", t)
                available = false
                backend = null
            }

            if (!available) {
                LOGGER.error(
                        "No graphical dialog backend is available, native dialogs are disabled (backend={}, SSH_TTY={})",
                        backend,
                        // tinyfd unconditionally falls back to the console when this is set even if empty
                        System.getenv("SSH_TTY")
                )
            }
            graphicalBackend = available
            return available
        }

        // must be called while holding DIALOG_LOCK
        // returns true if no dialog can be opened in which case the user has been notified
        private fun noGraphicalBackend(): Boolean {
            if (hasGraphicalBackend()) return false
            try {
                Notifications.error(
                        "Unable to open dialog",
                        "No graphical dialog backend is available on this system. See the log for details."
                )
            } catch (t: Throwable) {
                LOGGER.error("Failed to notify about the missing dialog backend", t)
            }
            return true
        }

        // goes through tinyfd's unsafe entry point because LWJGL 3.4 changed the public tinyfd_messageBox overload from
        // boolean to int whereas ntinyfd_messageBox is identical in both
        // returns the index of the button the user picked or 0 for cancel or no
        private fun messageBox(title: String?, message: String?, dialog: String?, icon: String?, defaultButton: Int): Int {
            MemoryStack.stackPush().use { stack ->
                return TinyFileDialogs.ntinyfd_messageBox(
                        MemoryUtil.memAddressSafe(stack.UTF8Safe(title)),
                        MemoryUtil.memAddressSafe(stack.UTF8Safe(message)),
                        MemoryUtil.memAddressSafe(stack.UTF8Safe(dialog)),
                        MemoryUtil.memAddressSafe(stack.UTF8Safe(icon)),
                        defaultButton
                )
            }
        }

        private fun firstPath(result: String?): Path? {
            if (result.isNullOrEmpty()) return null
            return Paths.get(result)
        }

        private fun filters(stack: MemoryStack, patterns: Array<String>?): PointerBuffer? {
            if (patterns.isNullOrEmpty()) return null
            val buffer = stack.mallocPointer(patterns.size)
            for (pattern in patterns) {
                buffer.put(stack.UTF8(strip(pattern).orEmpty()))
            }
            buffer.flip()
            return buffer
        }

        private fun sanitizeText(input: String?): String? = strip(input)

        private fun sanitizePath(input: String?): String? {
            if (MAC) return strip(macDefaultPath(input))
            val path = absolutize(input)
            if (WINDOWS) return path
            return strip(path)
        }

        @JvmStatic
        internal fun macDefaultPath(input: String?): String? {
            if (input.isNullOrEmpty()) return input
            if (input.endsWith("/")) return null
            val path = Paths.get(input)
            if (Files.isDirectory(path)) return null
            return path.fileName?.toString()
        }

        @JvmStatic
        internal fun absolutize(input: String?): String? {
            if (input.isNullOrEmpty()) return input
            try {
                val path = Paths.get(input)
                if (path.isAbsolute) return input
                val absolute = path.toAbsolutePath().toString()
                return if (input.endsWith("/") || input.endsWith("\\")) absolute + File.separator else absolute
            } catch (_: Exception) {
                return input
            }
        }

        @JvmStatic
        internal fun strip(input: String?): String? {
            if (input.isNullOrEmpty()) return input
            return input.filterNot(SHELL_METACHARACTERS::contains)
        }
        *///?}
    }
}
