import org.jetbrains.kotlin.gradle.plugin.KotlinApiPlugin

plugins {
    id("oneconfig-module")
    kotlin("jvm")
}

apply<KotlinApiPlugin>()

repositories {
    mavenCentral()
}

dependencies {
    implementation(kotlin("stdlib-jdk8"))
    implementation("com.google.devtools.ksp:symbol-processing-api:2.0.20-1.0.25")
}

tasks.test {
    useJUnitPlatform()
}