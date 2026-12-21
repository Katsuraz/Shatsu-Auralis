package com.auralis.music

import com.auralis.music.domain.ambient.AmbientAssetCatalog
import com.auralis.music.domain.ambient.AmbientAssetFormat
import com.auralis.music.domain.ambient.AmbientAssetLicense
import com.auralis.music.domain.ambient.AmbientAssetManifestEntry
import com.auralis.music.domain.ambient.CatalogAmbientAssetResolver
import com.auralis.music.domain.ambient.AmbientAssetNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientAssetCatalogTest {
    private fun entry(
        id: String = "forest.wind",
        license: AmbientAssetLicense = AmbientAssetLicense.CC0,
        attribution: String? = null
    ) = AmbientAssetManifestEntry(
        assetId = id,
        fileName = "$id.ogg",
        format = AmbientAssetFormat.OGG,
        creator = "Test creator",
        sourceUrl = "https://example.org/audio/$id",
        license = license,
        licenseName = if (license == AmbientAssetLicense.CC0) "CC0 1.0" else "Creative Commons Attribution",
        attribution = attribution,
        retrievedOn = "2026-12-21",
        durationMs = 60_000L,
        loopStartMs = 1_000L,
        loopEndMs = 59_000L,
        sha256 = "a".repeat(64),
        sizeBytes = 128_000L
    )

    @Test
    fun `catalog resolves known assets and reports missing references`() {
        val catalog = AmbientAssetCatalog(listOf(entry()))
        assertEquals("forest.wind", CatalogAmbientAssetResolver(catalog).resolve("forest.wind").assetId)
        assertNull(catalog.find("unknown"))
        assertEquals(setOf("unknown"), catalog.validateReferences(setOf("forest.wind", "unknown")))
    }

    @Test(expected = AmbientAssetNotFoundException::class)
    fun `resolver refuses assets missing from the catalog`() {
        CatalogAmbientAssetResolver(AmbientAssetCatalog(emptyList())).resolve("unverified.asset")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `duplicate asset IDs are rejected`() {
        AmbientAssetCatalog(listOf(entry(), entry()))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `CC BY entries require attribution`() {
        entry(license = AmbientAssetLicense.CC_BY)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `invalid loop points are rejected`() {
        entry().copy(loopStartMs = 50_000L, loopEndMs = 40_000L)
    }

    @Test
    fun `catalog returns a snapshot of registered entries`() {
        val catalog = AmbientAssetCatalog(listOf(entry()))
        assertTrue(catalog.all().single().sha256.matches(Regex("^[a-f0-9]{64}$")))
    }
}
