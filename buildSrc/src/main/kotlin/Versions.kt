import groovy.json.JsonSlurper
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.PathSensitivity

/** The entry in versions.json of the Minecraft version to build: -Pminecraft=<version>, or else the active one. */
class Pins(private val values: Map<String, String>) {
    /** Whether Minecraft is obfuscated, which every version before 26.1 is. */
    val isObfuscated: Boolean get() = get("minecraft.version").startsWith("1.")


    operator fun get(name: String): String = values[name] ?: error("versions.json has no '$name' for this Minecraft version.")

    fun getOrNull(name: String): String? = values[name]
}

@Suppress("UNCHECKED_CAST")
val Project.pins: Pins
    get() {
        val root = JsonSlurper().parse(rootProject.file("versions.json")) as Map<String, Any?>
        return Pins((root["versions"] as Map<String, Map<String, String>>).getValue((findProperty("minecraft") ?: root["active"]) as String))
    }

/**
 * Resolves the "//? if" directives in the sources of this loader and in the Minecraft code that all loaders
 * share, for the active Minecraft version. Returns the folder to compile.
 */
fun Project.chiseledSources(): Provider<Directory> {
    val minecraft = pins["minecraft.version"]
    val roots = listOf(file("src/main/kotlin"), rootProject.file("platform/minecraft/src/main/kotlin"))
    val output = layout.buildDirectory.dir("generated/chisel")
    val task = tasks.register("chiselSources") {
        roots.forEach { inputs.dir(it).withPathSensitivity(PathSensitivity.RELATIVE) }
        inputs.property("minecraft", minecraft)
        outputs.dir(output)
        doLast {
            val target = output.get().asFile
            target.deleteRecursively()
            roots.forEach { root ->
                root.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
                    val chiseled = target.resolve(file.relativeTo(root).path)
                    chiseled.parentFile.mkdirs()
                    chiseled.writeText(chiselSource(file.readLines(), minecraft))
                }
            }
        }
    }
    return task.map { output.get() }
}
