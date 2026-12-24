package org.polyfrost.oneconfig.api.config.v1;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.json.JsonFormat;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.annotations.Keybind;
import org.polyfrost.oneconfig.api.config.v1.annotations.Slider;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

class MenuLockingKeybindResetTest {
    private static final String PROFILE = "oc_test_left_click";
    private static final String OTHER_PROFILE = "oc_test_left_click_other";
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
        Files.createDirectories(folder);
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
    void onlySavedLeftClicksAreReset() throws IOException {
        String id = "oc_left_click_kinds.json";
        write(id, "{\"left\": " + LEFT_CLICK + ", \"page\": {\"left\": " + LEFT_CLICK + "}"
                + ", \"entries\": [{\"left\": " + LEFT_CLICK + "}]"
                + ", \"right\": " + bind(BIND, "\"mouseBtns\": [" + RIGHT + "]")
                + ", \"ctrlLeft\": " + bind(BIND, "\"mouseBtns\": [1], \"mods\": 2")
                + ", \"keyAndLeft\": " + bind(BIND, "\"keyCodes\": [74], \"mouseBtns\": [1]")
                + ", \"notInScreen\": " + LEFT_CLICK + "}");
        List<Entry> entries = new ArrayList<>();
        Tree tree = Tree.tree(id);
        tree.put(saved("left"), saved("right"), saved("ctrlLeft"), saved("keyAndLeft"), Tree.tree("page").put(saved("left")));
        tree.put(Properties.simple("notInScreen", null, null, new BindNotInScreen(new int[]{K}, null, KeyModifiers.NONE, 0L, pressed -> true)));
        tree.put(TreeList.property("entries", null, null, () -> entries, value -> {
            List<Entry> copy = new ArrayList<>(value);
            entries.clear();
            entries.addAll(copy);
        }, Entry::new, (entry, index) -> Tree.tree().put(entry.left)));
        ConfigManager.openProfile(PROFILE);
        try {
            ConfigManager.active().register(tree);

            assertArrayEquals(new int[]{K}, bindOf(tree, "left").getKeyCodes());
            assertNull(bindOf(tree, "left").getMouseBtns());
            assertArrayEquals(new int[]{K}, bindOf((Tree) tree.get("page"), "left").getKeyCodes());
            assertEquals(1, entries.size());
            assertArrayEquals(new int[]{K}, entries.get(0).left.get().getKeyCodes());
            assertNull(entries.get(0).left.get().getMouseBtns());
            assertArrayEquals(new int[]{RIGHT}, bindOf(tree, "right").getMouseBtns());
            assertArrayEquals(new int[]{LEFT}, bindOf(tree, "ctrlLeft").getMouseBtns());
            assertArrayEquals(new int[]{LEFT}, bindOf(tree, "keyAndLeft").getMouseBtns());
            assertArrayEquals(new int[]{LEFT}, bindOf(tree, "notInScreen").getMouseBtns());
        } finally {
            ConfigManager.active().unregister(id);
        }
    }

    @Test
    void savesTheResetInEveryFormatAndOnlyInTheFileOfTheConfig() throws IOException {
        String others = "{ \"left\":" + LEFT_CLICK + "}";
        write("other.json", others);
        for (String extension : new String[]{".json", ".toml", ".yml"}) {
            BindConfig config = new BindConfig("", extension);
            write(config.id, extension.equals(".json") ? "{\"unboundByDefault\": " + LEFT_CLICK + "}"
                    : extension.equals(".toml") ? "[unboundByDefault]\nclass = \"" + BIND + "\"\nmouseBtns = [1]\n"
                    : "unboundByDefault:\n  class: " + BIND + "\n  mouseBtns: [1]\n");
            ConfigManager.openProfile(PROFILE);

            config.initialize(false);

            assertFalse(config.unboundByDefault.isBound());
            Tree saved = ConfigManager.active().load(config.id);
            assertFalse(bindOf(saved, "unboundByDefault").isBound());
        }
        assertEquals(others, read("other.json"));
    }

    @Test
    void writesOnlyTheConfigAndItsMarkerNextToTheOtherMigrations() throws IOException {
        String id = "huds/oc_left_click_paths.json";
        String store = "oneconfig-migrations.json";
        Files.createDirectories(folder.resolve("huds"));
        write(id, "{\"left\": " + LEFT_CLICK + "}");
        write("huds/other.json", "{\"left\": " + LEFT_CLICK + "}");
        write("other.json", "{\"left\": " + LEFT_CLICK + "}");
        write("notes.txt", LEFT_CLICK);
        write(store, "{\"othermod\": 3, \"badmod\": \"x\"}");
        ConfigManager.openProfile(PROFILE);
        Tree tree = Tree.tree(id);
        tree.put(saved("left"));
        Map<String, String> expected = contents();
        try {
            ConfigManager.active().register(tree);

            Map<String, String> actual = contents();
            assertFalse(actual.get(id).contains("mouseBtns"));
            assertEquals(JsonFormat.fancyInstance().createParser().parse("{\"othermod\": 3, \"badmod\": \"x\", \"oneconfig:left-click:" + id + "\": 1}"), parsed(store));
            for (String written : new String[]{id, store}) {
                expected.remove(written);
                actual.remove(written);
            }
            assertEquals(expected, actual);
        } finally {
            ConfigManager.active().unregister(id);
        }
    }

    private Map<String, String> contents() throws IOException {
        Map<String, String> out = new HashMap<>();
        try (Stream<Path> walk = Files.walk(folder)) {
            for (Path path : (Iterable<Path>) walk.filter(Files::isRegularFile)::iterator) {
                out.put(folder.relativize(path).toString().replace('\\', '/'), readFrom(path));
            }
        }
        return out;
    }

    @Test
    void aConfigIsResetOnceInEachProfile() throws IOException {
        BindConfig config = new BindConfig("", ".json");
        String left = "{\"rebound\": " + LEFT_CLICK + "}";
        write(config.id, left);
        writeTo(ConfigManager.PROFILES_DIR.resolve(OTHER_PROFILE).resolve(config.id), left);
        ConfigManager.openProfile(PROFILE);
        config.initialize(false);
        assertArrayEquals(new int[]{K}, config.rebound.getKeyCodes());

        ConfigManager.openProfile(OTHER_PROFILE);
        assertArrayEquals(new int[]{K}, config.rebound.getKeyCodes());
        write(config.id, left);
        ConfigManager.openProfile(PROFILE);

        assertArrayEquals(new int[]{LEFT}, config.rebound.getMouseBtns());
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

    private static Property<OneConfigKeybind> saved(String id) {
        return Properties.simple(id, null, null, new OneConfigKeybind(new int[]{K}, null, KeyModifiers.NONE, 0L, pressed -> true));
    }

    private static OneConfigKeybind bindOf(Tree tree, String id) {
        return (OneConfigKeybind) tree.getProp(id).get();
    }

    private static final class Entry {
        final Property<OneConfigKeybind> left = saved("left");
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
