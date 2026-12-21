package com.auralis.music.data.ambient

import android.content.Context
import com.auralis.music.domain.ambient.AmbientPlaybackEngine
import com.auralis.music.domain.ambient.AmbientPreparedPcmCache
import com.auralis.music.domain.ambient.AmbientVoicePreparationService
import com.auralis.music.domain.ambient.LocalAmbientAssetRepository

/** Creates the complete native ambient pipeline from the bundled, verified sound pack. */
object AndroidAmbientRuntimeFactory {
    private const val PREPARED_CACHE_BYTES = 32L * 1024L * 1024L

    fun create(context: Context): AmbientPlaybackEngine {
        val appContext = context.applicationContext
        val pack = AndroidAmbientAssetPack.load(appContext)
        val repository = LocalAmbientAssetRepository(
            rootDirectory = appContext.filesDir.resolve("ambient-assets"),
            catalog = pack.catalog
        )
        val installReport = AndroidAmbientAssetPack.installBundledAssets(
            context = appContext,
            pack = pack,
            repository = repository
        )
        check(installReport.ready) {
            "Ambient pack ${installReport.packVersion} is incomplete. " +
                "Missing: ${installReport.unavailable.joinToString()}; " +
                "invalid: ${installReport.invalid.joinToString()}"
        }

        val preparation = AmbientVoicePreparationService(
            catalog = pack.catalog,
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
