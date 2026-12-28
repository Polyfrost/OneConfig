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

package org.polyfrost.oneconfig.internal.ui.hud

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.hud.v1.OneConfigHudWrapper
import org.polyfrost.oneconfig.api.hud.v1.TextHud
import org.polyfrost.oneconfig.internal.ui.api.ConfigData
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.ConfigSource
import org.polyfrost.oneconfig.internal.ui.hud.BUILTIN_HUD_CONFIG_ID
import org.polyfrost.oneconfig.internal.ui.hud.BUILTIN_HUD_ICON
import org.polyfrost.oneconfig.internal.ui.hud.hudModCardConfigs
import java.util.concurrent.atomic.AtomicBoolean

class HudModCardDataTest {

    private val hud = TestHud()
    private val secondHud = SecondTestHud()
    private val suffixedHud = SuffixedTestHud()
    private val compatHud = CompatTestHud()

    @AfterEach
    fun cleanUp() {
        HudManager.unregister(hud, false, false)
        HudManager.unregister(secondHud, false, false)
        HudManager.unregister(suffixedHud, false, false)
        HudManager.unregister(compatHud, false, false)
        hud.configId = null
        secondHud.configId = null
        suffixedHud.configId = null
        compatHud.configId = null
        ConfigRegistry.unregister(BUILTIN_HUD_CONFIG_ID)
        ConfigRegistry.unregister(FALLBACK_OWNER_ID + ".json")
        ConfigRegistry.unregister(NAMESPACED_OWNER_ID + "/main.json")
        ConfigRegistry.unregister(UNKNOWN_OWNER_ID + "/other.json")
    }

    @Test
    fun registeredHudIsExposedAsHudModCard() {
        HudManager.register(hud, OWNER_ID, "combat")

        val card = registryCardFor(TestHud::class.java)

        assertEquals("HUD Card Test HUD", card.title)
        assertEquals("combat", card.icon)
        assertEquals(Config.Category.HUD, card.category)
        assertEquals(
                "oneconfig.hud:" + OWNER_ID + ":" + HUD_ID + ":" + TestHud::class.java.name,
                card.id
        )
        assertNotNull(card.onOpen)
    }

    @Test
    fun hudTitleAlreadyEndingInHudKeepsASingleSuffix() {
        HudManager.register(suffixedHud, OWNER_ID, "combat")

        assertEquals("Coords HUD", registryCardFor(SuffixedTestHud::class.java).title)
    }

    @Test
    fun registrationInvalidatesSnapshotReadersOfTheCardList() {
        val invalidated = AtomicBoolean()
        val observer = SnapshotStateObserver { command ->
            command.invoke()
        }

        try {
            observer.start()
            observer.observeReads(this, { _ ->
                invalidated.set(true)
            }) {
                hudModCardConfigs()
            }

            HudManager.register(hud, OWNER_ID, "combat")
            Snapshot.sendApplyNotifications()

            assertTrue(invalidated.get())
        } finally {
            observer.stop()
        }
    }

    @Test
    fun providersWithTheSameHudIdStillHaveUniqueCardIds() {
        HudManager.register(hud, OWNER_ID, "combat")
        HudManager.register(secondHud, OWNER_ID, "combat")

        assertNotEquals(registryCardFor(TestHud::class.java).id, registryCardFor(SecondTestHud::class.java).id)
    }

    @Test
    fun hudCardUsesOwnerMetadataWithoutReplacingOwnerConfig() {
        val owner = TestConfigData(
                FALLBACK_OWNER_ID + ".json",
                "Fallback Owner",
                "/assets/fallback/icon.svg"
        )
        ConfigRegistry.register(owner)
        HudManager.register(hud, FALLBACK_OWNER_ID)

        val card = generatedCardFor(TestHud::class.java)

        assertEquals("/assets/fallback/icon.svg", card.icon)
        assertEquals(owner, ConfigRegistry.findById(FALLBACK_OWNER_ID + ".json"))
    }

    @Test
    fun hudCardResolvesAnOwnerStoredUnderItsModNamespace() {
        ConfigRegistry.register(TestConfigData(
                NAMESPACED_OWNER_ID + "/main.json",
                "Namespaced Owner",
                "/assets/namespaced/icon.svg"
        ))
        HudManager.register(hud, NAMESPACED_OWNER_ID)

        assertEquals("/assets/namespaced/icon.svg", generatedCardFor(TestHud::class.java).icon)
    }

    @Test
    fun hudCardDoesNotAdoptAnUnrelatedConfigFromTheSameNamespace() {
        ConfigRegistry.register(TestConfigData(
                UNKNOWN_OWNER_ID + "/other.json",
                "Unrelated Neighbour",
                "/assets/unrelated/icon.svg"
        ))
        HudManager.register(hud, UNKNOWN_OWNER_ID + "/hud")

        val card = generatedCardFor(TestHud::class.java)

        assertEquals("hud", card.icon)
        assertNull(card.authors)
    }

    @Test
    fun hudCardWithoutOwnerMetadataUsesHudIcon() {
        HudManager.register(hud, UNKNOWN_OWNER_ID)

        assertEquals("hud", generatedCardFor(TestHud::class.java).icon)
    }

    @Test
    fun hudWithoutConfigIdUsesBuiltinIcon() {
        HudManager.register(hud)

        assertEquals(BUILTIN_HUD_ICON, generatedCardFor(TestHud::class.java).icon)
    }

    @Test
    fun unregisteredHudIsRemovedFromModCards() {
        HudManager.register(hud, OWNER_ID, "combat")

        HudManager.unregister(hud, false, false)

        assertTrue(cardsFor(TestHud::class.java).isEmpty())
    }

    @Test
    fun compatHudsAreNotShownAsModCards() {
        HudManager.register(compatHud, OWNER_ID, "combat")

        assertTrue(HudManager.providers().contains(compatHud))
        assertTrue(cardsFor(CompatTestHud::class.java).isEmpty())
    }

    @Test
    fun compatHudCardTogglesTheHud() {
        val wrapper = ArmorTestWrapper()
        wrapper.register()
        val armorHud = HudManager.activeInstances.first { it.id == wrapper.id }

        try {
            val toggle = hudModCardConfigs().first { (it as HudModCardData).hud === armorHud }.toggle!!
            val enabled = derivedStateOf { toggle.isEnabled() }
            assertTrue(enabled.value)

            armorHud.hidden = true
            assertFalse(enabled.value)

            toggle.setEnabled(true)
            assertFalse(wrapper.hidden)
            assertTrue(enabled.value)
        } finally {
            HudManager.unregister(armorHud, false, false)
            HudManager.activeInstances.remove(armorHud)
            val treeId = armorHud.tree?.id
            ConfigManager.active().unregister(treeId)
            CompatSnapshots.untrack(treeId)
        }
    }

    @Test
    fun hudsOwnedByAHiddenModAreNotShownAsModCards() {
        HudManager.register(hud, HIDDEN_OWNER_ID)

        assertTrue(cardsFor(TestHud::class.java).isEmpty())
    }

    @Test
    fun builtinMetadataEntryIsNotShownAsAnotherCard() {
        BuiltinHudRegistrar.register()

        assertFalse(ConfigRegistry.modCardConfigs.stream()
                .anyMatch { card -> card.id == BUILTIN_HUD_CONFIG_ID })
    }

    @Test
    fun builtinHudsStillGetCardsAlthoughTheirOwnerIsHiddenAsACard() {
        HudManager.register(hud)
        BuiltinHudRegistrar.register()

        val card = registryCardFor(TestHud::class.java)

        assertEquals(
                "oneconfig.hud:" + BUILTIN_HUD_CONFIG_ID + ":" + HUD_ID + ":" + TestHud::class.java.name,
                card.id
        )
    }

    private class TestHud : TextHud(HUD_ID, "HUD Card Test", Hud.Category.INFO, "Test", "") {

        override fun getText(): String = "HUD"
    }

    private class SecondTestHud : TextHud(HUD_ID, "Second HUD Card Test", Hud.Category.INFO, "Test", "") {

        override fun getText(): String = "HUD"
    }

    private class SuffixedTestHud : TextHud("hud-card-test-suffixed", "Coords HUD", Hud.Category.INFO, "Test", "") {

        override fun getText(): String = "HUD"
    }

    private class CompatTestHud : TextHud("compat-hud-card-test", "Compat HUD Card Test", Hud.Category.COMPAT, "Test", "") {

        override fun getText(): String = "HUD"
    }

    private class ArmorTestWrapper : OneConfigHudWrapper {
        override var id = "ukus_armor_hud"
        override var name = "Armor HUD Card Test"
        override var x = 0f
        override var y = 0f
        override var scale = 1f
        override var scaledWidth = 10f
        override var scaledHeight = 10f
        override var hidden = false
    }

    private class TestConfigData(override val id: String, override val title: Any, override val icon: String) : ConfigData {

        override val source: ConfigSource
            get() = ConfigSource.OC

        override val category: Config.Category
            get() = Config.Category.OTHER
    }

    private companion object {
        private const val OWNER_ID = "hud-card-test"
        private const val FALLBACK_OWNER_ID = "hud-card-fallback"
        private const val UNKNOWN_OWNER_ID = "hud-card-unknown"
        private const val NAMESPACED_OWNER_ID = "hud-card-namespaced"
        /**
         * Present in ConfigRegistry's hidden mod card list
         */
        private const val HIDDEN_OWNER_ID = "walksylib"
        private const val HUD_ID = "hud-card-test-provider"

        private fun cardsFor(providerClass: Class<out Hud>): List<ConfigData> = hudModCardConfigs().stream()
                .filter { card -> card.id.endsWith(":" + providerClass.name) }
                .toList()

        private fun registryCardFor(providerClass: Class<out Hud>): ConfigData = ConfigRegistry.modCardConfigs.stream()
                .filter { card -> card.id.endsWith(":" + providerClass.name) }
                .findFirst()
                .orElseThrow()

        private fun generatedCardFor(providerClass: Class<out Hud>): ConfigData = cardsFor(providerClass).stream().findFirst().orElseThrow()
    }
}
