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

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.exceptions.SerializationException;
import org.polyfrost.oneconfig.api.config.v1.serialize.ObjectSerializer;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

public class ObjectSerializerTest {
    private final ObjectSerializer objectSerializer = ObjectSerializer.INSTANCE;

    @Test
    public void testSerializePrimitives() {
        Object intTest = objectSerializer.serialize(42, false, false);
        assertInstanceOf(Integer.class, intTest);
        assertEquals(42, intTest);

        Object longTest = objectSerializer.serialize(42L, false, false);
        assertInstanceOf(Long.class, longTest);
        assertEquals(42L, longTest);

        Object floatTest = objectSerializer.serialize(42.69f, false, false);
        assertInstanceOf(Float.class, floatTest);
        assertEquals(42.69f, floatTest);

        Object doubleTest = objectSerializer.serialize(42.69, false, false);
        assertInstanceOf(Double.class, doubleTest);
        assertEquals(42.69, doubleTest);

        Object booleanTest = objectSerializer.serialize(true, false, false);
        assertInstanceOf(Boolean.class, booleanTest);
        assertEquals(true, booleanTest);

        Object stringTest = objectSerializer.serialize("test", false, false);
        assertInstanceOf(String.class, stringTest);
        assertEquals("test", stringTest);
    }

    @Test
    public void dontSerializeBullshit() {
        assertNull(ObjectSerializer.INSTANCE.serialize((Runnable) () -> System.out.println("I'm a runnable!"), true, true));

    }

    @Test
    public void testSerializePrimitiveArrays() {
        int[] pArray = new int[]{1, 2, 3, 4, 5};
        Integer[] array = new Integer[]{1, 2, 3, 4, 5};

        Object actuallyFuckingWorks = objectSerializer.serialize(array, false, false);
        assertInstanceOf(Integer[].class, actuallyFuckingWorks);
        assertArrayEquals(array, (Integer[]) actuallyFuckingWorks);


        Object canDoPrimitivesNoBoxing = objectSerializer.serialize(pArray, false, false);
        assertInstanceOf(int[].class, canDoPrimitivesNoBoxing);
        assertArrayEquals(pArray, (int[]) canDoPrimitivesNoBoxing);

        Object getBoxPrimitives = objectSerializer.serialize(pArray, false, true);
        assertInstanceOf(Integer[].class, getBoxPrimitives);
        assertArrayEquals(array, (Integer[]) getBoxPrimitives);

        Object settingBoxOnAlreadyBoxedDoesNothing = objectSerializer.serialize(array, false, true);
        assertInstanceOf(Integer[].class, settingBoxOnAlreadyBoxedDoesNothing);
        assertArrayEquals(array, (Integer[]) settingBoxOnAlreadyBoxedDoesNothing);

        Object willMakeAListEvenIfBoxIsFalse = objectSerializer.serialize(array, true, false);
        assertInstanceOf(List.class, willMakeAListEvenIfBoxIsFalse);
        assertEquals(Arrays.asList(array), willMakeAListEvenIfBoxIsFalse);
    }

    @Test
    @SuppressWarnings("unchecked") // the assertions above each cast establish that it is a map
    public void testColor() {
        Color color = new Color(20, 55, 3, 100);
        Object colorTest = objectSerializer.serialize(color, false);
        assertInstanceOf(HashMap.class, colorTest);
        assertTrue(((HashMap<?, ?>) colorTest).containsKey("value"));
        assertInstanceOf(int[].class, ((HashMap<?, ?>) colorTest).get("value"));
        assertTrue(((HashMap<?, ?>) colorTest).containsKey("class"));
        assertInstanceOf(String.class, ((Map<?, ?>) colorTest).get("class"));
        assertEquals("java.awt.Color", ((HashMap<?, ?>) colorTest).get("class"));
        assertArrayEquals(new int[]{20, 55, 3, 100}, (int[]) ((HashMap<?, ?>) colorTest).get("value"));

        Object deserializedColor = objectSerializer.deserialize((Map<String, Object>) colorTest);
        assertInstanceOf(Color.class, deserializedColor);
        assertEquals(color, deserializedColor);
    }

    // custom object with no registered adapter
    @Test
    @SuppressWarnings("unchecked") // the assertions above each cast establish that it is a map
    public void testObject() {
        Dimension dimension = new Dimension(10, 20);
        Object dimensionTest = objectSerializer.serialize(dimension, false, false);
        assertInstanceOf(HashMap.class, dimensionTest);
        assertTrue(((HashMap<?, ?>) dimensionTest).containsKey("class"));
        assertInstanceOf(String.class, ((Map<?, ?>) dimensionTest).get("class"));
        assertEquals("java.awt.Dimension", ((HashMap<?, ?>) dimensionTest).get("class"));
        assertTrue(((HashMap<?, ?>) dimensionTest).containsKey("width"));
        assertInstanceOf(Integer.class, ((HashMap<?, ?>) dimensionTest).get("width"));
        assertEquals(10, ((HashMap<?, ?>) dimensionTest).get("width"));
        assertTrue(((HashMap<?, ?>) dimensionTest).containsKey("height"));
        assertInstanceOf(Integer.class, ((HashMap<?, ?>) dimensionTest).get("height"));
        assertEquals(20, ((HashMap<?, ?>) dimensionTest).get("height"));

        // without the declared type the stored class name alone must not decide what gets built
        assertSame(dimensionTest, objectSerializer.deserialize((Map<String, Object>) dimensionTest));
        assertThrows(SerializationException.class, () -> objectSerializer.deserialize((Map<String, Object>) dimensionTest, Color.class));

        Object deserializedDimension = objectSerializer.deserialize((Map<String, Object>) dimensionTest, Dimension.class);
        assertInstanceOf(Dimension.class, deserializedDimension);
        assertEquals(dimension, deserializedDimension);
    }

    @Test
    public void testSerializePrimitiveMap() {
        Map<String, Integer> map = new HashMap<>();
        map.put("test1", 1);
        map.put("test2", 2);
        map.put("test3", 3);
        Object mapTest = objectSerializer.serialize(map, true, false);
        assertInstanceOf(Map.class, mapTest);
        assertEquals(map, mapTest);
    }

    @Test
    public void testMapSerialization() {
        Map<String, Object> map = new HashMap<>();
        map.put("dimension", new Dimension(10, 20));
        map.put("color", new Color(20, 30, 40, 50));
        Object mapTest = objectSerializer.serialize(map, true, false);
        assertInstanceOf(Map.class, mapTest);

        assertTrue(((Map<?, ?>) mapTest).containsKey("dimension"));
        Object mapDimension = ((Map<?, ?>) mapTest).get("dimension");
        assertInstanceOf(Map.class, mapDimension);
        assertTrue(((Map<?, ?>) mapDimension).containsKey("class"));
        assertInstanceOf(String.class, ((Map<?, ?>) mapDimension).get("class"));
        assertEquals("java.awt.Dimension", ((Map<?, ?>) mapDimension).get("class"));
        assertTrue(((Map<?, ?>) mapDimension).containsKey("width"));
        assertInstanceOf(Integer.class, ((Map<?, ?>) mapDimension).get("width"));
        assertEquals(10, ((Map<?, ?>) mapDimension).get("width"));
        assertTrue(((Map<?, ?>) mapDimension).containsKey("height"));
        assertInstanceOf(Integer.class, ((Map<?, ?>) mapDimension).get("height"));
        assertEquals(20, ((Map<?, ?>) mapDimension).get("height"));

        assertTrue(((Map<?, ?>) mapTest).containsKey("color"));
        Object mapColor = ((Map<?, ?>) mapTest).get("color");
        assertInstanceOf(Map.class, mapColor);
        assertTrue(((Map<?, ?>) mapColor).containsKey("class"));
        assertInstanceOf(String.class, ((Map<?, ?>) mapColor).get("class"));
        assertEquals("java.awt.Color", ((Map<?, ?>) mapColor).get("class"));
        assertTrue(((Map<?, ?>) mapColor).containsKey("value"));
        assertInstanceOf(int[].class, ((Map<?, ?>) mapColor).get("value"));
        assertArrayEquals(new int[]{20, 30, 40, 50}, (int[]) ((Map<?, ?>) mapColor).get("value"));
    }

    @Test
    @SuppressWarnings("unchecked") // the assertions above each cast establish that it is a map
    public void testEnum() {
        Object enumTest = objectSerializer.serialize(TestEnum.TEST1, false, false);
        assertInstanceOf(HashMap.class, enumTest);
        assertTrue(((HashMap<?, ?>) enumTest).containsKey("value"));
        assertInstanceOf(String.class, ((HashMap<?, ?>) enumTest).get("value"));
        assertEquals("TEST1", ((HashMap<?, ?>) enumTest).get("value"));
        assertTrue(((HashMap<?, ?>) enumTest).containsKey("class"));
        assertEquals(TestEnum.class.getName(), ((HashMap<?, ?>) enumTest).get("class"));

        Object deserializedEnum = objectSerializer.deserialize((Map<String, Object>) enumTest);
        assertInstanceOf(TestEnum.class, deserializedEnum);
        assertEquals(TestEnum.TEST1, deserializedEnum);
    }

    @Test
    @SuppressWarnings("unchecked") // the assertions above each cast establish that it is a map
    public void testEnumWithBody() {
        Object test = objectSerializer.serialize(BodyEnum.WITH_BODY, false, false);
        assertInstanceOf(HashMap.class, test);
        assertEquals(BodyEnum.class.getName(), ((HashMap<?, ?>) test).get("class"));
        assertEquals("WITH_BODY", ((HashMap<?, ?>) test).get("value"));
        assertEquals(BodyEnum.WITH_BODY, objectSerializer.deserialize((Map<String, Object>) test));
    }

    @Test
    public void testNull() {
        Object nullTest = objectSerializer.serialize(null, false, false);
        assertNull(nullTest);

        Object deserializedNull = objectSerializer.deserialize(null);
        assertNull(deserializedNull);
    }

    @Test
    public void testOverwriteList() {
        List<String> self = new ArrayList<>(Arrays.asList("a", "b"));
        List<String> input = new ArrayList<>(Arrays.asList("c", "d", "e"));

        assertSame(self, ObjectSerializer.overwrite(self, input));
        assertEquals(input, self);
        assertFalse(self.contains(null));

        ObjectSerializer.overwrite(self, new ArrayList<>(List.of("f")));
        assertEquals(List.of("f"), self);
    }

    @Test
    public void testOverwriteMap() {
        Map<String, String> self = new HashMap<>();
        self.put("a", "1");
        Map<String, String> input = new HashMap<>();
        input.put("b", "2");
        input.put("c", "3");

        assertSame(self, ObjectSerializer.overwrite(self, input));
        assertEquals(input, self);
    }

    @Test
    public void testSerializeComplexCollectionFirstElement() {
        List<Dimension> in = Arrays.asList(new Dimension(1, 2), new Dimension(3, 4));

        Object[] asArray = (Object[]) objectSerializer.serialize(in, false, false);
        for (Object element : asArray) {
            assertInstanceOf(Map.class, element, "every element must be serialized, not just the tail");
        }
        assertEquals("java.awt.Dimension", ((Map<?, ?>) asArray[0]).get("class"));

        List<?> asList = (List<?>) objectSerializer.serialize(in, true, false);
        for (Object element : asList) {
            assertInstanceOf(Map.class, element, "every element must be serialized, not just the tail");
        }
        assertEquals("java.awt.Dimension", ((Map<?, ?>) asList.get(0)).get("class"));
    }

    @Test
    public void testDontSerializeLambdas() {
        assertNull(objectSerializer.serialize((TestCallback) () -> "hi", false, false));
    }

    interface TestCallback {
        String call();
    }

    enum TestEnum {
        TEST1
    }

    enum BodyEnum {
        WITH_BODY {
            @Override
            String describe() {
                return "body";
            }
        };

        abstract String describe();
    }

    // as Hotwire does for the classes of a mod it runs as a copy, which are gone after a restart
    @Test
    @SuppressWarnings("unchecked") // a serialized object is a map by its field names
    public void classesAreSavedUnderTheNamesTheyAreFoundByLater() {
        Function<Class<?>, String> savedName = ObjectSerializer.savedName;
        Function<String, Class<?>> runningClass = ObjectSerializer.runningClass;
        ObjectSerializer.savedName = type -> type == Renamed.class ? "own.Renamed"
                : type == RenamedMode.class ? "own.RenamedMode" : savedName.apply(type);
        ObjectSerializer.runningClass = name -> name.equals("own.Renamed") ? Renamed.class
                : name.equals("own.RenamedMode") ? RenamedMode.class : runningClass.apply(name);
        try {
            Renamed in = new Renamed();
            in.mode = RenamedMode.FAST;

            Map<String, Object> saved = (Map<String, Object>) objectSerializer.serialize(in, false, false);

            assertEquals("own.Renamed", saved.get("class"));
            assertEquals("own.RenamedMode", ((Map<String, Object>) saved.get("mode")).get("class"));
            assertEquals(RenamedMode.FAST, ((Renamed) objectSerializer.deserialize(saved, Renamed.class)).mode);
        } finally {
            ObjectSerializer.savedName = savedName;
            ObjectSerializer.runningClass = runningClass;
        }
    }

    private enum RenamedMode {
        SLOW,
        // with a body, so it has a class of its own
        FAST {
        }
    }

    private static final class Renamed {
        RenamedMode mode = RenamedMode.SLOW;
    }
}
