package org.polyfrost.oneconfig.api.config.v1;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.json.JsonFormat;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.annotations.Keybind;
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider;
import org.polyfrost.oneconfig.api.config.v1.migrate.MigrationRunner;
import org.polyfrost.oneconfig.api.platform.v1.CompatibilityPlatform;
import org.polyfrost.oneconfig.api.platform.v1.Keys;
import org.polyfrost.oneconfig.api.platform.v1.ModInfo;
import org.polyfrost.oneconfig.api.platform.v1.Options;
import org.polyfrost.oneconfig.api.ui.v1.keybind.BindNotInScreen;
import org.polyfrost.oneconfig.api.ui.v1.keybind.KeyModifiers;
import org.polyfrost.oneconfig.api.ui.v1.keybind.OneConfigKeybind;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class MenuLockingKeybindResetTest {
    private static final String PROFILE = "oc_test_left_click";
    private static final String OTHER_PROFILE = "oc_test_left_click_other";
    private static final String CONFIG = "oc_left_click_test.json";
    private static int configs;
    private static final int LEFT = 1;
    private static final int RIGHT = 3;
    private static final int K = 75;
    private static final String BIND = OneConfigKeybind.class.getName();
    private static final String LEFT_CLICK = bind(BIND, "\"mouseBtns\": [1]");

    private final Path folder = ConfigManager.PROFILES_DIR.resolve(PROFILE);

    @BeforeEach
    void setUp() throws IOException {
        ConfigManager.openProfile("");
        deleteProfiles();
        Files.createDirectories(folder.resolve("huds"));
        Files.createDirectories(ConfigManager.PROFILES_DIR.resolve(OTHER_PROFILE));
    }

    @AfterEach
    void tearDown() throws IOException {
        ConfigManager.openProfile("");
        deleteProfiles();
    }

    @Test
    void savedLeftClickGoesBackToTheDefaultTheModSet() throws IOException {
        BindConfig config = new BindConfig("", ".json");
        write(config.id, "{\"rebound\": " + LEFT_CLICK + ", \"leftByDefault\": " + LEFT_CLICK
                + ", \"unboundByDefault\": " + LEFT_CLICK + ", \"volume\": 7}");

        ConfigManager.openProfile(PROFILE);
        config.initialize(false);

        assertArrayEquals(new int[]{K}, config.rebound.getKeyCodes());
        assertNull(config.rebound.getMouseBtns());
        assertArrayEquals(new int[]{LEFT}, config.leftByDefault.getMouseBtns());
        assertFalse(config.unboundByDefault.isBound());
        assertEquals(7, config.volume);
        assertEquals(7, parsed(config.id).getInt("volume"));
        config.tree.getProp("volume").setAs(8);
        assertEquals(8, config.volume);
    }

    @Test
    void switchingProfilesAppliesTheDefaultAndNotThePreviousProfilesBind() throws IOException {
        BindConfig config = new BindConfig("", ".json");
        write(config.id, "{\"rebound\": " + LEFT_CLICK + ", \"leftByDefault\": " + LEFT_CLICK + ", \"volume\": 7}");
        ConfigManager.openProfile(OTHER_PROFILE);
        config.initialize(false);
        config.rebound.setKeyCodes(new int[]{74});
        config.leftByDefault.setMouseBtns(new int[]{RIGHT});

        config.loaded = null;
        ConfigManager.openProfile(PROFILE);

        assertArrayEquals(new int[]{K}, config.loaded);
        assertEquals(7, config.volume);
        assertArrayEquals(new int[]{K}, config.rebound.getKeyCodes());
        assertNull(config.rebound.getMouseBtns());
        assertArrayEquals(new int[]{LEFT}, config.leftByDefault.getMouseBtns());
    }

    @Test
    void aBindMissingFromTheFileIsNotTakenFromThePreviousProfile() throws IOException {
        BindConfig config = new BindConfig("", ".json");
        write(config.id, "{\"volume\": 7, \"leftByDefault\": " + bind(BIND, "\"keyCodes\": [74]") + "}");
        MigrationRunner.profileOpened(folder);
        ConfigManager.openProfile(OTHER_PROFILE);
        config.initialize(false);
        config.rebound.setKeyCodes(new int[]{74});
        config.unboundByDefault.setKeyCodes(new int[]{74});

        ConfigManager.openProfile(PROFILE);

        assertArrayEquals(new int[]{K}, config.rebound.getKeyCodes());
        assertFalse(config.unboundByDefault.isBound());
        assertArrayEquals(new int[]{74}, config.leftByDefault.getKeyCodes());
        assertNull(config.leftByDefault.getMouseBtns());
        assertEquals(7, config.volume);
    }

    @Test
    void aCallbackThatSavesDoesNotWriteOverTheFileBeforeItIsRead() throws IOException {
        String id = "oc_left_click_saving.json";
        write(id, "{\"volume\": 7}");
        ConfigManager.openProfile(OTHER_PROFILE);
        Tree tree = Tree.tree(id);
        Property<OneConfigKeybind> missing = Properties.simple("missing", null, null, new OneConfigKeybind(new int[]{K}, null, KeyModifiers.NONE, 0L, pressed -> true));
        Property<Integer> volume = Properties.simple("volume", null, null, 3);
        tree.put(missing, volume);
        ConfigManager.active().register(tree);
        try {
            missing.get().setKeyCodes(new int[]{74});
            missing.addCallback(value -> {
                ConfigManager.active().save(tree);
                return false;
            });

            ConfigManager.openProfile(PROFILE);

            assertArrayEquals(new int[]{K}, missing.get().getKeyCodes());
            assertEquals(7, volume.get());
            assertEquals(7, parsed(id).getInt("volume"));
        } finally {
            ConfigManager.active().unregister(id);
        }
    }

    @Test
    void switchingToAProfileWithNothingButALeftClickSavesTheDefault() throws IOException {
        BindConfig config = new BindConfig("", ".toml");
        write(config.id, "[rebound]\nclass = \"" + BIND + "\"\nmouseBtns = [1]\n");
        ConfigManager.openProfile(OTHER_PROFILE);
        config.initialize(false);
        config.rebound.setKeyCodes(new int[]{74});

        ConfigManager.openProfile(PROFILE);
        ConfigManager.openProfile(OTHER_PROFILE);
        ConfigManager.openProfile(PROFILE);

        assertArrayEquals(new int[]{K}, config.rebound.getKeyCodes());
    }

    @Test
    void inTheDefaultProfileOtherModsFilesAreLeftAlone() throws IOException {
        Path root = ConfigManager.profileDir("");
        Path store = root.resolve("oneconfig-migrations.json");
        Path owned = root.resolve("oc_left_click_owned/nested.json");
        Path unlisted = root.resolve("oc_left_click_unlisted.json");
        Path foreign = root.resolve("oc_left_click_foreign.json");
        Path foreignNested = root.resolve("oc_left_click_foreign/nested.json");
        String saved = "{\"left\": " + LEFT_CLICK + "}";
        String other = "{ \"left\": {\"class\": \"other.Keybind\", \"mouseBtns\": [1]}}";
        ConfigManager.active().register(Tree.tree("oc_left_click_owned/nested.json"));
        ConfigManager.openProfile(OTHER_PROFILE);
        try {
            Files.deleteIfExists(store);
            Files.createDirectories(owned.getParent());
            Files.createDirectories(foreignNested.getParent());
            writeTo(owned, saved);
            writeTo(unlisted, saved);
            writeTo(foreign, other);
            writeTo(foreignNested, saved);

            ConfigManager.openProfile("");

            assertFalse(readFrom(owned).contains("mouseBtns"));
            assertFalse(readFrom(unlisted).contains("mouseBtns"));
            assertEquals(other, readFrom(foreign));
            assertEquals(saved, readFrom(foreignNested));
        } finally {
            ConfigManager.active().delete("oc_left_click_owned/nested.json");
            for (Path file : new Path[]{owned, unlisted, foreign, foreignNested, owned.getParent(), foreignNested.getParent()}) {
                Files.deleteIfExists(file);
            }
        }
    }

    @Test
    void aBindThatNeverFiresInScreensIsNotSet() {
        BindNotInScreen control = new BindNotInScreen(null, new int[]{LEFT}, KeyModifiers.NONE, 0L, pressed -> true);
        AtomicInteger writes = new AtomicInteger();
        Property<OneConfigKeybind> view = Properties.functional(() -> control, value -> writes.incrementAndGet(), "attack", null, null, OneConfigKeybind.class);
        view.addMetadata("default", new OneConfigKeybind(new int[]{K}, null, KeyModifiers.NONE, 0L, pressed -> true));
        Tree tree = Tree.tree("controls");
        tree.put(view);

        MenuLockingKeybindReset.applyDefaults(tree, List.of(List.of("attack")));

        assertEquals(0, writes.get());
        assertArrayEquals(new int[]{LEFT}, control.getMouseBtns());
    }

    @Test
    void aBindClearedToNullGetsItsDefault() {
        Property<OneConfigKeybind> cleared = Properties.simple("cleared", null, null, null, OneConfigKeybind.class);
        cleared.addMetadata("default", new OneConfigKeybind(new int[]{K}, null, KeyModifiers.NONE, 0L, pressed -> true));
        Tree tree = Tree.tree("cleared_binds");
        tree.put(cleared);

        MenuLockingKeybindReset.applyDefaults(tree, List.of(List.of("cleared")));

        assertArrayEquals(new int[]{K}, cleared.get().getKeyCodes());
    }

    @Test
    void anUnreadableFolderDoesNotKeepTheOtherFilesFromBeingReset() throws IOException {
        Path locked = Files.createDirectories(folder.resolve("huds/locked"));
        try {
            assumeTrue(locked.toFile().setReadable(false) && !Files.isReadable(locked));
            write(CONFIG, "{\"left\": " + LEFT_CLICK + "}");

            MigrationRunner.profileOpened(folder);

            assertFalse(read(CONFIG).contains("mouseBtns"));
            Path store = folder.resolve("oneconfig-migrations.json");
            assertFalse(Files.exists(store) && readFrom(store).contains("\"oneconfig\""));
        } finally {
            locked.toFile().setReadable(true);
        }
    }

    @Test
    void aShareCodeCannotBringALeftClickBack() {
        Tree theirs = Tree.tree("theirs");
        theirs.put(Properties.simple("bound", null, null, new OneConfigKeybind(null, new int[]{LEFT}, KeyModifiers.NONE, 0L, pressed -> true)));
        theirs.put(Properties.simple("empty", null, null, new OneConfigKeybind(null, new int[]{LEFT}, KeyModifiers.NONE, 0L, pressed -> true)));
        Tree mine = Tree.tree("mine");
        OneConfigKeybind bound = new OneConfigKeybind(new int[]{K}, null, KeyModifiers.NONE, 0L, pressed -> true);
        mine.put(Properties.simple("bound", null, null, bound));
        mine.put(Properties.simple("empty", null, null, null, OneConfigKeybind.class));

        ShareCodeResult.Success result = assertInstanceOf(ShareCodeResult.Success.class,
                ShareCodes.applyShareCode(mine, ShareCodes.toShareCode(theirs, "t:"), "t:"));

        assertEquals(Set.of("bound", "empty"), Set.copyOf(result.getSkipped()));
        assertArrayEquals(new int[]{K}, bound.getKeyCodes());
        assertNull(mine.getProp("empty").get());
    }

    @Test
    void onlySavedLeftClicksAreRemoved() throws IOException {
        String kept = "\"right\": " + bind(BIND, "\"mouseBtns\": [" + RIGHT + "]")
                + ", \"ctrlLeft\": " + bind(BIND, "\"mouseBtns\": [1], \"mods\": 2")
                + ", \"keyAndLeft\": " + bind(BIND, "\"keyCodes\": [75], \"mouseBtns\": [1]")
                + ", \"unsupportedKeyAndLeft\": " + bind(BIND, "\"keyCodes\": [\"key.keyboard.nonsense\"], \"mouseBtns\": [1]")
                + ", \"notInScreen\": " + bind(BindNotInScreen.class.getName(), "\"mouseBtns\": [1]")
                + ", \"hudToggleAllKeybind\": " + LEFT_CLICK
                + ", \"unbound\": {\"class\": \"" + BIND + "\"}"
                + ", \"missingMod\": {\"class\": \"gone.Type\", \"x\": null}, \"dotted.key\": [1, 2.5, null]";
        write(CONFIG, "{\"left\": " + LEFT_CLICK + ", \"page\": {\"left\": " + LEFT_CLICK + ", \"on\": true}, " + kept + "}");
        write("expected.json", "{\"page\": {\"on\": true}, " + kept + "}");
        write("huds/hud.json", "{\"visibility\": " + LEFT_CLICK + ", \"x\": 1}");

        MigrationRunner.profileOpened(folder);

        assertEquals(parsed("expected.json"), parsed(CONFIG));
        assertEquals(1, parsed("huds/hud.json").size());
    }

    @Test
    void readsEveryFormatConfigsAreSavedIn() throws IOException {
        write("a.toml", "x = 1\n[left]\nclass = \"" + BIND + "\"\nmouseBtns = [1]\n");
        write("b.yml", "x: 1\nleft:\n  class: " + BIND + "\n  mouseBtns: [1]\n");

        MigrationRunner.profileOpened(folder);

        assertFalse(read("a.toml").contains("mouseBtns"));
        assertTrue(read("a.toml").contains("x = 1"));
        assertFalse(read("b.yml").contains("mouseBtns"));
        assertTrue(read("b.yml").contains("x: 1"));
    }

    @Test
    void leavesOtherFilesAsTheyAre() throws IOException {
        String vanilla = "{\"minecraft\": {\"key.attack\": " + LEFT_CLICK + "}}";
        write(CompatSnapshotStore.FILE_NAME, vanilla);
        write(CompatSnapshotStore.BASELINE_FILE_NAME, vanilla);
        write("broken.json", "{\"left\": " + LEFT_CLICK);
        write("notes.txt", LEFT_CLICK);
        write("untouched.json", "{ \"right\":" + bind(BIND, "\"mouseBtns\": [3]") + "}");

        MigrationRunner.profileOpened(folder);

        assertEquals(vanilla, read(CompatSnapshotStore.FILE_NAME));
        assertEquals(vanilla, read(CompatSnapshotStore.BASELINE_FILE_NAME));
        assertEquals("{\"left\": " + LEFT_CLICK, read("broken.json"));
        assertEquals(LEFT_CLICK, read("notes.txt"));
        assertEquals("{ \"right\":" + bind(BIND, "\"mouseBtns\": [3]") + "}", read("untouched.json"));
    }

    @Test
    void runsOncePerProfile() throws IOException {
        MigrationRunner.profileOpened(folder);
        String later = "{\"left\": " + LEFT_CLICK + "}";
        write(CONFIG, later);

        MigrationRunner.profileOpened(folder);

        assertEquals(later, read(CONFIG));
    }

    @Test
    void aFolderOneConfigDidNotKnowIsResetWhenItsConfigRegisters() throws IOException {
        Path root = ConfigManager.profileDir("");
        Path nested = root.resolve("oc_left_click_unlisted");
        BindConfig config = new BindConfig("oc_left_click_unlisted/", ".json");
        try {
            Files.createDirectories(nested);
            writeTo(root.resolve(config.id), "{\"rebound\": " + LEFT_CLICK + ", \"volume\": 7}");
            writeTo(nested.resolve("sibling.json"), "{\"left\": " + LEFT_CLICK + "}");
            Files.createDirectories(nested.resolve("m"));
            for (String name : new String[]{"a.json", "m", "z.json"}) {
                if (!name.equals("m")) writeTo(nested.resolve(name), "{}");
                assumeTrue(nested.resolve(name).toFile().setReadable(false) && !Files.isReadable(nested.resolve(name)));
            }

            config.initialize(false);

            assertArrayEquals(new int[]{K}, config.rebound.getKeyCodes());
            assertNull(config.rebound.getMouseBtns());
            assertEquals(7, config.volume);
            assertFalse(readFrom(nested.resolve("sibling.json")).contains("mouseBtns"));
        } finally {
            ConfigManager.active().delete(config.id);
            for (String name : new String[]{"a.json", "m", "z.json", "sibling.json"}) Files.deleteIfExists(nested.resolve(name));
            Files.deleteIfExists(root.resolve(config.id));
            Files.deleteIfExists(nested);
        }
    }

    @Test
    void aFolderFirstUsedInANamedProfileIsResetInTheDefaultProfileToo() throws IOException {
        Path root = ConfigManager.profileDir("");
        BindConfig config = new BindConfig("oc_left_click_named/", ".json");
        Path nested = root.resolve("oc_left_click_named");
        try {
            Files.createDirectories(nested);
            writeTo(root.resolve(config.id), "{\"rebound\": " + LEFT_CLICK + ", \"volume\": 7}");

            ConfigManager.openProfile(PROFILE);
            config.initialize(false);
            ConfigManager.openProfile("");

            assertArrayEquals(new int[]{K}, config.rebound.getKeyCodes());
            assertNull(config.rebound.getMouseBtns());
            assertEquals(7, config.volume);
        } finally {
            ConfigManager.active().delete(config.id);
            Files.deleteIfExists(root.resolve(config.id));
            Files.deleteIfExists(nested);
        }
    }

    @Test
    void aLoadedConfigGetsItsDefaultWhenAnotherFileCouldNotBeRead() throws IOException {
        BindConfig config = new BindConfig("", ".json");
        ConfigManager.openProfile(PROFILE);
        config.initialize(false);
        config.rebound.setKeyCodes(null);
        config.rebound.setMouseBtns(new int[]{LEFT});
        write(config.id, "{\"rebound\": " + LEFT_CLICK + "}");
        write("locked.json", "{}");
        Path locked = folder.resolve("locked.json");
        assumeTrue(locked.toFile().setReadable(false) && !Files.isReadable(locked));
        Files.deleteIfExists(folder.resolve("oneconfig-migrations.json"));

        MigrationRunner.profileOpened(folder);
        ConfigManager.active().exists(config.id);

        assertArrayEquals(new int[]{K}, config.rebound.getKeyCodes());
        assertNull(config.rebound.getMouseBtns());
    }

    @Test
    void anUnreadableFileOfAnotherModDoesNotRepeatTheReset() throws IOException {
        Path root = ConfigManager.profileDir("");
        Path store = root.resolve("oneconfig-migrations.json");
        Path foreign = root.resolve("oc_left_click_unreadable.json");
        try {
            writeTo(foreign, "{}");
            assumeTrue(foreign.toFile().setReadable(false) && !Files.isReadable(foreign));
            Files.deleteIfExists(store);

            MigrationRunner.profileOpened(root);

            assertTrue(readFrom(store).contains("\"oneconfig\""));
        } finally {
            Files.deleteIfExists(foreign);
        }
    }

    private static String bind(String type, String inputs) {
        return "{\"class\": \"" + type + "\", " + inputs + "}";
    }

    private void write(String file, String text) throws IOException {
        writeTo(folder.resolve(file), text);
    }

    private String read(String file) throws IOException {
        return readFrom(folder.resolve(file));
    }

    private static void writeTo(Path file, String text) throws IOException {
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    private static String readFrom(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private UnmodifiableConfig parsed(String file) throws IOException {
        return JsonFormat.fancyInstance().createParser().parse(read(file));
    }

    private static void deleteProfiles() throws IOException {
        for (String profile : new String[]{PROFILE, OTHER_PROFILE}) {
            Path dir = ConfigManager.PROFILES_DIR.resolve(profile);
            if (!Files.exists(dir)) continue;
            try (Stream<Path> walk = Files.walk(dir)) {
                for (Path path : (Iterable<Path>) walk.sorted(Comparator.reverseOrder())::iterator) Files.delete(path);
            }
        }
    }

    private static final class BindConfig extends Config {
        @Keybind(title = "Rebound")
        OneConfigKeybind rebound = new OneConfigKeybind(new int[]{K}, null, KeyModifiers.NONE, 0L, pressed -> true);
        @Keybind(title = "Left by default")
        OneConfigKeybind leftByDefault = new OneConfigKeybind(null, new int[]{LEFT}, KeyModifiers.NONE, 0L, pressed -> true);
        @Keybind(title = "Unbound by default")
        OneConfigKeybind unboundByDefault = new OneConfigKeybind(null, null, KeyModifiers.NONE, 0L, pressed -> true);

        @Slider(title = "Volume")
        int volume = 3;

        private int[] loaded;

        // an initialized config is bound again on every later profile switch, so each has a file of its own
        private BindConfig(String folder, String extension) {
            super(folder + "oc_left_click_test_" + configs++ + extension, "Left Click Test", Category.OTHER);
        }

        @Override
        protected void onInitialized(Tree tree) {
            loaded = rebound.getKeyCodes();
        }
    }

    public static final class LeftClickPlatform implements CompatibilityPlatform {
        @Override
        public Keys keys() {
            return (Keys) Proxy.newProxyInstance(Keys.class.getClassLoader(), new Class<?>[]{Keys.class}, (proxy, method, args) -> {
                if (method.getName().equals("getMouseButtonLeft")) return LEFT;
                throw new UnsupportedOperationException(method.getName() + " is not available in tests");
            });
        }

        @Override
        public void displayChatMessage(Component text) {
        }

        @Override
        public Set<ModInfo> getMods() {
            return Set.of();
        }

        @Override
        public boolean isDevelopment() {
            return true;
        }

        @Override
        public String version() {
            return "test";
        }

        @Override
        public String loader() {
            return "test";
        }

        @Override
        public Options options() {
            throw new UnsupportedOperationException("no game options in tests");
        }

        @Override
        public long windowHandle() {
            return 0L;
        }

        @Override
        public int fps() {
            return 0;
        }

        @Override
        public String resolveComponent(Component component) {
            return component.toString();
        }

        @Override
        public Object wrapPlatformComponent(Object component) {
            return component;
        }
    }
}
