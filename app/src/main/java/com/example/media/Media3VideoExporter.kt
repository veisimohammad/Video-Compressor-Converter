package com.example.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class VideoExportSettings(
    val videoMimeType: String,
    val bitrateBps: Int,
    val frameRate: Int,
    val keepAudio: Boolean,
    val maxDimension: Int?,
)

@UnstableApi
class Media3VideoExporter(context: Context) {
    private val appContext = context.applicationContext
    private var activeTransformer: Transformer? = null

    suspend fun export(
        inputUri: Uri,
        outputPath: String,
        settings: VideoExportSettings,
        onProgress: (Float) -> Unit = {},
    ): ExportResult = suspendCancellableCoroutine { continuation ->
        if (activeTransformer != null) {
            continuation.resumeWithException(IllegalStateException("An export is already running."))
            return@suspendCancellableCoroutine
        }

        var progressJob: Job? = null
        try {
            val effects = mutableListOf<Effect>()
            settings.maxDimension?.let { cap ->
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(appContext, inputUri)
                    val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                    val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                    val rotated = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0) % 180 != 0
                    val displayedHeight = if (rotated) width else height
                    val shortSide = minOf(width, height)
                    if (shortSide > cap && displayedHeight > 0) {
                        val targetHeight = (displayedHeight.toLong() * cap / shortSide / 2L * 2L)
                            .toInt().coerceAtLeast(2)
                        effects += androidx.media3.effect.Presentation.createForHeight(targetHeight)
                    }
                } catch (_: Exception) {
                } finally {
                    try { retriever.release() } catch (_: Exception) { }
                }
            }

            val item = EditedMediaItem.Builder(MediaItem.fromUri(inputUri))
                .setRemoveAudio(!settings.keepAudio)
                .setFrameRate(settings.frameRate.coerceIn(1, 60))
                .setEffects(Effects(emptyList(), effects))
                .build()

            val encoderFactory = DefaultEncoderFactory.Builder(appContext)
                .setRequestedVideoEncoderSettings(
                    VideoEncoderSettings.Builder()
                        .setBitrate(settings.bitrateBps.coerceIn(250_000, 40_000_000))
                        .build(),
                )
                .build()

            val transformer = Transformer.Builder(appContext)
                .setVideoMimeType(settings.videoMimeType)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(encoderFactory)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(
                        composition: androidx.media3.transformer.Composition,
                        exportResult: ExportResult,
                    ) {
                        progressJob?.cancel()
                        activeTransformer = null
                        if (continuation.isActive) {
                            onProgress(1f)
                            continuation.resume(exportResult)
                        }
                    }

                    override fun onError(
                        composition: androidx.media3.transformer.Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        progressJob?.cancel()
                        activeTransformer = null
                        if (continuation.isActive) continuation.resumeWithException(exportException)
                    }
                })
                .build()

            activeTransformer = transformer
            continuation.invokeOnCancellation {
                progressJob?.cancel()
                transformer.cancel()
                if (activeTransformer === transformer) activeTransformer = null
            }

            transformer.start(item, outputPath)

            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
            progressJob = scope.launch {
                val holder = ProgressHolder()
                while (isActive && continuation.isActive && activeTransformer === transformer) {
                    if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress((holder.progress / 100f).coerceIn(0f, 0.99f))
                    }
                    delay(200)
                }
            }
        } catch (error: Throwable) {
            progressJob?.cancel()
            activeTransformer = null
            if (continuation.isActive) continuation.resumeWithException(error)
        }
    }

    fun cancel() {
        activeTransformer?.cancel()
        activeTransformer = null
    }
}
