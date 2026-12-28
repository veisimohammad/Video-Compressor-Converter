package com.example.ui.state

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.model.CompressedVideo
import com.example.ui.model.HistoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.compressionHistoryDataStore by preferencesDataStore(
    name = "compression_history",
)

class CompressionHistoryRepository(context: Context) {
    private val dataStore = context.applicationContext.compressionHistoryDataStore

    val entries: Flow<List<HistoryEntry>> = dataStore.data.map { preferences ->
        decode(preferences[HISTORY_KEY].orEmpty())
    }

    suspend fun add(video: CompressedVideo): HistoryEntry {
        val entry = HistoryEntry(
            uri = video.uri,
            displayName = video.displayName,
            originalName = video.originalName,
            originalUri = video.originalUri,
            originalSizeBytes = video.originalSizeBytes,
            compressedSizeBytes = video.compressedSizeBytes,
            createdAtMillis = System.currentTimeMillis(),
        )
        dataStore.edit { preferences ->
            val current = decode(preferences[HISTORY_KEY].orEmpty())
            val updated = (listOf(entry) + current.filterNot { it.uri == entry.uri })
                .take(MAX_HISTORY_ENTRIES)
            preferences[HISTORY_KEY] = encode(updated)
        }
        return entry
    }

    suspend fun delete(uri: String) {
        dataStore.edit { preferences ->
            val current = decode(preferences[HISTORY_KEY].orEmpty())
            preferences[HISTORY_KEY] = encode(current.filterNot { it.uri == uri })
        }
    }

    private fun encode(entries: List<HistoryEntry>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject().apply {
                put("uri", entry.uri)
                put("displayName", entry.displayName)
                put("originalName", entry.originalName)
                put("originalUri", entry.originalUri)
                if (entry.originalSizeBytes == null) put("originalSizeBytes", JSONObject.NULL)
                else put("originalSizeBytes", entry.originalSizeBytes)
                put("compressedSizeBytes", entry.compressedSizeBytes)
                put("createdAtMillis", entry.createdAtMillis)
            })
        }
        return array.toString()
    }

    private fun decode(raw: String): List<HistoryEntry> {
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val uri = item.optString("uri").takeIf { it.isNotBlank() } ?: continue
                    add(
                        HistoryEntry(
                            uri = uri,
                            displayName = item.optString("displayName", "video.mp4"),
                            originalName = item.optString("originalName", "video"),
                            originalUri = item.optString("originalUri"),
                            originalSizeBytes = if (item.isNull("originalSizeBytes")) null
                                else item.optLong("originalSizeBytes").takeIf { it >= 0L },
                            compressedSizeBytes = item.optLong("compressedSizeBytes").coerceAtLeast(0L),
                            createdAtMillis = item.optLong("createdAtMillis").coerceAtLeast(0L),
                        ),
                    )
                }
            }.sortedByDescending { it.createdAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        val HISTORY_KEY = stringPreferencesKey("entries_json")
        const val MAX_HISTORY_ENTRIES = 500
    }
}
