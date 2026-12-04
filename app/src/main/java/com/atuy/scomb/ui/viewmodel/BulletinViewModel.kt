package com.atuy.scomb.ui.viewmodel

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.atuy.scomb.data.db.BulletinState
import com.atuy.scomb.data.manager.AuthManager
import com.atuy.scomb.data.repository.BulletinItem
import com.atuy.scomb.data.repository.ScombzRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class BulletinFilter { ALL, NEW, LIKED }

data class BulletinUiState(
    val items: List<BulletinItem> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
    val query: String = "",
    val filter: BulletinFilter = BulletinFilter.ALL
) {
    val visibleItems: List<BulletinItem> get() = items.filter { item ->
        val matchesFilter = when (filter) {
            BulletinFilter.ALL -> true
            BulletinFilter.NEW -> !item.state.isRead
            BulletinFilter.LIKED -> item.state.isLiked
        }
        matchesFilter && (
            query.isBlank() ||
                item.bulletin.title.contains(query, ignoreCase = true) ||
                item.bulletin.description.orEmpty().contains(query, ignoreCase = true) ||
                item.bulletin.category.orEmpty().contains(query, ignoreCase = true)
            )
    }
}

@HiltViewModel
class BulletinViewModel @Inject constructor(
    private val authManager: AuthManager,
    private val repository: ScombzRepository
) : ViewModel() {
    private val _state = MutableStateFlow(BulletinUiState())
    val state = _state.asStateFlow()

    private val images = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = (value.allocationByteCount / 1024).coerceAtLeast(1)
    }
    private var refreshJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            authManager.authTokenFlow.collect { token ->
                refreshJob?.cancel()
                images.evictAll()
                _state.value = BulletinUiState(isLoading = token != null)
                if (token != null) refresh()
            }
        }
    }

    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            try {
                val items = repository.getBulletins()
                _state.update { it.copy(items = items, isLoading = false) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.update { it.copy(isLoading = false, error = e.message ?: "掲示板を取得できませんでした") }
            }
        }
    }

    fun setQuery(query: String) = _state.update { it.copy(query = query) }
    fun setFilter(filter: BulletinFilter) = _state.update { it.copy(filter = filter) }

    private fun updateItem(state: BulletinState) = _state.update { current ->
        current.copy(items = current.items.map { if (it.bulletin.id == state.bulletinId) it.copy(state = state) else it })
    }

    fun markRead(id: String) = editState { repository.markBulletinRead(id) }
    fun toggleLike(id: String) = editState { repository.toggleBulletinLike(id) }

    private fun editState(action: suspend () -> BulletinState) {
        viewModelScope.launch {
            try {
                updateItem(action())
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.update { it.copy(error = e.message ?: "掲示板の状態を保存できませんでした") }
            }
        }
    }

    suspend fun loadImage(identifier: String): Bitmap? {
        images.get(identifier)?.let { return it }
        val bytes = repository.getBulletinImage(identifier)
        return withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.also { images.put(identifier, it) }
        }
    }

    override fun onCleared() {
        images.evictAll()
        super.onCleared()
    }
}
