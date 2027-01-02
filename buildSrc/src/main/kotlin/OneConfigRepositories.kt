import org.gradle.api.Project
import org.gradle.api.artifacts.dsl.RepositoryHandler
import org.gradle.kotlin.dsl.maven
import org.gradle.kotlin.dsl.repositories
import org.polyfrost.gradle.ModRepositories

/** Adds Maven Central and the Polyfrost mods' repositories, where every repository but Central only serves its own groups. */
internal fun Project.oneConfigRepositories(lwjglFromCentral: Boolean = false) {
    repositories.mavenCentral()
    ModRepositories.configure(repositories, lwjglFromCentral)
}

/** Adds the repository of Mojang's own libraries, which Loom already brings to the Minecraft nodes. */
internal fun Project.mojangRepository() = repositories {
    exclusive("Mojang", listOf("https://libraries.minecraft.net/"), "com.mojang")
}

/** Adds the repositories of the mods that OneConfig has compatibility code for. */
internal fun Project.compatRepositories() = repositories {
    exclusive("NotEnoughUpdates", listOf("https://maven.notenoughupdates.org/releases/"), "org.notenoughupdates")
    exclusive("TeamResourceful", listOf("https://maven.teamresourceful.com/repository/maven-releases"), "com.teamresourceful")
    exclusive("TeamResourcefulPublic", listOf("https://maven.teamresourceful.com/repository/maven-public/"), "me.owdding", "tech.thatgravyboat")
    // not exclusive, as Maven Central has the YACL versions that this one lacks
    maven("https://maven.isxander.dev/releases") {
        name = "Isxander"
        content { includeGroup("dev.isxander") }
    }
    exclusive("JitPack", listOf("https://jitpack.io"), "com.github.Eclipse-5214")
    exclusive("AzureAaron", listOf("https://maven.azureaaron.net/releases", "https://maven.azureaaron.net/snapshots"), "net.azureaaron")
}

private fun RepositoryHandler.exclusive(name: String, urls: List<String>, vararg groups: String) = exclusiveContent {
    forRepositories(*urls.map { url -> maven(url) { this.name = name } }.toTypedArray())
    filter { groups.forEach(::includeGroupAndSubgroups) }
}
