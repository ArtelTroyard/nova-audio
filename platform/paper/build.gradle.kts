plugins {
    id("org.jetbrains.kotlin.jvm")
    id("com.gradleup.shadow")
}

repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
}

// One plugin for every Paper version, so it's compiled against the oldest one and uses no server internals.
dependencies {
    compileOnly(libs.paperApi)
    compileOnly(libs.paperMojangApi)
}

tasks.processResources {
    val values = mapOf("version" to project.version.toString())
    inputs.properties(values)
    filesMatching("plugin.yml") { expand(values) }
}
