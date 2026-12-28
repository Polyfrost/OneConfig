plugins {
    id("net.fabricmc.fabric-loom-remap")
    id("oneconfig-fabric")
}

dependencies {
    mappings(loom.officialMojangMappings())

    modRuntimeOnly(fileTree(rootDir.resolve("minecraft/run/extra_mods")).include("*.jar"))
}
