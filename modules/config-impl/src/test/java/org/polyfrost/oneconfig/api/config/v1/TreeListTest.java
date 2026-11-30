package org.polyfrost.oneconfig.api.config.v1;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class TreeListTest {
    public static class Layer {
        public float width = 2f;
    }

    private List<Layer> layers = new ArrayList<>(List.of(new Layer()));

    private TreeList<Layer> list(int min, int max) {
        Property<List<Layer>> prop = TreeList.property("layers", "Layers", null,
                () -> layers, value -> layers = value,
                Layer::new, (layer, index) -> Tree.tree("layer"),
                () -> new ArrayList<>(List.of(new Layer())));
        prop.addMetadata("min", min);
        prop.addMetadata("max", max);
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
}
