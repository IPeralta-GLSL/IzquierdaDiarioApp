package com.laizquierdadiario.feed.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.laizquierdadiario.feed.data.Post
import com.laizquierdadiario.feed.data.PostRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FeedUiState(
    val posts: List<Post> = emptyList(),
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null
)

class FeedViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PostRepository(PostRepository.createClient(application.cacheDir))

    private val _state = MutableStateFlow(FeedUiState())
    val state: StateFlow<FeedUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val current = _state.value
        if (current.loading || current.refreshing) return
        _state.value = current.copy(
            loading = current.posts.isEmpty(),
            refreshing = current.posts.isNotEmpty(),
            error = null
        )
        viewModelScope.launch {
            try {
                val posts = repository.fetchFeed(forceNetwork = current.posts.isNotEmpty())
                _state.value = _state.value.copy(
                    posts = posts,
                    loading = false,
                    refreshing = false,
                    error = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    refreshing = false,
                    error = e.message ?: "Error"
                )
            }
        }
    }
}
