package com.auralis.music

import com.auralis.music.domain.ambient.*
import org.junit.Assert.*
import org.junit.Test

class AmbientPlaybackContractTest {
    private class FakeEngine : AmbientPlaybackEngine {
        override var state = AmbientPlaybackState.STOPPED
        var lastMix: AmbientMixSettings? = null
        var lastPlan: AmbientSceneMixPlan? = null
        var acceptedOneShots = true
        var released = false
        override fun prepare() { state = AmbientPlaybackState.PREPARING }
        override fun start() { state = AmbientPlaybackState.PLAYING }
        override fun pause() { state = AmbientPlaybackState.PAUSED }
        override fun resume() { state = AmbientPlaybackState.PLAYING }
        override fun stop(fadeOutMs: Long) { state = AmbientPlaybackState.STOPPED }
        override fun applyMix(settings: AmbientMixSettings) { lastMix = settings }
        override fun applyScene(plan: AmbientSceneMixPlan) { lastPlan = plan }
        override fun playOneShot(request: AmbientVoiceRequest) = acceptedOneShots
        override fun stopVoice(voiceId: String, fadeOutMs: Long) = Unit
        override fun release() { released = true }
    }

    private fun voice(id: String, role: AmbientLayerRole = AmbientLayerRole.BED) =
        AmbientVoiceRequest(id, "asset.$id", role, .5f, AmbientPosition.CENTER, role != AmbientLayerRole.SIGNATURE_EVENT)

    @Test
    fun `mix settings remain independent and are delegated`() {
        val engine = FakeEngine()
        val coordinator = AmbientPlaybackCoordinator(engine)
        val settings = AmbientMixSettings(masterGain = .8f, ambientMusicBalance = .25f)
        coordinator.updateMix(settings)
        assertEquals(settings, engine.lastMix)
        assertEquals(.2f, settings.ambientOutputGain, .001f)
    }

    @Test
    fun `scene plans are delegated and voice counts tracked`() {
        val engine = FakeEngine()
        val coordinator = AmbientPlaybackCoordinator(engine)
        val plan = AmbientSceneMixPlan(
            AmbientEnvironment.CAVE,
            AmbientEnvironmentDefaults.get(AmbientEnvironment.CAVE).acousticProfile,
            listOf(voice("cave-bed")),
            emptyList(),
            3_000L
        )
        coordinator.applyScene(plan)
        assertEquals(plan, engine.lastPlan)
        assertEquals(1, coordinator.activeVoiceCount())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `scene plan cannot exceed voice budget`() {
        val engine = FakeEngine()
        val coordinator = AmbientPlaybackCoordinator(engine, AmbientMixSettings(maxVoices = 1))
        coordinator.applyScene(
            AmbientSceneMixPlan(
                AmbientEnvironment.CAVE,
                AmbientEnvironmentDefaults.get(AmbientEnvironment.CAVE).acousticProfile,
                listOf(voice("a"), voice("b")),
                emptyList(),
                1_000L
            )
        )
    }

    @Test
    fun `one shot budget is enforced and finished voices release capacity`() {
        val engine = FakeEngine()
        val coordinator = AmbientPlaybackCoordinator(engine, AmbientMixSettings(maxOneShots = 1))
        assertTrue(coordinator.playOneShot(voice("event-a", AmbientLayerRole.SIGNATURE_EVENT)))
        assertFalse(coordinator.playOneShot(voice("event-b", AmbientLayerRole.SIGNATURE_EVENT)))
        coordinator.voiceFinished("event-a")
        assertTrue(coordinator.playOneShot(voice("event-b", AmbientLayerRole.SIGNATURE_EVENT)))
    }

    @Test
    fun `engine refusal does not reserve a voice`() {
        val engine = FakeEngine().apply { acceptedOneShots = false }
        val coordinator = AmbientPlaybackCoordinator(engine)
        assertFalse(coordinator.playOneShot(voice("event-a", AmbientLayerRole.SIGNATURE_EVENT)))
        assertEquals(0, coordinator.activeVoiceCount())
    }

    @Test
    fun `release clears coordinator state and releases engine`() {
        val engine = FakeEngine()
        val coordinator = AmbientPlaybackCoordinator(engine)
        coordinator.playOneShot(voice("event-a", AmbientLayerRole.SIGNATURE_EVENT))
        coordinator.release()
        assertTrue(engine.released)
        assertEquals(0, coordinator.activeVoiceCount())
    }
}
