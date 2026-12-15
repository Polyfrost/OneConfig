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

package org.polyfrost.oneconfig.api.platform.v1;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The local account and the players around it.
 * <p>
 * The {@code display} variants are what UIs should show. Other mods can change them, so use the
 * plain variants for anything that is looked up or compared.
 */
public interface PlayerPlatform {
    String name();

    UUID uuid();

    default String displayName() {
        return name();
    }

    /** The location of the skin texture the game has loaded for this player, or null if it has none yet. */
    @Nullable
    String skinTexture(UUID id);

    @Nullable
    default String displaySkinTexture(UUID id) {
        return skinTexture(id);
    }

    /** Whether the game draws this player with the slim arm model. */
    boolean slimSkin(UUID id);

    default boolean displaySlimSkin(UUID id) {
        return slimSkin(id);
    }

    /** The location of the cape texture the game has loaded for this player, or null if it has none. */
    @Nullable
    String capeTexture(UUID id);

    @Nullable
    default String displayCapeTexture(UUID id) {
        return capeTexture(id);
    }

    /** Whether UIs should use the display skin and cape even where they would otherwise load the player's skin themselves. */
    default boolean overridesSkin(UUID id) {
        return false;
    }

    /** Changes whenever a display value may have changed, so UIs know to read them again. */
    default int revision() {
        return 0;
    }
}
