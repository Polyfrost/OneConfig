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

/* COPYRIGHT NOTICE: MIT License
 * Copyright (c) 2021 Fudge and NEC contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package org.polyfrost.oneconfig.utils.v1

import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Platform
import java.net.URI
import java.nio.file.Path
import java.nio.file.Paths
import java.util.Collections
import java.util.function.Consumer
import java.util.stream.Collectors

/**
 * Adapted from <a href="https://github.com/natanfudge/Not-Enough-Crashes">NotEnoughCrashes</a> under the <a href="https://opensource.org/licenses/MIT">MIT License</a>
 */
public object LogScanner {

    private val LOGGER = LogManager.getLogger("OneConfig/Log Scanner")
    private val SYSTEM_PACKAGES = listOf("sun.", "com.sun.", "java.", "javax.", "jdk.")

    /**
     * Return a set of ActiveMods that have been blamed for the given stacktrace
     *
     * This will be an empty set if no mods are blamed
     *
     * @param e The throwable to scan
     * @return A set of mods that are blamed for the given stacktrace
     */
    @JvmStatic
    public fun identifyFromStacktrace(e: Throwable): Set<ModInfo> {
        val mods = HashSet<ModInfo>()
        visitChildrenThrowables(e) { throwable ->
            for (newMod in identifyFromThrowable(throwable)) {
                if (mods.stream().noneMatch { mod -> mod.id == newMod.id }) {
                    mods.add(newMod)
                }
            }
        }
        return mods
    }

    /**
     * Attempt to get the caller from a given stacktrace
     *
     * @return A singleton mod set that contains the caller or an empty set if no caller is found
     */
    @JvmStatic
    public fun identifyCallerFromStacktrace(e: Throwable): Set<ModInfo> {
        // the first two elements are this method and the method that was marked, then comes what called it
        // native methods and system packages can't be the caller either
        val target = e.stackTrace.drop(2).firstOrNull { !it.isNativeMethod && !isSystemClass(it.className) } ?: return emptySet()
        return identifyFromClass(target.className)
    }

    private fun isSystemClass(name: String): Boolean = SYSTEM_PACKAGES.any(name::startsWith)

    private fun visitChildrenThrowables(e: Throwable, visitor: Consumer<Throwable>) {
        visitor.accept(e)
        for (child in e.suppressed) visitChildrenThrowables(child, visitor)
    }

    private fun identifyFromThrowable(e: Throwable): Set<ModInfo> {
        val involvedClasses = LinkedHashSet<String>()
        var current: Throwable? = e
        while (current != null) {
            for (element in current.stackTrace) {
                involvedClasses.add(element.className)
            }
            current = current.cause
        }

        val mods = LinkedHashSet<ModInfo>()
        for (className in involvedClasses) {
            val classMods = identifyFromClass(className)
            mods.addAll(classMods)
        }
        return mods
    }

    @JvmStatic
    public fun identifyFromClass(className: String): Set<ModInfo> {
        try {
            // Skip identification for Mixin because one mod copy of the library is shared with all other mods
            if (className.startsWith("org.spongepowered.asm.mixin.")) {
                return Collections.emptySet()
            }
            return identifyFromClass(Class.forName(className, false, LogScanner::class.java.classLoader))
        } catch (_: Exception) {
            return Collections.emptySet() // we cannot do it
        }
    }

    // not done: get a list of mixin transformers that affected the class and blame those too

    /**
     * Return a set of ActiveMods that have been associated with the given class
     *
     * @param clazz The class to scan
     * @return A set of mods that are associated with the given class
     */
    @JvmStatic
    public fun identifyFromClass(clazz: Class<*>): Set<ModInfo> {
        val modMap = ModInfo.loadedMods

        try {
            val codeSource = clazz.protectionDomain.codeSource
            if (codeSource == null) {
                return Collections.emptySet() // Some internal native sun classes
            }

            val url = codeSource.location
            if (url == null) {
                LOGGER.warn("Failed to identify mod for {}", clazz.name)
                return Collections.emptySet()
            }

            val path = toFilePath(url.toURI())
            if (path.toString().endsWith(".class") && Platform.compatibility().isDevelopment) {
                LOGGER.error("The mod you are currently developing caused this issue, or another class file. Returning 'this'.")
                LOGGER.error("Class: {}", clazz.name)
                return Collections.singleton(ModInfo("this", "this", "Unknown", null, null))
            }

            return getModsAt(path, modMap)
        } catch (_: Exception) {
            return Collections.emptySet() // we cannot do it
        }
    }

    // Fabric's mod roots for jars live inside a zip filesystem (jar:file:...!/), while class code sources point at the jar file
    private fun toFilePath(uri: URI): Path {
        // the zip filesystem leaves non-ASCII characters unescaped, which the default filesystem rejects
        val s = uri.toASCIIString()
        return Paths.get(URI.create(if (s.startsWith("jar:")) s.substring(4, s.lastIndexOf('!')) else s))
    }

    private fun getModsAt(path: Path, modMap: Set<ModInfo>): Set<ModInfo> {
        val mods = modMap.stream().filter { m -> m.file?.let { toFilePath(it.toUri()) } == path }.collect(Collectors.toSet())
        if (mods.isNotEmpty()) return mods
        else if (Platform.compatibility().isDevelopment) {
            // For some reason in dev the mod being tested has the 'resources' folder as the origin instead of the 'classes' folder
            val resourcesPathString = path.toString().replace("\\", "/")
                    // Make it work with Architectury as well
                    .replace("common/build/classes/java/main", "fabric/build/resources/main")
                    .replace("common/build/classes/kotlin/main", "fabric/build/resources/main")
                    .replace("classes/java/main", "resources/main")
                    .replace("classes/kotlin/main", "resources/main")
            val resourcesPath = Paths.get(resourcesPathString)
            return modMap.stream().filter { m -> m.file == resourcesPath }.collect(Collectors.toSet())
        } else {
            return Collections.emptySet()
        }
    }
}
