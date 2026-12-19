import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.file.SourceDirectorySet
import org.gradle.api.plugins.BasePluginExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.plugins.jvm.JvmTestSuite
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.javadoc.Javadoc
import org.gradle.api.tasks.testing.Test
import org.gradle.external.javadoc.CoreJavadocOptions
import org.gradle.jvm.tasks.Jar
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaToolchainService
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.get
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.maven
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.repositories
import org.gradle.kotlin.dsl.withType
import org.gradle.plugins.signing.SigningExtension
import org.gradle.testing.base.TestingExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.ReturnValueCheckerMode
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.polyfrost.gradle.Standalone

class OneConfigModulePlugin : Plugin<Project> {
    override fun apply(project: Project): Unit = with(project) {
        pluginManager.apply("java-library")
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        pluginManager.apply("jvm-test-suite")
        pluginManager.apply("maven-publish")
        pluginManager.apply("signing")

        repositories {
            mavenCentral()
            maven("https://maven.fabricmc.net/releases")
            maven("https://maven.ornithemc.net/releases")
            maven("https://repo.polyfrost.org/releases")
            maven("https://repo.polyfrost.org/snapshots")
            google()
            mavenLocal {
                content { includeGroup("org.polyfrost.design") }
            }
        }
        pluginManager.apply(OneConfigLintPlugin::class.java)

        configure<JavaPluginExtension> {
            sourceCompatibility = JavaVersion.VERSION_21
            targetCompatibility = JavaVersion.VERSION_21
        }

        configurations.configureEach {
            exclude(mapOf("group" to "org.jetbrains.skiko"))
            exclude(mapOf("group" to "org.jetbrains.compose.ui", "module" to "ui-skiko"))
            exclude(mapOf("group" to "org.jetbrains.compose.ui", "module" to "ui-skiko-desktop"))
            exclude(mapOf("group" to "org.jetbrains.compose.ui", "module" to "ui"))
            exclude(mapOf("group" to "org.jetbrains.compose.ui", "module" to "ui-desktop"))
        }

        val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
        val annotations = libs.findLibrary("annotations").get()
        dependencies {
            "implementation"(annotations)
            "compileOnly"(libs.findLibrary("logging-api").get())
            "testImplementation"(libs.findBundle("test-core").get())
            "testImplementation"(platform(libs.findLibrary("junit-bom").get()))
            // mods compile against mod-toggles alone, so it brings nothing along
            if (name != "mod-toggles") "api"(libs.findBundle("adventure").get())
        }

        val sourceSets = extensions.getByType<JavaPluginExtension>().sourceSets
        val toolchainService = extensions.getByType<JavaToolchainService>()
        configure<TestingExtension> {
            fun createTestSuite(name: String, javaVersion: Int) {
                val test = sourceSets.getByName("test")
                val main = sourceSets.getByName("main")
                val suite = suites.register<JvmTestSuite>(name) {
                    useJUnitJupiter()

                    dependencies {
                        // otherwise the suite compiles against the ancient version pulled in by the Kotlin stdlib
                        compileOnly.add(annotations)
                    }

                    sources {
                        java { srcDir("src/test/java") }
                        extensions.findByName("kotlin")?.let { (it as SourceDirectorySet).srcDir("src/test/kotlin") }
                        resources { srcDir("src/test/resources") }
                        compileClasspath += test.compileClasspath + main.output
                        runtimeClasspath += test.runtimeClasspath + main.output
                    }

                    targets.all {
                        testTask.configure {
                            javaLauncher = toolchainService.launcherFor {
                                languageVersion = JavaLanguageVersion.of(javaVersion)
                            }
                            outputs.upToDateWhen { false }
                        }
                    }
                }
                tasks.named("check") {
                    dependsOn(suite)
                }
            }
            createTestSuite("j21Tests", 21)
        }

        // tests run via the j21Tests suite because the default test task does not
        // use the JUnit Platform and fails on Gradle 9+
        tasks.named<Test>("test") {
            enabled = false
            dependsOn("j21Tests")
        }

        tasks.withType<Javadoc>().configureEach {
            (options as CoreJavadocOptions).addBooleanOption("Xdoclint:none", true)
        }

        extensions.getByType<BasePluginExtension>().archivesName = name

        configure<KotlinJvmProjectExtension> {
            // the suite is registered directly rather than as the default test compilation, which is otherwise associated
            target.compilations.matching { it.name == "j21Tests" }.configureEach {
                associateWith(target.compilations.getByName("main"))
            }
        }

        val inCI = providers.environmentVariable("CI").map { it.toBoolean() }.orElse(false).get()

        if (name !in listOf("internal", "relocator")) {
            configure<KotlinJvmProjectExtension> {
                explicitApi()
                @OptIn(ExperimentalAbiValidation::class) // no stable alternative as of Kotlin 2.4
                abiValidation {
                    filters.exclude {
                        byNames.add("org.polyfrost.oneconfig.api.**.internal.**")
                        annotatedWith.add("org.jetbrains.annotations.ApiStatus.Internal")
                        annotatedWith.add("org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi")
                    }
                }
            }
            // otherwise the compile finalizer fails the build before updateKotlinAbi gets to run
            tasks.named("checkKotlinAbi") { mustRunAfter("updateKotlinAbi") }
            tasks.withType<JavaCompile>().configureEach { if (!inCI) finalizedBy("checkKotlinAbi") }
            tasks.withType<KotlinCompile>().configureEach { if (!inCI) finalizedBy("checkKotlinAbi") }
        }

        val kotlinModuleName = name
        val seesUiApi = name in listOf("ui", "ui-compat", "hud", "internal")
        tasks.withType<KotlinCompile>().configureEach {
            returnValueCheckerMode.set(ReturnValueCheckerMode.Disabled)
            compilerOptions.moduleName = kotlinModuleName
            if (seesUiApi) {
                compilerOptions.optIn.addAll(
                    "org.polyfrost.oneconfig.api.ui.v1.InternalOneConfigUiApi",
                    "org.polyfrost.design.ui.InternalDesignUiApi",
                    "org.polyfrost.design.ui.ExperimentalDesignUiApi",
                )
            }
            if (name.contains("Test")) {
                // JUnit 6's nullable assertion parameters get misread as non-null
                compilerOptions.freeCompilerArgs.add("-Xjspecify-annotations=ignore")
            }
        }

        configure<JavaPluginExtension> {
            withJavadocJar()
            withSourcesJar()

            toolchain {
                languageVersion = JavaLanguageVersion.of(21)
            }
        }

        Standalone.extension(this).publishing {
            mavenRepositories("releases", "snapshots")
        }

        configure<PublishingExtension> {
            publications {
                create<MavenPublication>("mavenJava") {
                    from(components["java"])
                    artifactId = project.name
                    groupId = project.group.toString()
                    suppressAllPomMetadataWarnings()
                }
            }
        }

        configure<SigningExtension> {
            isRequired = providers.gradleProperty("signing.keyId").isPresent
            if (isRequired) {
                sign(project.extensions.getByType<PublishingExtension>().publications["mavenJava"])
            }
        }

        tasks.named<Jar>("jar") {
            manifest {
                attributes(mapOf("Fabric-Loom-Remap" to false))
            }
            archiveBaseName = project.name
        }
    }
}
