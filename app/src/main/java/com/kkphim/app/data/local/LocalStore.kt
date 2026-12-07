package com.kkphim.app.data.local

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.kkphim.app.data.model.Movie
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.reflect.Type

data class FavoriteEntry(
    val movie: Movie,
    val addedAt: Long = System.currentTimeMillis(),
)

data class HistoryEntry(
    val movie: Movie,
    val serverIndex: Int = 0,
    val episodeIndex: Int = 0,
    val episodeName: String? = null,
    val serverName: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Lưu yêu thích + lịch sử xem bằng SharedPreferences (JSON).
 * Không cần Room/KSP nên project build nhẹ và ít lỗi hơn.
 */
class LocalStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val gson = Gson()

    private val favoriteType: Type = object : TypeToken<List<FavoriteEntry>>() {}.type
    private val historyType: Type = object : TypeToken<List<HistoryEntry>>() {}.type

    private val _favorites: MutableStateFlow<List<FavoriteEntry>> =
        MutableStateFlow(readList(KEY_FAVORITES, favoriteType))
    val favorites: StateFlow<List<FavoriteEntry>> = _favorites.asStateFlow()

    private val _history: MutableStateFlow<List<HistoryEntry>> =
        MutableStateFlow(readList(KEY_HISTORY, historyType))
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    @Synchronized
    fun toggleFavorite(movie: Movie): Boolean {
        val current = _favorites.value.toMutableList()
        val index = current.indexOfFirst { it.movie.slug == movie.slug }
        val nowFavorite: Boolean
        if (index >= 0) {
            current.removeAt(index)
            nowFavorite = false
        } else {
            current.add(0, FavoriteEntry(movie.snapshot()))
            nowFavorite = true
        }
        _favorites.value = current
        save(KEY_FAVORITES, current, favoriteType)
        return nowFavorite
    }

    @Synchronized
    fun removeFavorite(slug: String) {
        val current = _favorites.value.filterNot { it.movie.slug == slug }
        _favorites.value = current
        save(KEY_FAVORITES, current, favoriteType)
    }

    fun isFavorite(slug: String): Boolean = _favorites.value.any { it.movie.slug == slug }

    @Synchronized
    fun recordHistory(
        movie: Movie,
        serverIndex: Int,
        episodeIndex: Int,
    ) {
        val server = movie.episodes.getOrNull(serverIndex) ?: return
        val episode = server.serverData.getOrNull(episodeIndex) ?: return

        val entry = HistoryEntry(
            movie = movie.snapshot(),
            serverIndex = serverIndex,
            episodeIndex = episodeIndex,
            episodeName = episode.name,
            serverName = server.serverName,
            updatedAt = System.currentTimeMillis(),
        )

        val updated = _history.value
            .filterNot { it.movie.slug == movie.slug }
            .toMutableList()
            .apply { add(0, entry) }
            .take(MAX_HISTORY)

        _history.value = updated
        save(KEY_HISTORY, updated, historyType)
    }

    @Synchronized
    fun removeHistory(slug: String) {
        val updated = _history.value.filterNot { it.movie.slug == slug }
        _history.value = updated
        save(KEY_HISTORY, updated, historyType)
    }

    @Synchronized
    fun clearHistory() {
        _history.value = emptyList()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private fun <T> readList(key: String, type: Type): List<T> {
        return try {
            val raw = prefs.getString(key, null) ?: return emptyList()
            val parsed: List<T>? = gson.fromJson(raw, type)
            parsed.orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun <T> save(key: String, value: List<T>, type: Type) {
        try {
            prefs.edit().putString(key, gson.toJson(value, type)).apply()
        } catch (_: Exception) {
            // Bỏ qua lỗi lưu trữ, không làm crash app.
        }
    }

    private fun Movie.snapshot(): Movie = copy(
        content = null,
        episodes = emptyList(),
        actor = actor.orEmpty().take(8),
        director = director.orEmpty().take(4),
    )

    private companion object {
        const val PREFS_NAME = "kkphim_local_store"
        const val KEY_FAVORITES = "favorites"
        const val KEY_HISTORY = "history"
        const val MAX_HISTORY = 60
    }
}
