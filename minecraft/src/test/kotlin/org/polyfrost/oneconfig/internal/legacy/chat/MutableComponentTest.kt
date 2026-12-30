package org.polyfrost.oneconfig.internal.legacy.chat

//? if = 1.8.9 {
/*import org.junit.jupiter.api.Test

import org.junit.jupiter.api.Assertions.assertEquals

class MutableComponentTest {
    @Test
    fun iteratedPartsInheritStyleSetAfterAppending() {
        val message = Component.empty()
                .append(Component.literal("a").append(Component.literal("b").withStyle(ChatFormatting.BOLD)))
                .withStyle(ChatFormatting.RED)

        val parts = ArrayList<String>()
        for (part in message) {
            parts.add(part.style.asString() + part.content)
        }

        assertEquals(listOf("§ca", "§c§lb"), parts)
    }
}
*///?}
