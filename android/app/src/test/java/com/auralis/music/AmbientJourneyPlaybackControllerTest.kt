package com.auralis.music

import com.auralis.music.domain.ambient.*
import org.junit.Assert.*
import org.junit.Test

class AmbientJourneyPlaybackControllerTest {
    private class Engine : AmbientPlaybackEngine {
        override var state = AmbientPlaybackState.STOPPED
        val plans = mutableListOf<AmbientSceneMixPlan>()
        val events = mutableListOf<AmbientVoiceRequest>()
        override fun prepare() { state = AmbientPlaybackState.PREPARING }
        override fun start() { state = AmbientPlaybackState.PLAYING }
        override fun pause() { state = AmbientPlaybackState.PAUSED }
        override fun resume() { state = AmbientPlaybackState.PLAYING }
        override fun stop(fadeOutMs: Long) { state = AmbientPlaybackState.STOPPED }
        override fun applyMix(settings: AmbientMixSettings) = Unit
        override fun applyScene(plan: AmbientSceneMixPlan) { plans += plan }
        override fun playOneShot(request: AmbientVoiceRequest): Boolean { events += request; return true }
        override fun stopVoice(voiceId: String, fadeOutMs: Long) = Unit
        override fun release() = Unit
    }

    @Test fun `begin composes and submits initial world scene layers`() {
        val engine = Engine()
        val controller = AmbientJourneyPlaybackController(
            AmbientWorld.ENCHANTED_FOREST, AmbientPlaybackCoordinator(engine), seed = 12L
        )
        val scene = controller.begin(0L)
        assertEquals(AmbientWorld.ENCHANTED_FOREST, scene.world)
        assertEquals(scene.environment, engine.plans.single().environment)
        assertTrue(engine.plans.single().startVoices.isNotEmpty())
    }

    @Test fun `tick waits for a journey transition and applies a layer diff when due`() {
        val engine = Engine()
        val controller = AmbientJourneyPlaybackController(
            AmbientWorld.OCEAN_VOYAGE,
            AmbientPlaybackCoordinator(engine),
            seed = 4L,
            mixSettings = AmbientMixSettings(crossfadeMs = 1_000L)
        )
        controller.begin(0L)
        val initialCount = engine.plans.size
        assertNull(controller.tick(1L))
        assertEquals(initialCount, engine.plans.size)
        val transition = controller.tick(300_000L)
        assertNotNull(transition)
        assertEquals(initialCount + 1, engine.plans.size)
        assertTrue(engine.plans.last().crossfadeMs == 1_000L)
    }

    @Test fun `stop clears active journey and playback voices`() {
        val engine = Engine()
        val controller = AmbientJourneyPlaybackController(
            AmbientWorld.MEDIEVAL_FANTASY, AmbientPlaybackCoordinator(engine), seed = 7L
        )
        controller.begin(0L)
        controller.stop()
        assertNull(controller.currentScene())
        assertEquals(AmbientPlaybackState.STOPPED, engine.state)
    }
}
