package org.polyfrost.oneconfig.internal.legacy.chat;

//? if = 1.8.9 {
/*import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MutableComponentTest {
    @Test
    void iteratedPartsInheritStyleSetAfterAppending() {
        MutableComponent message = Component.empty()
                .append(Component.literal("a").append(Component.literal("b").withStyle(ChatFormatting.BOLD)))
                .withStyle(ChatFormatting.RED);

        List<String> parts = new ArrayList<>();
        for (net.minecraft.network.chat.Component part : message) {
            parts.add(part.getStyle().asString() + part.getContent());
        }

        assertEquals(List.of("§ca", "§c§lb"), parts);
    }
}
*///?}
