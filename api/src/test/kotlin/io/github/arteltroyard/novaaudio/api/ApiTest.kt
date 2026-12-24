package io.github.arteltroyard.novaaudio.api

import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApiTest {
    private val types = listOf(
        NovaAudio::class.java, NovaAudioClient::class.java, SpeakerMix::class.java, SpeakerLevel::class.java, DisplayProvider::class.java, DisplayInfo::class.java, BlockBox::class.java,
        SpeakerSide::class.java, SpeakerChannel::class.java, Speaker::class.java, SoundPoint::class.java,
        Speakers::class.java, ChangeResult::class.java, SpeakerChange::class.java, SpeakerChange.Type::class.java,
    )

    /** Both mods rename their Kotlin library, so a Kotlin type in a signature could never be called. */
    @Test
    fun `no public signature uses a Kotlin library type`() {
        val found = types.flatMap { type ->
            val methods = type.methods
                .filter { !it.isSynthetic && it.declaringClass == type && it.name != "getEntries" }
                .flatMap { method -> (method.parameterTypes.toList() + method.returnType).map { "$type.${method.name}" to it } }
            val constructors = type.constructors.filter { !it.isSynthetic }
                .flatMap { ctor -> ctor.parameterTypes.map { "$type.<init>" to it } }
            val fields = type.fields.filter { Modifier.isPublic(it.modifiers) }.map { "$type.${it.name}" to it.type }
            methods + constructors + fields
        }.filter { (_, used) -> used.name.startsWith("kotlin.") }
        assertEquals(emptyList(), found)
    }

    @Test
    fun `distance is measured between the nearest faces`() {
        val display = BlockBox.between("w", 0, 60, 0, 4, 62, 0)
        assertEquals(0.0, display.distanceTo(BlockBox.between("w", 5, 60, 0, 5, 61, 0)))
        assertEquals(24.0, display.distanceTo(BlockBox.between("w", 29, 60, 0, 29, 61, 0)))
        assertEquals(5.0, display.distanceTo(BlockBox.between("w", 8, 60, 5, 8, 61, 5)))
        assertEquals(Double.POSITIVE_INFINITY, display.distanceTo(BlockBox.between("nether", 0, 60, 0, 0, 61, 0)))
    }

    @Test
    fun `boxes know their blocks`() {
        val box = BlockBox.between("w", 3, 65, -2, 3, 64, -2)
        assertEquals(64, box.minY)
        assertEquals(2, box.sizeY)
        assertEquals(-1.5, box.centerZ)
        assertTrue(box.contains("w", 3, 65, -2))
        assertFalse(box.contains("w", 3, 66, -2))
        assertFalse(box.contains("nether", 3, 65, -2))
        assertTrue(box.overlaps(BlockBox.between("w", 0, 65, -5, 9, 70, 5)))
        assertFalse(box.overlaps(BlockBox.between("w", 3, 66, -2, 3, 67, -2)))
    }
}
