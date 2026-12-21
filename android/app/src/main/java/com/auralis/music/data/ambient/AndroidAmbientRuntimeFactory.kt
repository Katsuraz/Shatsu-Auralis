package com.auralis.music.data.ambient

import android.content.Context
import com.auralis.music.domain.ambient.AmbientAssetCatalog
import com.auralis.music.domain.ambient.AmbientPreparedPcmCache
import com.auralis.music.domain.ambient.AmbientPlaybackEngine
import com.auralis.music.domain.ambient.AmbientVoicePreparationService
import com.auralis.music.domain.ambient.LocalAmbientAssetRepository

/**
 * Composition root for the native ambient audio pipeline.
 *
 * The catalog is deliberately supplied by the licensed asset-pack integration. An empty catalog
 * is rejected so the foreground service cannot present a playing notification for silent output.
 */
object AndroidAmbientRuntimeFactory {
    private const val PREPARED_CACHE_BYTES = 32L * 1024L * 1024L

    @Volatile
    var catalogProvider: ((Context) -> AmbientAssetCatalog)? = null

    fun create(context: Context): AmbientPlaybackEngine {
        val appContext = context.applicationContext
        val catalog = requireNotNull(catalogProvider) {
            "Adventuring Ambient asset catalog has not been registered"
        }.invoke(appContext)
        require(catalog.all().isNotEmpty()) {
            "Adventuring Ambient has no licensed audio assets installed"
        }

        val repository = LocalAmbientAssetRepository(
            rootDirectory = appContext.filesDir.resolve("ambient-assets"),
            catalog = catalog
        )
        val preparation = AmbientVoicePreparationService(
            catalog = catalog,
            files = repository,
            decoder = AndroidMediaCodecAmbientPcmDecoder(),
            cache = AmbientPreparedPcmCache(PREPARED_CACHE_BYTES)
        )
        return AndroidAudioTrackAmbientEngine(
            preparation = preparation,
            maxVoices = 12
        )
    }
}
