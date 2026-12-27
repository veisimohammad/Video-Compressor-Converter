package com.example.media

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.media3.common.util.UnstableApi
import com.example.ui.model.AppUiState
import com.example.ui.model.CompressedVideo
import com.example.ui.model.OutputMode
import com.example.ui.model.SelectedVideo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@UnstableApi
class VideoCompressionManager(context: Context) {
    private val appContext = context.applicationContext

    suspend fun compressBatch(
        videos: List<SelectedVideo>,
        settings: AppUiState,
        onProgress: (completed: Int, total: Int, currentName: String, fileProgress: Float) -> Unit,
        onOutput: (CompressedVideo) -> Unit,
    ): List<CompressedVideo> {
        require(videos.isNotEmpty()) { "No input videos were selected." }
        val exporter = Media3VideoExporter(appContext)
        val outputs = mutableListOf<CompressedVideo>()

        videos.forEachIndexed { index, video ->
            onProgress(index, videos.size, video.displayName, 0f)
            val inputUri = Uri.parse(video.uri)
            val outputName = buildOutputName(video.displayName)
            val tempFile = File(appContext.cacheDir, "encode_${System.nanoTime()}.mp4")
            try {
                val durationMs = readDuration(inputUri)
                exporter.export(
                    inputUri,
                    tempFile.absolutePath,
                    VideoExportSettings(
                        videoMimeType = settings.codec.mimeType,
                        bitrateBps = calculateBitrate(settings, durationMs),
                        frameRate = settings.fps,
                        keepAudio = settings.keepAudio,
                        maxDimension = settings.resolutionCap.maxDimension,
                    ),
                ) { fileProgress ->
                    onProgress(index, videos.size, video.displayName, fileProgress)
                }
                val outputUri = saveOutput(tempFile, outputName)
                val outputSize = withContext(Dispatchers.IO) { tempFile.length() }
                val output = CompressedVideo(
                    uri = outputUri.toString(),
                    displayName = outputName,
                    originalName = video.displayName,
                    originalUri = video.uri,
                    originalSizeBytes = video.sizeBytes,
                    compressedSizeBytes = outputSize,
                )
                outputs += output
                onOutput(output)
                onProgress(index + 1, videos.size, video.displayName, 1f)
            } finally {
                tempFile.delete()
            }
        }
        return outputs
    }

    private fun readDuration(uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try { retriever.release() } catch (_: Exception) { }
        }
    }

    private fun calculateBitrate(settings: AppUiState, durationMs: Long): Int {
        if (settings.outputMode != OutputMode.TARGET_SIZE || durationMs <= 0L) {
            return (settings.bitrateMbps * 1_000_000f).toInt().coerceIn(250_000, 40_000_000)
        }
        val totalBps = settings.targetSizeMb * 1024.0 * 1024.0 * 8.0 * 0.88 / (durationMs / 1000.0)
        val audioBps = if (settings.keepAudio) 128_000.0 else 0.0
        return (totalBps - audioBps).toInt().coerceIn(250_000, 40_000_000)
    }

    private suspend fun saveOutput(source: File, displayName: String): Uri = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VideoCompressor")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = appContext.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create a MediaStore output file.")
            try {
                resolver.openOutputStream(uri, "w")?.use { output ->
                    FileInputStream(source).use { input -> input.copyTo(output) }
                } ?: throw IllegalStateException("Unable to open the output file.")
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                uri
            } catch (error: Throwable) {
                resolver.delete(uri, null, null)
                throw error
            }
        } else {
            val directory = File(
                appContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: appContext.filesDir,
                "VideoCompressor",
            ).apply { mkdirs() }
            val destination = File(directory, displayName)
            FileInputStream(source).use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
            FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", destination)
        }
    }

    private fun buildOutputName(inputName: String): String {
        val base = inputName.substringBeforeLast('.', inputName)
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(60)
            .ifBlank { "video" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return "${base}_compressed_$stamp.mp4"
    }
}
