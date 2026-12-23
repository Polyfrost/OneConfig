package org.polyfrost.oneconfig.internal.ui.components.effect;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.ui.v1.catalog.EffectCatalogKt;
import org.polyfrost.oneconfig.internal.ui.api.settings.EffectListOptionData;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class EffectIdTest {
    @Test
    void namespacesBareIdsAndKeepsModdedOnes() {
        assertEquals("minecraft:speed", EffectCatalogKt.normalizeEffectId(" Speed "));
        assertEquals("minecraft:speed", EffectCatalogKt.normalizeEffectId("minecraft:speed"));
        assertEquals("example:rage", EffectCatalogKt.normalizeEffectId("example:rage"));
        assertEquals("", EffectCatalogKt.normalizeEffectId("  "));
    }

    @Test
    void normalizesBlankDuplicateAndBareIdsWithoutReordering() {
        assertEquals(
            List.of("minecraft:speed", "example:rage"),
            EffectCatalogKt.normalizeEffectIds(List.of("speed", "", "minecraft:speed", "example:rage"))
        );
    }

    @Test
    void optionDataNamespacesStoredIds() {
        Property<String[]> property = Properties.simple(
            "effects",
            "Effects",
            null,
            new String[]{"speed", "minecraft:speed", "example:rage"},
            String[].class
        );
        EffectListOptionData data = new EffectListOptionData(property);

        assertEquals(List.of("minecraft:speed", "example:rage"), data.ids());

        data.setIds(List.of("night_vision", "minecraft:haste"));
        assertArrayEquals(new String[]{"minecraft:night_vision", "minecraft:haste"}, property.get());
    }
}
