package com.auralis.music.domain.ambient

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest

enum class AmbientAssetFileStatus { MISSING, SIZE_MISMATCH, CHECKSUM_MISMATCH, VERIFIED }

data class AmbientAssetFileCheck(
    val assetId: String,
    val status: AmbientAssetFileStatus,
    val file: File?,
    val actualSizeBytes: Long = 0L
)

class AmbientAssetUnavailableException(
    val assetId: String,
    val reason: AmbientAssetFileStatus
) : IllegalStateException("Ambient asset $assetId is unavailable: $reason")

/**
 * App-private local storage for licensed ambient assets.
 *
 * All methods perform file IO and hashing synchronously. Call them from an IO/worker dispatcher,
 * never from the audio render thread. This repository deliberately has no network client.
 */
class LocalAmbientAssetRepository(
    private val rootDirectory: File,
    private val catalog: AmbientAssetCatalog
) {
    init {
        if (!rootDirectory.exists()) require(rootDirectory.mkdirs()) {
            "Could not create ambient asset directory"
        }
        require(rootDirectory.isDirectory) { "Ambient asset path must be a directory" }
    }

    fun inspect(assetId: String): AmbientAssetFileCheck {
        val entry = catalog.resolve(assetId)
        val file = safeAssetFile(entry.fileName)
        if (!file.isFile) return AmbientAssetFileCheck(assetId, AmbientAssetFileStatus.MISSING, null)

        val actualSize = file.length()
        if (actualSize != entry.sizeBytes) {
            return AmbientAssetFileCheck(assetId, AmbientAssetFileStatus.SIZE_MISMATCH, file, actualSize)
        }
        val actualHash = FileInputStream(file).use(::sha256)
        val status = if (actualHash.equals(entry.sha256, ignoreCase = true)) {
            AmbientAssetFileStatus.VERIFIED
        } else {
            AmbientAssetFileStatus.CHECKSUM_MISMATCH
        }
        return AmbientAssetFileCheck(assetId, status, if (status == AmbientAssetFileStatus.VERIFIED) file else null, actualSize)
    }

    /** Returns only a size- and checksum-verified file. */
    fun resolveVerified(assetId: String): File {
        val check = inspect(assetId)
        return check.file ?: throw AmbientAssetUnavailableException(assetId, check.status)
    }

    /**
     * Imports an already-obtained stream into app-private storage.
     * The stream is consumed and closed. A failed import never leaves a partial final asset.
     */
    fun import(assetId: String, source: InputStream): File {
        val entry = catalog.resolve(assetId)
        val destination = safeAssetFile(entry.fileName)
        val temporary = File(rootDirectory, "${entry.fileName}.part")
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var copied = 0L
            FileOutputStream(temporary).use { output ->
                source.use { input ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        require(copied <= entry.sizeBytes) { "Ambient asset exceeds its declared size" }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            require(copied == entry.sizeBytes) { "Ambient asset size does not match the manifest" }
            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            require(actualHash.equals(entry.sha256, ignoreCase = true)) {
                "Ambient asset checksum does not match the manifest"
            }

            if (destination.exists()) require(destination.delete()) {
                "Could not replace existing ambient asset"
            }
            require(temporary.renameTo(destination)) { "Could not finalize ambient asset import" }
            return destination
        } finally {
            if (temporary.exists()) temporary.delete()
        }
    }

    fun remove(assetId: String): Boolean {
        val entry = catalog.resolve(assetId)
        val file = safeAssetFile(entry.fileName)
        return !file.exists() || file.delete()
    }

    private fun safeAssetFile(fileName: String): File {
        val root = rootDirectory.canonicalFile
        val candidate = File(root, fileName).canonicalFile
        require(candidate.parentFile == root) { "Ambient asset path escapes its private directory" }
        return candidate
    }

    private fun sha256(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
