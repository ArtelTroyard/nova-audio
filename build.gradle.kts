import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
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

// These run on every Minecraft version, so they target Java 17, the oldest Java one of them runs on.
configure(listOf(project(":api"), project(":core"), project(":platform:paper"))) {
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

// The mod loaders. Each compiles its own code together with platform/minecraft, for one Minecraft version.
configure(listOf("fabric", "neoforge", "forge").mapNotNull { findProject(":platform:$it") }) {
    apply(plugin = "org.jetbrains.kotlin.jvm")

    val java = pins["java.version"]
    layout.buildDirectory.set(layout.projectDirectory.dir("build/${pins["minecraft.version"]}"))

    extensions.configure<JavaPluginExtension> {
        toolchain { languageVersion.set(JavaLanguageVersion.of(pins.getOrNull("java.toolchain") ?: java)) }
    }
    tasks.withType<JavaCompile>().configureEach { options.release.set(java.toInt()) }
    extensions.configure<KotlinJvmProjectExtension> {
        sourceSets.getByName("main").kotlin.setSrcDirs(listOf(chiseledSources()))
    }
    tasks.withType<KotlinCompile>().configureEach { compilerOptions.jvmTarget.set(JvmTarget.fromTarget(java)) }

    val values = mapOf(
        "version" to project.version.toString(),
        "java" to java,
        "minecraft" to pins["fabric.minecraft.dependency"],
        "forgeRange" to pins.getOrNull("forge.loader.range").orEmpty(),
        "forgeMinecraft" to pins.getOrNull("forge.minecraft.range").orEmpty(),
        "neoforgeRange" to pins.getOrNull("neoforge.loader.range").orEmpty(),
        "neoforgeMinecraft" to pins.getOrNull("neoforge.minecraft.range").orEmpty(),
    )
    tasks.named<ProcessResources>("processResources") {
        inputs.properties(values)
        filesMatching(listOf("fabric.mod.json", "novaaudio.mixins.json", "META-INF/*.toml")) { expand(values) }
    }
}

configure(listOf("fabric", "neoforge", "forge", "paper").mapNotNull { findProject(":platform:$it") }) {
    apply(plugin = "com.gradleup.shadow")

    val catalog = rootProject.extensions.getByType<VersionCatalogsExtension>().named("libs")
    dependencies {
        listOf(":api", ":core").forEach {
            "implementation"(project(it))
            "shadow"(project(it))
        }
        "shadow"(catalog.findLibrary("kotlinStdlib").get())
        "shadow"(catalog.findLibrary("tomlj").get())
    }
    tasks.named<ShadowJar>("shadowJar") {
        configurations = listOf(project.configurations.getByName("shadow"))
        archiveBaseName.set("novaaudio-${project.name}")
        archiveVersion.set(if (project.name == "paper") "${project.version}" else "${pins["minecraft.version"]}-${project.version}")
        archiveClassifier.set("")
        destinationDirectory.set(rootProject.layout.buildDirectory.dir("libs"))
        mergeServiceFiles()
        // Bundled libraries get our own names, so they can't clash with another mod's copy.
        val libs = "io.github.arteltroyard.novaaudio.libs"
        listOf("kotlin", "org.tomlj", "org.antlr", "org.jetbrains.annotations", "org.intellij.lang", "org.checkerframework")
            .forEach { relocate(it, "$libs.$it") }
        exclude("META-INF/maven/**", "META-INF/*.kotlin_module", "META-INF/versions/9/module-info.class")
        // Without that class the jar has nothing for other Java versions, and Forge 1.19.4 crashes on a jar that says so.
        addMultiReleaseAttribute.set(false)
    }
    tasks.named("assemble") { dependsOn("shadowJar") }
}
