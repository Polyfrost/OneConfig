pluginManagement {
    repositories {
        mavenCentral()
        exclusiveContent {
            forRepository { maven("https://maven.kikugie.dev/releases") { name = "KikuGie" } }
            filter { includeGroupAndSubgroups("dev.kikugie") }
        }
        exclusiveContent {
            // the portal redirects whatever it doesn't host to Maven Central, past the mirror CI sets up
            forRepository { gradlePluginPortal() }
            filter { includeGroupAndSubgroups("org.gradle.toolchains") }
        }
    }

    plugins {
        kotlin("jvm")
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
    id("org.gradle.toolchains.foojay-resolver-convention") version ("1.0.0")
}

interface ModLoader {
    val name: String
    fun buildFile(version: String): String
    fun versionName(version: String): String
}

val stonecutterExt = stonecutter
val fabricLoader: ModLoader = object : ModLoader {
    override val name: String = "fabric"
    override fun versionName(version: String) = "$version-fabric"
    override fun buildFile(version: String) = if (stonecutterExt.eval(version, ">= 26.1")) {
        "fabric.gradle.kts"
    } else {
        "fabric.obf.gradle.kts"
    }
}

val ornitheLoader: ModLoader = object : ModLoader {
    override val name: String = "ornithe"
    override fun versionName(version: String) = "$version-ornithe"
    override fun buildFile(version: String) = "ornithe.gradle.kts"
}

val versions = buildList {
    fun fabric(version: String) = add(version to listOf(fabricLoader))
    fun ornithe(version: String) = add(version to listOf(ornitheLoader))

    fabric("26.4")
    fabric("26.3")
    fabric("26.2")
    fabric("26.1")
    fabric("1.21.11")
    fabric("1.21.1")
    ornithe("1.8.9")
}

stonecutter {
    create("minecraft") {
        versions.forEach { (version, loaders) ->
            loaders.forEach { loader ->
                version(loader.versionName(version), version).buildscript = loader.buildFile(version)
            }
        }
    }
}

dependencyResolutionManagement {
    versionCatalogs {
        create("fabric") {
            from(files(rootProject.projectDir.resolve("gradle/fabric.versions.toml")))
        }
        create("ornithe") {
            from(files(rootProject.projectDir.resolve("gradle/ornithe.versions.toml")))
        }
        versions.forEach { (version, loaders) ->
            val common = "common$version".replace(Regex("[.-]"), "")
            create(common) {
                println("creating version catalogue $common")
                val file = rootProject.projectDir.resolve("gradle/common/$version.versions.toml")

                if (!file.exists()) {
                    file.parentFile.mkdirs()
                    file.createNewFile()
                }

                from(files(file))
            }

            loaders.forEach { loader ->
                val name = "${loader.name}$version".replace(Regex("[.-]"), "")
                create(name) {
                    println("creating version catalogue $name")
                    val file = rootProject.projectDir.resolve("gradle/${loader.name}/$version.versions.toml")

                    if (!file.exists()) {
                        file.parentFile.mkdirs()
                        file.createNewFile()
                    }

                    from(files(file))
                }
            }
        }
    }
}

// the release tasks need this in every project but the root
gradle.lifecycle.beforeProject {
    if (path != ":") pluginManager.apply("org.polyfrost.release.project")
}

include(":modules")
project(":modules").apply {
    buildFileName = "root.gradle.kts"
}

listOf(
    "config",
    "config-impl",
    "hud",
    "events",
    "notifications",
    "ui",
    "ui-compat",
    "internal",
    "utils",
    "mod-toggles",
    "relocator",
).forEach { module ->
    include(":modules:$module")
}
