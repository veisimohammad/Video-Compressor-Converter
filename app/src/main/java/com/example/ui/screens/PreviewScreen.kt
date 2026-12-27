package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.InfoPill
import com.example.ui.components.PrimaryBottomActionBar
import com.example.ui.components.SecondaryTopBar
import com.example.ui.model.AppUiState
import com.example.ui.model.ResolutionCap
import com.example.ui.model.VideoCodecOption
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.HeroGradientStart
import com.example.ui.theme.formatDecimal
import com.example.ui.theme.formatDuration
import com.example.ui.theme.formatLocalized
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreviewScreen(
    uiState: AppUiState,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onStartCompression: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = uiState.language
    val currentSec = (uiState.previewProgress * 10f).roundToInt()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecondaryTopBar(
            title = stringResource(R.string.preview_title),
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
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF0E111D),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            HeroGradientStart.copy(alpha = 0.55f),
                                            Color(0xFF0E111D),
                                            HeroGradientEnd.copy(alpha = 0.4f),
                                        ),
                                    ),
                                )
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Movie,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.preview_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = stringResource(R.string.preview_empty_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                item {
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                FilledTonalIconButton(
                                    onClick = onTogglePlay,
                                    modifier = Modifier.testTag("preview_play_pause_button"),
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isPreviewPlaying) {
                                            Icons.Rounded.Pause
                                        } else {
                                            Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = stringResource(
                                            if (uiState.isPreviewPlaying) R.string.action_pause else R.string.action_play,
                                        ),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Slider(
                                        value = uiState.previewProgress,
                                        onValueChange = onSeek,
                                        modifier = Modifier.testTag("preview_scrubber"),
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = formatDuration(currentSec, language),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = formatDuration(10, language),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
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
                                text = stringResource(R.string.preview_settings_summary),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                InfoPill(
                                    text = stringResource(R.string.preview_window_range),
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                InfoPill(
                                    text = if (uiState.codec == VideoCodecOption.H265) "H.265" else "H.264",
                                )
                                InfoPill(
                                    text = when (uiState.resolutionCap) {
                                        ResolutionCap.ORIGINAL -> stringResource(R.string.configure_res_original)
                                        ResolutionCap.P1080 -> stringResource(R.string.configure_res_1080p)
                                        ResolutionCap.P720 -> stringResource(R.string.configure_res_720p)
                                        ResolutionCap.P480 -> stringResource(R.string.configure_res_480p)
                                    },
                                )
                                InfoPill(
                                    text = stringResource(
                                        R.string.unit_mbps,
                                        uiState.bitrateMbps.formatDecimal(language, 1),
                                    ),
                                )
                                InfoPill(
                                    text = stringResource(R.string.unit_fps, uiState.fps.formatLocalized(language)),
                                )
                                InfoPill(
                                    text = stringResource(
                                        if (uiState.keepAudio) R.string.preview_audio_on else R.string.preview_audio_off,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        PrimaryBottomActionBar(
            buttonText = stringResource(R.string.action_compress_video),
            icon = Icons.Rounded.Compress,
            onClick = onStartCompression,
            testTag = "preview_compress_button",
        )
    }
}
