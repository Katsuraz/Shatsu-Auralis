package com.auralis.music.domain.ambient

/** Lifecycle is explicit so the ambient engine never silently resumes after process recreation. */
enum class AmbientPlaybackState { STOPPED, PREPARING, PLAYING, PAUSED, STOPPING }

data class AmbientMixSettings(
    val masterGain: Float = 0.7f,
    val musicDuckGain: Float = 1f,
    val ambientMusicBalance: Float = 0.35f,
    val crossfadeMs: Long = 4_000L,
    val maxVoices: Int = 12,
    val maxOneShots: Int = 3
) {
    init {
        require(masterGain in 0f..1f)
        require(musicDuckGain in 0f..1f)
        require(ambientMusicBalance in 0f..1f)
        require(crossfadeMs in 250L..15_000L)
        require(maxVoices in 1..16)
        require(maxOneShots in 0..4)
    }

    /** Linear gains are kept independent; the music player is never modified by this model. */
    val ambientOutputGain: Float get() = masterGain * ambientMusicBalance
}

data class AmbientVoiceRequest(
    val voiceId: String,
    val assetId: String,
    val role: AmbientLayerRole,
    val gain: Float,
    val position: AmbientPosition,
    val loop: Boolean,
    val fadeInMs: Long = 0L
) {
    init {
        require(voiceId.isNotBlank() && assetId.isNotBlank())
        require(gain in 0f..1f && fadeInMs >= 0L)
    }
}

data class AmbientVoiceStop(val voiceId: String, val fadeOutMs: Long) {
    init {
        require(voiceId.isNotBlank() && fadeOutMs >= 0L)
    }
}

data class AmbientSceneMixPlan(
    val environment: AmbientEnvironment,
    val acousticProfile: AmbientAcousticProfile,
    val startVoices: List<AmbientVoiceRequest>,
    val stopVoices: List<AmbientVoiceStop>,
    val crossfadeMs: Long
) {
    init { require(crossfadeMs >= 0L) }
}

/**
 * Platform adapter contract. Implementations must preload/decode/cache away from the real-time
 * audio callback. The callback may only consume already prepared buffers and bounded parameters.
 */
interface AmbientPlaybackEngine {
    val state: AmbientPlaybackState
    fun prepare()
    fun start()
    fun pause()
    fun resume()
    fun stop(fadeOutMs: Long = 500L)
    fun applyMix(settings: AmbientMixSettings)
    fun applyScene(plan: AmbientSceneMixPlan)
    fun playOneShot(request: AmbientVoiceRequest): Boolean
    fun stopVoice(voiceId: String, fadeOutMs: Long = 250L)
    fun release()
}

/** Pure coordinator that validates voice budgets before delegating to a platform engine. */
class AmbientPlaybackCoordinator(
    private val engine: AmbientPlaybackEngine,
    initialSettings: AmbientMixSettings = AmbientMixSettings()
) {
    var settings: AmbientMixSettings = initialSettings
        private set

    private val activeVoices = linkedMapOf<String, AmbientVoiceRequest>()

    fun updateMix(next: AmbientMixSettings) {
        settings = next
        engine.applyMix(next)
    }

    fun applyScene(plan: AmbientSceneMixPlan) {
        val retained = activeVoices.filterKeys { key -> plan.stopVoices.none { it.voiceId == key } }
        val resultingIds = retained.keys + plan.startVoices.map { it.voiceId }
        require(resultingIds.distinct().size == resultingIds.size) { "Scene plan contains duplicate voice IDs" }
        require(resultingIds.size <= settings.maxVoices) { "Scene plan exceeds the configured voice budget" }
        val resultingOneShots = retained.values.count { it.role == AmbientLayerRole.SIGNATURE_EVENT } +
            plan.startVoices.count { it.role == AmbientLayerRole.SIGNATURE_EVENT }
        require(resultingOneShots <= settings.maxOneShots) {
            "Scene plan exceeds the one-shot budget"
        }

        engine.applyScene(plan)
        plan.stopVoices.forEach { activeVoices.remove(it.voiceId) }
        plan.startVoices.forEach { activeVoices[it.voiceId] = it }
    }

    fun playOneShot(request: AmbientVoiceRequest): Boolean {
        require(request.role == AmbientLayerRole.SIGNATURE_EVENT) {
            "One-shot requests must use the signature-event role"
        }
        val oneShots = activeVoices.values.count { it.role == AmbientLayerRole.SIGNATURE_EVENT }
        if (activeVoices.size >= settings.maxVoices || oneShots >= settings.maxOneShots) return false
        if (request.voiceId in activeVoices) return false
        val started = engine.playOneShot(request)
        if (started) activeVoices[request.voiceId] = request
        return started
    }

    fun voiceFinished(voiceId: String) {
        activeVoices.remove(voiceId)
    }

    fun activeVoiceCount(): Int = activeVoices.size

    fun activeOneShotCount(): Int = activeVoices.values.count { it.role == AmbientLayerRole.SIGNATURE_EVENT }

    fun stop(fadeOutMs: Long = 500L) {
        engine.stop(fadeOutMs)
        activeVoices.clear()
    }

    fun release() {
        engine.release()
        activeVoices.clear()
    }
}
