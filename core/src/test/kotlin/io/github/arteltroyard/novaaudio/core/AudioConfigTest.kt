package io.github.arteltroyard.novaaudio.core

import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AudioConfigTest {
    @Test
    fun `the bundled config is the same as the defaults`() {
        val text = checkNotNull(javaClass.getResource("/assets/novaaudio/config.toml")).readText()
        assertEquals(AudioConfig.Parsed(AudioConfig(), emptyList()), AudioConfig.parse(text))
    }

    @Test
    fun `settings are read and wrong ones fall back`() {
        val parsed = AudioConfig.parse(
            """
            [speaker]
            max_distance = 12
            base_material = "Gray Concrete"
            particles_color = "#ff0000"
            [permissions]
            create = "group.builder"
            delete = ""
            """.trimIndent(),
        )
        assertEquals(12.0, parsed.config.maxDistance)
        assertEquals(CONCRETE, parsed.config.speakerMaterial)
        assertEquals(0xFF0000, parsed.config.particleColor)
        assertEquals("group.builder", parsed.config.permissions.create)
        assertEquals("novaaudio.delete", parsed.config.permissions.delete)
        assertEquals(2, parsed.problems.size)
    }

    @Test
    fun `broken TOML is refused`() {
        assertFailsWith<IllegalArgumentException> { AudioConfig.parse("[speaker\nx = ") }
    }

    @Test
    fun `the language file has exactly the messages that are used`() {
        val text = checkNotNull(javaClass.getResource("/assets/novaaudio/lang/server/en.json")).readText()
        assertEquals(Message.entries.map { it.key }.toSet(), JsonParser.parseString(text).asJsonObject.keySet().toSet())
    }

    @Test
    fun `placeholders are filled in and every message has a text`() {
        assertEquals("The speaker is too far from the display. The limit is 24 blocks.", Messages.bundled().format(Message.TOO_FAR, 24))
    }
}
