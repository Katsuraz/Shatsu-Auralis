package com.auralis.music

import com.auralis.music.domain.ambient.AmbientEnvironment\nimport com.auralis.music.domain.ambient.AmbientEnvironmentDefaults\nimport com.auralis.music.domain.ambient.AmbientJourneyDirector\nimport com.auralis.music.domain.ambient.AmbientEventDefinition
import com.auralis.music.domain.ambient.AmbientEventDirector
import com.auralis.music.domain.ambient.AmbientLayerDefinition
import com.auralis.music.domain.ambient.AmbientLayerRole
import com.auralis.music.domain.ambient.AmbientWorld
import com.auralis.music.domain.ambient.AmbientWorldPreset
import com.auralis.music.domain.ambient.AmbientWorldPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdventuringAmbientTest {

    @Test
    fun `all initial worlds have valid layers and event pools`() {
        assertEquals(AmbientWorld.entries.size, AmbientWorldPresets.all.size)
        AmbientWorldPresets.all.forEach { preset ->
            assertTrue(preset.layers.isNotEmpty())
            assertTrue(preset.events.isNotEmpty())
            assertTrue(preset.events.all { it.weight > 0 && it.cooldownMs >= 0L })
        }
        assertEquals(AmbientWorld.CYBERPUNK, AmbientWorld.fromId("cyberpunk"))
        assertNull(AmbientWorld.fromId("unknown"))
    }

    @Test
    fun `director respects voice limit and avoids immediate repeats`() {
        val preset = AmbientWorldPreset(
            world = AmbientWorld.MEDIEVAL_FANTASY,
            description = "Test world",
            layers = listOf(AmbientLayerDefinition("bed", AmbientLayerRole.BED, "test.bed")),
            events = listOf(
                AmbientEventDefinition("one", "test.one", 1, 0, 0, 0),
                AmbientEventDefinition("two", "test.two", 1, 0, 0, 0),
                AmbientEventDefinition("three", "test.three", 1, 0, 0, 0)
            ),
            maxConcurrentOneShots = 2
        )
        val director = AmbientEventDirector(preset, seed = 7L)
        assertNull(director.nextEvent(0L, activeOneShots = 2))
        val first = director.nextEvent(0L, activeOneShots = 0)!!
        director.markPlayed(first.definition.id, 0L)
        val second = director.nextEvent(1L, activeOneShots = 0)!!
        assertTrue(first.definition.id != second.definition.id)
    }

    @Test
    fun `same seed produces same event sequence`() {
        val preset = AmbientWorldPresets.get(AmbientWorld.ENCHANTED_FOREST)
        fun sequence(): List<String> {
            val director = AmbientEventDirector(preset, seed = 42L)
            var now = 0L
            return List(3) {
                val event = director.nextEvent(now, 0)!!
                director.markPlayed(event.definition.id, now)
                now += 100_000L
                event.definition.id
            }
        }
        assertEquals(sequence(), sequence())
    }
}
