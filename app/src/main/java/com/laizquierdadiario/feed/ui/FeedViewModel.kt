package com.laizquierdadiario.feed.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.laizquierdadiario.feed.data.Post
import com.laizquierdadiario.feed.data.PostRepository
import com.laizquierdadiario.feed.data.Tag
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

data class TagFeedUiState(
    val tag: Tag? = null,
    val posts: List<Post> = emptyList(),
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null
)

class FeedViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PostRepository(PostRepository.createClient(application.cacheDir))

    private val _state = MutableStateFlow(FeedUiState())
    val state: StateFlow<FeedUiState> = _state.asStateFlow()

    private val _tagState = MutableStateFlow(TagFeedUiState())
    val tagState: StateFlow<TagFeedUiState> = _tagState.asStateFlow()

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

    fun openTag(tag: Tag) {
        _tagState.value = TagFeedUiState(tag = tag, loading = true)
        viewModelScope.launch {
            try {
                val posts = repository.fetchTag(tag.url, forceNetwork = false)
                if (_tagState.value.tag?.url != tag.url) return@launch
                _tagState.value = _tagState.value.copy(
                    posts = posts,
                    loading = false,
                    error = null
                )
            } catch (e: Exception) {
                if (_tagState.value.tag?.url != tag.url) return@launch
                _tagState.value = _tagState.value.copy(
                    loading = false,
                    error = e.message ?: "Error"
                )
            }
        }
    }

    fun refreshTag() {
        val current = _tagState.value
        val tag = current.tag ?: return
        if (current.loading || current.refreshing) return
        _tagState.value = current.copy(
            loading = current.posts.isEmpty(),
            refreshing = current.posts.isNotEmpty(),
            error = null
        )
        viewModelScope.launch {
            try {
                val posts = repository.fetchTag(tag.url, forceNetwork = true)
                if (_tagState.value.tag?.url != tag.url) return@launch
                _tagState.value = _tagState.value.copy(
                    posts = posts,
                    loading = false,
                    refreshing = false,
                    error = null
                )
            } catch (e: Exception) {
                if (_tagState.value.tag?.url != tag.url) return@launch
                _tagState.value = _tagState.value.copy(
                    loading = false,
                    refreshing = false,
                    error = e.message ?: "Error"
                )
            }
        }
    }

    fun closeTag() {
        if (_tagState.value.tag != null) {
            _tagState.value = TagFeedUiState()
        }
    }
}
