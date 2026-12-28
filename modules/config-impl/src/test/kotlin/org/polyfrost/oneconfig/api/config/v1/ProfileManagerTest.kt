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

package org.polyfrost.oneconfig.api.config.v1

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Comparator
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class ProfileManagerTest {

    @TempDir var tempDir: Path = Path.of("")

    @BeforeEach
    fun setUp() {
        ConfigManager.active()
        ConfigManager.openProfile("")
        cleanupProfiles()
    }

    @AfterEach
    fun tearDown() {
        ConfigManager.openProfile("")
        cleanupProfiles()
    }

    @Test
    fun listsRootAndLocalProfiles() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.openProfile("")

        assertTrue(ConfigManager.profiles().contains(""))
        assertTrue(ConfigManager.profiles().contains(PROFILE_A))
    }

    @Test
    fun doesNotListProfileDirectoriesThatNormalizeToAnotherName() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.openProfile("")
        Files.createDirectory(ConfigManager.PROFILES_DIR.resolve(" " + PROFILE_A))

        assertTrue(ConfigManager.profiles().contains(PROFILE_A))
        assertFalse(ConfigManager.profiles().contains(" " + PROFILE_A))
        assertThrows(IllegalArgumentException::class.java) { ConfigManager.createProfile(PROFILE_B + ".") }
    }

    @Test
    fun createsAndOpensProfile() {
        ConfigManager.createProfile(PROFILE_A)

        assertEquals(PROFILE_A, ConfigManager.activeProfile())
        assertTrue(Files.isDirectory(ConfigManager.PROFILES_DIR.resolve(PROFILE_A)))
    }

    @Test
    fun createsBlankProfile() {
        val config = ProfileTestConfig(BLANK_CONFIG)
        config.initialize(false)
        config.enabled = true
        config.save()

        ConfigManager.createProfile(PROFILE_A)

        assertFalse(config.enabled)
    }

    @Test
    fun profileSwitchFiresConfigCallbacksOnTheDispatcherThread() {
        val config = ProfileTestConfig("profile_dispatch_test.json")
        config.initialize(false)
        val callbackThreads = ArrayList<Thread>()
        config.addCallback<Any?>("enabled") { _ ->
            callbackThreads.add(Thread.currentThread())
            ConfigManager.active()
            false
        }
        config.enabled = true
        config.save()

        val mainThread = Executors.newSingleThreadExecutor()
        val main = mainThread.submit(Thread::currentThread).get()
        ConfigManager.setProfileSwitchDispatcher(mainThread::execute)
        try {
            ConfigManager.createProfile(PROFILE_A)
        } finally {
            ConfigManager.setProfileSwitchDispatcher(null)
            mainThread.shutdown()
        }

        assertFalse(config.enabled)
        assertFalse(callbackThreads.isEmpty())
        for (thread in callbackThreads) assertSame(main, thread)
    }

    @Test
    fun noListenerIsEverNotifiedWhileTheConfigManagerMonitorIsHeld() {
        val violations = ArrayList<String>()
        val listener = object : ConfigManager.ProfileChangeListener {
            private fun check(callback: String) {
                if (Thread.holdsLock(ConfigManager::class.java)) violations.add(callback)
            }

            override fun onProfileChanged(newProfile: String) {
                check("onProfileChanged")
            }

            override fun onProfileSaving(profile: String) {
                check("onProfileSaving")
            }

            override fun onProfileCreated(profile: String) {
                check("onProfileCreated")
            }

            override fun onProfileRenamed(oldProfile: String, newProfile: String) {
                check("onProfileRenamed")
            }

            override fun onProfileDeleted(profile: String) {
                check("onProfileDeleted")
            }

            override fun onProfileSpecificControlsChanged(enabled: Boolean) {
                check("onProfileSpecificControlsChanged")
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        val controls = ConfigManager.profileSpecificControls()
        try {
            ConfigManager.createProfile(PROFILE_A)
            ConfigManager.cloneProfile(PROFILE_A, PROFILE_B)
            ConfigManager.renameProfile(PROFILE_B, PROFILE_C)
            ConfigManager.setProfileSpecificControls(!controls)
            ConfigManager.openProfile("")
            ConfigManager.deleteProfile(PROFILE_C)
            ConfigManager.deleteProfile(PROFILE_A)
        } finally {
            ConfigManager.setProfileSpecificControls(controls)
            ConfigManager.removeProfileChangeListener(listener)
        }

        assertEquals(listOf<Any>(), violations, "notified while holding the ConfigManager monitor")
    }

    @Test
    fun onProfileCreatedCanSeedTheNewProfileAndTheValuesArePersisted() {
        val config = ProfileTestConfig(SEEDED_CONFIG)
        config.initialize(false)
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileCreated(profile: String) {
                assertFalse(config.enabled, "the seam must run after configs are reset to defaults")
                config.enabled = true
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            ConfigManager.createProfile(PROFILE_A)
            assertTrue(config.enabled)

            val file = ConfigManager.profileDir(PROFILE_A).resolve(SEEDED_CONFIG)
            assertTrue(Files.isRegularFile(file))
            assertTrue(String(Files.readAllBytes(file), StandardCharsets.UTF_8)
                    .replace(" ", "").contains("\"enabled\":true"),
                    "seeded values must be on disk before the profile-changed listeners run")
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun createsBlankProfileForDirectlyRegisteredTrees() {
        val direct = ConfigManager.active().register(
                Tree.tree(DIRECT_TREE_CONFIG).put(Properties.simple("enabled", "Enabled", "", false))
        ).get()
        direct.getProp("enabled")?.setAs(true)
        ConfigManager.active().save(DIRECT_TREE_CONFIG)

        ConfigManager.createProfile(PROFILE_A)

        assertEquals(false, ConfigManager.active().get(DIRECT_TREE_CONFIG)?.getProp("enabled")?.getAs<Any>())
    }

    @Test
    fun creatingBlankProfileDoesNotResetGlobalUiTrees() {
        var global = Tree.tree(GLOBAL_UI_TREE_CONFIG)
                .put(Properties.simple("enabled", "Enabled", "", false))
        global.addMetadata(Backend.UI_ONLY_METADATA, true)
        global = ConfigManager.active().register(global).get()
        global.getProp("enabled")?.setAs(true)

        ConfigManager.createProfile(PROFILE_A)

        assertEquals(true, ConfigManager.active().get(GLOBAL_UI_TREE_CONFIG)?.getProp("enabled")?.getAs<Any>())
    }

    @Test
    fun clonesProfileContents() {
        val config = ProfileTestConfig(CLONE_CONFIG)
        config.initialize(false)
        config.enabled = true
        config.save()

        ConfigManager.cloneProfile("", PROFILE_A)

        assertEquals(PROFILE_A, ConfigManager.activeProfile())
        assertTrue(config.enabled)
    }

    @Test
    fun cloneDoesNotMergeWithOrDeleteADirectoryCreatedWhileSaving() {
        val target = ConfigManager.profileDir(PROFILE_A)
        val marker = target.resolve("belongs-to-someone-else.txt")
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileSaving(profile: String) {
                try {
                    Files.createDirectories(target)
                    Files.writeString(marker, "keep")
                } catch (e: IOException) {
                    throw IllegalStateException(e)
                }
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            assertThrows(IllegalArgumentException::class.java) { ConfigManager.cloneProfile("", PROFILE_A) }
            assertEquals("keep", Files.readString(marker))
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun deletingTheActiveProfileUnloadsItBeforeAnythingIsRebound() {
        ConfigManager.createProfile(PROFILE_A)
        val events = ArrayList<String>()
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
                events.add("changed:" + newProfile)
            }

            override fun onProfileSaving(profile: String) {
                events.add("saving:" + profile)
            }

            override fun onProfileUnloading(profile: String) {
                events.add("unloading:" + profile + ":" + ConfigManager.activeProfile())
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            ConfigManager.deleteProfile(PROFILE_A)

            // the profile is not saved on its way out, so this is the only notice a listener gets ahead of the switch
            assertEquals(listOf("unloading:" + PROFILE_A + ":" + PROFILE_A, "changed:"), events)
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun profileListenersCannotStartANestedLifecycleOperation() {
        val nestedFailure = AtomicReference<Throwable>()
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileCreated(profile: String) {
                try {
                    ConfigManager.deleteProfile(profile)
                } catch (failure: Throwable) {
                    nestedFailure.set(failure)
                }
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            ConfigManager.createProfile(PROFILE_A)

            assertInstanceOf(IllegalStateException::class.java, nestedFailure.get())
            assertEquals(PROFILE_A, ConfigManager.activeProfile())
            assertTrue(Files.isDirectory(ConfigManager.profileDir(PROFILE_A)))
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun persistsFavorites() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.setFavoriteProfile(PROFILE_A, true)

        assertTrue(ConfigManager.isFavoriteProfile(PROFILE_A))
        assertTrue(ConfigManager.favoriteProfiles().contains(PROFILE_A))

        ConfigManager.setFavoriteProfile(PROFILE_A, false)
        assertFalse(ConfigManager.isFavoriteProfile(PROFILE_A))
    }

    @Test
    fun persistsDefaultProfileFavorite() {
        ConfigManager.setFavoriteProfile("", true)

        assertTrue(ConfigManager.isFavoriteProfile(""))
        assertTrue(ConfigManager.favoriteProfiles().contains(""))

        ConfigManager.setFavoriteProfile("", false)
        assertFalse(ConfigManager.isFavoriteProfile(""))
        assertFalse(ConfigManager.favoriteProfiles().contains(""))
    }

    @Test
    fun persistsProfileSpecificControlsPreference() {
        val notified = AtomicReference<Boolean>()
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileSpecificControlsChanged(enabled: Boolean) {
                notified.set(enabled)
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            ConfigManager.setProfileSpecificControls(false)
            assertFalse(ConfigManager.profileSpecificControls())
            assertEquals(false, notified.get())

            ConfigManager.setProfileSpecificControls(true)
            assertTrue(ConfigManager.profileSpecificControls())
            assertEquals(true, notified.get())
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun failedProfileSpecificControlsTransitionRollsBackThePreferenceAndListeners() {
        val observed = ArrayList<Boolean>()
        val observer = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileSpecificControlsChanged(enabled: Boolean) {
                observed.add(enabled)
            }
        }
        val failing = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileSpecificControlsChanged(enabled: Boolean) {
                check(enabled) { "transition failed" }
            }
        }
        ConfigManager.addProfileChangeListener(observer)
        ConfigManager.addProfileChangeListener(failing)
        try {
            assertThrows(IllegalStateException::class.java) { ConfigManager.setProfileSpecificControls(false) }

            assertTrue(ConfigManager.profileSpecificControls())
            assertEquals(listOf(false, true), observed)
        } finally {
            ConfigManager.removeProfileChangeListener(failing)
            ConfigManager.removeProfileChangeListener(observer)
        }
    }

    @Test
    fun exportsProfileAsZip() {
        ConfigManager.createProfile(PROFILE_A)
        Files.writeString(ConfigManager.profileDir(PROFILE_A).resolve("disabled-mods"), "some-mod")

        assertEquals("some-mod", exported(PROFILE_A, "disabled-mods"))

        // importing the profile would reset the HUDs without it
        val state = ConfigManager.profileDir(PROFILE_A).resolve("huds/vanillahud-state/vanillahud-migration")
        Files.createDirectories(state.parent)
        Files.writeString(state, "19")
        assertEquals("19", exported(PROFILE_A, "huds/vanillahud-state/vanillahud-migration"))
    }

    @Test
    fun leavesSecureValuesOutOfExports() {
        ConfigManager.createProfile(PROFILE_A)
        val key = Properties.simple("key", "Key", "", "secret-api-key")
        key.addMetadata("secure", true)
        val nestedKey = Properties.simple("token", "Token", "", "nested-secret")
        nestedKey.addMetadata("secure", true)
        val nested = Tree.tree("auth").put(nestedKey, Properties.simple("host", "Host", "", "example.com"))
        val accounts = AtomicReference<List<Array<String>>>(ArrayList<Array<String>>(listOf(arrayOf("work", "list-secret"))))
        val list = TreeList.property("accounts", "Accounts", null,
                accounts::get, accounts::set,
                { arrayOf("", "") }, { entry, _ ->
            val entrySecret = Properties.functional({ entry[1] }, { v -> entry[1] = v }, "secret", null, null, String::class.java)
            entrySecret.addMetadata("secure", true)
            Tree.tree("account").put(
                    Properties.functional({ entry[0] }, { v -> entry[0] = v }, "label", null, null, String::class.java),
                    entrySecret
            )
        })
        val tree = Tree.tree(SECURE_CONFIG).put(key, Properties.simple("name", "Name", "", "shared-name"), nested, list)
        try {
            ConfigManager.active().register(tree)
            ConfigManager.active().save(SECURE_CONFIG)
            val archive = tempDir.resolve("secure-profile.zip")

            ConfigManager.exportProfile(PROFILE_A, archive)

            val saved = Files.readString(ConfigManager.profileDir(PROFILE_A).resolve(SECURE_CONFIG))
            assertTrue(saved.contains("secret-api-key"))
            assertTrue(saved.contains("nested-secret"))
            assertTrue(saved.contains("list-secret"))
            ZipFile(archive.toFile()).use { zip ->
                val entry = zip.getEntry(SECURE_CONFIG)
                assertNotNull(entry)
                val exported = String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8)
                assertTrue(exported.contains("shared-name"))
                assertTrue(exported.contains("example.com"))
                assertTrue(exported.contains("work"))
                assertFalse(exported.contains("secret-api-key"))
                assertFalse(exported.contains("nested-secret"))
                assertFalse(exported.contains("list-secret"))
            }
        } finally {
            ConfigManager.active().unregister(SECURE_CONFIG)
        }
    }

    @Test
    fun leavesConfigsOfMissingModsOutOfExports() {
        ConfigManager.createProfile(PROFILE_A)
        val file = ConfigManager.profileDir(PROFILE_A).resolve(MISSING_MOD_CONFIG)
        Files.writeString(file, """{ "enabled": true, "proxyPassword": "hunter2" }""")

        assertNull(exported(PROFILE_A, MISSING_MOD_CONFIG))
        ConfigManager.openProfile("")
        assertNull(exported(PROFILE_A, MISSING_MOD_CONFIG))

        // reading a file without declaring any options says nothing about them either
        ConfigManager.openProfile(PROFILE_A)
        assertNotNull(ConfigManager.active().get(MISSING_MOD_CONFIG))
        assertNull(exported(PROFILE_A, MISSING_MOD_CONFIG))
        ConfigManager.active().unregister(MISSING_MOD_CONFIG)
        assertTrue(Files.readString(file).contains("hunter2"))
    }

    @Test
    fun exportsConfigsRegisteredLate() {
        ConfigManager.createProfile(PROFILE_A)
        Files.writeString(ConfigManager.profileDir(PROFILE_A).resolve(MISSING_MOD_CONFIG), """{"enabled":true}""")
        ConfigManager.openProfile("")
        assertNull(exported(PROFILE_A, MISSING_MOD_CONFIG))

        ConfigManager.active().register(Tree.tree(MISSING_MOD_CONFIG).put(Properties.simple("enabled", "Enabled", "", false)))
        try {
            assertEquals(true, requireNotNull(exported(PROFILE_A, MISSING_MOD_CONFIG)).contains("\"enabled\""))
        } finally {
            ConfigManager.active().delete(MISSING_MOD_CONFIG)
        }
    }

    @Test
    fun leavesValuesNoOptionDeclaresOutOfExports() {
        ConfigManager.createProfile(PROFILE_A)
        Files.writeString(ConfigManager.profileDir(PROFILE_A).resolve(SECURE_CONFIG),
                """{ "name": "shared-name", "oldKey": "dropped-secret", "auth": { "host": "example.com", "oldToken": "nested-dropped" }, "gone": { "key-secret": { "key": "gone-secret" } } }""")
        val tree = Tree.tree(SECURE_CONFIG).put(
                Properties.simple("name", "Name", "", ""),
                Tree.tree("auth").put(Properties.simple("host", "Host", "", "")))
        try {
            ConfigManager.active().register(tree)
            for (active in listOf(true, false)) {
                val out = requireNotNull(exported(PROFILE_A, SECURE_CONFIG))
                assertTrue(out.contains("shared-name"))
                assertTrue(out.contains("example.com"))
                for (secret in listOf("dropped-secret", "nested-dropped", "gone-secret", "key-secret")) assertFalse(out.contains(secret), out)
                if (active) ConfigManager.openProfile("")
            }
        } finally {
            ConfigManager.active().delete(SECURE_CONFIG)
        }
    }

    @Test
    fun leavesUndeclaredFieldsOfListEntriesOutOfExports() {
        ConfigManager.createProfile(PROFILE_A)
        Files.writeString(ConfigManager.profileDir(PROFILE_A).resolve(SECURE_CONFIG),
                """{ "accounts": [ { "label": "work", "password": "hunter2", "proxy": { "password": "hunter2" }, "old": { "hunter2": {} } } ], "proxy": { "password": "hunter2" }, "login": "hunter2", "link": "hunter2" }""")
        ConfigManager.openProfile("")
        var entries = listOf(arrayOf(""))
        val list = TreeList.property("accounts", "Accounts", null, { entries }, { entries = it }, { arrayOf("") }, { entry, _ ->
            Tree.tree("account").put(Properties.functional({ entry[0] }, { entry[0] = it }, "label", null, null, String::class.java),
                    Properties.simple("proxy", "Proxy", "", ""))
        })
        try {
            ConfigManager.active().register(Tree.tree(SECURE_CONFIG).put(list, Properties.simple("proxy", "Proxy", "", ""), Properties.dummy("login", "Login", ""), Properties.simple<Runnable>("link", "Link", "", Runnable {}, Runnable::class.java)))
            val out = requireNotNull(exported(PROFILE_A, SECURE_CONFIG))
            assertTrue(out.contains("work"), out)
            assertFalse(out.contains("hunter2"), out)
        } finally {
            ConfigManager.active().delete(SECURE_CONFIG)
        }
    }

    @Test
    fun leavesCommentsOutOfExports() {
        ConfigManager.createProfile(PROFILE_A)
        Files.writeString(ConfigManager.profileDir(PROFILE_A).resolve(YAML_CONFIG), "enabled: true\n# password: hunter2\n")
        ConfigManager.openProfile("")
        try {
            ConfigManager.active().register(Tree.tree(YAML_CONFIG).put(Properties.simple("enabled", "Enabled", "", false)))
            val out = requireNotNull(exported(PROFILE_A, YAML_CONFIG))
            assertTrue(out.contains("enabled: true"), out)
            assertFalse(out.contains("hunter2"), out)
        } finally {
            ConfigManager.active().delete(YAML_CONFIG)
        }
    }

    @Test
    fun exportsOldCompatKeysWithoutMigratingThem() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.openProfile("")
        val file = ConfigManager.profileDir(PROFILE_A).resolve(CompatSnapshotStore.FILE_NAME)
        val saved = """{ "$COMPAT_CONFIG": { "0|Name": "shared-name", "1|Key": "snapshot-secret", "2|Gone": "gone-secret", "3|Shortcut": "removed-secret", "4|Shortcut": "f", "path:old": "old-secret", "path:label": "label-secret" } }"""
        Files.writeString(file, saved)
        CompatSnapshots.INSTANCE.onProfileDeleted(PROFILE_A)
        val key = Properties.simple("key", "Key", "", "")
        key.addMetadata("secure", true)
        val old = Properties.simple("old", null, null, "").also { it.isStoredOnly = true }
        CompatSnapshots.register(Tree.tree(COMPAT_CONFIG).put(key, Properties.simple("name", "Name", "", ""), Properties.simple("shortcut", "Shortcut", "", ""), old, Properties.dummy("label", "Label", "")))
        try {
            val out = requireNotNull(exported(PROFILE_A, CompatSnapshotStore.FILE_NAME))
            assertTrue(out.contains("shared-name"), out)
            for (secret in listOf("snapshot-secret", "gone-secret", "old-secret", "removed-secret", "label-secret")) assertFalse(out.contains(secret), out)
            // nor keep the old contents to write them back later
            Files.writeString(file, saved.replace("shared-name", "edited"))
            assertTrue(requireNotNull(exported(PROFILE_A, CompatSnapshotStore.FILE_NAME)).contains("edited"))
            CompatSnapshots.INSTANCE.onProfileSaving(PROFILE_A)
            assertTrue(Files.readString(file).contains(""""0|Name": "edited""""))
        } finally {
            CompatSnapshots.untrack(COMPAT_CONFIG)
            ConfigManager.active().unregister(COMPAT_CONFIG)
        }
    }

    @Test
    fun leavesUnknownCompatValuesOutOfExports() {
        ConfigManager.createProfile(PROFILE_A)
        val key = Properties.simple("key", "Key", "", "snapshot-secret")
        key.addMetadata("secure", true)
        CompatSnapshots.register(Tree.tree(COMPAT_CONFIG).put(key, Properties.simple("name", "Name", "", "shared-name")))
        CompatSnapshots.register(Tree.tree(MISSING_MOD_CONFIG).put(Properties.simple("password", "Password", "", "hunter2")))
        CompatSnapshots.untrack(MISSING_MOD_CONFIG)
        try {
            val out = requireNotNull(exported(PROFILE_A, CompatSnapshotStore.FILE_NAME))
            assertTrue(out.contains("shared-name"))
            assertFalse(out.contains("snapshot-secret"), out)
            assertFalse(out.contains("hunter2"), out)
            assertTrue(Files.readString(ConfigManager.profileDir(PROFILE_A).resolve(CompatSnapshotStore.FILE_NAME)).contains("snapshot-secret"))
        } finally {
            CompatSnapshots.untrack(COMPAT_CONFIG)
            ConfigManager.active().unregister(COMPAT_CONFIG)
            ConfigManager.active().unregister(MISSING_MOD_CONFIG)
        }
    }

    private fun exported(profile: String, name: String): String? {
        val archive = tempDir.resolve("exported.zip")
        ConfigManager.exportProfile(profile, archive)
        return ZipFile(archive.toFile()).use { zip ->
            zip.getEntry(name)?.let { String(zip.getInputStream(it).readAllBytes(), StandardCharsets.UTF_8) }
        }
    }

    @Test
    fun importsAZipDroppedIntoTheProfilesDirectory() {
        val archive = ConfigManager.PROFILES_DIR.resolve(PROFILE_A + ".zip")
        Files.createDirectories(ConfigManager.PROFILES_DIR)
        ZipOutputStream(Files.newOutputStream(archive)).use { zip ->
            zip.putNextEntry(ZipEntry(PROFILE_A + "/marker.txt"))
            zip.write("profile data".toByteArray(StandardCharsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("__MACOSX/._" + PROFILE_A))
            zip.closeEntry()
        }

        assertTrue(ConfigManager.profiles().contains(PROFILE_A))
        assertEquals("profile data", Files.readString(ConfigManager.profileDir(PROFILE_A).resolve("marker.txt")))
        assertFalse(Files.exists(archive))
    }

    @Test
    fun doesNotImportAZipOverAnExistingProfile() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.openProfile("")
        val archive = ConfigManager.PROFILES_DIR.resolve(PROFILE_A + ".zip")
        ZipOutputStream(Files.newOutputStream(archive)).use { zip ->
            zip.putNextEntry(ZipEntry("marker.txt"))
            zip.closeEntry()
        }

        assertTrue(ConfigManager.profiles().contains(PROFILE_A))
        assertFalse(Files.exists(ConfigManager.profileDir(PROFILE_A).resolve("marker.txt")))
        assertTrue(Files.exists(archive))
        Files.delete(archive)
    }

    @Test
    fun failedExportDoesNotDeleteTheExistingDestination() {
        ConfigManager.createProfile(PROFILE_A)
        val destination = Files.createDirectory(tempDir.resolve("existing-destination"))
        val marker = Files.writeString(destination.resolve("keep.txt"), "keep")

        assertThrows(IllegalStateException::class.java) { ConfigManager.exportProfile(PROFILE_A, destination) }

        assertEquals("keep", Files.readString(marker))
    }

    @Test
    fun rejectsExportThroughASymlinkBackIntoTheProfile() {
        val linkedParent = tempDir.resolve("profile-link")
        try {
            Files.createSymbolicLink(linkedParent, ConfigManager.profileDir("").toAbsolutePath())
        }  catch (_: UnsupportedOperationException) {
            return
        } catch (_: IOException) {
            return
        }

        assertThrows(IllegalArgumentException::class.java) { ConfigManager.exportProfile("", linkedParent.resolve("recursive.zip")) }
        assertFalse(Files.exists(ConfigManager.profileDir("").resolve("recursive.zip")))
    }

    @Test
    fun rejectsExportIntoTheProfilesDirectory() {
        ConfigManager.createProfile(PROFILE_A)
        val archive = ConfigManager.PROFILES_DIR.resolve(PROFILE_A + ".zip")

        assertThrows(IllegalArgumentException::class.java) { ConfigManager.exportProfile(PROFILE_A, archive) }
        assertFalse(Files.exists(archive))
    }

    @Test
    fun clonesAndExportsRootOwnedSubdirectoriesWhileAnotherProfileIsActive() {
        val rootOnly = Tree.tree(ROOT_NESTED_CONFIG).put(
                Properties.simple("enabled", "Enabled", "", true)
        )
        rootOnly.addMetadata(ConfigManager.PROFILE_LOCAL_METADATA, true)
        ConfigManager.active().register(rootOnly)
        ConfigManager.active().save(ROOT_NESTED_CONFIG)
        val orphanHud = ConfigManager.profileDir("").resolve(ROOT_ORPHAN_HUD)
        Files.createDirectories(orphanHud.parent)
        Files.writeString(orphanHud, "orphan HUD data")
        ConfigManager.createProfile(PROFILE_A)

        val archive = tempDir.resolve("root-profile.zip")
        ConfigManager.exportProfile("", archive)
        ConfigManager.cloneProfile("", PROFILE_B)

        assertTrue(Files.isRegularFile(ConfigManager.profileDir(PROFILE_B).resolve(ROOT_NESTED_CONFIG)))
        assertEquals("orphan HUD data",
                Files.readString(ConfigManager.profileDir(PROFILE_B).resolve(ROOT_ORPHAN_HUD)))
        ZipFile(archive.toFile()).use { zip ->
            // neither is registered on the active profile
            assertNull(zip.getEntry(ROOT_NESTED_CONFIG))
            assertNull(zip.getEntry(ROOT_ORPHAN_HUD))
        }
    }

    @Test
    fun remembersRootOwnedSubdirectoriesAfterTheirModIsNoLongerLoaded() {
        val ownedSubdirs = requireNotNull(ConfigManager.internal().get("profiles.json")?.getProp("ownedProfileSubdirs"))
        val previousOwnedSubdirs = ownedSubdirs.get()
        val rootOnly = Tree.tree(ROOT_PERSISTED_NESTED_CONFIG).put(
                Properties.simple("enabled", "Enabled", "", true)
        )
        rootOnly.addMetadata(ConfigManager.PROFILE_LOCAL_METADATA, true)
        try {
            ConfigManager.active().register(rootOnly)
            ConfigManager.active().save(ROOT_PERSISTED_NESTED_CONFIG)
            ConfigManager.active().unregister(ROOT_PERSISTED_NESTED_CONFIG)

            ConfigManager.createProfile(PROFILE_A)
            ConfigManager.cloneProfile("", PROFILE_B)

            assertTrue(Files.isRegularFile(
                    ConfigManager.profileDir(PROFILE_B).resolve(ROOT_PERSISTED_NESTED_CONFIG)))
        } finally {
            ownedSubdirs.setAs(previousOwnedSubdirs)
            ConfigManager.internal().save("profiles.json")
        }
    }

    @Test
    fun clonesAndExportsOnlyOneConfigFilesFromTheDefaultProfile() {
        val ownedSubdirs = requireNotNull(ConfigManager.internal().get("profiles.json")?.getProp("ownedProfileSubdirs"))
        val previousOwnedSubdirs = ownedSubdirs.get()
        val root = ConfigManager.profileDir("")
        try {
            Files.writeString(root.resolve(ROOT_FOREIGN_FILE), "token=secret")
            val uiOnly = Tree.tree(ROOT_FOREIGN_FILE).put(Properties.simple("enabled", "Enabled", "", false))
            uiOnly.addMetadata(Backend.UI_ONLY_METADATA, true)
            ConfigManager.active().register(uiOnly)
            ConfigManager.active().unregister(ROOT_FOREIGN_FILE)
            ConfigManager.active().register(
                    Tree.tree(ROOT_PERSISTED_CONFIG).put(Properties.simple("enabled", "Enabled", "", true)))
            ConfigManager.active().unregister(ROOT_PERSISTED_CONFIG)
            CompatSnapshotStore(ROOT_STORE_FILE)
            Files.writeString(root.resolve(ROOT_STORE_FILE), "{}")

            val archive = tempDir.resolve("default-profile.zip")
            ConfigManager.exportProfile("", archive)
            ConfigManager.cloneProfile("", PROFILE_A)

            val clone = ConfigManager.profileDir(PROFILE_A)
            assertFalse(Files.exists(clone.resolve(ROOT_FOREIGN_FILE)))
            assertTrue(Files.isRegularFile(clone.resolve(ROOT_PERSISTED_CONFIG)))
            assertTrue(Files.isRegularFile(clone.resolve(ROOT_STORE_FILE)))
            ZipFile(archive.toFile()).use { zip ->
                assertNull(zip.getEntry(ROOT_FOREIGN_FILE))
                assertNull(zip.getEntry(ROOT_PERSISTED_CONFIG))
                assertNotNull(zip.getEntry(ROOT_STORE_FILE))
            }
        } finally {
            ownedSubdirs.setAs(previousOwnedSubdirs)
            ConfigManager.internal().save("profiles.json")
        }
    }

    @Test
    fun persistsProfileIcons() {
        ConfigManager.createProfile(PROFILE_A)

        ConfigManager.setProfileIcon(PROFILE_A, "star")

        assertEquals("star", ConfigManager.profileIcon(PROFILE_A))
        assertEquals("star", ConfigManager.profileIcons()[PROFILE_A])

        ConfigManager.setProfileIcon(PROFILE_A, "profiles")
        assertEquals("profiles", ConfigManager.profileIcon(PROFILE_A))
        assertFalse(ConfigManager.profileIcons().containsKey(PROFILE_A))
    }

    @Test
    fun renamesActiveProfileAndKeepsItActive() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.setProfileIcon(PROFILE_A, "star")
        ConfigManager.setFavoriteProfile(PROFILE_A, true)

        ConfigManager.renameProfile(PROFILE_A, PROFILE_B)

        assertEquals(PROFILE_B, ConfigManager.activeProfile())
        assertFalse(ConfigManager.profiles().contains(PROFILE_A))
        assertTrue(ConfigManager.profiles().contains(PROFILE_B))
        assertEquals("star", ConfigManager.profileIcon(PROFILE_B))
        assertFalse(ConfigManager.profileIcons().containsKey(PROFILE_A))
        assertTrue(ConfigManager.isFavoriteProfile(PROFILE_B))
        assertFalse(ConfigManager.favoriteProfiles().contains(PROFILE_A))
    }

    @Test
    fun renamesProfileToADifferentCaseOfItsName() {
        ConfigManager.createProfile(PROFILE_A)

        ConfigManager.renameProfile(PROFILE_A, PROFILE_A_UPPER)

        assertEquals(PROFILE_A_UPPER, ConfigManager.activeProfile())
        assertTrue(ConfigManager.profiles().contains(PROFILE_A_UPPER))
        assertFalse(ConfigManager.profiles().contains(PROFILE_A))
    }

    @Test
    fun reusingARenamedProfileNameDoesNotInheritItsFavoriteOrIcon() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.setProfileIcon(PROFILE_A, "star")
        ConfigManager.setFavoriteProfile(PROFILE_A, true)
        ConfigManager.renameProfile(PROFILE_A, PROFILE_B)

        ConfigManager.createProfile(PROFILE_A)

        assertFalse(ConfigManager.isFavoriteProfile(PROFILE_A))
        assertEquals("profiles", ConfigManager.profileIcon(PROFILE_A))
    }

    @Test
    fun delayedSnapshotWritesDoNotResurrectRenamedOrDeletedProfiles() {
        val delayedStore = CompatSnapshotStore("delayed-profile-state.json")
        ConfigManager.createProfile(PROFILE_A)
        delayedStore.putValue(PROFILE_A, "test", "value", "latest")
        delayedStore.flush(PROFILE_A)

        ConfigManager.renameProfile(PROFILE_A, PROFILE_B)
        delayedStore.flush(PROFILE_A)
        ConfigManager.cloneProfile(PROFILE_B, PROFILE_C)

        assertEquals(3, ConfigManager.profiles().size)
        assertFalse(Files.exists(ConfigManager.profileDir(PROFILE_A)))
        assertTrue(Files.isDirectory(ConfigManager.profileDir(PROFILE_B)))
        assertTrue(Files.isDirectory(ConfigManager.profileDir(PROFILE_C)))

        ConfigManager.deleteProfile(PROFILE_C)
        delayedStore.putValue(PROFILE_C, "test", "value", "too late")
        delayedStore.flush(PROFILE_C)

        assertFalse(Files.exists(ConfigManager.profileDir(PROFILE_A)))
        assertFalse(Files.exists(ConfigManager.profileDir(PROFILE_C)))
        assertEquals(listOf("", PROFILE_B), ConfigManager.profiles())
        delayedStore.deleteProfile(PROFILE_A)
        delayedStore.deleteProfile(PROFILE_C)
    }

    @Test
    fun movesSnapshotCacheWithRenamedProfileWithoutLosingNewIdentityUpdates() {
        val store = CompatSnapshotStore("renamed-profile-state.json")
        ConfigManager.createProfile(PROFILE_A)
        store.putValue(PROFILE_A, "test", "value", "latest")
        store.flush(PROFILE_A)

        ConfigManager.renameProfile(PROFILE_A, PROFILE_B)
        store.putValue(PROFILE_B, "test", "value", "new identity update")
        store.renameProfile(PROFILE_A, PROFILE_B)

        assertEquals("new identity update", store.getValue(PROFILE_B, "test", "value"))
        assertFalse(Files.exists(ConfigManager.profileDir(PROFILE_A)))
        assertTrue(Files.isRegularFile(ConfigManager.profileDir(PROFILE_B).resolve("renamed-profile-state.json")))
    }

    @Test
    fun reportsInactiveRenameWithoutChangingActiveProfile() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.openProfile("")
        val changed = AtomicReference<String>()
        val renamed = AtomicReference<String>()
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
                changed.set(newProfile)
            }

            override fun onProfileRenamed(oldProfile: String, newProfile: String) {
                renamed.set(oldProfile + "->" + newProfile)
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            ConfigManager.renameProfile(PROFILE_A, PROFILE_B)

            assertEquals("", ConfigManager.activeProfile())
            assertEquals(PROFILE_A + "->" + PROFILE_B, renamed.get())
            assertNull(changed.get())
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun savesListenerStateBeforeCloneAndExport() {
        ConfigManager.createProfile(PROFILE_A)
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileSaving(profile: String) {
                try {
                    Files.writeString(ConfigManager.profileDir(profile).resolve("listener-state.txt"), "fresh:" + profile)
                } catch (e: IOException) {
                    throw IllegalStateException(e)
                }
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            ConfigManager.cloneProfile(PROFILE_A, PROFILE_B)
            assertEquals("fresh:" + PROFILE_A,
                    Files.readString(ConfigManager.profileDir(PROFILE_B).resolve("listener-state.txt")))

            Files.delete(ConfigManager.profileDir(PROFILE_B).resolve("listener-state.txt"))
            ConfigManager.exportProfile(PROFILE_B, tempDir.resolve("listener-state.zip"))
            assertEquals("fresh:" + PROFILE_B,
                    Files.readString(ConfigManager.profileDir(PROFILE_B).resolve("listener-state.txt")))
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun failedListenerSavePreventsProfileSwitch() {
        ConfigManager.createProfile(PROFILE_A)
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileSaving(profile: String) {
                check(PROFILE_A != profile) { "save failed" }
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            assertThrows(IllegalStateException::class.java) { ConfigManager.openProfile("") }
            assertEquals(PROFILE_A, ConfigManager.activeProfile())
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun cloningAnInactiveProfileSavesTheCurrentProfileBeforeSwitching() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.createProfile(PROFILE_B)
        val saved = ArrayList<String>()
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileSaving(profile: String) {
                saved.add(profile)
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            ConfigManager.cloneProfile(PROFILE_A, PROFILE_C)

            assertEquals(listOf(PROFILE_A, PROFILE_B), saved)
            assertEquals(PROFILE_C, ConfigManager.activeProfile())
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun failedCurrentSaveDoesNotLeaveAPartialInactiveClone() {
        ConfigManager.createProfile(PROFILE_A)
        ConfigManager.createProfile(PROFILE_B)
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
            }

            override fun onProfileSaving(profile: String) {
                check(PROFILE_B != profile) { "current save failed" }
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            assertThrows(IllegalStateException::class.java) { ConfigManager.cloneProfile(PROFILE_A, PROFILE_C) }
            assertEquals(PROFILE_B, ConfigManager.activeProfile())
            assertFalse(Files.exists(ConfigManager.profileDir(PROFILE_C)))
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun deleteActiveProfileFallsBackToRoot() {
        ConfigManager.createProfile(PROFILE_A)

        ConfigManager.deleteProfile(PROFILE_A)

        assertEquals("", ConfigManager.activeProfile())
        assertFalse(ConfigManager.profiles().contains(PROFILE_A))
        assertFalse(ConfigManager.profileIcons().containsKey(PROFILE_A))
    }

    @Test
    fun deletesSnapshotStateBeforeReportingTheFallbackProfile() {
        ConfigManager.createProfile(PROFILE_A)
        val events = ArrayList<String>()
        val listener = object : ConfigManager.ProfileChangeListener {
            override fun onProfileChanged(newProfile: String) {
                events.add("changed:" + newProfile)
            }

            override fun onProfileDeleted(profile: String) {
                events.add("deleted:" + profile)
            }
        }
        ConfigManager.addProfileChangeListener(listener)
        try {
            ConfigManager.deleteProfile(PROFILE_A)

            assertEquals(listOf("deleted:" + PROFILE_A, "changed:"), events)
        } finally {
            ConfigManager.removeProfileChangeListener(listener)
        }
    }

    @Test
    fun rejectsInvalidProfileNames() {
        for (name in arrayOf("", "   ", "../bad", "bad/name", "\$", "cash\$money")) {
            assertThrows(IllegalArgumentException::class.java) { ConfigManager.createProfile(name) }
            assertThrows(IllegalArgumentException::class.java) { ConfigManager.cloneProfile("", name) }
        }
        assertTrue(ConfigManager.profiles().stream().noneMatch { profile -> profile.contains("\$") })

        ConfigManager.createProfile(PROFILE_A)
        assertThrows(IllegalArgumentException::class.java) { ConfigManager.renameProfile(PROFILE_A, "cash\$money") }
        assertThrows(IllegalArgumentException::class.java) { ConfigManager.renameProfile(PROFILE_A, "  ") }
        assertTrue(Files.isDirectory(ConfigManager.PROFILES_DIR.resolve(PROFILE_A)))
    }

    @Test
    fun switchingProfilesRebindsInitializedConfigs() {
        val config = ProfileTestConfig()
        config.initialize(false)
        config.enabled = true
        config.save()

        ConfigManager.createProfile(PROFILE_C)
        config.enabled = false
        config.save()

        ConfigManager.openProfile("")
        assertTrue(config.enabled)

        ConfigManager.openProfile(PROFILE_C)
        assertFalse(config.enabled)
    }

    private class ProfileTestConfig : Config {
        @Switch(title = "Enabled") var enabled: Boolean = false

        constructor() : this("profile_test.json")

        constructor(id: String) : super(id, "Profile Test", Category.OTHER)
    }

    private companion object {
        private const val PROFILE_A = "oc_test_profile_a"
        private const val PROFILE_B = "oc_test_profile_b"
        private const val PROFILE_C = "oc_test_profile_c"
        private val PROFILE_A_UPPER = PROFILE_A.uppercase(Locale.ROOT)
        private const val BLANK_CONFIG = "profile_blank_test.json"
        private const val CLONE_CONFIG = "profile_clone_test.json"
        private const val ROOT_NESTED_CONFIG = "oc_profile_root/nested.json"
        private const val ROOT_PERSISTED_NESTED_CONFIG = "oc_profile_persisted/nested.json"
        private const val ROOT_ORPHAN_HUD = "huds/oc_profile_orphan_hud.json"
        private const val ROOT_FOREIGN_FILE = "oc_profile_foreign.json"
        private const val ROOT_PERSISTED_CONFIG = "oc_profile_persisted.json"
        private const val ROOT_STORE_FILE = "oc_profile_store.json"
        private const val DIRECT_TREE_CONFIG = "profile_direct_tree_test.json"
        private const val GLOBAL_UI_TREE_CONFIG = "profile_global_ui_tree_test.json"
        private const val SEEDED_CONFIG = "profile_seeded_test.json"
        private const val SECURE_CONFIG = "profile_secure_test.json"
        private const val MISSING_MOD_CONFIG = "profile_missing_mod_test.json"
        private const val YAML_CONFIG = "profile_comment_test.yml"
        private const val COMPAT_CONFIG = "profile_compat_test.json"

        private fun cleanupProfiles() {
            ConfigManager.setProfileSpecificControls(true)
            ConfigManager.setFavoriteProfile("", false)
            ConfigManager.setFavoriteProfile(PROFILE_A, false)
            ConfigManager.setFavoriteProfile(PROFILE_B, false)
            ConfigManager.setFavoriteProfile(PROFILE_C, false)
            if (ConfigManager.profiles().contains(PROFILE_A)) ConfigManager.setProfileIcon(PROFILE_A, null)
            if (ConfigManager.profiles().contains(PROFILE_B)) ConfigManager.setProfileIcon(PROFILE_B, null)
            if (ConfigManager.profiles().contains(PROFILE_C)) ConfigManager.setProfileIcon(PROFILE_C, null)
            Files.deleteIfExists(ConfigManager.PROFILES_DIR.resolve(PROFILE_A + ".zip"))
            deleteProfileDirectory(PROFILE_A)
            deleteProfileDirectory(PROFILE_B)
            deleteProfileDirectory(PROFILE_C)
            deleteProfileDirectory(PROFILE_A_UPPER)
            deleteProfileDirectory(" " + PROFILE_A)
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(BLANK_CONFIG))
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(CLONE_CONFIG))
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(ROOT_ORPHAN_HUD))
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(ROOT_FOREIGN_FILE))
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(ROOT_PERSISTED_CONFIG))
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(ROOT_STORE_FILE))
            ConfigManager.active().delete(DIRECT_TREE_CONFIG)
            ConfigManager.active().delete(GLOBAL_UI_TREE_CONFIG)
            Files.deleteIfExists(ConfigManager.profileDir("").resolve(DIRECT_TREE_CONFIG))
            deletePath(ConfigManager.profileDir("").resolve("oc_profile_root"))
            deletePath(ConfigManager.profileDir("").resolve("oc_profile_persisted"))
        }

        private fun deleteProfileDirectory(profile: String) {
            deletePath(ConfigManager.PROFILES_DIR.resolve(profile))
        }

        private fun deletePath(path: Path) {
            if (!Files.exists(path)) return
            Files.walk(path).use { stream ->
                for (entry in stream.sorted(Comparator.reverseOrder<Path>()).toList()) {
                    Files.deleteIfExists(entry)
                }
            }
        }
    }
}
