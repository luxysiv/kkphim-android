package com.kkphim.app.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.kkphim.app.KKPhimApp
import com.kkphim.app.data.local.FavoriteEntry
import com.kkphim.app.data.local.HistoryEntry
import com.kkphim.app.data.local.LocalStore
import kotlinx.coroutines.flow.StateFlow

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val store: LocalStore = (application as KKPhimApp).container.localStore

    val favorites: StateFlow<List<FavoriteEntry>> = store.favorites
    val history: StateFlow<List<HistoryEntry>> = store.history

    fun removeFavorite(slug: String) = store.removeFavorite(slug)

    fun removeHistory(slug: String) = store.removeHistory(slug)

    fun clearHistory() = store.clearHistory()
}
