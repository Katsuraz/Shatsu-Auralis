package com.auralis.music.data.ambient

import com.auralis.music.domain.ambient.AmbientAcousticProfile
import com.auralis.music.domain.ambient.AmbientMixSettings
import com.auralis.music.domain.ambient.AmbientPosition
import com.auralis.music.domain.ambient.PreparedAmbientVoice
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Allocation-free block mixer for the Adventuring Ambient audio thread.
 *
 * All methods are audio-thread confined. Callers must serialize control changes with renderInto;
 * UI/IO threads must send commands through an engine-owned queue rather than calling this directly.
 * Buffers, voice slots and the shared delay/reverb line are allocated at construction time.
 */
class AmbientPcmMixer(
    private val sampleRateHz: Int = 48_000,
    maxVoices: Int = 12,
    reverbBufferSeconds: Float = 1.25f
) {
    private data class Slot(
        var voice: PreparedAmbientVoice? = null,
        var gain: Float = 0f,
        var targetGain: Float = 0f,
        var gainStep: Float = 0f,
        var remainingFadeFrames: Int = 0,
        var panLeft: Float = 0.7071f,
        var panRight: Float = 0.7071f,
        var lowPassStateLeft: Float = 0f,
        var lowPassStateRight: Float = 0f
    )

    private val slots = Array(maxVoices) { Slot() }
    private val scratch = ShortArray(2 * 2048)
    private val delaySize = max(1, (sampleRateHz * reverbBufferSeconds).toInt())
    private val delayLeft = FloatArray(delaySize)
    private val delayRight = FloatArray(delaySize)
    private var delayCursor = 0
    private var settings = AmbientMixSettings(maxVoices = maxVoices)
    private var acoustic = AmbientAcousticProfile(0f, 0f, 0f, 0f)
    private var reverbFeedback = 0f
    private var reverbWet = 0f
    private var lowPassHz = 20_000
    private var lowPassAlpha = 1f
    private var outputGain = settings.ambientOutputGain

    init {
        require(sampleRateHz == 48_000) { "Mixer currently requires canonical 48 kHz PCM" }
        require(maxVoices in 1..16)
        require(reverbBufferSeconds in .25f..4f)
    }

    fun addVoice(voice: PreparedAmbientVoice, gain: Float, position: AmbientPosition, fadeInMs: Long = 0L): Boolean {
        require(gain in 0f..1f && fadeInMs >= 0L)
        if (slots.any { it.voice?.voiceId == voice.voiceId }) return false
        val slot = slots.firstOrNull { it.voice == null } ?: return false
        val pan = panFor(position)
        slot.voice = voice
        slot.panLeft = pan.first
        slot.panRight = pan.second
        slot.lowPassStateLeft = 0f
        slot.lowPassStateRight = 0f
        setGain(slot, if (fadeInMs == 0L) gain else 0f, gain, fadeInMs)
        return true
    }

    fun fadeOutVoice(voiceId: String, durationMs: Long): Boolean {
        require(durationMs >= 0L)
        val slot = slots.firstOrNull { it.voice?.voiceId == voiceId } ?: return false
        setGain(slot, slot.gain, 0f, durationMs)
        return true
    }

    fun removeVoice(voiceId: String): Boolean {
        val slot = slots.firstOrNull { it.voice?.voiceId == voiceId } ?: return false
        clear(slot)
        return true
    }

    fun updateMix(next: AmbientMixSettings) {
        require(next.maxVoices <= slots.size) { "Mix settings exceed allocated voice slots" }
        settings = next
        outputGain = next.ambientOutputGain
    }

    fun updateAcoustics(profile: AmbientAcousticProfile) {
        acoustic = profile
        reverbWet = profile.reverbMix * (1f - profile.occlusion * .35f)
        reverbFeedback = (profile.reverbDecaySeconds / 12f * .78f).coerceIn(0f, .78f)
        lowPassHz = profile.lowPassHz ?: (20_000f * (1f - profile.highFrequencyDamping * .55f)).toInt()
        val cutoff = lowPassHz.coerceIn(200, 20_000).toFloat()
        lowPassAlpha = (1f - kotlin.math.exp((-2f * PI.toFloat() * cutoff) / sampleRateHz)).coerceIn(.001f, 1f)
    }

    /** Mixes up to 2048 frames into caller-owned interleaved stereo PCM16 output. */
    fun renderInto(destination: ShortArray, frameCount: Int): Int {
        require(frameCount in 0..2048)
        require(destination.size >= frameCount * 2)
        if (frameCount == 0) return 0
        destination.fill(0, 0, frameCount * 2)
        var anyVoice = false

        var frame = 0
        while (frame < frameCount) {
            var left = 0f
            var right = 0f
            for (slot in slots) {
                val voice = slot.voice ?: continue
                anyVoice = true
                if (slot.remainingFadeFrames > 0) {
                    slot.gain += slot.gainStep
                    slot.remainingFadeFrames--
                    if (slot.remainingFadeFrames == 0) slot.gain = slot.targetGain
                }
                val read = voice.readInto(scratch, 0, 1)
                if (read == 0) {
                    clear(slot)
                    continue
                }
                val sourceL = scratch[0].toFloat() / Short.MAX_VALUE
                val sourceR = scratch[1].toFloat() / Short.MAX_VALUE
                slot.lowPassStateLeft += lowPassAlpha * (sourceL - slot.lowPassStateLeft)
                slot.lowPassStateRight += lowPassAlpha * (sourceR - slot.lowPassStateRight)
                val voiceGain = slot.gain
                left += slot.lowPassStateLeft * voiceGain * slot.panLeft
                right += slot.lowPassStateRight * voiceGain * slot.panRight
                if (slot.remainingFadeFrames == 0 && slot.targetGain == 0f && slot.gain == 0f) clear(slot)
            }

            val delayedL = delayLeft[delayCursor]
            val delayedR = delayRight[delayCursor]
            val wetL = left + delayedL * reverbWet
            val wetR = right + delayedR * reverbWet
            delayLeft[delayCursor] = (left * reverbWet + delayedL * reverbFeedback).coerceIn(-1f, 1f)
            delayRight[delayCursor] = (right * reverbWet + delayedR * reverbFeedback).coerceIn(-1f, 1f)
            delayCursor++
            if (delayCursor == delaySize) delayCursor = 0

            val mixedL = softLimit(wetL * outputGain)
            val mixedR = softLimit(wetR * outputGain)
            destination[frame * 2] = (mixedL * Short.MAX_VALUE).toInt().toShort()
            destination[frame * 2 + 1] = (mixedR * Short.MAX_VALUE).toInt().toShort()
            frame++
        }
        return if (anyVoice || reverbWet > 0f) frameCount else 0
    }

    fun activeVoiceCount(): Int = slots.count { it.voice != null }

    fun reset() {
        slots.forEach(::clear)
        delayLeft.fill(0f)
        delayRight.fill(0f)
        delayCursor = 0
    }

    private fun setGain(slot: Slot, from: Float, to: Float, durationMs: Long) {
        slot.targetGain = to
        val frames = (durationMs * sampleRateHz / 1000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        if (frames <= 0) {
            slot.gain = to
            slot.gainStep = 0f
            slot.remainingFadeFrames = 0
        } else {
            slot.gain = from
            slot.gainStep = (to - from) / frames
            slot.remainingFadeFrames = frames
        }
    }

    private fun clear(slot: Slot) {
        slot.voice = null
        slot.gain = 0f
        slot.targetGain = 0f
        slot.gainStep = 0f
        slot.remainingFadeFrames = 0
        slot.lowPassStateLeft = 0f
        slot.lowPassStateRight = 0f
    }

    private fun panFor(position: AmbientPosition): Pair<Float, Float> {
        val pan = when (position) {
            AmbientPosition.FRONT_LEFT -> -.8f
            AmbientPosition.REAR_LEFT -> -.55f
            AmbientPosition.FRONT_RIGHT -> .8f
            AmbientPosition.REAR_RIGHT -> .55f
            AmbientPosition.DISTANT -> 0f
            AmbientPosition.CENTER -> 0f
        }
        val angle = (pan + 1f) * (PI.toFloat() / 4f)
        val width = acoustic.stereoWidth
        val centered = PI.toFloat() / 4f
        val adjusted = centered + (angle - centered) * width
        val distanceGain = if (position == AmbientPosition.DISTANT) .72f else 1f
        return (cos(adjusted) * distanceGain) to (sin(adjusted) * distanceGain)
    }

    private fun softLimit(value: Float): Float {
        val bounded = value.coerceIn(-2f, 2f)
        return bounded / (1f + kotlin.math.abs(bounded) * .35f)
    }
}
