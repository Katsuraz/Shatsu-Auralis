package com.auralis.music

import com.auralis.music.domain.ambient.*
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class LocalAmbientAssetRepositoryTest {
    private val bytes = "forest ambience".toByteArray()
    private val hash = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it) }

    private fun entry(
        expectedHash: String = hash,
        expectedSize: Long = bytes.size.toLong()
    ) = AmbientAssetManifestEntry(
        assetId = "forest.wind",
        fileName = "forest-wind.ogg",
        format = AmbientAssetFormat.OGG,
        creator = "Test creator",
        sourceUrl = "https://example.org/forest-wind.ogg",
        license = AmbientAssetLicense.CC0,
        licenseName = "CC0 1.0",
        attribution = null,
        retrievedOn = "2026-12-21",
        durationMs = 30_000L,
        sha256 = expectedHash,
        sizeBytes = expectedSize
    )

    private fun withRepository(
        manifest: AmbientAssetManifestEntry = entry(),
        block: (LocalAmbientAssetRepository, File) -> Unit
    ) {
        val directory = Files.createTempDirectory("shatsu-ambient-test").toFile()
        try {
            block(LocalAmbientAssetRepository(directory, AmbientAssetCatalog(listOf(manifest))), directory)
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun `imported asset is verified before it can be resolved`() = withRepository { repository, _ ->
        assertEquals(AmbientAssetFileStatus.MISSING, repository.inspect("forest.wind").status)
        val imported = repository.import("forest.wind", ByteArrayInputStream(bytes))
        assertTrue(imported.isFile)
        assertEquals(AmbientAssetFileStatus.VERIFIED, repository.inspect("forest.wind").status)
        assertEquals(imported.canonicalFile, repository.resolveVerified("forest.wind").canonicalFile)
    }

    @Test
    fun `checksum mismatch is not exposed as a playable file`() = withRepository { repository, directory ->
        val file = File(directory, "forest-wind.ogg")
        file.writeBytes("forest ambiencE".toByteArray())
        val check = repository.inspect("forest.wind")
        assertEquals(AmbientAssetFileStatus.CHECKSUM_MISMATCH, check.status)
        assertNull(check.file)
    }

    @Test
    fun `wrong manifest checksum rejects import and leaves no final asset`() =
        withRepository(entry(expectedHash = "0".repeat(64))) { repository, directory ->
            try {
                repository.import("forest.wind", ByteArrayInputStream(bytes))
                fail("Expected checksum validation to fail")
            } catch (_: IllegalArgumentException) {
                assertFalse(File(directory, "forest-wind.ogg").exists())
            }
        }

    @Test
    fun `wrong manifest size rejects import`() =
        withRepository(entry(expectedSize = bytes.size.toLong() + 1L)) { repository, directory ->
            try {
                repository.import("forest.wind", ByteArrayInputStream(bytes))
                fail("Expected size validation to fail")
            } catch (_: IllegalArgumentException) {
                assertFalse(File(directory, "forest-wind.ogg").exists())
            }
        }

    @Test
    fun `remove deletes only the requested catalog asset`() = withRepository { repository, _ ->
        repository.import("forest.wind", ByteArrayInputStream(bytes))
        assertTrue(repository.remove("forest.wind"))
        assertEquals(AmbientAssetFileStatus.MISSING, repository.inspect("forest.wind").status)
    }
}
