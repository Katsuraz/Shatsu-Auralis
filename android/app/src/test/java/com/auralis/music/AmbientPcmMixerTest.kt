package com.auralis.music

import com.auralis.music.data.ambient.AmbientPcmMixer
import com.auralis.music.domain.ambient.*
import org.junit.Assert.*
import org.junit.Test

class AmbientPcmMixerTest {
    private fun voice(id: String, values: ShortArray, loop: Boolean = false) =
        PreparedAmbientVoice(
            id,
            PreparedAmbientPcm(
                assetId = id,
                sampleRateHz = 48_000,
                channelCount = 2,
                samples = values
            ),
            loop
        )

    @Test
    fun `mixes prepared stereo voices into caller buffer`() {
        val mixer = AmbientPcmMixer(maxVoices = 2)
        mixer.updateMix(AmbientMixSettings(masterGain = 1f, ambientMusicBalance = 1f, maxVoices = 2))
        val input = ShortArray(16) { 12_000 }
        assertTrue(mixer.addVoice(voice("bed", input, loop = true), 1f, AmbientPosition.CENTER))
        val output = ShortArray(8)
        assertEquals(4, mixer.renderInto(output, 4))
        assertTrue(output.any { it != 0.toShort() })
        assertEquals(1, mixer.activeVoiceCount())
    }

    @Test
    fun `voice budget rejects additional voices`() {
        val mixer = AmbientPcmMixer(maxVoices = 1)
        assertTrue(mixer.addVoice(voice("one", ShortArray(8) { 1000 }, true), 1f, AmbientPosition.CENTER))
        assertFalse(mixer.addVoice(voice("two", ShortArray(8) { 1000 }, true), 1f, AmbientPosition.CENTER))
    }

    @Test
    fun `fade out removes voice after its envelope reaches silence`() {
        val mixer = AmbientPcmMixer(maxVoices = 1)
        mixer.addVoice(voice("bed", ShortArray(48_000 * 2) { 8_000 }, true), 1f, AmbientPosition.CENTER)
        assertTrue(mixer.fadeOutVoice("bed", 1L))
        mixer.renderInto(ShortArray(192), 96)
        assertEquals(0, mixer.activeVoiceCount())
    }

    @Test
    fun `acoustic profile updates shared reverb and filtering safely`() {
        val mixer = AmbientPcmMixer(maxVoices = 1)
        mixer.updateAcoustics(AmbientAcousticProfile(
            reverbMix = .6f,
            reverbDecaySeconds = 5f,
            highFrequencyDamping = .5f,
            occlusion = .2f,
            lowPassHz = 3200,
            stereoWidth = .7f
        ))
        mixer.addVoice(voice("cave", ShortArray(256) { 5_000 }, true), .5f, AmbientPosition.REAR_LEFT)
        val output = ShortArray(128)
        assertEquals(64, mixer.renderInto(output, 64))
    }
}
