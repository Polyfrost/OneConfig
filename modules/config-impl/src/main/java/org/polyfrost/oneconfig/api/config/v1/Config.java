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

package org.polyfrost.oneconfig.api.config.v1;

import kotlin.OverloadResolutionByLambdaReturnType;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.MustBeInvokedByOverriders;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.backend.Backend;
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;
import org.polyfrost.oneconfig.utils.v1.OverwriteMergeable;
import org.polyfrost.oneconfig.utils.v1.WrappingUtils;

import java.lang.reflect.Array;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

// Kotlin mods reach both the protected field and the public getter as `tree`, which Kotlin can't declare side by side
@SuppressWarnings("PreferKotlin")
public abstract class Config {
    // null until the config initializes, but Kotlin mods read it as non-null, which @Nullable would break
    @SuppressWarnings("NullAway.Init")
    protected Tree tree;
    /** code-defined defaults captured at first initialization keyed by dot-separated property path */
    @Nullable
    private Map<String, @Nullable Object> defaultSnapshot;
    @Nullable
    private List<Runnable> deferredSetup;
    private boolean initializing;

    public final String id, title;
    @Nullable
    public final String iconPath;
    public final Category category;

    /**
     * @param iconPath the path to your mod icon file which must be located within your mod-specific assets folder to avoid conflicts
     */
    // only queues this for initialization, which runs after construction
    @SuppressWarnings("this-escape")
    public Config(String id, @Nullable String iconPath, String title, @Nullable Category category) {
        this.title = title;
        this.id = id;
        this.iconPath = validateIconPath(iconPath);
        this.category = category == null ? Category.OTHER : category;
        addToInitQueue();
    }

    public Config(String id, String title, Category category) {
        this(id, null, title, category);
    }

    public final void addAliases(String... aliases) {
        whenInitialized(() -> appendAliases(tree, aliases));
    }

    public final void addAliases(String option, String... aliases) {
        whenInitialized(() -> appendAliases(getProperty(option), aliases));
    }

    private static void appendAliases(Node node, String[] aliases) {
        Collection<String> existing = node.getMetadata("aliases");
        List<String> merged = existing == null ? new ArrayList<>(aliases.length) : new ArrayList<>(existing);
        merged.addAll(Arrays.asList(aliases));
        node.addMetadata("aliases", merged);
    }

    private void whenInitialized(Runnable action) {
        if (tree == null && ConfigManager.didInitializationFail(this)) {
            ConfigManager.LOGGER.warn("Skipping deferred setup for config {}: its initialization failed", id);
            return;
        }
        // nothing else initializes a config which is not queued, such as one created after ConfigManager.initialize()
        if (tree == null && !initializing && !ConfigManager.isPendingInitialization(this)) runInitialize(false);
        if (tree != null) action.run();
        if (initializing) return;
        if (deferredSetup == null) deferredSetup = new ArrayList<>(4);
        deferredSetup.add(action);
    }

    /** for setup which must not be replayed when the tree is rebuilt */
    private static Runnable once(Runnable action) {
        boolean[] done = {false};
        return () -> {
            if (done[0]) return;
            done[0] = true;
            action.run();
        };
    }

    // null when nothing can collect this config, but Kotlin mods read it as non-null, which @Nullable would break
    @SuppressWarnings("NullAway")
    protected Tree makeTree() {
        return ConfigManager.collect(this, id);
    }

    @ApiStatus.Internal
    protected void addToInitQueue() {
        ConfigManager.submitForInitialization(this);
    }

    /**
     * Use this method to add any initialization logic to your config for example {@link #hideIf(String, String)}
     * <br>
     * <b>make sure to call super</b>
     */
    @MustBeInvokedByOverriders
    protected void initialize(boolean byConfigManager) {
        if (!byConfigManager) ConfigManager.removePendingInitialization(this);
        if (tree != null) {
            ConfigManager.LOGGER.warn("Config {} is already initialized, skipping initialization", id);
            return;
        }
        if ((tree = makeTree()) != null) {
            tree.setTitle(title);
            if (iconPath != null) {
                tree.addMetadata("icon", iconPath);
                tree.addMetadata("icon_path", iconPath);
            }

            tree.addMetadata("category", category);
            if (!ConfigManager.isRebindingProfiles()) {
                saveDefaultsBackup(tree);
            }
            // capture code defaults before register() loads stored values over them so the UI can offer a reset action
            if (defaultSnapshot == null) {
                defaultSnapshot = new HashMap<>();
                captureDefaults(tree, "", defaultSnapshot);
            } else {
                applyDefaultSnapshot(tree, "", defaultSnapshot);
            }
            Tree.beginFailureCollection();
            List<String> resetOptions;
            try {
                tree = ConfigManager.active().register(tree).get();
            } finally {
                resetOptions = Tree.endFailureCollection();
            }
            ConfigManager.markInitialized(this);
            if (!resetOptions.isEmpty()) {
                ConfigManager.reportResetOptions(this, resetOptions);
            }
            runDeferredSetup();
            try {
                onInitialized(tree);
            } catch (Throwable t) {
                ConfigManager.LOGGER.error("failed to apply setup for config {}", id, t);
            }
        }
    }

    /**
     * Called once each time this config's tree has been built and registered, including after a profile switch which rebuilds the tree
     * <br>
     * Unlike an override of {@link #initialize(boolean)} this is not called when initialization is skipped
     */
    protected void onInitialized(Tree tree) {
    }

    final void runInitialize(boolean byConfigManager) {
        boolean was = initializing;
        initializing = true;
        try {
            initialize(byConfigManager);
        } finally {
            initializing = was;
        }
    }

    private void runDeferredSetup() {
        if (deferredSetup == null) return;
        for (Runnable action : deferredSetup) {
            try {
                action.run();
            } catch (Throwable t) {
                ConfigManager.LOGGER.error("failed to apply setup for config {}", id, t);
            }
        }
    }

    private void saveDefaultsBackup(Tree tree) {
        try {
            ConfigManager.backup().backend.save0(tree);
        } catch (Throwable t) {
            ConfigManager.LOGGER.error("failed to write the defaults backup for config {}, restore-to-default may be unavailable", id, t);
            ConfigManager.notifyWriteFailed(this, t);
        }
    }

    /**
     * Recursively record the current value of every property in [tree] as transient {@code "default"} metadata
     * <br>
     * Call before {@link ConfigManager#register(Tree)} so stored profile values do not overwrite the captured code defaults
     * <br>
     * For complex (non-simple) types a deep copy is stored because {@link Property.Field#set0} mutates such values in place
     * <br>
     * Storing the live reference would alias the working value and make a reset a no-op
     */
    public static void captureDefaults(Tree tree) {
        captureDefaults(tree, "", null);
    }

    public static void restoreCapturedDefaults(Tree tree) {
        restoreCapturedDefaults(tree, false);
    }

    public static void restoreCapturedDefaults(Tree tree, boolean silent) {
        for (Node node : tree.map.values()) {
            if (node instanceof Property<?> property) {
                if (!hasNoDefault(property)) restoreDefault(property, silent);
            } else if (node instanceof Tree subtree) {
                restoreCapturedDefaults(subtree, silent);
            }
        }
    }

    /**
     * Set every option that {@code stored} has no value for to its default, as the tree still holds the values of the previous profile
     */
    static void restoreMissingDefaults(Tree tree, @Nullable Tree stored) {
        for (Map.Entry<String, Node> entry : tree.map.entrySet()) {
            Node saved = stored == null ? null : stored.get(entry.getKey());
            if (entry.getValue() instanceof Tree subtree) {
                restoreMissingDefaults(subtree, saved instanceof Tree savedTree ? savedTree : null);
            } else if (entry.getValue() instanceof Property<?> property && !hasNoDefault(property)) {
                Property<?> savedProperty = saved instanceof Property<?> p ? p : null;
                // get() would build it, but only the option's type may decide what becomes of it
                boolean isObject = savedProperty != null && savedProperty.getUnappliedStoredValue() != null;
                // simple options reset themselves if they can't read an object, which their callbacks have to see
                if (isObject && WrappingUtils.isSimpleClass(property.type)) continue;
                // a keybind takes over what is stored
                if (isObject && property.get() instanceof OverwriteMergeable) continue;
                Object value = savedProperty == null || isObject ? null : savedProperty.get();
                Class<?> type = WrappingUtils.getWrapped(property.type);
                boolean fits = type.isInstance(value) || (value instanceof Number && Number.class.isAssignableFrom(type));
                boolean isMissing = value == null && !isObject;
                if (fits || (isMissing && holdsDefault(property))) continue;
                // a value of another type may turn out to be unreadable, and otherwise its own callbacks follow
                restoreDefault(property, !isMissing);
            }
        }
    }

    // null is a valid value for an option that is null by default
    @SuppressWarnings("NullAway")
    private static void restoreDefault(Property<?> property, boolean silent) {
        // such as a constant, which can't be set
        if (silent && holdsDefault(property)) return;
        Object value = property.getMetadata("default");
        Object restored = value == null ? null : copyDefault(property.type, value);
        // it stays registered, so without a default it only loses its keys
        if (restored == null && property.get() instanceof OneConfigKeybind) restored = new OneConfigKeybind(null, null, (byte) 0, 0L, pressed -> false);
        // a keybind keeps its action
        if (restored != null && property.get() instanceof OverwriteMergeable current) restored = current.mergeOverwrite(restored);
        try {
            if (silent) property.setAsSilently(restored);
            else property.setAsReferential(restored);
        } catch (RuntimeException e) {
            ConfigManager.LOGGER.error("failed to reset option {} to its default", property.getID(), e);
        }
    }

    private static boolean holdsDefault(Property<?> p) {
        Object def = p.getMetadata("default");
        boolean isSame = p.get() instanceof OneConfigKeybind bind ? isSameKeybind(bind, def) : Objects.deepEquals(p.get(), def);
        return isSame && p.getUnappliedStoredValue() == null;
    }

    private static boolean isSameKeybind(OneConfigKeybind bind, @Nullable Object def) {
        // only looks unbound, as it has inputs that this Minecraft version doesn't know
        if (bind.getHasUnresolvedInputs()) return false;
        if (!(def instanceof OneConfigKeybind other)) return !bind.isBound();
        return bind.getDurationNanos() == other.getDurationNanos() && (bind.conflictsWith(other) || (!bind.isBound() && !other.isBound()));
    }

    private static boolean hasNoDefault(Property<?> p) {
        return p.getMetadata("default") == null && p.getMetadata("defaultNull") == null;
    }

    private static void captureDefaults(Tree tree, String prefix, @Nullable Map<String, @Nullable Object> out) {
        for (Map.Entry<String, Node> entry : tree.map.entrySet()) {
            Node node = entry.getValue();
            if (node instanceof Property<?> p) {
                if (hasNoValue(p)) continue;
                // one that is null by default may hold a value by the time its tree is registered on another profile
                Object value = p.getMetadata("defaultNull") == null ? p.get() : null;
                if (value == null) {
                    if (p.getMetadata("default") == null) p.addMetadata("defaultNull", true);
                    if (out != null) out.put(prefix + entry.getKey(), null);
                    continue;
                }
                Object def = p.getOrPutMetadata("default", () -> copyDefault(p.type, value));
                if (out != null) out.put(prefix + entry.getKey(), def);
            } else if (node instanceof Tree subtree) {
                captureDefaults(subtree, out == null ? prefix : prefix + entry.getKey() + ".", out);
            }
        }
    }

    private static void applyDefaultSnapshot(Tree tree, String prefix, Map<String, Object> snapshot) {
        for (Map.Entry<String, Node> entry : tree.map.entrySet()) {
            Node node = entry.getValue();
            if (node instanceof Property<?> p) {
                if (hasNoValue(p)) continue;
                String key = prefix + entry.getKey();
                Object def = snapshot.get(key);
                if (def == null) {
                    if (snapshot.containsKey(key)) p.addMetadata("defaultNull", true);
                    continue;
                }
                p.addMetadata("default", copyDefault(p.type, def));
            } else if (node instanceof Tree subtree) {
                applyDefaultSnapshot(subtree, prefix + entry.getKey() + ".", snapshot);
            }
        }
    }

    private static boolean hasNoValue(Property<?> p) {
        return p.type == void.class || p.type == Void.class;
    }

    @ApiStatus.Internal
    // serialized config data is untyped
    @SuppressWarnings("unchecked")
    public static Object copyDefault(Class<?> type, Object value) {
        if (WrappingUtils.isSimpleClass(type)) return value;
        Object container = copyContainer(value);
        if (container != null) return container;
        try {
            Object serialized = ObjectSerializer.INSTANCE.serialize(value, false, false);
            if (serialized instanceof Map) {
                Object copy = ObjectSerializer.INSTANCE.deserializeAs((Map<String, Object>) serialized, value.getClass());
                if (copy != null) return copy;
            }
        } catch (Throwable t) {
            ConfigManager.LOGGER.warn("failed to deep-copy default for type {}, falling back to reference", type, t);
        }
        return value;
    }

    // serialized config data is untyped, and an entry copied onto itself is skipped by identity
    @SuppressWarnings({"unchecked", "ReferenceEquality"})
    private static @Nullable Object copyContainer(@Nullable Object value) {
        if (value == null) return null;
        Class<?> cls = value.getClass();
        try {
            if (cls.isArray()) {
                Class<?> component = cls.getComponentType();
                Object copy = shallowCopy(value, cls);
                if (copy == null || component.isPrimitive()) return copy;
                for (int i = 0, length = Array.getLength(copy); i < length; i++) {
                    Object entry = Array.get(copy, i);
                    Object copied = copyEntry(entry);
                    if (copied == entry) continue;
                    try {
                        Array.set(copy, i, copied);
                    } catch (IllegalArgumentException mismatch) {
                        ConfigManager.LOGGER.warn("failed to copy default array entry of type {}", component, mismatch);
                    }
                }
                return copy;
            }
            if (value instanceof Collection) {
                Collection<Object> in = (Collection<Object>) value;
                Collection<Object> out = value instanceof Set ? new LinkedHashSet<>() : new ArrayList<>(in.size());
                for (Object entry : in) out.add(copyEntry(entry));
                return out;
            }
            if (value instanceof Map) {
                LinkedHashMap<Object, Object> out = new LinkedHashMap<>();
                for (Map.Entry<Object, Object> entry : ((Map<Object, Object>) value).entrySet()) {
                    out.put(entry.getKey(), copyEntry(entry.getValue()));
                }
                return out;
            }
        } catch (Throwable t) {
            ConfigManager.LOGGER.warn("failed to copy default container of type {}", cls, t);
            return shallowCopy(value, cls);
        }
        return null;
    }

    // serialized config data is untyped
    @SuppressWarnings("unchecked")
    private static @Nullable Object shallowCopy(Object value, Class<?> cls) {
        try {
            if (cls.isArray()) {
                int length = Array.getLength(value);
                Object copy = Array.newInstance(cls.getComponentType(), length);
                //noinspection SuspiciousSystemArraycopy
                System.arraycopy(value, 0, copy, 0, length);
                return copy;
            }
            if (value instanceof Set) return new LinkedHashSet<>((Set<Object>) value);
            if (value instanceof Collection) return new ArrayList<>((Collection<Object>) value);
            if (value instanceof Map) return new LinkedHashMap<>((Map<Object, Object>) value);
        } catch (Throwable t) {
            ConfigManager.LOGGER.warn("failed to copy default container of type {}", cls, t);
        }
        return null;
    }

    private static @Nullable Object copyEntry(@Nullable Object entry) {
        if (entry == null) return null;
        try {
            return copyDefault(entry.getClass(), entry);
        } catch (Throwable t) {
            ConfigManager.LOGGER.warn("failed to copy default entry of type {}", entry.getClass(), t);
            return entry;
        }
    }

    // the tree has to be missing for runInitialize to build it again
    @SuppressWarnings("NullAway")
    @ApiStatus.Internal
    void rebindToActiveProfile(boolean restoreDefaults) {
        boolean isStored = tree != null && savesToProfile(tree);
        // one that keeps its tree is reset when it is loaded
        if (restoreDefaults && (rebuildsTree() || !isStored)) restoreDefaults();
        // before initialize(), as that may set options depending on what the profile has stored
        if (isStored && rebuildsTree()) restoreCapturedDefaults(tree, true);
        tree = null;
        runInitialize(true);
    }

    // one that its mod saves itself holds the same values on every profile
    private static boolean savesToProfile(Tree tree) {
        return !Boolean.TRUE.equals(tree.getMetadata(Backend.UI_ONLY_METADATA)) && tree.getMetadata("custom_save") == null;
    }

    // whether every profile switch builds a new tree, which has no callbacks yet when it is loaded
    final boolean rebuildsTree() {
        return !(this instanceof KtConfig);
    }

    protected void addDependency(String option, @Nullable String name, Supplier<Property.Display> condition) {
        whenInitialized(() -> {
            Property<?> opt = getProperty(option).addDisplayCondition(condition);
            if (name != null) opt.getOrPutMetadata("dependencyNames", () -> new ArrayList<String>(3)).add(name);
            watchAll(tree, opt);
        });
    }

    // an option must not depend on itself
    @SuppressWarnings("ReferenceEquality")
    private static void watchAll(Tree tree, Property<?> dependent) {
        tree.onAll((id, node) -> {
            if (node instanceof Tree subtree) watchAll(subtree, dependent);
            else if (node instanceof Property<?> prop && node != dependent) prop.addDependent(dependent);
        });
    }

    protected void restoreDefaults() {
        Tree backup = backupTree();
        if (backup == null) return;
        tree.overwrite(backup, true);
    }

    protected void restoreProperty(String option) {
        // first restore is slow as the backup tree loads from disc but it then stays in memory
        Tree backup = backupTree();
        if (backup == null) return;
        getProperty(option).overwrite(getProperty(backup, option), true);
    }

    @Nullable
    private Tree backupTree() {
        if (tree == null) {
            try {
                runInitialize(false);
            } catch (Throwable t) {
                ConfigManager.LOGGER.error("failed to initialize config {} while restoring its defaults", id, t);
            }
        }
        if (tree == null) return null;
        Tree backup = ConfigManager.backup().get(tree.getID());
        if (backup == null) {
            ConfigManager.LOGGER.warn("no defaults backup for config {}, cannot restore its defaults", id);
        }
        return backup;
    }

    protected void addDependency(String option, String condition) {
        addDependency(option, condition, false);
    }

    protected void hideIf(String option, BooleanSupplier condition) {
        addDependency(option, null, () -> condition.getAsBoolean() ? Property.Display.HIDDEN : Property.Display.SHOWN);
    }

    protected void hideIf(String option, String condition) {
        addDependency(option, condition, true);
    }

    /**
     * Add a dependency on the given option which will gray out or hide the option unless condition is true
     *
     * @param option    the option to add the dependency to
     * @param condition the <b>boolean option</b> which provides the dependency
     */
    // the option's value type is only known at runtime
    @SuppressWarnings("unchecked")
    protected void addDependency(String option, String condition, boolean hide) {
        whenInitialized(() -> {
            Property<?> cond = getProperty(condition);
            if (cond.type != boolean.class) throw new IllegalArgumentException("Condition property must be boolean");
            Property<?> opt = getProperty(option).addDisplayCondition((Property<Boolean>) cond, hide);
            Object title = cond.getTitle();
            opt.getOrPutMetadata("dependencyNames", () -> new ArrayList<String>(3)).add(title != null ? title.toString() : condition);
        });
    }

    /**
     * Gray out every other option in this config, including those in sub-configs, unless the given <b>boolean option</b> is true
     * <br>
     * Safe to call from the constructor
     */
    // the option's value type is only known at runtime
    @SuppressWarnings("unchecked")
    protected void disableAllUnless(String toggleOption) {
        whenInitialized(() -> {
            Property<?> toggle = getProperty(toggleOption);
            if (toggle.type != boolean.class) throw new IllegalArgumentException("Condition property must be boolean");
            disableAllUnless(tree, (Property<Boolean>) toggle);
        });
    }

    // an option must not depend on itself
    @SuppressWarnings("ReferenceEquality")
    private static void disableAllUnless(Tree tree, Property<Boolean> toggle) {
        tree.onAll((id, node) -> {
            if (node instanceof Tree subtree) disableAllUnless(subtree, toggle);
            else if (node instanceof Property<?> prop && node != toggle) prop.addDisplayCondition(toggle, false);
        });
    }

    /**
     * Add a callback to the specified option path which is dot-separated for sub-configs
     * <br>
     * The name of the option should be the name of the field
     */
    // the option's value type is only known at runtime
    @SuppressWarnings("unchecked")
    @OverloadResolutionByLambdaReturnType
    protected <T> void addCallback(String option, Predicate<T> callback) {
        whenInitialized(() -> ((Property<T>) getProperty(option)).addCallback(callback));
    }

    /**
     * Add a callback to the specified option path which is dot-separated for sub-configs
     * <br>
     * The name of the option should be the name of the field
     */
    protected void addCallback(String option, Runnable callback) {
        whenInitialized(() -> getProperty(option).addCallback(t -> {
            callback.run();
            return false;
        }));
    }

    public Tree getTree() {
        return tree;
    }

    /**
     * Add a migration entry to the config
     * <br>
     * This should be in the format of oldName -> newName
     * <br>To be used in conjunction with {@link #loadFrom(String)} or {@link #loadFrom(Path)} to migrate old configs to new ones
     */
    protected void addMigrationEntry(String oldName, String newName) {
        whenInitialized(() -> tree.getOrPutMetadata("migrationMap", () -> new HashMap<String, String>()).put(oldName, newName));
    }

    /**
     * Add multiple migration entries to the config
     * <br>
     * This should be in the format of pairs where the first element is the old name and the second element is the new name
     * <br>To be used in conjunction with {@link #loadFrom(String)} or {@link #loadFrom(Path)} to migrate old configs to new ones
     */
    protected void addMigrationEntries(String... entries) {
        whenInitialized(() -> {
            HashMap<String, String> map = tree.getOrPutMetadata("migrationMap", () -> new HashMap<>(entries.length / 2));
            for (int i = 0; i < entries.length; i += 2) {
                map.put(entries[i], entries[i + 1]);
            }
        });
    }

    protected void loadFrom(String id) {
        whenInitialized(once(() -> {
            Tree in = ConfigManager.active().get(id);
            if (in == null) return;
            tree.overwrite(in, false, true, tree);
        }));
    }

    protected void loadFrom(Path p) {
        whenInitialized(once(() -> {
            Tree in;
            try {
                in = ConfigManager.active().getNoRegister(p);
            } catch (Exception e) {
                return;
            }
            if (in == null) return;
            tree.overwrite(in, false, true, tree);
        }));
    }

    protected Property<?> getProperty(String option) {
        if (tree == null) runInitialize(false);
        return getProperty(tree, option);
    }

    protected static Property<?> getProperty(Tree tree, String option) {
        Property<?> p = option.indexOf('.') >= 0 ? tree.getProp(option.split("\\.")) : tree.getProp(option);
        if (p == null) throw new IllegalArgumentException("Config does not contain property: " + option);
        return p;
    }

    /**
     * Save this config, and update which options are shown, as they may depend on fields that were set directly
     */
    public void save() {
        Tree saved = tree;
        if (saved == null) return;
        ConfigManager manager = ConfigManager.active();
        if (!manager.save(saved)) ConfigManager.notifyWriteFailed(this, manager.backend.lastSaveFailure());
        revaluateDisplays(saved);
    }

    private static void revaluateDisplays(Tree tree) {
        tree.onAll((id, node) -> {
            if (node instanceof Tree subtree) revaluateDisplays(subtree);
            else if (node instanceof Property<?> prop) {
                prop.revaluateDisplay();
                TreeList<?> list = TreeList.of(prop);
                if (list != null) list.builtTrees().forEach(Config::revaluateDisplays);
            }
        });
    }

    /**
     * If you intend for your Config to be its own self-contained class you may need to call this method in your mod constructor
     * to ensure that this class is initialized by Java
     * <br>
     * If you do not call this method your config might not appear in the UI
     * <br>
     * It will still function correctly and it will appear once some code that loads it is called
     */
    public void preload() {
        runInitialize(false);
    }

    @Nullable
    private static String validateIconPath(@Nullable String path) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        if (path.startsWith("/")) {
            path = path.substring(1);
        }

        if (!path.startsWith("assets/")) {
            throw new IllegalArgumentException("icons must be located inside a valid assets directory under your mod id");
        }
        return path;
    }

    /**
     * A category for the config used for sorting in the UI
     * <br>
     * IDs start at 1 because 0 is reserved for the default category ("All")
     * <br>
     * They are also subject to change at any time
     * </br>
     */
    // categories are equal by name, which hashCode also uses
    @SuppressWarnings("EqualsHashCode")
    public static final class Category {
        public static final Category COMBAT = new Category("oneconfig.combat", 1);
        public static final Category QOL = new Category("oneconfig.qol", 2);
        public static final Category HYPIXEL = new Category("oneconfig.hypixel", 3);
        public static final Category OTHER = new Category("oneconfig.other", 4);
        public static final Category PERFORMANCE = new Category("oneconfig.performance", 5);
        public static final Category VISUALS = new Category("oneconfig.visuals", 6);
        public static final Category HUD = new Category("oneconfig.hud", 7);
        public static final Category UTILITY = new Category("oneconfig.utility", 8);

        private final String name;
        private final byte id;

        private Category(String name, int id) {
            this.name = name;
            this.id = (byte) id;
        }

        public String getName() {
            return name;
        }

        public byte getId() {
            return id;
        }

        @Override
        public String toString() {
            return name;
        }

        @Override
        public int hashCode() {
            return id;
        }
    }
}
