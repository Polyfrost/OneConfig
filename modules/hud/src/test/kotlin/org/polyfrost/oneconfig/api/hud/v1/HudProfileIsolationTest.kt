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

package org.polyfrost.oneconfig.api.hud.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.compose.runtime.PolyComposeRuntime
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.annotations.Text
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.concurrent.atomic.AtomicReference
import java.util.function.Function
import java.util.zip.ZipFile
import kotlin.Pair
import kotlin.Unit

class HudProfileIsolationTest {

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        ConfigManager.openProfile("")
        deleteProfile()
        wipeHudState()
    }

    @AfterEach
    fun tearDown() {
        ConfigManager.openProfile("")
        HudManager.unregister(ProfileTestHud(), true, false)
        HudManager.unregister(LateRegisteredHud(), true, false)
        wipeHudState()
        deleteProfile()
    }

    @Test
    fun hudSettingsDoNotLeakBetweenProfiles() {
        HudManager.register(ProfileTestHud())
        launch()
        assertEquals(1, instances())
        hud().hidden = true
        ConfigManager.active().saveAll()

        ConfigManager.createProfile(PROFILE)
        assertEquals(1, instances(), "the blank profile should have its own instance of the HUD")
        assertFalse(hud().hidden, "a blank profile must start from the HUD defaults")

        hud().hidden = false
        ConfigManager.active().saveAll()

        ConfigManager.openProfile("")
        assertTrue(hud().hidden, "the Default profile must keep its own HUD settings")

        ConfigManager.openProfile(PROFILE)
        assertFalse(hud().hidden, "the blank profile must keep its own HUD settings")
    }

    @Test
    fun switchingProfilesInTheEditorKeepsInactiveHudsOut() {
        HudManager.register(ProfileTestHud())
        launch()
        hud().hidden = true
        ConfigManager.active().saveAll()
        ConfigManager.createProfile(PROFILE)

        val inWorld = HudManager.inWorld
        HudManager.inWorld = true
        set("isEditorOpen", true)
        HudEditorVisibility.hideInactive = true
        try {
            HudEditorVisibility.refresh()
            ConfigManager.openProfile("")
            HudEditorVisibility.refresh(System.nanoTime() + 1_000_000_000L)
            assertTrue(hud().hidden)
            assertFalse(HudEditorVisibility.isInView(hud()), "nobody picked it, it only came along with the profile")
        } finally {
            set("isEditorOpen", false)
            HudEditorVisibility.hideInactive = false
            HudManager.inWorld = inWorld
        }
    }

    @Test
    fun aHudWhoseStaticSizeIsNotKnownYetKeepsItsResetDefaultOpen() {
        val provider = UnsizedHud()
        HudManager.register(provider)
        try {
            launch()
            val tree = HudManager.getHudsOfType(UnsizedHud::class.java)[0].tree
            assertNull(tree.getProp("staticW")?.getMetadata<Any>("default"),
                    "a zero staticW must not be recorded as the reset default")
            assertNull(tree.getProp("staticH")?.getMetadata<Any>("default"),
                    "a zero staticH must not be recorded as the reset default")
        } finally {
            HudManager.unregister(provider, true, true)
        }
    }

    @Test
    fun switchingProfilesDoesNotFireHudOptionCallbacks() {
        val provider = CallbackHud()
        HudManager.register(provider)
        try {
            launch()
            val loaded = HudManager.getHudsOfType(CallbackHud::class.java)[0]
            loaded.relativeX = loaded.relativeX + 0.25f
            CallbackHud.positionCallbacks = 0

            ConfigManager.createProfile(PROFILE)
            ConfigManager.openProfile("")

            assertEquals(0, CallbackHud.positionCallbacks,
                    "restoring provider defaults for a profile switch must not fire the HUD's own callbacks")
        } finally {
            HudManager.unregister(provider, true, true)
        }
    }

    @Test
    fun wrappedHudPositionIsPerProfile() {
        launch()
        val wrapper = TestWrapper()
        wrapper.register()

        wrapper.x = 100f
        ConfigManager.createProfile(PROFILE)
        assertEquals(10f, wrapper.x, "a new profile must start from the wrapped HUD's default position")

        wrapper.x = 200f
        ConfigManager.openProfile("")
        assertEquals(100f, wrapper.x, "the Default profile must keep its own wrapped HUD position")

        ConfigManager.openProfile(PROFILE)
        assertEquals(200f, wrapper.x, "the other profile must keep its own wrapped HUD position")
        assertTrue(wrapper.saves > 0, "applying a profile must let the wrapped mod persist the move")
    }

    @Test
    fun clonedProfileKeepsHudSettings() {
        HudManager.register(ProfileTestHud())
        launch()
        hud().hidden = true
        ConfigManager.active().saveAll()

        ConfigManager.cloneProfile("", PROFILE)

        assertEquals(1, instances())
        assertTrue(hud().hidden, "a cloned profile must copy the source HUD settings")
        assertEquals(false, hud().tree.getProp("hidden")?.getMetadata<Any>("default"),
                "Reset must still use the HUD's code default after cloning a changed profile")
    }

    @Test
    fun exportKeepsHudsThatOnlyTheExportedProfileHas(@TempDir dir: Path) {
        val provider = SecretHud()
        HudManager.register(provider)
        try {
            launch()
            ConfigManager.createProfile(PROFILE)
            val hud = HudManager.getHudsOfType(SecretHud::class.java)[0]
            hud.key = "hud-secret"
            hud.note = "shared-note"
            ConfigManager.active().saveAll()
            ConfigManager.openProfile("")
            HudManager.removeHud(HudManager.getHudsOfType(SecretHud::class.java)[0], true)
            val files = Files.list(ConfigManager.profileDir(PROFILE).resolve("huds")).use { it.toList() }
            val file = files.single { Files.readString(it).contains("hud-secret") }
            val name = "huds/" + file.fileName
            // where old versions stored the position
            Files.writeString(file, "x: 124\ny: 72\nz: old-secret\n" + Files.readString(file))

            provider.note = "mine"
            val callbacks = SecretHud.callbacks

            val archive = dir.resolve("huds.zip")
            ConfigManager.exportProfile(PROFILE, archive)
            assertEquals("mine", provider.note, "exporting must not reset the provider")
            assertEquals(callbacks, SecretHud.callbacks, "nor set up a HUD")

            val exported = ZipFile(archive.toFile()).use { zip -> String(zip.getInputStream(zip.getEntry(name)).readAllBytes()) }
            assertTrue(exported.contains("shared-note"), exported)
            assertFalse(exported.contains("hud-secret"), exported)
            assertTrue(exported.contains("124") && exported.contains("72"), exported)
            assertFalse(exported.contains("old-secret"), exported)
            assertTrue(HudManager.getHudsOfType(SecretHud::class.java).isEmpty(), "exporting must not add the HUD here")

            SecretHud.broken = true
            ConfigManager.exportProfile(PROFILE, archive)
            ZipFile(archive.toFile()).use { zip -> assertNull(zip.getEntry(name), "a HUD that can't be made must only be left out itself") }
        } finally {
            SecretHud.broken = false
            HudManager.unregister(provider, true, true)
        }
    }

    @Test
    fun hudDeletedInOneProfileStillExistsInTheOther() {
        HudManager.register(ProfileTestHud())
        launch()

        ConfigManager.createProfile(PROFILE)

        HudManager.removeHud(hud(), true)
        assertEquals(0, instances())

        ConfigManager.openProfile("")
        assertEquals(1, instances(), "deleting a HUD in one profile must not delete it in another")
    }

    @Test

    fun hudTreeOfTheOldProfileIsNotCarriedOntoTheNewOne() {
        HudManager.register(ProfileTestHud())
        launch()
        val old = hud().tree

        ConfigManager.createProfile(PROFILE)
        assertFalse(ConfigManager.active().trees().stream().anyMatch { t -> t === old },
                "the old profile's HUD tree must not be carried onto the new profile")

        assertFalse(hud().tree === old, "the reload must build the HUD from the new profile's own tree")
    }

    @Test
    fun failedDefaultHudIsRolledBackWithoutStoppingOtherProviders() {
        val failing = FailingSetupHud()
        val healthy = HealthySetupHud()
        HudManager.register(failing, healthy)
        try {
            launch()

            assertTrue(HudManager.getHudsOfType(FailingSetupHud::class.java).isEmpty())
            assertFalse(failing.isReal, "a failed single-instance provider must be usable again")
            assertFalse(ConfigManager.active().trees().stream()
                    .anyMatch { tree -> "huds/test-failing-setup" == tree.id },
                    "a failed candidate must not remain tracked by the backend")
            assertEquals(1, HudManager.getHudsOfType(HealthySetupHud::class.java).size,
                    "one broken provider must not abort the rest of the HUD load")
        } finally {
            HudManager.unregister(failing, true, false)
            HudManager.unregister(healthy, true, false)
            ConfigManager.active().delete("huds/test-failing-setup")
            ConfigManager.active().delete("huds/test-healthy-setup")
        }
    }

    @Test
    fun linkageErrorInOneHudDoesNotAbortOtherProviders() {
        val failing = LinkageFailingSetupHud()
        val healthy = HealthySetupHud()
        HudManager.register(failing, healthy)
        try {
            launch()

            assertTrue(HudManager.getHudsOfType(LinkageFailingSetupHud::class.java).isEmpty())
            assertFalse(failing.isReal)
            assertEquals(1, HudManager.getHudsOfType(HealthySetupHud::class.java).size,
                    "a missing optional HUD dependency must not stop healthy providers")
        } finally {
            HudManager.unregister(failing, true, false)
            HudManager.unregister(healthy, true, false)
            ConfigManager.active().delete("huds/test-linkage-failing-setup")
            ConfigManager.active().delete("huds/test-healthy-setup")
        }
    }

    @Test
    fun linkageErrorWhileCheckingADefaultHudDoesNotAbortOtherProviders() {
        val failing = EligibilityFailingHud()
        val healthy = HealthySetupHud()
        HudManager.register(failing, healthy)
        try {
            launch()

            assertTrue(HudManager.getHudsOfType(EligibilityFailingHud::class.java).isEmpty())
            assertEquals(1, HudManager.getHudsOfType(HealthySetupHud::class.java).size,
                    "a broken default-visibility check must not stop healthy providers")
        } finally {
            HudManager.unregister(failing, true, false)
            HudManager.unregister(healthy, true, false)
            ConfigManager.active().delete("huds/test-eligibility-failing")
            ConfigManager.active().delete("huds/test-healthy-setup")
        }
    }

    @Test
    fun hudFileNamingANonHudClassDoesNotInitializeIt() {
        val file = ConfigManager.active().folder.resolve("huds").resolve("test-not-a-hud")
        Files.createDirectories(file.parent)
        Files.write(file, listOf("hudClass: \"${NotAHud::class.java.name}\""))

        launch()

        assertFalse(notAHudInitialized, "a HUD file must not be able to initialize or construct an arbitrary class")
    }

    @Test
    fun providerRegisteredAfterInitializationIsLoadedWithoutAProfileSwitch() {
        val provider = LateRegisteredHud()
        launch()
        assertTrue(HudManager.getHudsOfType(LateRegisteredHud::class.java).isEmpty())

        HudManager.register(provider)
        try {
            drainPendingProfileReload()
            assertEquals(1, HudManager.getHudsOfType(LateRegisteredHud::class.java).size,
                    "a provider registered by a later startup handler must be available immediately")
        } finally {
            HudManager.unregister(provider, true, true)
        }
    }

    @Test
    fun lateRegistrationDoesNotBreakAHudAlreadyLoadedFromDisk() {
        val initialProvider = LateRegisteredHud()
        HudManager.register(initialProvider)
        launch()
        assertEquals(1, HudManager.getHudsOfType(LateRegisteredHud::class.java).size)
        ConfigManager.active().saveAll()

        // Simulate the next launch loading the persisted class before that mod reaches its own
        // InitializationEvent handler. The backend is intentionally kept warm to catch tree merges.
        HudManager.unregister(initialProvider, true, false)
        launch()
        assertEquals(1, HudManager.getHudsOfType(LateRegisteredHud::class.java).size)

        val registeredProvider = LateRegisteredHud()
        HudManager.register(registeredProvider)
        try {
            drainPendingProfileReload()
            assertEquals(1, HudManager.getHudsOfType(LateRegisteredHud::class.java).size)
            val loaded = HudManager.getHudsOfType(LateRegisteredHud::class.java)[0]
            assertTrue(loaded.tree.getProp("prefix") != null,
                    "the same-backend reload must not clear the rebuilt HUD tree")
        } finally {
            HudManager.unregister(registeredProvider, true, true)
        }
    }

    @Test
    fun lateRegistrationDoesNotDiscardUnsavedHudChanges() {
        val existingProvider = ProfileTestHud()
        val lateProvider = LateRegisteredHud()
        HudManager.register(existingProvider)
        launch()
        hud().hidden = true

        HudManager.register(lateProvider)
        try {
            drainPendingProfileReload()
            assertTrue(hud().hidden,
                    "reloading for a late provider must first persist the live HUD state")
            assertEquals(1, HudManager.getHudsOfType(LateRegisteredHud::class.java).size)
        } finally {
            HudManager.unregister(lateProvider, true, true)
        }
    }

    @Test
    fun profileLoadDoesNotRunAHudWhoseProviderWasTakenOut() {
        val provider = SwitchedHud()
        HudManager.register(provider)
        var putBack = Runnable {
        }
        try {
            launch()
            assertEquals(1, HudManager.getHudsOfType(SwitchedHud::class.java).size)
            ConfigManager.active().saveAll()
            putBack = takeOut(provider)
            val made = SwitchedHud.made

            ConfigManager.createProfile(PROFILE)
            ConfigManager.openProfile("")

            assertEquals(made, SwitchedHud.made, "a HUD of a mod that is off must not be made from its file")
            assertTrue(HudManager.getHudsOfType(SwitchedHud::class.java).isEmpty())
        } finally {
            putBack.run()
            HudManager.unregister(provider, true, true)
        }
    }

    @Test

    fun providerPutBackAfterAProfileSwitchGetsThatProfilesHud() {
        val provider = SwitchedHud()
        HudManager.register(provider)
        try {
            launch()
            switched().hidden = true
            ConfigManager.active().saveAll()
            ConfigManager.createProfile(PROFILE)
            assertFalse(switched().hidden)
            ConfigManager.openProfile("")
            assertTrue(switched().hidden)
            val putBack = takeOut(provider)

            ConfigManager.openProfile(PROFILE)
            putBack.run()
            HudManager.syncWithMods { _ -> false }

            assertEquals(1, HudManager.getHudsOfType(SwitchedHud::class.java).size)
            assertFalse(switched().hidden, "it must get this profile's settings, not the ones it went off with")
            val tree = switched().tree
            assertTrue(ConfigManager.active().trees().stream().anyMatch { t -> t === tree },
                    "the HUD that came back must be bound to the profile that is open now")
            ConfigManager.openProfile("")
            assertTrue(switched().hidden, "the profile it went off in must keep its settings")
        } finally {
            HudManager.unregister(provider, true, true)
        }
    }

    // as a config does that registers its HUD each time it is bound to a profile
    @Test
    fun providerRegisteredAgainOnceItIsPutBackStillGetsTheNewProfilesHud() {
        val provider = SwitchedHud()
        HudManager.register(provider)
        try {
            launch()
            switched().hidden = true
            ConfigManager.active().saveAll()
            ConfigManager.createProfile(PROFILE)
            ConfigManager.openProfile("")
            HudManager.beforeModsOff()
            val putBack = takeOut(provider)
            HudManager.syncWithMods { _ -> false }

            ConfigManager.openProfile(PROFILE)
            putBack.run()
            HudManager.register(provider)
            HudManager.syncWithMods { _ -> false }

            assertFalse(switched().hidden, "it must get this profile's settings, not the ones it went off with")
        } finally {
            HudManager.unregister(provider, true, true)
        }
    }

    @Test
    fun hudPutBackIsDisposedAndLoadedFromItsFile() {
        val provider = SwitchedHud()
        HudManager.register(provider)
        try {
            launch()
            switched().hidden = true
            ConfigManager.active().saveAll()

            val putBack = takeOut(provider)
            HudManager.syncWithMods { _ -> false }
            val disposed = SwitchedHud.disposed
            putBack.run()
            HudManager.syncWithMods { _ -> false }

            assertEquals(disposed + 1, SwitchedHud.disposed, "nothing else disposes what the HUD put back last drew with")
            assertEquals(1, HudManager.getHudsOfType(SwitchedHud::class.java).size)
            assertTrue(switched().hidden, "it must come back with the settings it went off with")
        } finally {
            HudManager.unregister(provider, true, true)
        }
    }

    @Test
    fun providerRegisteredAfterItsHudWasLoadedIsNoticedGoingOut() {
        val first = LateRegisteredHud()
        HudManager.register(first)
        launch()
        ConfigManager.active().saveAll()
        // as at a launch that loads the saved HUD before its mod registers the provider
        HudManager.unregister(first, true, false)
        launch()
        val provider = LateRegisteredHud()
        HudManager.register(provider)
        var putBack: Runnable? = null
        try {
            drainPendingProfileReload()
            val told: BooleanArray = booleanArrayOf(false)
            HudManager.addRegistrationListener { told[0] = true }

            HudManager.beforeModsOff()
            putBack = takeOut(provider)
            HudManager.syncWithMods { _ -> false }

            assertTrue(told[0], "a provider going out must be noticed even if no load has seen it registered")
        } finally {
            putBack?.run()
            HudManager.unregister(provider, true, true)
        }
    }

    @Test
    fun hudThatItsModUnregisteredStaysOutWhenOtherModsAreSwitched() {
        val provider = SwitchedHud()
        HudManager.register(provider)
        launch()
        ConfigManager.active().saveAll()
        HudManager.unregister(provider, true, false)
        try {
            HudManager.beforeModsOff()
            HudManager.syncWithMods { _ -> false }

            assertTrue(HudManager.getHudsOfType(SwitchedHud::class.java).isEmpty(),
                    "its file is still there, but nothing about the providers changed that would have it loaded")
        } finally {
            HudManager.unregister(provider, true, true)
        }
    }

    @Test
    fun whatAHudDrewWithIsDisposedOnceHotwireTookTheHudOut() {
        val provider = SwitchedHud()
        HudManager.register(provider)
        var putBack: Runnable? = null
        try {
            launch()
            val drawing = PolyComposeRuntime()
            switched().runtimeInstance = drawing

            HudManager.beforeModsOff()
            putBack = takeOut(provider)
            HudManager.syncWithMods { _ -> false }

            // only a disposed composition refuses content, and one that is not keeps running its effects
            assertThrows(IllegalStateException::class.java) { drawing.setContent {} }
        } finally {
            putBack?.run()
            HudManager.unregister(provider, true, true)
        }
    }

    @Test
    fun wrappedHudIsTakenOutWhileItsModIsOff() {
        launch()
        ModWrapper().register()
        val hud = HudManager.activeInstances.stream()
                .filter { h -> ModWrapper.MOD == h.configId }.findFirst().orElseThrow()
        val told: BooleanArray = booleanArrayOf(false)
        HudManager.addRegistrationListener { told[0] = true }

        HudManager.syncWithMods(ModWrapper.MOD::equals)
        assertFalse(HudManager.activeInstances.contains(hud),
                "a HUD that draws through a mod that is off must not stay active")
        assertFalse(HudManager.providers().contains(hud), "nor be offered for adding again")
        assertTrue(told[0], "what lists the HUDs, as the search does, must hear of the change")

        HudManager.syncWithMods { _ -> false }
        assertTrue(HudManager.activeInstances.contains(hud),
                "only the mod's compat could make it again, so the same HUD must come back")
        assertTrue(HudManager.providers().contains(hud))
    }

    @Test
    fun hudWhoseClassRunsUnderAnotherNameKeepsItsFile() {
        val savedName = ObjectSerializer.savedName
        val runningClass = ObjectSerializer.runningClass
        // as Hotwire does for the classes of a mod it runs as a copy
        ObjectSerializer.savedName = Function { type -> if (type === SwitchedHud::class.java) "own.SwitchedHud" else savedName.apply(type) }
        ObjectSerializer.runningClass = Function { name -> if (name == "own.SwitchedHud") SwitchedHud::class.java else runningClass.apply(name) }
        val provider = SwitchedHud()
        HudManager.register(provider)
        try {
            launch()
            switched().hidden = true
            ConfigManager.active().saveAll()
            assertEquals("own.SwitchedHud", switched().tree.getProp("hudClass")?.get())

            ConfigManager.createProfile(PROFILE)
            ConfigManager.openProfile("")

            assertEquals(1, HudManager.getHudsOfType(SwitchedHud::class.java).size,
                    "the file must be loaded into the class that runs now, without a second default HUD next to it")
            assertTrue(switched().hidden)
        } finally {
            HudManager.unregister(provider, true, true)
            ObjectSerializer.savedName = savedName
            ObjectSerializer.runningClass = runningClass
        }
    }

    object NotAHud {
        init {
            notAHudInitialized = true
        }
    }

    open class TestWrapper : OneConfigHudWrapper {
        override var id: String = "test-wrapped-hud"
        override var name: String = "Test Wrapped HUD"
        override var x: Float = 10f
        override var y: Float = 20f
        var saves: Int = 0

        override var scale: Float
            get() = 1f
            set(value) = Unit

        override var scaledWidth: Float
            get() = 20f
            set(value) = Unit

        override var scaledHeight: Float
            get() = 10f
            set(value) = Unit

        override fun save() {
            saves++
        }
    }

    class ModWrapper : TestWrapper() {

        init {
            id = "test-wrapped-mod-hud"
        }

        override val modId: String
            get() = MOD

        companion object {
            const val MOD: String = "test-wrapped-mod"
        }
    }

    class CallbackHud : TextHud("test-callback", "Test Callback HUD", Hud.Category.INFO, "", "") {

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        override fun setup() {
            addCallback("relativeX", Runnable { positionCallbacks++; })
        }

        public override fun getText(): String = "test"

        companion object {
            var positionCallbacks: Int = 0
        }
    }

    class SecretHud : TextHud("test-secret", "Test Secret HUD", Hud.Category.INFO, "", "") {

        @Text(title = "Key", secure = true) var key: String = ""

        @Text(title = "Note") var note: String = ""

        override fun addToSerialized(tree: Tree) = check(!broken) { "broken HUD" }

        override fun addCallbacks(tree: Tree) {
            callbacks++
        }

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "test"

        companion object {
            var broken: Boolean = false
            var callbacks: Int = 0
        }
    }

    class ProfileTestHud : TextHud("test-profile-isolation", "Test Profile Isolation HUD", Hud.Category.INFO, "", "") {

        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(10f, 10f)

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "test"
    }

    /**
     * Stands in for a wrapped external HUD, whose size is not known when its tree is built.
     */
    class UnsizedHud : TextHud("test-unsized", "Test Unsized HUD", Hud.Category.INFO, "", "") {

        override var staticW: Float
            get() = 0f
            set(value) = Unit

        override var staticH: Float
            get() = 0f
            set(value) = Unit

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "test"
    }

    class LateRegisteredHud : TextHud("test-late-registration", "Test Late Registration HUD", Hud.Category.INFO, "", "") {

        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(10f, 10f)

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "late"
    }

    class SwitchedHud : TextHud("test-switched", "Test Switched HUD", Hud.Category.INFO, "", "") {

        init {
            made++
        }

        override fun remove() {
            disposed++
        }

        override fun defaultPosition(): Pair<Float, Float> = Pair<Float, Float>(10f, 10f)

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "switched"

        companion object {
            var made: Int = 0

            var disposed: Int = 0
        }
    }

    class FailingSetupHud : TextHud("test-failing-setup", "Failing Setup HUD", Hud.Category.INFO, "", "") {

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        override fun setup() {
            error("setup failed")
        }

        public override fun getText(): String = "fail"
    }

    class HealthySetupHud : TextHud("test-healthy-setup", "Healthy Setup HUD", Hud.Category.INFO, "", "") {

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "healthy"
    }

    class LinkageFailingSetupHud : TextHud("test-linkage-failing-setup", "Linkage Failing Setup HUD", Hud.Category.INFO, "", "") {

        override fun showByDefault(): Boolean = true

        override fun multipleInstancesAllowed(): Boolean = false

        override fun setup() {
            throw NoClassDefFoundError("missing.optional.HudDependency")
        }

        public override fun getText(): String = "linkage-fail"
    }

    class EligibilityFailingHud : TextHud("test-eligibility-failing", "Eligibility Failing HUD", Hud.Category.INFO, "", "") {

        override fun showByDefault(): Boolean {
            throw NoClassDefFoundError("missing.optional.VisibilityDependency")
        }

        override fun multipleInstancesAllowed(): Boolean = false

        public override fun getText(): String = "eligibility-fail"
    }

    private companion object {
        private const val PROFILE = "oc_test_hud_profile"

        private var notAHudInitialized = false

        /**
         * Takes a provider and its HUDs out of the manager's collections the way Hotwire does when their mod goes off
         */
        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        @JvmStatic
        private fun takeOut(provider: Hud): Runnable {
            val f = HudManager::class.java.getDeclaredField("hudProviders")
            f.isAccessible = true
            val providers = f.get(HudManager) as MutableMap<Class<out Hud>, Hud>
            val instances = ArrayList<Hud>(HudManager.getHudsOfType(provider.javaClass))
            providers.remove(provider.javaClass)
            HudManager.activeInstances.removeAll(instances)
            return Runnable {
                HudManager.activeInstances.addAll(instances)
                providers[provider.javaClass] = provider
            }
        }

        private fun switched(): Hud = HudManager.getHudsOfType(SwitchedHud::class.java)[0]

        private fun hud(): Hud = HudManager.getHudsOfType(ProfileTestHud::class.java)[0]

        private fun instances(): Int = HudManager.getHudsOfType(ProfileTestHud::class.java).size

        private fun launch() {
            HudManager.activeInstances.clear()
            knownProviders().clear()
            set("registryTree", null)
            set("init", false)
            for (provider in ArrayList<Hud>(HudManager.providers())) {
                set(provider, "tree", null)
            }
            HudManager.initialize()
        }

        private fun deleteProfile() {
            deleteRecursively(ConfigManager.PROFILES_DIR.resolve(PROFILE))
        }

        private fun wipeHudState() {
            HudManager.activeInstances.clear()
            knownProviders().clear()
            set("registryTree", null)
            set("init", false)
            pendingProfileReload().set(null)
            val folder = ConfigManager.active().folder
            deleteRecursively(folder.resolve("huds"))
            Files.deleteIfExists(folder.resolve("hud-registry.json"))
            ConfigManager.active().delete("hud-registry.json")
            for (id in trackedHudTrees()) ConfigManager.active().delete(id)
        }

        private fun trackedHudTrees(): Collection<String> {
            val out = ArrayList<String>()
            ConfigManager.active().trees().forEach { t ->
                val id = t.id
                if (id != null && id.startsWith("huds")) out.add(id)
            }
            return out
        }

        private fun deleteRecursively(path: Path) {
            if (!Files.exists(path)) return
            Files.walk(path).use { stream ->
                for (p in Iterable<Path>(stream.sorted(Comparator.reverseOrder<Path>())::iterator)) {
                    Files.deleteIfExists(p)
                }
            }
        }

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        @JvmStatic
        private fun knownProviders(): MutableSet<String> {
            val f = HudManager::class.java.getDeclaredField("knownProviders")
            f.isAccessible = true
            return f.get(HudManager) as MutableSet<String>
        }

        // reflection only hands out Object
        @Suppress("UNCHECKED_CAST")
        @JvmStatic
        private fun pendingProfileReload(): AtomicReference<String> {
            val f = HudManager::class.java.getDeclaredField("pendingProfileReload")
            f.isAccessible = true
            return f.get(HudManager) as AtomicReference<String>
        }

        private fun set(name: String, value: Any?) {
            set(HudManager, name, value)
        }

        private fun drainPendingProfileReload() {
            val method = HudManager::class.java.getDeclaredMethod("drainProfileReload")
            method.isAccessible = true
            method.invoke(HudManager)
        }

        private fun set(owner: Any, name: String, value: Any?) {
            var cls: Class<*>? = owner.javaClass
            while (cls != null) {
                try {
                    val f = cls.getDeclaredField(name)
                    f.isAccessible = true
                    f.set(owner, value)
                    return
                } catch (_: NoSuchFieldException) {
                    cls = cls.superclass
                }
            }
            throw NoSuchFieldException(name)
        }
    }
}
