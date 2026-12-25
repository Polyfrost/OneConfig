pluginManagement {
    repositories {
        mavenCentral()
        exclusiveContent {
            // the portal redirects whatever it doesn't host to Maven Central, past the mirror CI sets up
            forRepository { gradlePluginPortal() }
            filter { includeGroupAndSubgroups("org.gradle") }
        }
    }
}

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
        create("fabric") {
            from(files("../gradle/fabric.versions.toml"))
        }
        create("ornithe") {
            from(files("../gradle/ornithe.versions.toml"))
        }
    }
}

rootProject.name = "buildSrc"
