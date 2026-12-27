import net.fabricmc.loom.api.LoomGradleExtensionAPI
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.api.tasks.bundling.Jar
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.polyfrost.gradle.Standalone

class OneConfigDistributionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        val isOrnithe = project.name.endsWith("-ornithe")
        val modJarTask = if ("remapJar" in tasks.names) "remapJar" else "jar"
        val modJarContents = zipTree(tasks.named<AbstractArchiveTask>(modJarTask).flatMap { it.archiveFile })

        val modJarManifestDir = layout.buildDirectory.dir("modJarManifest")
        val extractModJarManifest = tasks.register<Sync>("extractModJarManifest") {
            from(modJarContents) { include("META-INF/MANIFEST.MF") }
            into(modJarManifestDir)
        }

        // Loom's own include configuration nests into the jar published to Maven, where the
        // nested copies would clash with the same dependencies resolved by mods developing against it
        val bundleJar = tasks.register<Jar>("bundleJar") {
            group = "build"
            description = "Assembles the mod jar with the bundled modules and libraries nested inside."

            from(modJarContents)
            // Jar writes its own manifest in place of the copied one, so Loom's attributes are merged in
            dependsOn(extractModJarManifest)
            manifest.from(modJarManifestDir.get().file("META-INF/MANIFEST.MF").asFile)

            archiveBaseName = "OneConfig-${project.name}"
            destinationDirectory = layout.buildDirectory.dir("dist")
        }
        extensions.getByType<LoomGradleExtensionAPI>().nestJars(bundleJar, configurations.named("bundle"))
        tasks.named("assemble") { dependsOn(bundleJar) }

        val modrinthMinecraftVersionOverride = mapOf(
            "26.1" to listOf("26.1", "26.1.1", "26.1.2"),
            "26.4" to listOf("26.4", "26.4.1"),
        )

        val rawMinecraftVersion = versionedCatalog.versions["minecraft"].requiredVersion
        val polyComposeModrinth = findProperty("publish.modrinth.polycompose")?.toString()?.takeIf { it.isNotBlank() }
        val polyComposeCurseforge = findProperty("publish.curseforge.polycompose.slug")?.toString()?.takeIf { it.isNotBlank() }

        Standalone.extension(this).publishing {
            file = bundleJar.flatMap { it.archiveFile }
            loader = if (isOrnithe) "ornithe" else "fabric"
            minecraftVersions.addAll(modrinthMinecraftVersionOverride[rawMinecraftVersion] ?: listOf(rawMinecraftVersion))
            displayName = "{version}"
            polyComposeModrinth?.let { slug -> modrinth { requires(slug) } }
            polyComposeCurseforge?.let { slug -> curseforge { requires(slug) } }
        }
    }
}
