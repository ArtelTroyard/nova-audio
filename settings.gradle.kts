@Suppress("UNCHECKED_CAST")
pluginManagement {
    // Same file and format as Nova Display: one entry per Minecraft version. "active" picks the one to build,
    // unless -Pminecraft=<version> names another.
    val root = groovy.json.JsonSlurper().parse(file("versions.json")) as Map<String, Any?>
    val minecraft = providers.gradleProperty("minecraft").orNull ?: root["active"] as String
    val pins = (root["versions"] as Map<String, Map<String, String>>)[minecraft]
        ?: error("versions.json has no entry for Minecraft $minecraft.")

    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.neoforged.net/releases")
    }
    plugins {
        id("org.jetbrains.kotlin.jvm") version "2.4.21"
        id("com.gradleup.shadow") version "9.6.1"
        id("net.fabricmc.fabric-loom") version pins.getValue("loom.version")
        id("net.fabricmc.fabric-loom-remap") version pins.getValue("loom.version")
        id("net.neoforged.moddev") version pins.getValue("moddev.version")
        id("net.neoforged.moddev.legacyforge") version pins.getValue("moddev.version")
    }
}

rootProject.name = "novaaudio"

include(":api")
include(":core")

// The loaders that exist for this Minecraft version. Paper is one plugin for all of them.
@Suppress("UNCHECKED_CAST")
val pins = run {
    val root = groovy.json.JsonSlurper().parse(file("versions.json")) as Map<String, Any?>
    val minecraft = providers.gradleProperty("minecraft").orNull ?: root["active"] as String
    (root["versions"] as Map<String, Map<String, String>>).getValue(minecraft)
}
include(":platform:fabric")
if ("neoforge.version" in pins) include(":platform:neoforge")
if ("forge.version" in pins) include(":platform:forge")
include(":platform:paper")
