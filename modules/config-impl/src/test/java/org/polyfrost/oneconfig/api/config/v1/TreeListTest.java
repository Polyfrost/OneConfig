package org.polyfrost.oneconfig.api.config.v1;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.serialize.impl.NightConfigSerializer;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TreeListTest {
    public static class Layer {
        public float width = 2f;
    }

    private List<Layer> layers = new ArrayList<>(List.of(new Layer()));

    private TreeList<Layer> list(int min, int max) {
        Property<List<Layer>> prop = TreeList.property("layers", "Layers", null,
                () -> layers, value -> layers = value,
                Layer::new, (layer, index) -> Tree.tree("layer").put(
                        Properties.functional(() -> layer.width, value -> layer.width = value, "width", null, null, Float.class)),
                () -> new ArrayList<>(List.of(new Layer())));
        prop.addMetadata("min", min);
        prop.addMetadata("max", max);
        // the property holds a list of layers
        @SuppressWarnings("unchecked")
        TreeList<Layer> list = (TreeList<Layer>) TreeList.of(prop);
        return list;
    }

    @Test
    void addAndRemoveStayWithinTheLimits() {
        TreeList<Layer> list = list(1, 2);
        assertTrue(list.add());
        assertFalse(list.add());
        assertEquals(2, layers.size());
        assertTrue(list.remove(0));
        assertFalse(list.remove(0));
        assertEquals(1, layers.size());
    }

    @Test
    void aListSwappedOutsideThePropertyIsNoticed() {
        TreeList<Layer> list = list(0, 8);
        AtomicInteger changes = new AtomicInteger();
        list.addListener(changes::incrementAndGet);
        list.pollChanges();
        changes.set(0);

        assertFalse(list.pollChanges());
        layers = new ArrayList<>(List.of(new Layer(), new Layer()));
        assertTrue(list.pollChanges());
        assertFalse(list.pollChanges());
        assertEquals(1, changes.get());

        // going through the property tells the listeners itself, so polling has nothing left to report
        list.add();
        assertEquals(2, changes.get());
        assertFalse(list.pollChanges());
    }

    @Test
    void entriesFromAFileAreReadAsTheEntryClassOnly() {
        TreeList<Layer> list = list(0, 8);
        Map<String, Object> saved = new HashMap<>();
        saved.put("class", "java.lang.ProcessBuilder");
        saved.put("width", 5f);
        list.getProperty().setAs(List.of(saved, "not an entry"));
        assertEquals(1, layers.size());
        assertInstanceOf(Layer.class, layers.get(0));
        assertEquals(5f, layers.get(0).width);
    }

    @Test
    void aListWithoutEntriesIsStillChecked() {
        TreeList<Layer> list = list(0, 8);
        list.getProperty().setAs(List.of("not an entry"));
        assertTrue(layers.isEmpty());
    }

    public static class Shape {
        public float width = 2f;
        public Color color = Color.WHITE;
        public int hidden = 7;
    }

    static class CanaryFlag {
        static boolean loaded;
    }

    public static class Canary {
        static {
            CanaryFlag.loaded = true;
        }
    }

    private List<Shape> shapes = new ArrayList<>();

    private Property<List<Shape>> shapesProperty() {
        return TreeList.property("shapes", "Shapes", null, () -> shapes, value -> shapes = value,
                Shape::new, (shape, index) -> Tree.tree("shape").put(
                        Properties.functional(() -> shape.width, value -> shape.width = value, "width", null, null, Float.class),
                        Tree.tree("look").put(Properties.functional(() -> shape.color, value -> shape.color = value, "color", null, null, Color.class))));
    }

    @Test
    void entriesSurviveAFileRoundTrip() {
        Shape shape = new Shape();
        shape.width = 0f;
        shape.color = new Color(10, 20, 30, 40);
        shape.hidden = 9;
        shapes.add(shape);
        Property<List<Shape>> prop = shapesProperty();
        String file = NightConfigSerializer.YAML.serialize(Tree.tree("test.yml").put(prop));

        shapes = new ArrayList<>();
        prop.setAs(NightConfigSerializer.YAML.deserialize(file).getProp("shapes").get());
        Shape read = shapes.get(0);
        assertEquals(0f, read.width);
        assertEquals(new Color(10, 20, 30, 40), read.color);
        assertEquals(7, read.hidden);
    }

    @Test
    void entriesSurviveAShareCodeIntoAnEmptyList() {
        Shape shape = new Shape();
        shape.width = 0f;
        shapes.add(shape);
        Property<List<Shape>> prop = shapesProperty();
        Tree tree = Tree.tree("test").put(prop);
        String code = ShareCodes.toShareCode(tree, "t:");

        shapes = new ArrayList<>();
        assertTrue(ShareCodes.applyShareCode(tree, code, "t:").isSuccess());
        assertEquals(1, shapes.size());
        assertEquals(0f, shapes.get(0).width);
    }

    @Test
    void nestedValuesCantPickTheClassToCreate() {
        Map<String, Object> color = new HashMap<>();
        color.put("class", Canary.class.getName());
        color.put("value", List.of(1, 2, 3, 4));
        Map<String, Object> saved = new HashMap<>();
        saved.put("look", Map.of("color", color));
        shapesProperty().setAs(List.of(saved));
        assertFalse(CanaryFlag.loaded);
        assertEquals(new Color(1, 2, 3, 4), shapes.get(0).color);
    }

    public static class WideLayer extends Layer {
    }

    @Test
    void entriesOfAnotherSubclassSurviveAnAdd() {
        Layer plain = new Layer();
        layers = new ArrayList<>(List.of(plain));
        Property<List<Layer>> prop = TreeList.property("layers", "Layers", null,
                () -> layers, value -> layers = value, WideLayer::new, (layer, index) -> Tree.tree("layer"));
        assertTrue(TreeList.of(prop).add());
        assertEquals(2, layers.size());
        assertSame(plain, layers.get(0));
        assertInstanceOf(WideLayer.class, layers.get(1));
    }
}
