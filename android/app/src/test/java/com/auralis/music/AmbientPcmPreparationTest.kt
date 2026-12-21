package com.auralis.music

import com.auralis.music.domain.ambient.*
import org.junit.Assert.*
import org.junit.Test

class AmbientPcmPreparationTest {
    private fun pcm(id: String, frames: Int, start: Int = 0, end: Int = frames) =
        PreparedAmbientPcm(
            assetId = id,
            sampleRateHz = 48_000,
            channelCount = 2,
            samples = ShortArray(frames * 2) { it.toShort() },
            loopStartFrame = start,
            loopEndFrameExclusive = end
        )

    @Test
    fun `prepared voice reads PCM into caller buffer`() {
        val voice = PreparedAmbientVoice("voice", pcm("wind", 4), loop = false)
        val output = ShortArray(12) { -1 }
        val count = voice.readInto(output, 1, 4)
        assertEquals(4, count)
        assertEquals(0, output[2])
        assertEquals(7, output[9])
        assertTrue(voice.finished)
        assertEquals(0, voice.readInto(output, 0, 2))
    }

    @Test
    fun `looping voice wraps at declared loop points`() {
        val voice = PreparedAmbientVoice("voice", pcm("waves", 5, start = 1, end = 4), loop = true)
        val output = ShortArray(12)
        assertEquals(6, voice.readInto(output, 0, 6))
        // Frames: 0, 1, 2, 3, 1, 2. Each frame has two interleaved samples.
        assertEquals(listOf<Short>(0, 1, 2, 3, 4, 5, 6, 7, 2, 3, 4, 5), output.toList())
        assertFalse(voice.finished)
    }

    @Test
    fun `prepared cache evicts least recently used entries within byte budget`() {
        val cache = AmbientPreparedPcmCache(maxBytes = 16L)
        val first = pcm("first", 2) // 8 bytes
        val second = pcm("second", 2)
        val third = pcm("third", 2)
        assertTrue(cache.put(first))
        assertTrue(cache.put(second))
        assertNotNull(cache.get("first")) // second becomes least recently used
        assertTrue(cache.put(third))
        assertNotNull(cache.get("first"))
        assertNull(cache.get("second"))
        assertEquals(16L, cache.currentBytes())
    }

    @Test
    fun `oversized prepared assets are not cached`() {
        val cache = AmbientPreparedPcmCache(maxBytes = 8L)
        assertFalse(cache.put(pcm("large", 3)))
        assertEquals(0, cache.size())
        assertEquals(0L, cache.currentBytes())
    }

    @Test
    fun `replacing cache entry adjusts byte accounting`() {
        val cache = AmbientPreparedPcmCache(maxBytes = 64L)
        assertTrue(cache.put(pcm("wind", 2)))
        assertTrue(cache.put(pcm("wind", 4)))
        assertEquals(16L, cache.currentBytes())
        assertEquals(1, cache.size())
    }
}
