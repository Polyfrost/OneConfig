package org.polyfrost.oneconfig.internal.ui.api.settings;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DropdownOptionDataTest {
    @Test
    void blankLabelsKeepTheirPositionAlongsideValues() {
        Property<String> property = Properties.simple("preset", "Preset", null, "a", String.class);
        property.addMetadata("options", List.of("Red", "", "Blue", "Label Off"));
        property.addMetadata("optionValues", List.of("a", "b", "c", "off"));
        DropdownOptionData data = new DropdownOptionData(property);

        assertEquals(List.of("Red", "", "Blue", "Label Off"), data.getOptions());
        assertEquals(List.of("a", "b", "c", "off"), data.getOptionValues());
    }
}
