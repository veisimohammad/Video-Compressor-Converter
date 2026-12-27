package com.example.media

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer

/**
 * Small adapter around AndroidX Media3 Transformer.
 *
 * The caller owns the output path and should use an app-private or MediaStore
 * destination. Transformer callbacks are delivered on its application thread.
 */
@UnstableApi
class Media3VideoExporter(context: Context) {

    private val appContext = context.applicationContext
    private var activeTransformer: Transformer? = null

    interface Listener {
        fun onCompleted(result: ExportResult)
        fun onError(exception: ExportException)
    }

    fun export(
        inputUri: Uri,
        outputPath: String,
        videoMimeType: String = MimeTypes.VIDEO_H264,
        keepAudio: Boolean = true,
        listener: Listener,
    ) {
        check(activeTransformer == null) { "An export is already running." }

        val editedMediaItem = EditedMediaItem.Builder(
            MediaItem.fromUri(inputUri),
        ).setRemoveAudio(!keepAudio).build()

        val transformer = Transformer.Builder(appContext)
            .setVideoMimeType(videoMimeType)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(
                object : Transformer.Listener {
                    override fun onCompleted(
                        composition: Composition,
                        exportResult: ExportResult,
                    ) {
                        activeTransformer = null
                        listener.onCompleted(exportResult)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        activeTransformer = null
                        listener.onError(exportException)
                    }
                },
            )
            .build()

        activeTransformer = transformer
        try {
            transformer.start(editedMediaItem, outputPath)
        } catch (error: Throwable) {
            activeTransformer = null
            throw error
        }
    }

    fun cancel() {
        activeTransformer?.cancel()
        activeTransformer = null
    }

    fun isExporting(): Boolean = activeTransformer != null
}
