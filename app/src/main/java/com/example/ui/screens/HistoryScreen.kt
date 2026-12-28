package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.EmptyStateCard
import com.example.ui.model.AppLanguage
import com.example.ui.model.AppUiState
import com.example.ui.model.HistoryEntry
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.HeroGradientMid
import com.example.ui.theme.HeroGradientStart
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: AppUiState,
    onOpenConfigure: () -> Unit,
    onOpenOutput: (String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = uiState.language
    val entries = uiState.historyEntries
    val numberFormat = NumberFormat.getNumberInstance(language.locale)
    val totalSavedBytes = entries.sumOf { entry ->
        ((entry.originalSizeBytes ?: entry.compressedSizeBytes) - entry.compressedSizeBytes)
            .coerceAtLeast(0L)
    }

    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
            ),
        )

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.linearGradient(listOf(HeroGradientStart, HeroGradientMid, HeroGradientEnd)))
                            .padding(20.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = stringResource(R.string.history_summary_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = numberFormat.format(entries.size),
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = stringResource(R.string.history_summary_videos),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = stringResource(R.string.unit_mb, numberFormat.format(totalSavedBytes / (1024.0 * 1024.0))),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = stringResource(R.string.history_summary_saved),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }
                    }
                }

                if (entries.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = stringResource(R.string.history_empty_title),
                            description = stringResource(R.string.history_empty_desc),
                            action = {
                                Button(
                                    onClick = onOpenConfigure,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(48.dp).testTag("history_open_studio_button"),
                                ) {
                                    Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(text = stringResource(R.string.action_open_studio))
                                }
                            },
                        )
                    }
                } else {
                    items(entries, key = { it.uri }) { entry ->
                        HistoryEntryCard(
                            entry = entry,
                            language = language,
                            onOpen = { onOpenOutput(entry.uri) },
                            onDelete = { onDeleteEntry(entry.uri) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryEntryCard(
    entry: HistoryEntry,
    language: AppLanguage,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val dateText = if (entry.createdAtMillis > 0L) {
        SimpleDateFormat("yyyy-MM-dd  HH:mm", language.locale).format(Date(entry.createdAtMillis))
    } else {
        stringResource(R.string.history_date_unknown)
    }
    val originalSize = entry.originalSizeBytes?.let { formatFileSize(it) }
        ?: stringResource(R.string.selected_video_size_unknown)
    val compressedSize = formatFileSize(entry.compressedSizeBytes)
    val savedBytes = ((entry.originalSizeBytes ?: entry.compressedSizeBytes) - entry.compressedSizeBytes)
        .coerceAtLeast(0L)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.originalName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpen, modifier = Modifier.testTag("history_play_button")) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = stringResource(R.string.action_play))
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("history_delete_button")) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.history_delete_entry))
                }
            }
            Text(
                text = stringResource(R.string.history_output_name, entry.displayName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SizeInfo(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.history_original_size),
                    value = originalSize,
                )
                SizeInfo(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.history_compressed_size),
                    value = compressedSize,
                )
                SizeInfo(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.history_saved_size),
                    value = formatFileSize(savedBytes),
                )
            }
        }
    }
}

@Composable
private fun SizeInfo(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun formatFileSize(bytes: Long): String {
    val mb = bytes.coerceAtLeast(0L) / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        val formatter = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }
        stringResource(R.string.unit_gb, formatter.format(mb / 1024.0))
    } else {
        val formatter = NumberFormat.getNumberInstance().apply { maximumFractionDigits = if (mb >= 100.0) 0 else 1 }
        stringResource(R.string.unit_mb, formatter.format(mb))
    }
}
