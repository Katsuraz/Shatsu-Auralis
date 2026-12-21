package com.auralis.music.data.ambient

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.auralis.music.domain.ambient.*
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.max

/**
 * Android output adapter. Asset decode/preparation runs on a separate single-thread executor;
 * the render thread only applies prepared-voice commands, mixes bounded blocks and writes PCM.
 */
class AndroidAudioTrackAmbientEngine(
    private val preparation: AmbientVoicePreparationService,
    private val maxVoices: Int = 12,
    commandCapacity: Int = 64
) : AmbientPlaybackEngine {
    private sealed interface AudioCommand {
        data class Add(val voice: PreparedAmbientVoice, val gain: Float, val position: AmbientPosition, val fadeMs: Long) : AudioCommand
        data class Fade(val id: String, val durationMs: Long) : AudioCommand
        data class Remove(val id: String) : AudioCommand
        data class Mix(val settings: AmbientMixSettings) : AudioCommand
        data class Acoustics(val profile: AmbientAcousticProfile) : AudioCommand
        data object Reset : AudioCommand
    }

    @Volatile
    override var state: AmbientPlaybackState = AmbientPlaybackState.STOPPED
        private set

    private val running = AtomicBoolean(false)
    private val commands = ArrayBlockingQueue<AudioCommand>(commandCapacity)
    private val preparationExecutor = Executors.newSingleThreadExecutor { task ->
        Thread(task, "Shatsu-Ambient-Prepare").apply { isDaemon = true }
    }
    private val mixer = AmbientPcmMixer(maxVoices = maxVoices)
    private val output = ShortArray(BLOCK_FRAMES * 2)
    @Volatile private var audioTrack: AudioTrack? = null
    @Volatile private var renderThread: Thread? = null
    @Volatile private var mixSettings = AmbientMixSettings(maxVoices = maxVoices)

    init {
        require(maxVoices in 1..16)
        require(commandCapacity >= 8)
    }

    override fun prepare() {
        if (state == AmbientPlaybackState.PLAYING || state == AmbientPlaybackState.PAUSED) return
        state = AmbientPlaybackState.PREPARING
    }

    override fun start() {
        if (state == AmbientPlaybackState.PLAYING) return
        if (state == AmbientPlaybackState.PAUSED) {
            resume()
            return
        }
        if (state == AmbientPlaybackState.STOPPED) prepare()
        val minimum = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        check(minimum > 0) { "AudioTrack does not support the required PCM output format" }
        val bufferBytes = max(minimum * 2, BLOCK_FRAMES * 2 * 2)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        check(track.state == AudioTrack.STATE_INITIALIZED) {
            track.release()
            "AudioTrack initialization failed"
        }
        audioTrack = track
        track.play()
        running.set(true)
        state = AmbientPlaybackState.PLAYING
        renderThread = Thread(::renderLoop, "Shatsu-Ambient-Audio").apply {
            isDaemon = true
            start()
        }
    }

    override fun pause() {
        if (state != AmbientPlaybackState.PLAYING) return
        audioTrack?.pause()
        state = AmbientPlaybackState.PAUSED
    }

    override fun resume() {
        if (state != AmbientPlaybackState.PAUSED) return
        audioTrack?.play()
        state = AmbientPlaybackState.PLAYING
    }

    override fun stop(fadeOutMs: Long) {
        if (state == AmbientPlaybackState.STOPPED) return
        state = AmbientPlaybackState.STOPPING
        if (fadeOutMs > 0L) {
            // Stop is intentionally bounded; the render thread drains a short fade before teardown.
            enqueue(AudioCommand.Mix(mixSettings.copy(masterGain = 0f)))
            try { Thread.sleep(fadeOutMs.coerceAtMost(2_000L)) } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        running.set(false)
        renderThread?.join(1_000L)
        renderThread = null
        audioTrack?.let { track ->
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            track.release()
        }
        audioTrack = null
        commands.clear()
        mixer.reset()
        mixSettings = AmbientMixSettings(maxVoices = maxVoices)
        state = AmbientPlaybackState.STOPPED
    }

    override fun applyMix(settings: AmbientMixSettings) {
        require(settings.maxVoices <= maxVoices)
        mixSettings = settings
        enqueue(AudioCommand.Mix(settings))
    }

    override fun applyScene(plan: AmbientSceneMixPlan) {
        enqueue(AudioCommand.Acoustics(plan.acousticProfile))
        plan.stopVoices.forEach { enqueue(AudioCommand.Fade(it.voiceId, it.fadeOutMs)) }
        plan.startVoices.forEach { request ->
            preparationExecutor.execute {
                runCatching {
                    preparation.prepareVoice(request.voiceId, request.assetId, request.loop)
                }.onSuccess { voice ->
                    enqueue(AudioCommand.Add(voice, request.gain, request.position, request.fadeInMs))
                }
            }
        }
    }

    override fun playOneShot(request: AmbientVoiceRequest): Boolean {
        if (request.role != AmbientLayerRole.SIGNATURE_EVENT) return false
        return try {
            preparationExecutor.execute {
                runCatching {
                    preparation.prepareVoice(request.voiceId, request.assetId, request.loop)
                }.onSuccess { voice ->
                    enqueue(AudioCommand.Add(voice, request.gain, request.position, request.fadeInMs))
                }
            }
            true
        } catch (_: java.util.concurrent.RejectedExecutionException) {
            false
        }
    }

    override fun stopVoice(voiceId: String, fadeOutMs: Long) {
        enqueue(AudioCommand.Fade(voiceId, fadeOutMs))
    }

    override fun release() {
        stop(0L)
        preparationExecutor.shutdownNow()
        preparation.clearCache()
    }

    private fun enqueue(command: AudioCommand) {
        check(commands.offer(command)) { "Ambient audio command queue is full" }
    }

    private fun renderLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val track = audioTrack ?: return
        while (running.get()) {
            drainCommands()
            if (state == AmbientPlaybackState.PAUSED) {
                try { Thread.sleep(12L) } catch (_: InterruptedException) { break }
                continue
            }
            val frames = mixer.renderInto(output, BLOCK_FRAMES)
            if (frames == 0) {
                output.fill(0)
            }
            var offset = 0
            while (offset < output.size && running.get()) {
                val written = track.write(output, offset, output.size - offset, AudioTrack.WRITE_BLOCKING)
                if (written < 0) {
                    running.set(false)
                    state = AmbientPlaybackState.STOPPING
                    break
                }
                if (written == 0) break
                offset += written
            }
        }
    }

    private fun drainCommands() {
        while (true) {
            when (val command = commands.poll() ?: return) {
                is AudioCommand.Add -> mixer.addVoice(command.voice, command.gain, command.position, command.fadeMs)
                is AudioCommand.Fade -> mixer.fadeOutVoice(command.id, command.durationMs)
                is AudioCommand.Remove -> mixer.removeVoice(command.id)
                is AudioCommand.Mix -> mixer.updateMix(command.settings)
                is AudioCommand.Acoustics -> mixer.updateAcoustics(command.profile)
                AudioCommand.Reset -> mixer.reset()
            }
        }
    }

    private companion object {
        const val SAMPLE_RATE = 48_000
        const val BLOCK_FRAMES = 512
    }
}
