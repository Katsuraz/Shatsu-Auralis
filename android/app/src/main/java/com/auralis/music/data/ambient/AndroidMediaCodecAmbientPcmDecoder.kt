package com.auralis.music.data.ambient

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.auralis.music.domain.ambient.AmbientAssetManifestEntry
import com.auralis.music.domain.ambient.AmbientPcmDecodeException
import com.auralis.music.domain.ambient.AmbientPcmDecoder
import com.auralis.music.domain.ambient.PreparedAmbientPcm
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Synchronous platform decoder for worker/IO dispatchers only.
 *
 * MediaExtractor/MediaCodec decode the local verified file. Decoded mono/stereo PCM16 or PCM float
 * is normalized to 48 kHz stereo PCM16. No network access and no work on the AudioTrack callback.
 */
class AndroidMediaCodecAmbientPcmDecoder : AmbientPcmDecoder {
    override fun decode(
        asset: AmbientAssetManifestEntry,
        verifiedFile: File
    ): PreparedAmbientPcm {
        if (!verifiedFile.isFile) throw AmbientPcmDecodeException(asset.assetId, "Verified file is missing")
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(verifiedFile.absolutePath)
            val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw AmbientPcmDecodeException(asset.assetId, "No audio track found")
            extractor.selectTrack(trackIndex)
            val inputFormat = extractor.getTrackFormat(trackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME)
                ?: throw AmbientPcmDecodeException(asset.assetId, "Audio MIME type is missing")
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val sourceRate = inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val sourceChannels = inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            if (sourceRate <= 0 || sourceChannels !in 1..2) {
                throw AmbientPcmDecodeException(asset.assetId, "Unsupported source rate/channel count")
            }

            val decoded = ShortAccumulator()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var outputRate = sourceRate
            var outputChannels = sourceChannels
            var outputEncoding = AudioFormat.ENCODING_PCM_16BIT
            var sawOutputFormat = false

            while (!outputDone) {
                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)
                            ?: throw AmbientPcmDecodeException(asset.assetId, "Decoder input buffer unavailable")
                        val sampleSize = extractor.readSampleData(inputBuffer, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inputIndex, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val format = codec.outputFormat
                        outputRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        outputChannels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        outputEncoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING))
                            format.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        else AudioFormat.ENCODING_PCM_16BIT
                        if (outputChannels !in 1..2 || outputRate <= 0) {
                            throw AmbientPcmDecodeException(asset.assetId, "Unsupported decoded PCM format")
                        }
                        if (outputEncoding != AudioFormat.ENCODING_PCM_16BIT &&
                            outputEncoding != AudioFormat.ENCODING_PCM_FLOAT) {
                            throw AmbientPcmDecodeException(asset.assetId, "Only PCM16 and PCM float output are supported")
                        }
                        sawOutputFormat = true
                    }
                    outputIndex >= 0 -> {
                        val buffer = codec.getOutputBuffer(outputIndex)
                        if (buffer != null && info.size > 0) {
                            if (!sawOutputFormat) {
                                throw AmbientPcmDecodeException(asset.assetId, "Decoder emitted PCM before output format")
                            }
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            appendPcm(buffer.slice().order(ByteOrder.LITTLE_ENDIAN), outputEncoding, outputChannels, decoded)
                        }
                        outputDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        codec.releaseOutputBuffer(outputIndex, false)
                    }
                }
            }

            val source = decoded.toArray()
            if (source.isEmpty()) throw AmbientPcmDecodeException(asset.assetId, "Decoded audio is empty")
            val normalized = normalizeToStereo48k(source, outputRate, outputChannels)
            val totalFrames = normalized.size / 2
            val loopStart = asset.loopStartMs?.let { msToFrame(it, totalFrames) } ?: 0
            val loopEnd = asset.loopEndMs?.let { msToFrame(it, totalFrames) } ?: totalFrames
            val safeLoopStart = loopStart.coerceIn(0, max(0, totalFrames - 1))
            val safeLoopEnd = loopEnd.coerceIn(safeLoopStart + 1, totalFrames)
            return PreparedAmbientPcm(
                assetId = asset.assetId,
                sampleRateHz = PreparedAmbientPcm.CANONICAL_SAMPLE_RATE_HZ,
                channelCount = PreparedAmbientPcm.CANONICAL_CHANNEL_COUNT,
                samples = normalized,
                loopStartFrame = safeLoopStart,
                loopEndFrameExclusive = safeLoopEnd
            )
        } catch (error: AmbientPcmDecodeException) {
            throw error
        } catch (error: Exception) {
            throw AmbientPcmDecodeException(asset.assetId, error.message ?: "Platform decoder failed", error)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun appendPcm(
        buffer: ByteBuffer,
        encoding: Int,
        channels: Int,
        output: ShortAccumulator
    ) {
        val bytesPerSample = if (encoding == AudioFormat.ENCODING_PCM_FLOAT) 4 else 2
        val frameBytes = channels * bytesPerSample
        val completeBytes = buffer.remaining() / frameBytes * frameBytes
        val frames = completeBytes / frameBytes
        repeat(frames) {
            repeat(channels) {
                val sample = if (encoding == AudioFormat.ENCODING_PCM_FLOAT) {
                    (buffer.float.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
                } else buffer.short
                output.add(sample)
            }
        }
    }

    private fun normalizeToStereo48k(input: ShortArray, sourceRate: Int, sourceChannels: Int): ShortArray {
        val sourceFrames = input.size / sourceChannels
        val targetFrames = max(1, (sourceFrames.toLong() * 48_000L / sourceRate).toInt())
        val result = ShortArray(targetFrames * 2)
        for (target in 0 until targetFrames) {
            val sourcePosition = target.toDouble() * sourceRate / 48_000.0
            val first = floor(sourcePosition).toInt().coerceIn(0, sourceFrames - 1)
            val second = min(first + 1, sourceFrames - 1)
            val fraction = (sourcePosition - first).toFloat()
            val leftA = input[first * sourceChannels].toFloat()
            val leftB = input[second * sourceChannels].toFloat()
            val left = (leftA + (leftB - leftA) * fraction).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            val right = if (sourceChannels == 2) {
                val rightA = input[first * 2 + 1].toFloat()
                val rightB = input[second * 2 + 1].toFloat()
                (rightA + (rightB - rightA) * fraction).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            } else left
            result[target * 2] = left.toShort()
            result[target * 2 + 1] = right.toShort()
        }
        return result
    }

    private fun msToFrame(milliseconds: Long, totalFrames: Int): Int =
        (milliseconds.coerceAtLeast(0L) * 48_000L / 1_000L).coerceIn(0L, totalFrames.toLong()).toInt()

    private class ShortAccumulator {
        private var values = ShortArray(16_384)
        private var count = 0

        fun add(value: Short) {
            if (count == values.size) values = values.copyOf(values.size * 2)
            values[count++] = value
        }

        fun toArray(): ShortArray = values.copyOf(count)
    }

    private companion object {
        const val TIMEOUT_US = 10_000L
    }
}
