@Suppress("UNCHECKED_CAST")
pluginManagement {
    // Same file and format as Nova Display: one entry per Minecraft version, "active" picks the one to build.
    val root = groovy.json.JsonSlurper().parse(file("versions.json")) as Map<String, Any?>
    val pins = (root["versions"] as Map<String, Map<String, String>>).getValue(root["active"] as String)

    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.fabricmc.net/")
    }
    plugins {
        id("org.jetbrains.kotlin.jvm") version "2.4.21"
        id("com.gradleup.shadow") version "9.6.1"
        id("net.fabricmc.fabric-loom") version pins.getValue("loom.version")
    }
}

rootProject.name = "novaaudio"

include(":api")
include(":core")
include(":platform:fabric")
