import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import dev.kikugie.stonecutter.data.StonecutterProject
import java.util.*
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependencyBundle
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.artifacts.VersionConstraint
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType
import org.gradle.plugin.use.PluginDependency

data class ForwardingVersionCatalog(
    val catalogs: List<VersionCatalog>
) {
    constructor(vararg catalogs: VersionCatalog) : this(listOf(*catalogs))

    private fun <T> first(name: String, lookup: VersionCatalog.(String) -> Optional<T>): T = try {
        catalogs.firstNotNullOf { it.lookup(name).orElse(null) }
    } catch (e: Exception) {
        throw RuntimeException("Failed to find '$name' in <" +catalogs.joinToString(", ") { it.name } + ">", e)
    }

    val libraries: ForwardingProperty<Provider<MinimalExternalModuleDependency>> = ForwardingProperty(this, VersionCatalog::findLibrary)
    val bundles: ForwardingProperty<Provider<ExternalModuleDependencyBundle>> = ForwardingProperty(this, VersionCatalog::findBundle)
    val plugins: ForwardingProperty<Provider<PluginDependency>> = ForwardingProperty(this, VersionCatalog::findPlugin)
    val versions: ForwardingProperty<VersionConstraint> = ForwardingProperty(this, VersionCatalog::findVersion)

    fun library(name: String): Provider<MinimalExternalModuleDependency> = first(name, VersionCatalog::findLibrary)
    fun bundle(name: String): Provider<ExternalModuleDependencyBundle> = first(name, VersionCatalog::findBundle)
    fun plugin(name: String): Provider<PluginDependency> = first(name, VersionCatalog::findPlugin)
    fun version(name: String): VersionConstraint = first(name, VersionCatalog::findVersion)

    fun has(name: String): Boolean = runCatching { get(name) }.map { true }.getOrDefault(false)
    operator fun get(name: String): Provider<MinimalExternalModuleDependency> = library(name)

    data class ForwardingProperty<T>(
        val parent: ForwardingVersionCatalog,
        val lookup: VersionCatalog.(String) -> Optional<T>
    ) {
        fun has(name: String): Boolean = runCatching { get(name) }.map { true }.getOrDefault(false)
        operator fun get(name: String): T = parent.first(name, lookup)
        fun getOrNull(name: String): T? = runCatching { parent.first(name, lookup) }.getOrNull()
        fun getOrFallback(
            name: String,
            fallbackName: String
        ) = runCatching { this[name] }.getOrElse { this[fallbackName] }
    }
}

fun Project.getForwardingVersionCatalog(project: StonecutterProject): ForwardingVersionCatalog {
    val loader = project.project.substringAfterLast("-")
    val version = project.version.replace(Regex("[.-]"), "")
    val verisonCatalog = rootProject.extensions.getByType<VersionCatalogsExtension>()
    return ForwardingVersionCatalog(
        verisonCatalog.named("$loader$version"),
        verisonCatalog.named("common$version"),
        verisonCatalog.named(loader),
        verisonCatalog.named("libs")
    )
}

val Project.versionedCatalog get() = getForwardingVersionCatalog(extensions.getByType<StonecutterBuildExtension>().current)
