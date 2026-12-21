package com.auralis.music.domain.ambient

import java.net.URI

/** Only assets with an explicit reusable provenance record can enter the ambient catalog. */
enum class AmbientAssetLicense {
    CC0,
    CC_BY,
    COMMISSIONED,
    OWNED
}

enum class AmbientAssetFormat { OGG, WAV, FLAC, MP3 }

data class AmbientAssetManifestEntry(
    val assetId: String,
    val fileName: String,
    val format: AmbientAssetFormat,
    val creator: String,
    val sourceUrl: String,
    val license: AmbientAssetLicense,
    val licenseName: String,
    val attribution: String?,
    val retrievedOn: String,
    val durationMs: Long,
    val loopStartMs: Long? = null,
    val loopEndMs: Long? = null,
    val sha256: String,
    val sizeBytes: Long
) {
    init {
        require(assetId.isNotBlank() && fileName.isNotBlank())
        require(!fileName.contains("/") && !fileName.contains("\\") && fileName != "." && fileName != "..")
        require(creator.isNotBlank() && licenseName.isNotBlank())
        require(sourceUrl.isNotBlank() && isValidSource(sourceUrl))
        require(Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(retrievedOn))
        require(durationMs > 0L && sizeBytes > 0L)
        require(sha256.matches(Regex("^[a-fA-F0-9]{64}$")))
        require((loopStartMs == null) == (loopEndMs == null))
        if (loopStartMs != null && loopEndMs != null) {
            require(loopStartMs >= 0L && loopEndMs > loopStartMs && loopEndMs <= durationMs)
        }
        if (license == AmbientAssetLicense.CC_BY) require(!attribution.isNullOrBlank())
    }

    companion object {
        private fun isValidSource(value: String): Boolean = runCatching {
            val uri = URI(value)
            uri.scheme == "https" && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }
}

class AmbientAssetNotFoundException(assetId: String) :
    IllegalArgumentException("Ambient asset is not present in the licensed catalog: $assetId")

/**
 * Immutable, validated catalog. It intentionally contains metadata only; the playback engine
 * receives resolved entries and owns file access, decoding, caching and voice lifecycle.
 */
class AmbientAssetCatalog(entries: List<AmbientAssetManifestEntry>) {
    private val byId: Map<String, AmbientAssetManifestEntry>

    init {
        require(entries.map { it.assetId }.distinct().size == entries.size) {
            "Ambient asset IDs must be unique"
        }
        byId = entries.associateBy { it.assetId }
    }

    fun resolve(assetId: String): AmbientAssetManifestEntry =
        byId[assetId] ?: throw AmbientAssetNotFoundException(assetId)

    fun find(assetId: String): AmbientAssetManifestEntry? = byId[assetId]

    fun all(): List<AmbientAssetManifestEntry> = byId.values.toList()

    fun validateReferences(assetIds: Set<String>): Set<String> =
        assetIds.filterNot(byId::containsKey).toSet()
}

/** Stable boundary between domain scheduling and the eventual local asset repository. */
interface AmbientAssetResolver {
    fun resolve(assetId: String): AmbientAssetManifestEntry
}

class CatalogAmbientAssetResolver(
    private val catalog: AmbientAssetCatalog
) : AmbientAssetResolver {
    override fun resolve(assetId: String): AmbientAssetManifestEntry = catalog.resolve(assetId)
}
