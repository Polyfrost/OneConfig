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

package org.polyfrost.oneconfig.internal.ui

import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform
import org.polyfrost.oneconfig.api.platform.v1.Keys
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Options
import java.lang.reflect.Proxy

class TestCompatibilityPlatform : CompatibilityPlatform {

    override fun displayChatMessage(text: Component) {
    }

    override val mods: Set<ModInfo>
        get() = Companion.mods

    override val isDevelopment: Boolean
        get() = true

    override fun version(): String = "test"

    override fun loader(): String = "test"

    override fun options(): Options {
        throw UnsupportedOperationException("no game options in tests")
    }

    override fun keys(): Keys = TestKeys

    override fun windowHandle(): Long = 0L

    override fun fps(): Int = 0

    override fun resolveComponent(component: Component): String = PlainTextComponentSerializer.plainText().serialize(component)

    override fun wrapPlatformComponent(component: Any): Any = component

    companion object {
        /**
         * What the loader lists, which a test can change to stand for mods added or updated while the game runs
         */
        var mods: Set<ModInfo> = setOf()
    }
}

var printedKeys: Map<Int, Int> = emptyMap()

private object TestKeys : Keys by letterKeys()

private val NAMED_KEYS = listOf("LeftShift", "LeftControl", "LeftAlt", "LeftSuper", "RightShift", "RightControl", "RightAlt", "RightSuper")

/** Gives every key its own code, which for a letter is the letter itself */
private fun letterKeys() = Proxy.newProxyInstance(Keys::class.java.classLoader, arrayOf(Keys::class.java)) { _, method, _ ->
    val name = method.name.removePrefix("getKey")
    when {
        method.name == "printedKeys" -> printedKeys
        method.returnType != Int::class.javaPrimitiveType -> "key"
        name.length == 1 -> name.single().code
        name == "Slash" -> '/'.code
        name in NAMED_KEYS -> 340 + NAMED_KEYS.indexOf(name)
        else -> 1000 + Keys::class.java.methods.map { it.name }.sorted().indexOf(method.name)
    }
} as Keys
