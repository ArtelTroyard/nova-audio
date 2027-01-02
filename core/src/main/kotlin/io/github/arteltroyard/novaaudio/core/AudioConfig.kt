package io.github.arteltroyard.novaaudio.core

import org.tomlj.Toml
import org.tomlj.TomlTable

/** The permission nodes, so a server can rename them like it can in Nova Display. */
data class PermissionNodes(
    val create: String = "novaaudio.create",
    val delete: String = "novaaudio.delete",
    val info: String = "novaaudio.info",
    val settings: String = "novaaudio.settings",
    val list: String = "novaaudio.list",
    val reload: String = "novaaudio.reload",
    /** Nova Display's node for changing a display's audio. */
    val displayLock: String = "novadisplay.lock",
    /** Nova Display's node that marks staff. */
    val displayStaff: String = "novadisplay.delete.others",
)

/** `config.toml`. */
data class AudioConfig(
    val selectionMaterial: String = "minecraft:diamond_axe",
    val speakerMaterial: String = "minecraft:gray_concrete",
    val maxDistance: Double = 50.0,
    val particles: Boolean = true,
    val particleColor: Int = 0x00FFFF,
    val permissions: PermissionNodes = PermissionNodes(),
) {
    /** A read config, with a line for every setting that was wrong, and what is used instead. */
    data class Parsed(val config: AudioConfig, val problems: List<String>)

    companion object {
        /** The longest [maxDistance]. Nova Display's Audio range ends there too, so a speaker further away can't help. */
        const val FARTHEST = 128.0

        private val BLOCK_ID = Regex("[a-z0-9_.-]+:[a-z0-9_./-]+")
        private val COLOR = Regex("#[0-9a-fA-F]{6}")

        /** @throws IllegalArgumentException when [text] isn't valid TOML. */
        fun parse(text: String): Parsed {
            val toml = Toml.parse(text)
            require(!toml.hasErrors()) { toml.errors().joinToString("; ") }
            val reader = Reader(toml)
            val default = AudioConfig()
            val nodes = default.permissions
            return Parsed(
                AudioConfig(
                    selectionMaterial = reader.blockId("speaker.selection_material", default.selectionMaterial),
                    speakerMaterial = reader.blockId("speaker.base_material", default.speakerMaterial),
                    maxDistance = reader.distance("speaker.max_distance", default.maxDistance),
                    particles = reader.value("speaker.particles", default.particles) { it as? Boolean },
                    particleColor = reader.value("speaker.particles_color", default.particleColor) { raw ->
                        (raw as? String)?.takeIf(COLOR::matches)?.drop(1)?.toInt(16)
                    },
                    permissions = PermissionNodes(
                        create = reader.node("permissions.create", nodes.create),
                        delete = reader.node("permissions.delete", nodes.delete),
                        info = reader.node("permissions.info", nodes.info),
                        settings = reader.node("permissions.settings", nodes.settings),
                        list = reader.node("permissions.list", nodes.list),
                        reload = reader.node("permissions.reload", nodes.reload),
                        displayLock = reader.node("permissions.display_lock", nodes.displayLock),
                        displayStaff = reader.node("permissions.display_staff", nodes.displayStaff),
                    ),
                ),
                reader.problems,
            )
        }

        private class Reader(private val toml: TomlTable) {
            val problems = ArrayList<String>()

            fun <T : Any> value(key: String, default: T, convert: (Any) -> T?): T {
                val raw = toml.get(key) ?: return default
                return convert(raw) ?: default.also { problems += "$key has a value that can't be used: $raw. The default is used." }
            }

            fun blockId(key: String, default: String): String =
                value(key, default) { raw -> (raw as? String)?.takeIf(BLOCK_ID::matches) }

            fun node(key: String, default: String): String =
                value(key, default) { raw -> (raw as? String)?.trim()?.takeIf { it.isNotEmpty() && ' ' !in it } }

            fun distance(key: String, default: Double): Double =
                value(key, default) { raw -> (raw as? Number)?.toDouble()?.takeIf { it.isFinite() && it >= 0 } }.let {
                    if (it > FARTHEST) problems += "$key can't be more than $FARTHEST, so that is used instead of $it."
                    minOf(it, FARTHEST)
                }
        }
    }
}
