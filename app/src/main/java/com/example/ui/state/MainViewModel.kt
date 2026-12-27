package com.example.ui.state

import androidx.lifecycle.ViewModel
import com.example.ui.model.AppLanguage
import com.example.ui.model.AppUiState
import com.example.ui.model.SelectedVideo
import com.example.ui.model.CompressionPreset
import com.example.ui.model.DeviceCodecSupport
import com.example.ui.model.OutputMode
import com.example.ui.model.QueueFilter
import com.example.ui.model.ResolutionCap
import com.example.ui.model.ThemeMode
import com.example.ui.model.VideoCodecOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MainViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        AppUiState(deviceCodecSupport = DeviceCodecSupport.detect()),
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    fun setSelectedVideos(videos: List<SelectedVideo>) {
        val first = videos.firstOrNull()
        _uiState.update { current ->
            current.copy(selectedVideos = videos, selectedVideoUri = first?.uri, selectedVideoName = first?.displayName, selectedVideoSizeBytes = first?.sizeBytes)
        }
    }

    fun setSelectedVideo(uri: String?, displayName: String?, sizeBytes: Long?) {
        setSelectedVideos(if (uri == null) emptyList() else listOf(SelectedVideo(uri, displayName ?: "video", sizeBytes)))
    }

    fun setLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
    }

    fun toggleLanguage() {
        _uiState.update { current ->
            val next = if (current.language == AppLanguage.ENGLISH) {
                AppLanguage.PERSIAN
            } else {
                AppLanguage.ENGLISH
            }
            current.copy(language = next)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun cycleThemeMode() {
        _uiState.update { current ->
            val next = when (current.themeMode) {
                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.DARK
                ThemeMode.DARK -> ThemeMode.SYSTEM
            }
            current.copy(themeMode = next)
        }
    }

    fun setDefaultPreset(preset: CompressionPreset) {
        _uiState.update {
            it.copy(
                defaultPreset = preset,
                selectedPreset = preset,
                resolutionCap = preset.defaultResolution,
                bitrateMbps = preset.defaultBitrateMbps,
                fps = preset.defaultFps,
            )
        }
    }

    fun selectPreset(preset: CompressionPreset) {
        _uiState.update {
            it.copy(
                selectedPreset = preset,
                outputMode = OutputMode.PRESET,
                resolutionCap = preset.defaultResolution,
                bitrateMbps = preset.defaultBitrateMbps,
                fps = preset.defaultFps,
            )
        }
    }

    fun setOutputMode(mode: OutputMode) {
        _uiState.update { it.copy(outputMode = mode) }
    }

    fun setTargetSizeMb(sizeMb: Int) {
        _uiState.update { it.copy(targetSizeMb = sizeMb.coerceIn(5, 500)) }
    }

    fun setResolutionCap(resolution: ResolutionCap) {
        _uiState.update { it.copy(resolutionCap = resolution) }
    }

    fun setBitrateMbps(bitrate: Float) {
        _uiState.update { it.copy(bitrateMbps = bitrate.coerceIn(0.5f, 20.0f)) }
    }

    fun setFps(fps: Int) {
        _uiState.update { it.copy(fps = fps) }
    }

    fun setCodec(codec: VideoCodecOption) {
        _uiState.update { state ->
            if (codec == VideoCodecOption.H265 && !state.deviceCodecSupport.h265Supported) {
                state
            } else {
                state.copy(codec = codec)
            }
        }
    }

    fun setKeepAudio(keep: Boolean) {
        _uiState.update { it.copy(keepAudio = keep) }
    }

    fun setQueueFilter(filter: QueueFilter) {
        _uiState.update { it.copy(queueFilter = filter) }
    }

    fun togglePreviewPlayback() {
        _uiState.update { it.copy(isPreviewPlaying = !it.isPreviewPlaying) }
    }

    fun setPreviewProgress(progress: Float) {
        _uiState.update { it.copy(previewProgress = progress.coerceIn(0f, 1f)) }
    }

    fun setCompareDividerFraction(fraction: Float) {
        _uiState.update { it.copy(compareDividerFraction = fraction.coerceIn(0.1f, 0.9f)) }
    }

    fun showMessage(messageResId: Int) {
        _uiState.update { it.copy(statusBannerMessage = messageResId) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }
}
