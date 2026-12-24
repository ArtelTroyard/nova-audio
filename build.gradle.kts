import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    id("org.jetbrains.kotlin.jvm") apply false
    id("com.gradleup.shadow") apply false
}

subprojects {
    version = rootProject.version
    group = rootProject.group

    tasks.withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }
    tasks.withType<Jar>().configureEach {
        from(rootProject.file("LICENSE"))
    }
}

// The loader-free modules target Java 17, the oldest Java a planned Minecraft version runs on.
configure(listOf(project(":api"), project(":core"))) {
    apply(plugin = "org.jetbrains.kotlin.jvm")

    repositories { mavenCentral() }

    dependencies {
        "testImplementation"(kotlin("test"))
    }
    tasks.withType<JavaCompile>().configureEach { options.release.set(17) }
    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        compilerOptions.freeCompilerArgs.add("-Xjdk-release=17")
    }
    tasks.withType<Test>().configureEach { useJUnitPlatform() }
}
