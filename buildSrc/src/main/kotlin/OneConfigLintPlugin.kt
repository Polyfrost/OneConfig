import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.polyfrost.gradle.PolyfrostStandaloneExtension

class OneConfigLintPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("org.polyfrost.quality")
        configure<PolyfrostStandaloneExtension> {
            modId = "oneconfig"
        }
    }
}
