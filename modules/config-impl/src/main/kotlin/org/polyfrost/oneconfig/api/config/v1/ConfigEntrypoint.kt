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

package org.polyfrost.oneconfig.api.config.v1

/**
 * Lets a mod provide its own OneConfig layout, which replaces the one OneConfig would otherwise extract
 * from the mod's original config screen (YACL, Cloth Config, MidnightLib, ...). The original screen stays
 * reachable from the "open original" button.
 *
 * A mod provides one by naming an implementation under the {@value #ENTRYPOINT} entrypoint of its
 * `fabric.mod.json`. The class is only loaded when OneConfig is installed, so this can be a
 * `compileOnly` dependency.
 */
public fun interface ConfigEntrypoint {

    /**
     * Called once after every mod has initialized. Create your [Config] instances here. Configs whose class is
     * in your mod (or a mod nested in its jar) belong to it automatically if they were created before this returns. Any other
     * config, such as one whose class is in a library, must be passed to [Context.register].
     *
     * If none of its configs ends up registered, because this registered none, threw before registering any,
     * or every one failed to initialize, OneConfig extracts the original screen as if there were no entrypoint.
     * A config whose constructor throws out of this method is discarded. If you catch that exception yourself,
     * OneConfig cannot tell and still initializes the half-built config, so let it propagate instead.
     */
    public fun registerConfigs(context: Context)

    /**
     * Information about, and actions for, the mod whose entrypoint is being called.
     * Meant to be used while [registerConfigs] runs. A config registered after it returns logs a
     * warning, and is ignored if OneConfig already fell back to extracting the original screen.
     */
    public interface Context {
        /**
         * The id of the mod that provides this entrypoint
         */
        public fun modId(): String

        /**
         * Marks the config as belonging to this mod, so it gets the "open original" button. Only needed for
         * configs whose class is not in this mod, such as one from a library, whenever they were created
         *
         * @return the config, for chaining
         */
        public fun <T : Config> register(config: T): T

        /**
         * Replaces how the "open original" button opens this mod's original config screen.
         * By default, it opens the screen the mod gives Mod Menu.
         */
        public fun originalScreen(opener: Runnable)
    }

    public companion object {
        public const val ENTRYPOINT: String = "oneconfig:config"
    }
}
