package com.example.ui.model

import android.media.MediaCodecList
import android.media.MediaFormat
import androidx.compose.runtime.Immutable
import java.util.Locale

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    ENGLISH("en", false),
    PERSIAN("fa", true);

    val locale: Locale
        get() = Locale.forLanguageTag(code)
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class CompressionPreset(
    val defaultBitrateMbps: Float,
    val defaultResolution: ResolutionCap,
    val defaultFps: Int,
) {
    HIGH_QUALITY(defaultBitrateMbps = 8.0f, defaultResolution = ResolutionCap.ORIGINAL, defaultFps = 30),
    BALANCED(defaultBitrateMbps = 4.0f, defaultResolution = ResolutionCap.P1080, defaultFps = 30),
    SMALL_SIZE(defaultBitrateMbps = 1.8f, defaultResolution = ResolutionCap.P720, defaultFps = 24),
}

enum class OutputMode {
    PRESET,
    TARGET_SIZE,
    CUSTOM,
}

enum class ResolutionCap(val maxDimension: Int?) {
    ORIGINAL(null),
    P1080(1080),
    P720(720),
    P480(480),
}

enum class VideoCodecOption(val mimeType: String) {
    H264(MediaFormat.MIMETYPE_VIDEO_AVC),
    H265(MediaFormat.MIMETYPE_VIDEO_HEVC),
}

enum class QueueFilter {
    ALL,
    ACTIVE,
    COMPLETED,
    FAILED,
}

@Immutable
data class DeviceCodecSupport(
    val h264Supported: Boolean = true,
    val h265Supported: Boolean = false,
) {
    companion object {
        fun detect(): DeviceCodecSupport {
            return try {
                val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
                val hasAvc = codecs.any { info ->
                    info.isEncoder && info.supportedTypes.any {
                        it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)
                    }
                }
                val hasHevc = codecs.any { info ->
                    info.isEncoder && info.supportedTypes.any {
                        it.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)
                    }
                }
                DeviceCodecSupport(
                    h264Supported = hasAvc,
                    h265Supported = hasHevc,
                )
            } catch (_: Throwable) {
                DeviceCodecSupport(h264Supported = true, h265Supported = false)
            }
        }
    }
}

@Immutable
data class SelectedVideo(
    val uri: String,
    val displayName: String,
    val sizeBytes: Long?,
)

@Immutable
data class DeviceVideo(
    val uri: String,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
)

@Immutable
data class CompressedVideo(
    val uri: String,
    val displayName: String,
    val originalName: String,
    val originalUri: String,
    val originalSizeBytes: Long?,
    val compressedSizeBytes: Long,
)

@Immutable
data class HistoryEntry(
    val uri: String,
    val displayName: String,
    val originalName: String,
    val originalUri: String,
    val originalSizeBytes: Long?,
    val compressedSizeBytes: Long,
    val createdAtMillis: Long,
)

@Immutable
data class AppUiState(
    val language: AppLanguage = AppLanguage.PERSIAN,
    val selectedVideos: List<SelectedVideo> = emptyList(),
    val deviceVideos: List<DeviceVideo> = emptyList(),
    val isLoadingDeviceVideos: Boolean = false,
    val deviceVideosError: String? = null,
    val selectedVideoUri: String? = null,
    val selectedVideoName: String? = null,
    val selectedVideoSizeBytes: Long? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultPreset: CompressionPreset = CompressionPreset.BALANCED,
    val selectedPreset: CompressionPreset = CompressionPreset.BALANCED,
    val outputMode: OutputMode = OutputMode.PRESET,
    val targetSizeMb: Int = 25,
    val resolutionCap: ResolutionCap = ResolutionCap.P1080,
    val bitrateMbps: Float = 4.0f,
    val fps: Int = 30,
    val codec: VideoCodecOption = VideoCodecOption.H264,
    val keepAudio: Boolean = true,
    val queueFilter: QueueFilter = QueueFilter.ALL,
    val deviceCodecSupport: DeviceCodecSupport = DeviceCodecSupport(),
    val isPreviewPlaying: Boolean = false,
    val previewProgress: Float = 0f,
    val compareDividerFraction: Float = 0.5f,
    val statusBannerMessage: Int? = null,
    val isCompressing: Boolean = false,
    val compressionProgress: Float = 0f,
    val isCompressionCancelled: Boolean = false,
    val compressionCurrentIndex: Int = 0,
    val compressionTotalCount: Int = 0,
    val compressionCurrentName: String = "",
    val compressionError: String? = null,
    val compressedVideos: List<CompressedVideo> = emptyList(),
    val historyEntries: List<HistoryEntry> = emptyList(),
) {
    // True when user selects aggressive bitrate/target settings likely to warn before encoding
    val shouldWarnHighBitrate: Boolean
        get() = (outputMode == OutputMode.CUSTOM && bitrateMbps >= 14.0f) ||
            (outputMode == OutputMode.TARGET_SIZE && targetSizeMb >= 250)
}
