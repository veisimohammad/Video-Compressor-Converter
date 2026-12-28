package com.example.ui.state

import android.app.Application
import android.content.Context
import android.content.ContentUris
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.media.VideoCompressionManager
import com.example.ui.model.AppLanguage
import com.example.ui.model.AppUiState
import com.example.ui.model.SelectedVideo
import com.example.ui.model.CompressionPreset
import com.example.ui.model.DeviceCodecSupport
import com.example.ui.model.DeviceVideo
import com.example.ui.model.OutputMode
import com.example.ui.model.QueueFilter
import com.example.ui.model.ResolutionCap
import com.example.ui.model.ThemeMode
import com.example.ui.model.VideoCodecOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val historyRepository = CompressionHistoryRepository(application)

    private val _uiState = MutableStateFlow(
        AppUiState(deviceCodecSupport = DeviceCodecSupport.detect()),
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            historyRepository.entries.collect { entries ->
                _uiState.update { it.copy(historyEntries = entries) }
            }
        }
    }

    private var compressionJob: Job? = null

    fun loadDeviceVideos(context: Context) {
        if (_uiState.value.isLoadingDeviceVideos) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDeviceVideos = true, deviceVideosError = null) }
            try {
                val videos = withContext(Dispatchers.IO) {
                    val result = mutableListOf<DeviceVideo>()
                    val projection = arrayOf(
                        MediaStore.Video.Media._ID,
                        MediaStore.Video.Media.DISPLAY_NAME,
                        MediaStore.Video.Media.SIZE,
                        MediaStore.Video.Media.DURATION,
                        MediaStore.Video.Media.WIDTH,
                        MediaStore.Video.Media.HEIGHT,
                    )
                    context.applicationContext.contentResolver.query(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        projection,
                        null,
                        null,
                        "${MediaStore.Video.Media.DATE_ADDED} DESC",
                    )?.use { cursor ->
                        val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                        val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                        val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                        val widthIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                        val heightIndex = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idIndex)
                            result += DeviceVideo(
                                uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id).toString(),
                                displayName = cursor.getString(nameIndex) ?: "video",
                                sizeBytes = cursor.getLong(sizeIndex),
                                durationMs = cursor.getLong(durationIndex),
                                width = cursor.getInt(widthIndex),
                                height = cursor.getInt(heightIndex),
                            )
                        }
                    }
                    result
                }
                _uiState.update { it.copy(deviceVideos = videos, isLoadingDeviceVideos = false) }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingDeviceVideos = false,
                        deviceVideosError = error.localizedMessage ?: "Unable to read device videos.",
                    )
                }
            }
        }
    }

    fun refreshDeviceVideos(context: Context) = loadDeviceVideos(context)

    fun setSelectedVideos(videos: List<SelectedVideo>) {
        val first = videos.firstOrNull()
        _uiState.update { current ->
            current.copy(selectedVideos = videos, selectedVideoUri = first?.uri, selectedVideoName = first?.displayName, selectedVideoSizeBytes = first?.sizeBytes)
        }
    }

    fun setSelectedVideo(uri: String?, displayName: String?, sizeBytes: Long?) {
        setSelectedVideos(if (uri == null) emptyList() else listOf(SelectedVideo(uri, displayName ?: "video", sizeBytes)))
    }


    @OptIn(UnstableApi::class)
    fun startCompression(context: Context, snapshot: AppUiState) {
        if (_uiState.value.isCompressing) return
        val videos = snapshot.selectedVideos
        if (videos.isEmpty()) {
            _uiState.update { it.copy(compressionError = "No video selected.") }
            return
        }
        compressionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCompressing = true,
                    isCompressionCancelled = false,
                    compressionProgress = 0f,
                    compressionCurrentIndex = 0,
                    compressionTotalCount = videos.size,
                    compressionCurrentName = "",
                    compressionError = null,
                    compressedVideos = emptyList(),
                )
            }
            try {
                VideoCompressionManager(context.applicationContext).compressBatch(
                    videos,
                    snapshot,
                    onProgress = { completed, total, currentName, fileProgress ->
                        _uiState.update {
                            val aggregate = if (total == 0) 0f else
                                ((completed.toFloat() + fileProgress.coerceIn(0f, 1f)) / total)
                            it.copy(
                                compressionCurrentIndex = completed,
                                compressionTotalCount = total,
                                compressionCurrentName = currentName,
                                compressionProgress = aggregate.coerceIn(0f, 1f),
                            )
                        }
                    },
                    onOutput = { output ->
                        // Persist each successful output before the batch advances.
                        historyRepository.add(output)
                        _uiState.update { state ->
                            state.copy(compressedVideos = state.compressedVideos + output)
                        }
                    },
                )
                _uiState.update {
                    it.copy(
                        isCompressing = false,
                        compressionProgress = 1f,
                        compressionCurrentIndex = videos.size,
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update {
                    it.copy(isCompressing = false, isCompressionCancelled = true)
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isCompressing = false,
                        compressionError = error.localizedMessage ?: error.javaClass.simpleName,
                    )
                }
            } finally {
                compressionJob = null
            }
        }
    }

    fun deleteHistoryEntry(uri: String) {
        viewModelScope.launch {
            historyRepository.delete(uri)
        }
    }

    fun cancelCompression() {
        if (!_uiState.value.isCompressing) return
        compressionJob?.cancel()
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
