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

package org.polyfrost.oneconfig.internal.legacy.chat;

//? if = 1.8.9 {
/*import dev.deftu.textile.minecraft.MCTextStyle;
import dev.deftu.textile.minecraft.TextColors;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ComponentTest {
    private final MutableComponent redParent = Component.literal("a").withStyle(ChatFormatting.RED).append(Component.literal("b"));

    @Test
    void siblingsInheritStyleWhenFlattened() {
        assertEquals(List.of(TextColors.RED, TextColors.RED), this.redParent.asTextile().getSiblings().stream().map(sibling -> MCTextStyle.from(sibling.getStyle()).getColor()).toList());
    }

    @Test
    void formattedStringResetsAfterEverySegment() {
        assertEquals("§ca§r§cb§r", this.redParent.getFormattedString());
        assertEquals("a§r", Component.literal("a").getFormattedString());
    }
}
*///?}
