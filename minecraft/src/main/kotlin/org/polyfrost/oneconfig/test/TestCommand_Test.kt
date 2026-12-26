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

package org.polyfrost.oneconfig.test

import com.mojang.authlib.GameProfile
import org.polyfrost.oneconfig.api.commands.v1.factories.annotated.Command
import org.polyfrost.oneconfig.api.commands.v1.factories.annotated.Handler
import org.polyfrost.oneconfig.api.notifications.v1.NotificationAction
import org.polyfrost.oneconfig.api.notifications.v1.Notifications
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.platform.OneConfigScreens
import org.polyfrost.oneconfig.utils.v1.dsl.createScreen
import org.polyfrost.oneconfig.utils.v1.dsl.openUI
import kotlin.math.min

@Command("testmod", "tmod")
open class TestCommand_Test {

    @Handler
    private fun configDefault() {
        TestConfig_Test.getInstance().openUI()
    }

    @Handler("configHelper") // a name keeps it from becoming the root command
    @OptIn(ExperimentalOneConfigUiApi::class) // tries out the preview API
    private fun configHelper() {
        OneConfigScreens.display(TestConfig_Test.getInstance().createScreen())
    }

    @Handler
    private fun configOverride(category: String) {
        TestConfig_Test.getInstance().openUI(category)
    }

    @Handler
    private fun notifyTest() { // /testmod notifyTest
        Platform.compatibility().displayChatMessage("Sending test notifications...")
        Notifications.info("Notifications work!", "This is a neutral, informational toast.")
        Notifications.success("Modpack downloaded!", "All-of-Fabric-6-0.1.0")
        Notifications.error("Game crashed on launch", "Main profile")
        Notifications.builder("8 mods have updates", "DamageTint, Hytils-Reborn, Chatting, OverflowAnimations, PolyBlur, 3 more")
            .action(NotificationAction("Update all", true, true, true) { Platform.compatibility().displayChatMessage("Update all clicked") })
            .action(NotificationAction("See mods", false, true, true) { Platform.compatibility().displayChatMessage("See mods clicked") })
            .persistent()
            .send()
    }

    @Handler
    private fun notifyProgress() { // /testmod notifyProgress
        Platform.compatibility().displayChatMessage("Sending progress notification...")
        val start = System.currentTimeMillis()
        Notifications.progress("Downloading modpack...", "All-of-Fabric-6-0.1.0") { min(1f, (System.currentTimeMillis() - start) / 6000f) }
    }

    @Handler
    private fun playerTest(profile: GameProfile) {
        //? if >= 1.21.9 {
        val name = profile.name()
        val id = profile.id().toString()
        //? } else {
        /*val name = profile.name
        val id = profile.id.toString()
        *///? }
        Platform.compatibility().displayChatMessage("Player test: " + name)
        Platform.compatibility().displayChatMessage(id)
    }

    @Suppress("unused") // found by the command factory through reflection
    @Command("subcommand", "s")
    private class TestSubCommand {

        @Handler("yesNo")
        private fun yes(a: Double, b: Double, c: String) { // /test subcommand <a> <b> <c>
            Platform.compatibility().displayChatMessage("Double main: " + a + " " + b + " " + c)
        }

        @Command("subSub", "ss")
        private class TestSubSubCommand {
            private fun wow(a: Int, b: Float, c: String) { // /test subSub <a> <b> <c>
                Platform.compatibility().displayChatMessage("Integer subSub: " + (a + b) + " " + c)
            }
        }

        private fun main(a: Int, b: Float, c: String) { // /test subcommand <a> <b> <c>
            Platform.compatibility().displayChatMessage("Integer main: " + (a + b) + " " + c)
        }
    }

    @Handler
    private fun main() { // /test
        Platform.compatibility().displayChatMessage("Main command")
    }
}
