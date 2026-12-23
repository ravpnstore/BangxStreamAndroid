package com.bangxstream.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bangxstream.app.data.model.BookmarkItem
import com.bangxstream.app.data.model.HistoryItem
import com.bangxstream.app.data.remote.RetrofitProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString

private val Context.dataStore by preferencesDataStore(name = "bangxstream_prefs")

class LocalStorage(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("api_base_url")
        val BOOKMARKS = stringPreferencesKey("bookmarks_json")
        val HISTORY = stringPreferencesKey("history_json")
    }

    private val json = RetrofitProvider.json

    val baseUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.BASE_URL] ?: RetrofitProvider.DEFAULT_BASE_URL
    }

    val bookmarksFlow: Flow<List<BookmarkItem>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.BOOKMARKS] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<BookmarkItem>>(raw) }.getOrDefault(emptyList())
    }

    val historyFlow: Flow<List<HistoryItem>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.HISTORY] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<HistoryItem>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun getBaseUrl(): String = baseUrlFlow.first()

    suspend fun setBaseUrl(rawUrl: String) {
        val normalized = RetrofitProvider.normalizeBaseUrl(rawUrl)
        context.dataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = normalized
        }
    }

    suspend fun toggleBookmark(item: BookmarkItem): Boolean {
        var isNowBookmarked = false
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKS]?.let { raw ->
                runCatching { json.decodeFromString<List<BookmarkItem>>(raw) }.getOrDefault(emptyList())
            } ?: emptyList()

            val updated = if (current.any { it.slug == item.slug }) {
                isNowBookmarked = false
                current.filterNot { it.slug == item.slug }
            } else {
                isNowBookmarked = true
                listOf(item.copy(addedAt = System.currentTimeMillis())) + current
            }
            prefs[Keys.BOOKMARKS] = json.encodeToString(updated)
        }
        return isNowBookmarked
    }

    suspend fun recordHistory(item: HistoryItem) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.HISTORY]?.let { raw ->
                runCatching { json.decodeFromString<List<HistoryItem>>(raw) }.getOrDefault(emptyList())
            } ?: emptyList()

            val updated = (listOf(item.copy(watchedAt = System.currentTimeMillis())) +
                current.filterNot { it.episodeId == item.episodeId })
                .take(100)
            prefs[Keys.HISTORY] = json.encodeToString(updated)
        }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.HISTORY)
        }
    }
}
