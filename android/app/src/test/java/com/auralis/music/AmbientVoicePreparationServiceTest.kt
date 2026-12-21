package com.auralis.music

import com.auralis.music.data.ambient.AmbientVoicePreparationService
import com.auralis.music.domain.ambient.*
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.security.MessageDigest
import org.junit.Assert.*
import org.junit.Test

class AmbientVoicePreparationServiceTest {
    private val bytes = byteArrayOf(1, 2, 3, 4)
    private val hash = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun `preparation verifies local file and caches decoded PCM`() {
        val root = Files.createTempDirectory("ambient-prepare").toFile()
        try {
            val entry = AmbientAssetManifestEntry(
                assetId = "rain", fileName = "rain.ogg", format = AmbientAssetFormat.OGG,
                creator = "Test", sourceUrl = "https://example.org/rain.ogg",
                license = AmbientAssetLicense.CC0, licenseName = "CC0",
                attribution = null, retrievedOn = "2026-12-21", durationMs = 1000,
                sha256 = hash, sizeBytes = bytes.size.toLong()
            )
            val catalog = AmbientAssetCatalog(listOf(entry))
            val files = LocalAmbientAssetRepository(root, catalog)
            files.import("rain", ByteArrayInputStream(bytes))
            var decodeCount = 0
            val decoder = object : AmbientPcmDecoder {
                override fun decode(asset: AmbientAssetManifestEntry, verifiedFile: java.io.File): PreparedAmbientPcm {
                    decodeCount++
                    assertTrue(verifiedFile.isFile)
                    return PreparedAmbientPcm(asset.assetId, 48_000, 2, ShortArray(8))
                }
            }
            val cache = AmbientPreparedPcmCache(1024)
            val service = AmbientVoicePreparationService(catalog, files, decoder, cache)

            val first = service.prepareVoice("rain-bed", "rain", loop = true)
            val second = service.prepareVoice("rain-event", "rain", loop = false)
            assertEquals("rain-bed", first.voiceId)
            assertEquals("rain-event", second.voiceId)
            assertEquals(1, decodeCount)
            assertNotNull(service.cachedAsset("rain"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `preparation refuses missing local asset before decoder is called`() {
        val root = Files.createTempDirectory("ambient-missing").toFile()
        try {
            val entry = AmbientAssetManifestEntry(
                assetId = "rain", fileName = "rain.ogg", format = AmbientAssetFormat.OGG,
                creator = "Test", sourceUrl = "https://example.org/rain.ogg",
                license = AmbientAssetLicense.CC0, licenseName = "CC0",
                attribution = null, retrievedOn = "2026-12-21", durationMs = 1000,
                sha256 = hash, sizeBytes = bytes.size.toLong()
            )
            var decodeCount = 0
            val service = AmbientVoicePreparationService(
                AmbientAssetCatalog(listOf(entry)),
                LocalAmbientAssetRepository(root, AmbientAssetCatalog(listOf(entry))),
                object : AmbientPcmDecoder {
                    override fun decode(asset: AmbientAssetManifestEntry, verifiedFile: java.io.File): PreparedAmbientPcm {
                        decodeCount++
                        return PreparedAmbientPcm(asset.assetId, 48_000, 2, ShortArray(8))
                    }
                },
                AmbientPreparedPcmCache(1024)
            )
            try {
                service.prepareVoice("rain-bed", "rain", loop = true)
                fail("Expected missing asset to be rejected")
            } catch (_: AmbientAssetUnavailableException) {
                assertEquals(0, decodeCount)
            }
        } finally {
            root.deleteRecursively()
        }
    }
}
