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

package org.polyfrost.oneconfig.internal.compat

import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Test

/**
 * Released builds of Hotwire reach these names by reflection to open a mod's page from its own screen, and to take a
 * mod's event handlers out, put them back and run them. They stop doing so without a word when one is missing, so
 * renaming one needs a Hotwire that knows the new name.
 */
class HotwireContractTest {

    @Test
    fun modPages() {
        fields(type(CONFIG + "ConfigManager"), "initializedConfigs")
        fields(type(CONFIG + "Config"), "tree", "id")
        type(CONFIG + "Node").getMethod("getMetadata", String::class.java)
        type("org.polyfrost.oneconfig.api.ui.v1.OneConfigUI").getMethod("createScreen", Any::class.java)
        type("org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute")
            .getConstructor(String::class.java, String::class.java, String::class.java)
    }

    @Test
    fun events() {
        val manager = type(EVENT + "EventManager")
        val handler = type(EVENT + "invoke.EventHandler")
        fields(manager, "handlers")
        manager.getMethod("register", handler)
        manager.getMethod("unregister", handler)
        // to run the handlers of a mod it starts late, highest priority first
        handler.getMethod("getEventClass")
        handler.getMethod("getPriority")
        handler.getMethod("handle", type(EVENT + "events.Event"))
        type(EVENT + "events.InitializationEvent").getField("INSTANCE")
    }

    private companion object {
        private const val CONFIG = "org.polyfrost.oneconfig.api.config.v1."
        private const val EVENT = "org.polyfrost.oneconfig.api.event.v1."

        // not initialized, as most of these need a running game for that
        private fun type(name: String): Class<*> = Class.forName(name, false, HotwireContractTest::class.java.classLoader)

        private fun fields(type: Class<*>, vararg names: String) {
            for (name in names) assertDoesNotThrow({ type.getDeclaredField(name) }, type.name + "." + name)
        }
    }
}
