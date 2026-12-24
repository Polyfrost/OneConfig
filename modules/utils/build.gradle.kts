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

plugins {
    id("oneconfig-module")
}

dependencies {
    @Suppress("VulnerableLibrariesLocal") // reason: we need to use version this because it is what 1.8.9 uses
    compileOnly("com.google.code.gson:gson:2.2.4")
    compileOnly("com.mojang:brigadier:1.0.18")
    compileOnly(libs.java.objc.bridge)
    api(libs.hypixel.modapi)
    testImplementation("com.google.code.gson:gson:2.2.4")
}

tasks.withType<Test>().configureEach {
    systemProperty("java.awt.headless", "true")
}