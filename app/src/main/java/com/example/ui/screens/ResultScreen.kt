package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.UnfoldMore
import android.text.format.Formatter
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.components.InfoPill
import com.example.ui.components.PrimaryBottomActionBar
import com.example.ui.components.SecondaryTopBar
import com.example.ui.model.AppUiState
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.HeroGradientStart
import kotlin.math.roundToInt

@Composable
fun ResultScreen(
    uiState: AppUiState,
    onBack: () -> Unit,
    onDividerChange: (Float) -> Unit,
    onOpenOutput: (String) -> Unit,
    onShareOutput: (String) -> Unit,
    onCancelCompression: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val latestOutput = uiState.compressedVideos.lastOrNull()
    val originalSize = if (uiState.compressedVideos.size > 1 &&
        uiState.compressedVideos.all { it.originalSizeBytes != null }) {
        uiState.compressedVideos.sumOf { it.originalSizeBytes ?: 0L }
    } else latestOutput?.originalSizeBytes
    val compressedSize = if (uiState.compressedVideos.size > 1) {
        uiState.compressedVideos.sumOf { it.compressedSizeBytes }
    } else latestOutput?.compressedSizeBytes
    val savedPercent = if (originalSize != null && originalSize > 0L && compressedSize != null) {
        (((originalSize - compressedSize).toDouble() / originalSize) * 100.0).coerceAtLeast(0.0).toInt().toString()
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecondaryTopBar(
            title = stringResource(R.string.result_title),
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
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = when {
                                    uiState.isCompressing -> stringResource(R.string.result_status_processing, uiState.compressionCurrentIndex + 1, uiState.compressionTotalCount)
                                    uiState.isCompressionCancelled -> stringResource(R.string.result_status_cancelled)
                                    uiState.compressionError != null -> stringResource(R.string.result_status_failed)
                                    uiState.compressedVideos.isNotEmpty() -> stringResource(R.string.result_status_complete)
                                    else -> stringResource(R.string.result_status_ready)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (uiState.isCompressing) {
                                LinearProgressIndicator(
                                    progress = { uiState.compressionProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = "${(uiState.compressionProgress * 100).toInt().coerceIn(0, 100)}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (uiState.compressionCurrentName.isNotBlank()) {
                                    Text(
                                        text = stringResource(R.string.result_current_file, uiState.compressionCurrentName),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCancelCompression,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                            }
                            uiState.compressionError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            uiState.compressedVideos.forEach { output ->
                                Text(
                                    text = stringResource(R.string.result_output_saved, output.displayName),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricCard(
                            label = stringResource(R.string.result_before_label),
                            value = originalSize?.let { Formatter.formatShortFileSize(context, it) } ?: stringResource(R.string.placeholder_dash),
                            modifier = Modifier.weight(1f),
                        )
                        MetricCard(
                            label = stringResource(R.string.result_after_label),
                            value = compressedSize?.let { Formatter.formatShortFileSize(context, it) } ?: stringResource(R.string.placeholder_dash),
                            modifier = Modifier.weight(1f),
                        )
                        MetricCard(
                            label = stringResource(R.string.result_saved_label),
                            value = savedPercent?.let { "$it%" } ?: stringResource(R.string.placeholder_dash),
                            accent = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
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
                                    text = stringResource(R.string.result_compare_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                InfoPill(
                                    text = stringResource(R.string.result_status_ready),
                                    icon = Icons.Outlined.Compare,
                                )
                            }

                            if (latestOutput != null) {
                                ComparisonVideoPair(
                                    originalUri = latestOutput.originalUri,
                                    compressedUri = latestOutput.uri,
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.result_compare_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Text(
                                text = stringResource(R.string.result_compare_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { latestOutput?.let { onOpenOutput(it.uri) } },
                            enabled = latestOutput != null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_play_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_play))
                        }
                        OutlinedButton(
                            onClick = { latestOutput?.let { onShareOutput(it.uri) } },
                            enabled = latestOutput != null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.action_share))
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.result_saved_mediastore),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.result_empty_file_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        PrimaryBottomActionBar(
            buttonText = stringResource(R.string.action_done),
            icon = Icons.Rounded.Check,
            onClick = onDone,
            testTag = "result_done_button",
        )
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (accent) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (accent) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (accent) {
                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ComparisonVideoPair(
    originalUri: String,
    compressedUri: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ComparisonVideoPanel(
            label = stringResource(R.string.result_compare_original),
            uri = originalUri,
            modifier = Modifier.weight(1f),
        )
        ComparisonVideoPanel(
            label = stringResource(R.string.result_compare_compressed),
            uri = compressedUri,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ComparisonVideoPanel(
    label: String,
    uri: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp)),
            factory = { context ->
                VideoView(context).apply {
                    tag = uri
                    setVideoURI(Uri.parse(uri))
                    setMediaController(MediaController(context).also { it.setAnchorView(this) })
                }
            },
            update = { videoView ->
                if (videoView.tag != uri) {
                    videoView.tag = uri
                    videoView.setVideoURI(Uri.parse(uri))
                }
            },
        )
    }
}
