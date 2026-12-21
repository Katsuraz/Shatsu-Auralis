package com.auralis.music.data.ambient

import com.auralis.music.domain.ambient.AmbientAssetCatalog
import com.auralis.music.domain.ambient.AmbientAssetUnavailableException
import com.auralis.music.domain.ambient.AmbientPcmDecodeException
import com.auralis.music.domain.ambient.AmbientPreparedPcmCache
import com.auralis.music.domain.ambient.PreparedAmbientPcm
import com.auralis.music.domain.ambient.PreparedAmbientVoice
import com.auralis.music.domain.ambient.LocalAmbientAssetRepository

/**
 * Worker-thread orchestration for turning a catalog asset into a prepared voice.
 * Call from Dispatchers.IO or a dedicated preparation executor, never the audio callback.
 */
class AmbientVoicePreparationService(
    private val catalog: AmbientAssetCatalog,
    private val files: LocalAmbientAssetRepository,
    private val decoder: com.auralis.music.domain.ambient.AmbientPcmDecoder,
    private val cache: AmbientPreparedPcmCache
) {
    fun prepareVoice(voiceId: String, assetId: String, loop: Boolean): PreparedAmbientVoice {
        require(voiceId.isNotBlank())
        val asset = catalog.resolve(assetId)
        val pcm = cache.get(assetId) ?: run {
            val verified = try {
                files.resolveVerified(assetId)
            } catch (error: AmbientAssetUnavailableException) {
                throw error
            } catch (error: Exception) {
                throw AmbientPcmDecodeException(assetId, "Could not verify local asset", error)
            }
            val decoded = decoder.decode(asset, verified)
            require(decoded.assetId == assetId) { "Decoder returned PCM for a different asset" }
            require(cache.put(decoded)) { "Decoded asset exceeds the prepared PCM memory budget" }
            decoded
        }
        return PreparedAmbientVoice(voiceId, pcm, loop)
    }

    fun cachedAsset(assetId: String): PreparedAmbientPcm? = cache.get(assetId)

    fun evict(assetId: String): Boolean = cache.remove(assetId)

    fun clearCache() = cache.clear()
}
