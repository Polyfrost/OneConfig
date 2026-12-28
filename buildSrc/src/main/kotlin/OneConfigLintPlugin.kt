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
        // released mods and mixins may pass null where it does no harm, and a check would crash them
        tasks.withType<KotlinCompile>().configureEach {
            compilerOptions.freeCompilerArgs.addAll("-Xno-param-assertions", "-Xno-call-assertions", "-Xno-receiver-assertions")
        }
    }
}
