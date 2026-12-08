package com.racha.ai.services.navigation

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class OfflineMapPackageManager(private val context: Context) {
    data class DownloadState(
        val running: Boolean = false,
        val fileName: String? = null,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = 0L,
        val error: String? = null
    ) {
        val progress: Float
            get() = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    }

    suspend fun downloadTunisiaPackage(
        onProgress: (DownloadState) -> Unit = {}
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, PACKAGE_DIR).apply { mkdirs() }
            download(TUNISIA_TILES_URL, File(dir, TILES_FILE), onProgress)
            download(TUNISIA_ROUTING_URL, File(dir, ROUTING_FILE), onProgress)
            OfflineNavigationSession.setRouteStatus(
                ready = false,
                mapDataReady = isInstalled()
            )
        }.onFailure { error ->
            onProgress(DownloadState(error = error.message ?: "فشل تنزيل حزمة الخريطة"))
        }
    }

    fun isInstalled(): Boolean {
        val dir = File(context.filesDir, PACKAGE_DIR)
        return File(dir, TILES_FILE).isFile && File(dir, ROUTING_FILE).isFile
    }

    fun tilesFile(): File = File(File(context.filesDir, PACKAGE_DIR), TILES_FILE)
    fun routingFile(): File = File(File(context.filesDir, PACKAGE_DIR), ROUTING_FILE)

    private fun download(
        sourceUrl: String,
        destination: File,
        onProgress: (DownloadState) -> Unit
    ) {
        val partial = File(destination.parentFile, "${destination.name}.part")
        val existingBytes = partial.length()
        val connection = (URL(sourceUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 60_000
            requestMethod = "GET"
            if (existingBytes > 0) setRequestProperty("Range", "bytes=$existingBytes-")
        }
        try {
            connection.connect()
            if (connection.responseCode !in 200..299) {
                error("HTTP ${connection.responseCode} أثناء تنزيل ${destination.name}")
            }
            val resumed = existingBytes > 0 && connection.responseCode == HttpURLConnection.HTTP_PARTIAL
            val startingBytes = if (resumed) existingBytes else 0L
            val total = connection.contentLengthLong.let { if (it > 0) it + startingBytes else it }
            var downloaded = startingBytes
            connection.inputStream.use { input ->
                FileOutputStream(partial, resumed).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        onProgress(DownloadState(true, destination.name, downloaded, total))
                    }
                }
            }
            if (total > 0 && downloaded != total) error("اكتمل تنزيل غير صحيح للملف ${destination.name}")
            if (!partial.renameTo(destination)) error("تعذر تثبيت ${destination.name}")
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val PACKAGE_DIR = "offline-maps/tunisia"
        private const val TILES_FILE = "tunisia-shortbread-1.0.mbtiles"
        private const val ROUTING_FILE = "tunisia-latest.osm.pbf"
        private const val TUNISIA_TILES_URL = "https://download.geofabrik.de/africa/tunisia/tunisia-shortbread-1.0.mbtiles"
        private const val TUNISIA_ROUTING_URL = "https://download.geofabrik.de/africa/tunisia/tunisia-latest.osm.pbf"
    }
}
