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

package org.polyfrost.oneconfig.api.platform.v1.internal

import net.fabricmc.loader.impl.launch.FabricLauncherBase
import net.fabricmc.loader.launch.common.FabricLauncherBase as LegacyLauncherBase
import org.polyfrost.oneconfig.api.platform.v1.LoaderPlatform
import java.nio.file.Path

open class LoaderPlatformImpl : LoaderPlatform {
    @Suppress("DEPRECATION") // only old loaders lack addToClassPath
    override fun addToClasspath(path: Path) {
        try {
            FabricLauncherBase.getLauncher().addToClassPath(path)
        } catch (_: Exception) {
            try {
                LegacyLauncherBase.getLauncher().propose(path.toUri().toURL())
            } catch (e2: Exception) {
                throw IllegalStateException("Failed to add $path to the classpath", e2)
            }
        }
    }
}
