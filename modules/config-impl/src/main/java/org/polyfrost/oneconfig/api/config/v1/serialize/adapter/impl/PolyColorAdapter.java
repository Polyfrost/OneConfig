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

package org.polyfrost.oneconfig.api.config.v1.serialize.adapter.impl;

import org.polyfrost.compose.render.PolyColor;
import org.polyfrost.oneconfig.api.config.v1.serialize.adapter.Adapter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PolyColorAdapter extends Adapter<PolyColor, Object> {
    @Override
    public Object serialize(PolyColor in) {
        if (!in.getChroma() && !in.getGradientEnabled()) {
            return rgba(in.getRawArgb());
        }

        Map<String, Object> out = new HashMap<>();
        out.put("rgba", rgba(in.getRawArgb()));
        if (in.getChroma()) {
            out.put("chroma", true);
            out.put("chromaSpeed", in.getChromaSpeed());
        }
        if (in.getGradientEnabled()) {
            out.put("gradient", rgba(in.getGradientArgb()));
        }
        return out;
    }

    @Override
    public PolyColor deserialize(Object in) {
        if (in instanceof Map<?, ?> map) {
            PolyColor color = deserialize(map.get("rgba"));
            Object speed = map.get("chromaSpeed");
            PolyColor out = color.withChroma(
                    Boolean.TRUE.equals(map.get("chroma")),
                    speed instanceof Number number ? number.floatValue() : color.getChromaSpeed()
            );
            Object gradient = map.get("gradient");
            if (gradient != null) {
                out = out.withGradient(true, deserialize(gradient).getRawArgb());
            }
            return out;
        }
        if (in instanceof int[] color) {
            return PolyColor.Companion.rgba(color[0], color[1], color[2], color[3]);
        }
        if (in instanceof List<?> color) {
            return PolyColor.Companion.rgba(
                    ((Number) color.get(0)).intValue(),
                    ((Number) color.get(1)).intValue(),
                    ((Number) color.get(2)).intValue(),
                    ((Number) color.get(3)).intValue()
            );
        }
        if (in instanceof Number number) {
            int argb = (int) number.longValue();
            return PolyColor.Companion.rgba((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >> 24) & 0xFF);
        }
        if (in instanceof String hex) {
            return PolyColor.Companion.hex(hex);
        }
        throw new IllegalArgumentException("Unsupported PolyColor value: " + in);
    }

    @Override
    public Class<PolyColor> getTargetClass() {
        return PolyColor.class;
    }

    @Override
    public Class<Object> getOutputClass() {
        return Object.class;
    }

    private static int[] rgba(int argb) {
        return new int[]{
                (argb >> 16) & 0xFF,
                (argb >> 8) & 0xFF,
                argb & 0xFF,
                (argb >> 24) & 0xFF
        };
    }
}
