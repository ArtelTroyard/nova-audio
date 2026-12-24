import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("net.fabricmc.fabric-loom")
    id("com.gradleup.shadow")
}

@Suppress("UNCHECKED_CAST")
val pins: Map<String, String> = run {
    val root = groovy.json.JsonSlurper().parse(rootProject.file("versions.json")) as Map<String, Any?>
    (root["versions"] as Map<String, Map<String, String>>).getValue(root["active"] as String)
}
fun pin(name: String): String = pins.getValue(name)

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}

dependencies {
    "minecraft"("com.mojang:minecraft:${pin("minecraft.version")}")
    implementation("net.fabricmc:fabric-loader:${pin("fabric.loader.version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${pin("fabric.api.version")}")
    compileOnly(libs.luckpermsApi)

    implementation(project(":api"))
    implementation(project(":core"))
    shadow(project(":api"))
    shadow(project(":core"))
    shadow(libs.kotlinStdlib)
    shadow(libs.tomlj)
}

// Tests that play with a player in a real world. "build" runs them too. Nova Audio needs Nova Display to
// start, so pass its jar:
//   ./gradlew build -PnovaDisplayJar=/path/to/novadisplay-fabric-26.3-<version>.jar
// "runClientGameTest" does the same with a whole game, so it needs a screen. "build" doesn't run it.
fabricApi {
    configureTests {
        createSourceSet = true
        modId = "novaaudio-gametest"
        enableClientGameTests = true
        eula = true
    }
}
providers.gradleProperty("novaDisplayJar").orNull?.let { jar ->
    loom.runs.configureEach { vmArg("-Dfabric.addMods=$jar") }
}

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(pin("java.version").toInt())) }
}
kotlin {
    compilerOptions.jvmTarget.set(JvmTarget.fromTarget(pin("java.version")))
}

tasks.processResources {
    val values = mapOf(
        "version" to project.version.toString(),
        "minecraft" to pin("minecraft.dependency"),
        "java" to pin("java.version"),
    )
    inputs.properties(values)
    filesMatching(listOf("fabric.mod.json", "novaaudio.mixins.json")) { expand(values) }
}

tasks.shadowJar {
    configurations = listOf(project.configurations.getByName("shadow"))
    archiveBaseName.set("novaaudio-fabric")
    archiveVersion.set("${pin("minecraft.version")}-${project.version}")
    archiveClassifier.set("")
    destinationDirectory.set(rootProject.layout.buildDirectory.dir("libs"))
    mergeServiceFiles()
    // Bundled libraries get our own names, so they can't clash with another mod's copy.
    val libs = "io.github.arteltroyard.novaaudio.libs"
    listOf("kotlin", "org.tomlj", "org.antlr", "org.jetbrains.annotations", "org.intellij.lang", "org.checkerframework")
        .forEach { relocate(it, "$libs.$it") }
    exclude("META-INF/maven/**", "META-INF/*.kotlin_module", "META-INF/versions/9/module-info.class")
}

tasks.assemble { dependsOn(tasks.shadowJar) }
