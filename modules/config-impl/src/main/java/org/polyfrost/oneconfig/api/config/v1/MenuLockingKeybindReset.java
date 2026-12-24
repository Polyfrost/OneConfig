package org.polyfrost.oneconfig.api.config.v1;

import org.polyfrost.oneconfig.api.config.v1.migrate.MigrationRunner;
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;

import java.util.ArrayList;
import java.util.List;

/**
 * Sets saved keybinds that take every click in menus back to the default their mod set, once for each config of a profile
 */
final class MenuLockingKeybindReset {
    private MenuLockingKeybindReset() {
    }

    static void afterLoad(ConfigManager manager, Tree tree) {
        List<Property<?>> locking = new ArrayList<>();
        collect(tree, locking);
        if (locking.isEmpty()) return;
        String key = "oneconfig:left-click:" + tree.getID();
        if (MigrationRunner.isDone(manager.getFolder(), key)) return;
        for (Property<?> property : locking) reset(property);
        ConfigManager.LOGGER.info("Reset {} keybind(s) in {} that were set to a plain left click", locking.size(), tree.getID());
        if (manager.save(tree)) MigrationRunner.markDone(manager.getFolder(), key);
    }

    private static void collect(Tree tree, List<Property<?>> out) {
        for (Node node : tree.map.values()) {
            if (node instanceof Tree) {
                collect((Tree) node, out);
            } else if (node instanceof Property) {
                Property<?> property = (Property<?>) node;
                TreeList<?> list = TreeList.of(property);
                if (list != null) {
                    for (Tree entry : list.untitledTrees()) collect(entry, out);
                } else if (OneConfigKeybind.class.isAssignableFrom(property.type)
                        && locksMenus(property.get()) && !locksMenus(property.getMetadata("default"))) {
                    out.add(property);
                }
            }
        }
    }

    private static boolean locksMenus(Object value) {
        if (!(value instanceof OneConfigKeybind)) return false;
        OneConfigKeybind bind = (OneConfigKeybind) value;
        return !bind.getHasUnresolvedInputs()
                && OneConfigKeybind.wouldLockMenus(bind, bind.getKeyCodes(), bind.getMouseBtns(), bind.getMods());
    }

    private static void reset(Property<?> property) {
        // changed in place because a copy of the default does not have the action of the mod
        OneConfigKeybind bind = (OneConfigKeybind) property.get();
        Object def = property.getMetadata("default");
        if (def instanceof OneConfigKeybind) {
            bind.mergeOverwrite(Config.copyDefault(def.getClass(), def));
        } else {
            bind.setKeyCodes(null);
            bind.setMouseBtns(null);
            bind.setMods(KeyModifiers.NONE);
        }
        property.setAsReferential(bind);
    }
}
