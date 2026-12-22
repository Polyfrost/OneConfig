import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.polyfrost.gradle.PolyfrostStandaloneExtension

class OneConfigLintPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("org.polyfrost.quality")
        configure<PolyfrostStandaloneExtension> {
            modId = "oneconfig"
        }
        // the checks on parameters stay, since other mods' Java code calls into OneConfig
        tasks.withType<KotlinCompile>().configureEach {
            compilerOptions.freeCompilerArgs.addAll("-Xno-call-assertions", "-Xno-receiver-assertions")
        }
    }
}
