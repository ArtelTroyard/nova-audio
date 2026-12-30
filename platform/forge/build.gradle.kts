plugins {
    id("org.jetbrains.kotlin.jvm")
    id("net.neoforged.moddev.legacyforge")
    id("com.gradleup.shadow")
}

repositories {
    mavenCentral()
    // Libraries of Forge 1.18.2 and 1.19.4 that only its own Maven has.
    maven("https://maven.minecraftforge.net/")
}

legacyForge {
    version = pins["forge.version"]
}

dependencies {
    compileOnly(libs.luckpermsApi)
}

// Every loader shows the same icon.
tasks.processResources {
    from(rootProject.file("platform/fabric/src/main/resources/assets")) { into("assets") }
}

// Forge uses its own names for Minecraft's code while the game runs.
tasks.shadowJar {
    archiveClassifier.set("dev")
    destinationDirectory.set(layout.buildDirectory.dir("devlibs"))
}
val reobfJar = obfuscation.reobfuscate(tasks.shadowJar, sourceSets.main.get()) {
    archiveBaseName.set("novaaudio-forge")
    archiveVersion.set("${pins["minecraft.version"]}-${project.version}")
    archiveClassifier.set("")
    destinationDirectory.set(rootProject.layout.buildDirectory.dir("libs"))
}
tasks.assemble { dependsOn(reobfJar) }
