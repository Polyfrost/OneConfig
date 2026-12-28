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

package org.polyfrost.oneconfig.internal.ui.sound

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.function.Consumer
import net.minecraft.server.packs.repository.RepositorySource

//? if >= 26.3 {
import java.util.stream.Stream
import net.minecraft.server.packs.PackMetadataResources
//?}

//? if > 1.8.9 {
import java.util.Optional
import net.minecraft.network.chat.Component
import net.minecraft.server.packs.PackLocationInfo
import net.minecraft.server.packs.PackResources
import net.minecraft.server.packs.PackSelectionConfig
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.PathPackResources
import net.minecraft.server.packs.repository.Pack
import net.minecraft.server.packs.repository.PackSource

//?}

//? if = 1.8.9 {
/*import net.ornithemc.osl.resource.loader.api.resource.pack.PackPosition
import net.ornithemc.osl.resource.loader.api.resource.repository.ResourcePackSummary
import net.ornithemc.osl.resource.loader.impl.resource.pack.DirectoryResourcePack
*///?}

//~ if = 1.8.9 'RepositorySource' -> 'ResourcePackRepository.Source'
class OneConfigSoundPackSource private constructor() : RepositorySource {

    //? if > 1.8.9 {
    override fun loadPacks(consumer: Consumer<Pack>) {
        if (!Files.isRegularFile(PACK_ROOT.resolve("pack.mcmeta"))) return

        val location = PackLocationInfo(
            PACK_ID,
            Component.literal("OneConfig Sounds"),
            PackSource.BUILT_IN,
            Optional.empty()
        )
        //? if >= 26.3 {
        val resources = object : Pack.ResourcesSupplier {
            override fun openMetadata(info: PackLocationInfo): PackMetadataResources = PathPackResources(info, PACK_ROOT)

            override fun openResources(info: PackLocationInfo, metadata: Pack.Metadata): Stream<PackResources> = Stream.of(PathPackResources(info, PACK_ROOT))
        }
        //?} else {
        /*val resources = object : Pack.ResourcesSupplier {
            override fun openPrimary(info: PackLocationInfo): PackResources = PathPackResources(info, PACK_ROOT)

            override fun openFull(info: PackLocationInfo, metadata: Pack.Metadata): PackResources = PathPackResources(info, PACK_ROOT)
        }
        *///?}
        val selection = PackSelectionConfig(true, Pack.Position.BOTTOM, false)

        val pack = Pack.readMetaAndCreate(location, resources, PackType.CLIENT_RESOURCES, selection)
        if (pack != null) {
            consumer.accept(pack)
        }
    }
    //?} else {
    /*override fun loadResourcePacks(consumer: Consumer<ResourcePackSummary>) {
        if (!Files.isRegularFile(PACK_ROOT.resolve("pack.mcmeta"))) return

        val summary = ResourcePackSummary.create(PACK_ID, true, false, PackPosition.BOTTOM) {
            object : DirectoryResourcePack(PACK_ROOT) {
                override fun getName(): String = "OneConfig Sounds"
            }
        }
        if (summary != null) consumer.accept(summary)
    }
    *///?}

    companion object {
        @JvmField val INSTANCE: OneConfigSoundPackSource = OneConfigSoundPackSource()

        @JvmField val PACK_ROOT: Path = Paths.get("oneconfig", "sounds")

        private const val PACK_ID = "oneconfig_sounds"
    }
}
