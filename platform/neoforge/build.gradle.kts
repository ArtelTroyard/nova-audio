plugins {
    id("org.jetbrains.kotlin.jvm")
    id("net.neoforged.moddev")
    id("com.gradleup.shadow")
}

repositories {
    mavenCentral()
}

neoForge {
    version = pins["neoforge.version"]
}

dependencies {
    compileOnly(libs.luckpermsApi)
}

// Every loader shows the same icon.
tasks.processResources {
    from(rootProject.file("platform/fabric/src/main/resources/assets")) { into("assets") }
}
