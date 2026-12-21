package com.auralis.music

import com.auralis.music.domain.ambient.AmbientEnvironment
import com.auralis.music.domain.ambient.AmbientSceneComposer
import com.auralis.music.domain.ambient.AmbientWorld
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientSceneComposerTest {
    @Test
    fun `every world composes multiple complete environment scenes`() {
        AmbientWorld.entries.forEach { world ->
            val environments = AmbientSceneComposer.supportedEnvironments(world)
            assertTrue("${world.id} should have a multi-scene journey", environments.size >= 4)
            environments.forEach { environment ->
                val scene = AmbientSceneComposer.compose(world, environment)
                assertEquals(world, scene.world)
                assertEquals(environment, scene.environment)
                assertTrue(scene.layers.isNotEmpty())
                assertTrue(scene.events.isNotEmpty())
                assertEquals(scene.layers.size, scene.layers.map { it.id }.distinct().size)
                assertEquals(scene.events.size, scene.events.map { it.id }.distinct().size)
            }
        }
    }

    @Test
    fun `same environment retains distinct world identity and layer sets`() {
        val medievalCave = AmbientSceneComposer.compose(AmbientWorld.MEDIEVAL_FANTASY, AmbientEnvironment.CAVE)
        val cyberpunkCave = AmbientSceneComposer.compose(AmbientWorld.CYBERPUNK, AmbientEnvironment.CAVE)

        assertEquals(medievalCave.acousticProfile, cyberpunkCave.acousticProfile)
        assertNotEquals(medievalCave.layers.map { it.assetId }, cyberpunkCave.layers.map { it.assetId })
        assertTrue(cyberpunkCave.layers.any { it.assetId == "cyberpunk.subterranean_power" })
        assertTrue(medievalCave.layers.any { it.assetId == "medieval.wind" })
    }

    @Test
    fun `world and environment event IDs are namespaced and merged`() {
        val scene = AmbientSceneComposer.compose(AmbientWorld.ENCHANTED_FOREST, AmbientEnvironment.CAVE)
        val ids = scene.events.map { it.id }

        assertTrue(ids.any { it.startsWith("world.") })
        assertTrue(ids.any { it.startsWith("environment.") })
        assertTrue(ids.any { it == "context.root_whisper" })
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun `unsupported world environment pair is rejected explicitly`() {
        val supported = AmbientSceneComposer.supportedEnvironments(AmbientWorld.COZY_TAVERN)
        assertFalse(AmbientEnvironment.UNDERWATER in supported)
        val failure = runCatching {
            AmbientSceneComposer.compose(AmbientWorld.COZY_TAVERN, AmbientEnvironment.UNDERWATER)
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun `journey scenes preserve weighted environment choices`() {
        val scenes = AmbientSceneComposer.journeyScenes(AmbientWorld.OCEAN_VOYAGE)
        val weights = scenes.associate { it.environment to it.transitionWeight }

        assertEquals(6, weights[AmbientEnvironment.SHIP_DECK])
        assertEquals(5, weights[AmbientEnvironment.UNDERWATER])
        assertEquals(4, weights[AmbientEnvironment.OPEN_AIR])
    }
}
