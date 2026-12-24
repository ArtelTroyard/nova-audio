description = "Speakers, rules, permissions, commands and saving. No loader or Minecraft code."

dependencies {
    implementation(project(":api"))
    implementation(libs.tomlj)
    // Minecraft brings both of these at runtime.
    compileOnly(libs.gson)
    compileOnly(libs.slf4jApi)
    testImplementation(libs.gson)
    testImplementation(libs.slf4jApi)
}
