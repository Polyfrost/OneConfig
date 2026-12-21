package org.polyfrost.oneconfig.internal.compat

//? if modmenu_compat && > 1.8.9 {
import com.terraformersmc.modmenu.ModMenu
import com.terraformersmc.modmenu.util.mod.Mod
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.gui.screens.Screen
import org.polyfrost.oneconfig.api.config.v1.CompatSnapshots
import org.polyfrost.oneconfig.api.config.v1.ConfigManager
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.backend.Backend
import org.polyfrost.oneconfig.api.platform.v1.ModInfo
import org.polyfrost.oneconfig.api.platform.v1.Platform
import org.polyfrost.oneconfig.api.platform.v1.internal.CompatibilityPlatformImpl
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.ConfigSource
import org.polyfrost.oneconfig.internal.ui.api.TreeConfigData
import org.polyfrost.oneconfig.internal.ui.compose.impls.OneConfigUIScreen
import org.polyfrost.oneconfig.internal.ui.navigation.graph.ModConfigRoute
import org.polyfrost.oneconfig.internal.ui.shell.ShellController

object ModMenuCompat {
    val mods: MutableList<Mod> = mutableListOf()

    fun preLoad() = CompatLoader.requireTranslations(-1000, true) {
        ModMenu.ROOT_MODS.forEach { (_, mod) ->
            if (mod.id == ModMenuEntrypoint.MOD_ID) return@forEach
            // never call getConfigScreen here
            // it builds widgets that bake font glyphs and preLoad runs off-frame during
            // ResourceFinishedLoading where that corrupts the vanilla font atlas
            // hasConfigScreen only looks up the factory so the screen is built later in a render frame
            if (runCatching { ModMenu.hasConfigScreen(mod.id) }.getOrDefault(false)) {
                mods.add(mod)
            }
        }
    }

    @JvmStatic
    fun enable() {
        preLoad()
        postLoad()
    }

    fun postLoad() = CompatLoader.requireTranslations(1000, true) { addCards(mods) }

    /**
     * Gives mods that Hotwire started after the game did what [enable] gave the ones there at launch, which is a card
     * for their Mod Menu screen and the warm-up of that screen that lets the compat for it run
     *
     * Done on a later frame, as a mod may still set its own config up after the call that tells of its start
     */
    @JvmStatic
    fun addStarted(ids: Collection<String>) = CompatLoader.queueScreenWarmup {
        val started = ModMenu.ROOT_MODS.values.filter { mod ->
            // without OneConfig itself, which preLoad leaves out too
            mod.id in ids && mod.id != ModMenuEntrypoint.MOD_ID && mods.none { it.id == mod.id } &&
                runCatching { ModMenu.hasConfigScreen(mod.id) }.getOrDefault(false)
        }
        mods.addAll(started)
        addCards(started)
    }

    /**
     * As [addStarted] for the mods that Hotwire added while Mod Menu was off, which it lists in Mod Menu once that is on
     * again
     */
    @JvmStatic
    fun addMissed() = addStarted(ModMenu.ROOT_MODS.keys)

    /**
     * Lets the mods whose start Hotwire took back get their card anew when they are started once more, as [addStarted]
     * passes over the ones it has seen
     */
    @JvmStatic
    fun forgetStarted(ids: Collection<String>) {
        // a mod that is still there only failed to start what an update added to it
        mods.removeAll { it.id in ids && !FabricLoader.getInstance().isModLoaded(it.id) }
    }

    private fun addCards(added: List<Mod>) {
        val nativeCoveredMods = added.mapNotNull { mod ->
            val nativeChild = mod.findNativeLoadedChild() ?: return@mapNotNull null
            mod.aliasNativeChildConfig(nativeChild)
            mod.id
        }.toSet()

        val foundMods = added.filterNot {
            CompatLoader.nativeLoadedConfigs.contains(it.ownId) ||
                it.id in nativeCoveredMods ||
                hasNativeOcConfig(it.ownId)
        }

        foundMods
            .forEach { mod ->
                val modMenuTree = Tree.tree()
                val ownId = mod.ownId

                modMenuTree.id = ownId
                modMenuTree.title = mod.name
                modMenuTree.description = "(Mod Menu Compat)"
                ModInfo.loadedMods.firstOrNull { it.id == ownId }?.extractIconFile()?.let { iconPath ->
                    modMenuTree.addMetadata("icon_path", iconPath)
                }
                modMenuTree.addMetadata("on_click") {
                    val foreignScreen = runCatching {
                        var screen: Screen? = null
                        CompatLoader.withForcedModId(ownId) {
                            screen = ModMenu.getConfigScreen(mod.id, currentParent())
                        }
                        screen
                    }.getOrNull()

                    val nativeTree = runCatching { ConfigManager.active().get(ownId) }.getOrNull()
                    val hasNative = nativeTree != null &&
                        nativeTree !== modMenuTree &&
                        nativeTree.getMetadata<Boolean>(Backend.UI_ONLY_METADATA) != true

                    val compatTree = nativeTree?.takeIf {
                        it !== modMenuTree &&
                            it.getMetadata<Boolean>(CompatSnapshots.SNAPSHOT_METADATA) == true
                    }
                    val showOc = hasNative || compatTree != null

                    val ocTree = if (hasNative) nativeTree else compatTree
                    if (showOc && ocTree != null) {
                        ConfigRegistry.registerTree(ocTree, ConfigSource.OC)
                    }

                    when {
                        showOc && ShellController.shared.navigation.isReady ->
                            ShellController.shared.navigation.navigate(ModConfigRoute(ownId))
                        showOc -> Platform.screen().display(OneConfigUIScreen(initialTreeId = ownId))
                        foreignScreen != null -> Platform.screen().display(foreignScreen)
                    }
                }
                // listed and opened via Mod Menu only so never persisted by OneConfig
                modMenuTree.addMetadata(Backend.UI_ONLY_METADATA, true)
                modMenuTree.addMetadata(Backend.UI_PLACEHOLDER_METADATA, true)

                ConfigManager.active().register(modMenuTree)
                CompatLoader.markFirstModAsSkip()
            }

        scheduleWarmup(foundMods)
    }

    // Mod Menu 22 marks the parent non-null, but config screens have always been handed null when no screen is open
    @Suppress("UNCHECKED_CAST")
    private fun <T> currentParent(): T = Platform.screen().current<T>() as T

    private fun scheduleWarmup(mods: List<Mod>) {
        mods.forEach { mod ->
            CompatLoader.queueScreenWarmup {
                CompatLoader.withForcedModId(mod.ownId) {
                    // the screen is thrown away because building it is what makes the compat mixins fire
                    ModMenu.getConfigScreen(mod.id, currentParent())
                }
            }
        }
    }

    fun rebuildScreen(ownId: String) {
        val mod = mods.firstOrNull { it.ownId == ownId } ?: return
        runCatching { CompatLoader.withForcedModId(ownId) { ModMenu.getConfigScreen(mod.id, currentParent()) } }
    }

    // what OneConfig knows a mod by, which for a copy that Hotwire runs is the mod it stands in for, while Mod Menu
    // knows the copy by an id of its own
    private val Mod.ownId: String get() = CompatibilityPlatformImpl.liveCopies[id] ?: id

    // a mod can ship both a native OneConfig config and a Mod Menu entrypoint
    // the native one registers under a file id such as "legacyskyblock.json" or "lootbeams-oneconfig.json" while
    // Mod Menu uses the bare loader id, so the differing ids would show as two cards
    // the tree is matched to its mod the way its card is, so the card it shows is the one that is kept
    // nativeLoadedConfigs tracks foreign-compat configs and mods with a config entrypoint, not other native
    // configs, so detect the native tree from the registry
    private fun hasNativeOcConfig(modId: String): Boolean = runCatching {
        ConfigManager.active().trees().any { tree ->
            ConfigRegistry.showsCard(tree) &&
                tree.getMetadata<Boolean>(Backend.UI_ONLY_METADATA) != true &&
                TreeConfigData(tree, ConfigSource.OC).modId == modId
        }
    }.getOrDefault(false)

    private fun Mod.findNativeLoadedChild(): Mod? {
        return ModMenu.PARENT_MAP.get(this).firstNotNullOfOrNull { child ->
            if (CompatLoader.nativeLoadedConfigs.contains(child.ownId)) {
                child
            } else {
                child.findNativeLoadedChild()
            }
        }
    }

    private fun Mod.aliasNativeChildConfig(child: Mod) {
        // a child with a config entrypoint registers its trees under its own config ids rather than its mod id
        val trees = runCatching {
            listOfNotNull(ConfigManager.active().get(child.ownId)) + ConfigEntrypoints.ownedTrees(child.ownId)
        }.getOrDefault(emptyList()).distinct()
        if (trees.isEmpty()) return
        // several trees keep their own titles and icons so their cards can be told apart
        if (trees.size > 1) return
        val tree = trees.single()
        tree.addMetadata("mod_card_title", name)
        ModInfo.loadedMods.firstOrNull { it.id == ownId }?.extractIconFile()?.let { iconPath ->
            tree.addMetadata("mod_card_icon_path", iconPath)
        }
    }

}
//? }
