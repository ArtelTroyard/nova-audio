import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.task.RemapJarTask

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("net.fabricmc.fabric-loom") apply false
    id("net.fabricmc.fabric-loom-remap") apply false
    id("com.gradleup.shadow")
}

// Minecraft ships without obfuscation from 26.1 on. Older versions need Loom's remapping.
val isObfuscated = pins.isObfuscated
apply(plugin = if (isObfuscated) "net.fabricmc.fabric-loom-remap" else "net.fabricmc.fabric-loom")
val loom = the<LoomGradleExtensionAPI>()

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
}

dependencies {
    "minecraft"("com.mojang:minecraft:${pins["minecraft.version"]}")
    if (isObfuscated) "mappings"(loom.officialMojangMappings())
    val mod = if (isObfuscated) "modImplementation" else "implementation"
    mod("net.fabricmc:fabric-loader:${pins["fabric.loader.version"]}")
    mod("net.fabricmc.fabric-api:fabric-api:${pins["fabric.api.version"]}")
    compileOnly(libs.luckpermsApi)
}

// Tests that play with a player in a real world, for the newest versions. "build" runs them too. Nova Audio
// needs Nova Display to start, so pass its jar:
//   ./gradlew build -PnovaDisplayJar=/path/to/novadisplay-fabric-26.3-<version>.jar
// "runClientGameTest" does the same with a whole game, so it needs a screen. "build" doesn't run it.
if (pins["minecraft.version"] == "26.3") {
    the<net.fabricmc.loom.api.fabricapi.FabricApiExtension>().configureTests {
        createSourceSet = true
        modId = "novaaudio-gametest"
        enableClientGameTests = true
        eula = true
    }
}
providers.gradleProperty("novaDisplayJar").orNull?.let { jar ->
    loom.runs.configureEach { vmArg("-Dfabric.addMods=$jar") }
}

if (isObfuscated) {
    tasks.shadowJar {
        archiveClassifier.set("dev")
        destinationDirectory.set(layout.buildDirectory.dir("devlibs"))
    }
    tasks.named<RemapJarTask>("remapJar") {
        inputFile.set(tasks.shadowJar.flatMap { it.archiveFile })
        addNestedDependencies.set(false)
        archiveBaseName.set("novaaudio-fabric")
        archiveVersion.set("${pins["minecraft.version"]}-${project.version}")
        archiveClassifier.set("")
        destinationDirectory.set(rootProject.layout.buildDirectory.dir("libs"))
    }
}
