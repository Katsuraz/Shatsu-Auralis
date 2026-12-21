package com.auralis.music.data.ambient

import android.content.Context
import com.auralis.music.domain.ambient.AmbientAssetCatalog
import com.auralis.music.domain.ambient.AmbientAssetFileStatus
import com.auralis.music.domain.ambient.AmbientAssetFormat
import com.auralis.music.domain.ambient.AmbientAssetLicense
import com.auralis.music.domain.ambient.AmbientAssetManifestEntry
import com.auralis.music.domain.ambient.LocalAmbientAssetRepository
import org.json.JSONObject
import java.io.FileNotFoundException

/**
 * Loads the versioned, provenance-aware asset pack bundled under assets/ambient/.
 *
 * Manifest format:
 * {
 *   "schemaVersion": 1,
 *   "packVersion": "1.0.0",
 *   "assets": [{
 *     "assetId": "forest.wind",
 *     "fileName": "forest_wind.ogg",
 *     "format": "OGG",
 *     "creator": "...",
 *     "sourceUrl": "https://...",
 *     "license": "CC0",
 *     "licenseName": "CC0 1.0",
 *     "attribution": null,
 *     "retrievedOn": "2026-12-21",
 *     "durationMs": 30000,
 *     "loopStartMs": 0,
 *     "loopEndMs": 30000,
 *     "sha256": "...",
 *     "sizeBytes": 12345
 *   }]
 * }
 *
 * Audio files live in assets/ambient/audio/ and are copied into app-private storage only after
 * their declared byte count and SHA-256 have been verified by LocalAmbientAssetRepository.
 */
object AndroidAmbientAssetPack {
    const val MANIFEST_PATH = "ambient/manifest.json"
    private const val AUDIO_DIRECTORY = "ambient/audio/"
    private const val SUPPORTED_SCHEMA_VERSION = 1

    data class InstallReport(
        val packVersion: String,
        val alreadyInstalled: Int,
        val installed: Int,
        val unavailable: List<String>,
        val invalid: List<String>
    ) {
        val ready: Boolean get() = unavailable.isEmpty() && invalid.isEmpty()
    }

    data class LoadedPack(
        val schemaVersion: Int,
        val packVersion: String,
        val catalog: AmbientAssetCatalog
    )

    fun load(context: Context): LoadedPack {
        val jsonText = context.assets.open(MANIFEST_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(jsonText)
        val schemaVersion = root.getInt("schemaVersion")
        require(schemaVersion == SUPPORTED_SCHEMA_VERSION) {
            "Unsupported ambient manifest schema: $schemaVersion"
        }
        val packVersion = root.getString("packVersion").trim()
        require(packVersion.isNotEmpty()) { "Ambient pack version cannot be blank" }
        val assets = root.getJSONArray("assets")
        val entries = ArrayList<AmbientAssetManifestEntry>(assets.length())
        for (index in 0 until assets.length()) {
            entries += parseEntry(assets.getJSONObject(index))
        }
        require(entries.isNotEmpty()) { "Ambient manifest contains no audio assets" }
        return LoadedPack(schemaVersion, packVersion, AmbientAssetCatalog(entries))
    }

    fun installBundledAssets(
        context: Context,
        pack: LoadedPack,
        repository: LocalAmbientAssetRepository
    ): InstallReport {
        var alreadyInstalled = 0
        var installed = 0
        val unavailable = mutableListOf<String>()
        val invalid = mutableListOf<String>()

        for (entry in pack.catalog.all()) {
            val check = try {
                repository.inspect(entry.assetId)
            } catch (error: Exception) {
                invalid += "${entry.assetId}: ${error.message ?: "manifest validation failed"}"
                continue
            }
            if (check.status == AmbientAssetFileStatus.VERIFIED) {
                alreadyInstalled++
                continue
            }

            try {
                val source = context.assets.open(AUDIO_DIRECTORY + entry.fileName)
                repository.import(entry.assetId, source)
                installed++
            } catch (_: FileNotFoundException) {
                unavailable += entry.assetId
            } catch (error: Exception) {
                invalid += "${entry.assetId}: ${error.message ?: "asset verification failed"}"
            }
        }

        return InstallReport(pack.packVersion, alreadyInstalled, installed, unavailable, invalid)
    }

    private fun parseEntry(json: JSONObject): AmbientAssetManifestEntry {
        fun optionalLong(name: String): Long? =
            if (!json.has(name) || json.isNull(name)) null else json.getLong(name)

        val format = AmbientAssetFormat.valueOf(json.getString("format").uppercase())
        val license = AmbientAssetLicense.valueOf(json.getString("license").uppercase())
        val attribution = if (json.has("attribution") && !json.isNull("attribution")) {
            json.getString("attribution")
        } else null

        return AmbientAssetManifestEntry(
            assetId = json.getString("assetId"),
            fileName = json.getString("fileName"),
            format = format,
            creator = json.getString("creator"),
            sourceUrl = json.getString("sourceUrl"),
            license = license,
            licenseName = json.getString("licenseName"),
            attribution = attribution,
            retrievedOn = json.getString("retrievedOn"),
            durationMs = json.getLong("durationMs"),
            loopStartMs = optionalLong("loopStartMs"),
            loopEndMs = optionalLong("loopEndMs"),
            sha256 = json.getString("sha256"),
            sizeBytes = json.getLong("sizeBytes")
        )
    }
}
