package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PrimaryBottomActionBar
import com.example.ui.components.SecondaryTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.WarningBanner
import com.example.ui.model.AppUiState
import com.example.ui.model.CompressionPreset
import com.example.ui.model.OutputMode
import com.example.ui.model.ResolutionCap
import com.example.ui.model.VideoCodecOption
import com.example.ui.theme.formatDecimal
import com.example.ui.theme.formatDuration
import com.example.ui.theme.formatLocalized
import kotlin.math.roundToInt

@Composable
fun ConfigureScreen(
    uiState: AppUiState,
    onBack: () -> Unit,
    onSelectPreset: (CompressionPreset) -> Unit,
    onSelectOutputMode: (OutputMode) -> Unit,
    onTargetSizeChange: (Int) -> Unit,
    onResolutionChange: (ResolutionCap) -> Unit,
    onBitrateChange: (Float) -> Unit,
    onFpsChange: (Int) -> Unit,
    onCodecChange: (VideoCodecOption) -> Unit,
    onKeepAudioChange: (Boolean) -> Unit,
    onPickVideo: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = uiState.language

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecondaryTopBar(
            title = stringResource(R.string.configure_title),
            onBack = onBack,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    SectionHeader(title = stringResource(R.string.configure_selected_title))
                }

                item {
                    if (uiState.selectedVideoUri == null) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EmptyStateCard(
                                icon = Icons.Outlined.VideoLibrary,
                                title = stringResource(R.string.configure_empty_videos_title),
                                description = stringResource(R.string.configure_empty_videos_desc),
                            )
                            OutlinedButton(
                                onClick = onPickVideo,
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("configure_pick_video_button"),
                            ) {
                                Icon(Icons.Outlined.VideoLibrary, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_select_videos))
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Outlined.VideoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = uiState.selectedVideoName ?: stringResource(R.string.selected_video_fallback),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (uiState.selectedVideos.size > 1) {
                                        Text(
                                            text = stringResource(R.string.selected_video_count, uiState.selectedVideos.size),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = uiState.selectedVideoSizeBytes?.let {
                                            android.text.format.Formatter.formatShortFileSize(androidx.compose.ui.platform.LocalContext.current, it)
                                        } ?: stringResource(R.string.selected_video_size_unknown),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(onClick = onPickVideo) {
                                    Text(stringResource(R.string.action_change_video))
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(title = stringResource(R.string.configure_mode_title))
                        OutputModeSelector(
                            selectedMode = uiState.outputMode,
                            onSelectMode = onSelectOutputMode,
                        )
                    }
                }

                item {
                    AnimatedContent(
                        targetState = uiState.outputMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "output_mode_content",
                    ) { mode ->
                        when (mode) {
                            OutputMode.PRESET -> PresetOptionsCard(
                                selectedPreset = uiState.selectedPreset,
                                onSelectPreset = onSelectPreset,
                            )

                            OutputMode.TARGET_SIZE -> TargetSizeCard(
                                targetSizeMb = uiState.targetSizeMb,
                                onTargetSizeChange = onTargetSizeChange,
                                language = language,
                            )

                            OutputMode.CUSTOM -> CustomEncodingCard(
                                resolutionCap = uiState.resolutionCap,
                                bitrateMbps = uiState.bitrateMbps,
                                fps = uiState.fps,
                                onResolutionChange = onResolutionChange,
                                onBitrateChange = onBitrateChange,
                                onFpsChange = onFpsChange,
                                language = language,
                            )
                        }
                    }
                }

                item {
                    CodecSelectionCard(
                        selectedCodec = uiState.codec,
                        hevcSupported = uiState.deviceCodecSupport.h265Supported,
                        onSelectCodec = onCodecChange,
                    )
                }

                item {
                    AudioToggleCard(
                        keepAudio = uiState.keepAudio,
                        onKeepAudioChange = onKeepAudioChange,
                    )
                }

                item {
                    TrimPlaceholderCard(language = language)
                }

                item {
                    EstimateCard(uiState = uiState)
                }

                item {
                    androidx.compose.animation.AnimatedVisibility(visible = uiState.shouldWarnHighBitrate) {
                        WarningBanner(
                            title = stringResource(R.string.configure_larger_warning_title),
                            description = stringResource(R.string.configure_larger_warning_desc),
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        PrimaryBottomActionBar(
            buttonText = stringResource(R.string.action_compress_video),
            icon = Icons.Rounded.Compress,
            onClick = { if (uiState.selectedVideoUri == null) onPickVideo() else onOpenResult() },
            testTag = "configure_compress_button",
            aboveContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { if (uiState.selectedVideoUri == null) onPickVideo() else onOpenPreview() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("configure_preview_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_preview_10s),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = { if (uiState.selectedVideoUri == null) onPickVideo() else onOpenResult() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("configure_result_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Compare,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_view_result),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun OutputModeSelector(
    selectedMode: OutputMode,
    onSelectMode: (OutputMode) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                OutputMode.PRESET to stringResource(R.string.configure_mode_preset),
                OutputMode.TARGET_SIZE to stringResource(R.string.configure_mode_target),
                OutputMode.CUSTOM to stringResource(R.string.configure_mode_custom),
            ).forEach { (mode, label) ->
                val selected = mode == selectedMode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("mode_${mode.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    shadowElevation = if (selected) 1.dp else 0.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetOptionsCard(
    selectedPreset: CompressionPreset,
    onSelectPreset: (CompressionPreset) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PresetDetailOption(
            title = stringResource(R.string.preset_high_quality),
            description = stringResource(R.string.preset_high_quality_desc),
            icon = Icons.Outlined.HighQuality,
            selected = selectedPreset == CompressionPreset.HIGH_QUALITY,
            onClick = { onSelectPreset(CompressionPreset.HIGH_QUALITY) },
            testTag = "configure_preset_high",
        )
        PresetDetailOption(
            title = stringResource(R.string.preset_balanced),
            description = stringResource(R.string.preset_balanced_desc),
            icon = Icons.Outlined.Speed,
            selected = selectedPreset == CompressionPreset.BALANCED,
            onClick = { onSelectPreset(CompressionPreset.BALANCED) },
            testTag = "configure_preset_balanced",
        )
        PresetDetailOption(
            title = stringResource(R.string.preset_small_size),
            description = stringResource(R.string.preset_small_size_desc),
            icon = Icons.Rounded.Compress,
            selected = selectedPreset == CompressionPreset.SMALL_SIZE,
            onClick = { onSelectPreset(CompressionPreset.SMALL_SIZE) },
            testTag = "configure_preset_small",
        )
    }
}

@Composable
private fun PresetDetailOption(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun TargetSizeCard(
    targetSizeMb: Int,
    onTargetSizeChange: (Int) -> Unit,
    language: com.example.ui.model.AppLanguage,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.configure_target_size_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.unit_mb, targetSizeMb.formatLocalized(language)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = targetSizeMb.toFloat(),
                onValueChange = { onTargetSizeChange(it.roundToInt()) },
                valueRange = 5f..300f,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag("target_size_slider"),
            )
            Text(
                text = stringResource(R.string.configure_target_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CustomEncodingCard(
    resolutionCap: ResolutionCap,
    bitrateMbps: Float,
    fps: Int,
    onResolutionChange: (ResolutionCap) -> Unit,
    onBitrateChange: (Float) -> Unit,
    onFpsChange: (Int) -> Unit,
    language: com.example.ui.model.AppLanguage,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Resolution chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.configure_resolution_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        ResolutionCap.ORIGINAL to stringResource(R.string.configure_res_original),
                        ResolutionCap.P1080 to stringResource(R.string.configure_res_1080p),
                        ResolutionCap.P720 to stringResource(R.string.configure_res_720p),
                        ResolutionCap.P480 to stringResource(R.string.configure_res_480p),
                    ).forEach { (res, label) ->
                        FilterChip(
                            selected = resolutionCap == res,
                            onClick = { onResolutionChange(res) },
                            label = { Text(label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("res_${res.name.lowercase()}"),
                        )
                    }
                }
            }

            // Bitrate slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.configure_bitrate_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.unit_mbps, bitrateMbps.formatDecimal(language, 1)),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = bitrateMbps,
                    onValueChange = onBitrateChange,
                    valueRange = 0.5f..20.0f,
                    modifier = Modifier.testTag("bitrate_slider"),
                )
            }

            // FPS chips
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.configure_fps_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(24, 30, 60).forEach { value ->
                        FilterChip(
                            selected = fps == value,
                            onClick = { onFpsChange(value) },
                            label = {
                                Text(
                                    text = stringResource(R.string.unit_fps, value.formatLocalized(language)),
                                    maxLines = 1,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fps_$value"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CodecSelectionCard(
    selectedCodec: VideoCodecOption,
    hevcSupported: Boolean,
    onSelectCodec: (VideoCodecOption) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.configure_codec_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            CodecOptionRow(
                title = stringResource(R.string.configure_codec_h264),
                subtitle = stringResource(R.string.configure_codec_h264_sub),
                selected = selectedCodec == VideoCodecOption.H264,
                enabled = true,
                onClick = { onSelectCodec(VideoCodecOption.H264) },
                testTag = "codec_h264",
            )
            CodecOptionRow(
                title = stringResource(R.string.configure_codec_h265),
                subtitle = stringResource(
                    if (hevcSupported) {
                        R.string.configure_codec_h265_supported
                    } else {
                        R.string.configure_codec_h265_unsupported
                    },
                ),
                selected = selectedCodec == VideoCodecOption.H265,
                enabled = hevcSupported,
                onClick = { onSelectCodec(VideoCodecOption.H265) },
                testTag = "codec_h265",
            )
        }
    }
}

@Composable
private fun CodecOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = when {
            !enabled -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.6f)
            selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    },
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.7f),
                )
            }
            if (selected && enabled) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun AudioToggleCard(
    keepAudio: Boolean,
    onKeepAudioChange: (Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (keepAudio) Icons.Outlined.GraphicEq else Icons.Outlined.VolumeOff,
                contentDescription = null,
                tint = if (keepAudio) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.configure_audio_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(
                        if (keepAudio) R.string.configure_audio_keep else R.string.configure_audio_remove,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = keepAudio,
                onCheckedChange = onKeepAudioChange,
                modifier = Modifier.testTag("audio_switch"),
            )
        }
    }
}

@Composable
private fun TrimPlaceholderCard(language: com.example.ui.model.AppLanguage) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCut,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.configure_trim_label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.configure_trim_summary,
                        formatDuration(0, language),
                        formatDuration(0, language),
                        stringResource(R.string.unit_seconds, 0.formatLocalized(language)),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(R.string.configure_trim_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EstimateCard(uiState: AppUiState) {
    val language = uiState.language
    val resLabel = when (uiState.resolutionCap) {
        ResolutionCap.ORIGINAL -> stringResource(R.string.configure_res_original)
        ResolutionCap.P1080 -> stringResource(R.string.configure_res_1080p)
        ResolutionCap.P720 -> stringResource(R.string.configure_res_720p)
        ResolutionCap.P480 -> stringResource(R.string.configure_res_480p)
    }
    val codecLabel = if (uiState.codec == VideoCodecOption.H265) "H.265" else "H.264"
    val fpsLabel = stringResource(R.string.unit_fps, uiState.fps.formatLocalized(language))

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.configure_estimate_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = stringResource(
                        R.string.configure_estimate_formula,
                        resLabel,
                        codecLabel,
                        fpsLabel,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = stringResource(R.string.configure_estimate_waiting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
        }
    }
}
