package com.auralis.music.domain.ambient

/**
 * Canonical decoded format used by the ambient mixer. Samples are interleaved stereo PCM16
 * at 48 kHz. The backing array is owned by the prepared asset and must not be mutated.
 */
data class PreparedAmbientPcm(
    val assetId: String,
    val sampleRateHz: Int,
    val channelCount: Int,
    val samples: ShortArray,
    val loopStartFrame: Int = 0,
    val loopEndFrameExclusive: Int = samples.size / channelCount
) {
    val frameCount: Int get() = samples.size / channelCount
    val byteSize: Long get() = samples.size.toLong() * Short.SIZE_BYTES

    init {
        require(assetId.isNotBlank())
        require(sampleRateHz == CANONICAL_SAMPLE_RATE_HZ) { "Prepared PCM must be normalized to 48 kHz" }
        require(channelCount == CANONICAL_CHANNEL_COUNT) { "Prepared PCM must be stereo" }
        require(samples.isNotEmpty() && samples.size % channelCount == 0)
        require(loopStartFrame >= 0 && loopEndFrameExclusive > loopStartFrame)
        require(loopEndFrameExclusive <= frameCount)
    }

    companion object {
        const val CANONICAL_SAMPLE_RATE_HZ = 48_000
        const val CANONICAL_CHANNEL_COUNT = 2
    }
}

/** Platform decoder contract. Implementations perform codec and file work off the render thread. */
interface AmbientPcmDecoder {
    fun decode(asset: AmbientAssetManifestEntry, verifiedFile: java.io.File): PreparedAmbientPcm
}

class AmbientPcmDecodeException(
    val assetId: String,
    message: String,
    cause: Throwable? = null
) : IllegalStateException("Could not decode ambient asset $assetId: $message", cause)

/**
 * A prepared voice is a lightweight cursor over immutable decoded PCM.
 * readInto writes into caller-owned storage and performs no allocation.
 */
class PreparedAmbientVoice(
    val voiceId: String,
    val pcm: PreparedAmbientPcm,
    val loop: Boolean
) {
    private var cursorFrame = 0
    var finished: Boolean = false
        private set

    init { require(voiceId.isNotBlank()) }

    fun rewind() {
        cursorFrame = 0
        finished = false
    }

    /** Copies up to [frameCount] stereo frames into [destination] at [destinationFrameOffset]. */
    fun readInto(destination: ShortArray, destinationFrameOffset: Int, frameCount: Int): Int {
        require(destinationFrameOffset >= 0 && frameCount >= 0)
        val requiredSamples = (destinationFrameOffset.toLong() + frameCount.toLong()) * 2L
        require(requiredSamples <= destination.size.toLong()) { "Destination buffer is too small" }
        if (finished || frameCount == 0) return 0

        var written = 0
        val loopStart = if (loop) pcm.loopStartFrame else 0
        val loopEnd = if (loop) pcm.loopEndFrameExclusive else pcm.frameCount
        while (written < frameCount) {
            if (cursorFrame >= loopEnd) {
                if (loop) cursorFrame = loopStart else {
                    finished = true
                    break
                }
            }
            val available = loopEnd - cursorFrame
            val count = minOf(frameCount - written, available)
            val sourceStart = cursorFrame * 2
            val destinationStart = (destinationFrameOffset + written) * 2
            pcm.samples.copyInto(
                destination,
                destinationStart,
                sourceStart,
                sourceStart + count * 2
            )
            cursorFrame += count
            written += count
        }
        return written
    }
}

/**
 * Byte-bounded least-recently-used cache for prepared PCM. All cache operations are expected
 * on a worker/IO dispatcher; the render thread must receive a prepared voice, never call this.
 */
class AmbientPreparedPcmCache(private val maxBytes: Long) {
    private val entries = LinkedHashMap<String, PreparedAmbientPcm>(16, .75f, true)
    private var bytesUsed = 0L

    init { require(maxBytes > 0L) }

    @Synchronized
    fun get(assetId: String): PreparedAmbientPcm? = entries[assetId]

    @Synchronized
    fun put(pcm: PreparedAmbientPcm): Boolean {
        if (pcm.byteSize > maxBytes) return false
        entries.remove(pcm.assetId)?.let { bytesUsed -= it.byteSize }
        while (bytesUsed + pcm.byteSize > maxBytes && entries.isNotEmpty()) {
            val eldest = entries.entries.iterator().next()
            bytesUsed -= eldest.value.byteSize
            entries.remove(eldest.key)
        }
        entries[pcm.assetId] = pcm
        bytesUsed += pcm.byteSize
        return true
    }

    @Synchronized
    fun remove(assetId: String): Boolean {
        val removed = entries.remove(assetId) ?: return false
        bytesUsed -= removed.byteSize
        return true
    }

    @Synchronized
    fun clear() {
        entries.clear()
        bytesUsed = 0L
    }

    @Synchronized
    fun currentBytes(): Long = bytesUsed

    @Synchronized
    fun size(): Int = entries.size
}
