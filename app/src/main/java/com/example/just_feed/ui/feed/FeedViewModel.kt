package com.example.just_feed.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.just_feed.data.model.RedditComment
import com.example.just_feed.data.model.RedditPost
import com.example.just_feed.data.repository.FeedRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FeedViewModel(
    private val repository: FeedRepository = FeedRepository()
) : ViewModel() {

    private val userPrefs = repository.userPreferencesRepository

    private val _uiState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private var currentSubreddit = "popular"
    private var currentSort = "hot"

    init {
        viewModelScope.launch {
            repository.feedSources.collectLatest { sources ->
                val enabledSources = sources.filter { it.isEnabled }
                if (enabledSources.none { it.name.equals(currentSubreddit, ignoreCase = true) }) {
                    currentSubreddit = enabledSources.firstOrNull()?.name ?: "popular"
                }
                loadFeed(isRefresh = true)
            }
        }

        userPrefs?.let { prefs ->
            viewModelScope.launch {
                prefs.savedPosts.collectLatest { savedList ->
                    val currentState = _uiState.value
                    if (currentState is FeedUiState.Success) {
                        _uiState.value = currentState.copy(
                            savedPosts = savedList,
                            savedPostIds = savedList.map { it.id }.toSet()
                        )
                    }
                }
            }
        }
    }

    fun selectSubreddit(subreddit: String) {
        if (currentSubreddit.equals(subreddit, ignoreCase = true)) return
        currentSubreddit = subreddit
        loadFeed(isRefresh = true)
    }

    fun selectSort(sort: String) {
        if (currentSort.equals(sort, ignoreCase = true)) return
        currentSort = sort
        loadFeed(isRefresh = true)
    }

    fun refreshFeed() {
        loadFeed(isRefresh = true)
    }

    fun onSearchQueryChange(query: String) {
        val currentState = _uiState.value
        if (currentState is FeedUiState.Success) {
            _uiState.value = currentState.copy(searchQuery = query)
        }
    }

    fun toggleSavePost(post: RedditPost) {
        userPrefs?.toggleSavePost(post)
    }

    fun isPostSaved(postId: String): Boolean {
        return userPrefs?.isPostSaved(postId) ?: false
    }

    fun loadMorePosts() {
        val currentState = _uiState.value
        if (currentState is FeedUiState.Success) {
            if (currentState.isLoadingMore || !currentState.hasMore || currentState.afterToken == null) return
            viewModelScope.launch {
                _uiState.value = currentState.copy(isLoadingMore = true)
                val result = repository.fetchFeedPosts(currentSubreddit, currentSort, currentState.afterToken)
                result.onSuccess { fetchResult ->
                    val combinedPosts = currentState.posts + fetchResult.posts
                    _uiState.value = currentState.copy(
                        posts = combinedPosts,
                        afterToken = fetchResult.after,
                        hasMore = fetchResult.after != null && fetchResult.posts.isNotEmpty(),
                        isLoadingMore = false
                    )
                }.onFailure {
                    _uiState.value = currentState.copy(isLoadingMore = false)
                }
            }
        }
    }

    fun toggleLayoutMode() {
        val currentState = _uiState.value
        if (currentState is FeedUiState.Success) {
            val newMode = if (currentState.layoutMode == LayoutMode.CARD) LayoutMode.COMPACT else LayoutMode.CARD
            _uiState.value = currentState.copy(layoutMode = newMode)
        }
    }

    private fun loadFeed(isRefresh: Boolean = false) {
        viewModelScope.launch {
            val enabledSources = repository.feedSources.value.filter { it.isEnabled }
            val currentState = _uiState.value

            if (isRefresh && currentState is FeedUiState.Success) {
                _uiState.value = currentState.copy(isRefreshing = true)
            } else if (!isRefresh) {
                _uiState.value = FeedUiState.Loading
            }

            val isCompactDefault = userPrefs?.compactViewDefault?.value ?: false
            val initialLayout = (currentState as? FeedUiState.Success)?.layoutMode
                ?: if (isCompactDefault) LayoutMode.COMPACT else LayoutMode.CARD

            val result = repository.fetchFeedPosts(currentSubreddit, currentSort, null)
            result.onSuccess { fetchResult ->
                val savedList = userPrefs?.savedPosts?.value ?: emptyList()
                _uiState.value = FeedUiState.Success(
                    posts = fetchResult.posts,
                    selectedSubreddit = currentSubreddit,
                    availableSources = enabledSources,
                    currentSort = currentSort,
                    isRefreshing = false,
                    isLoadingMore = false,
                    afterToken = fetchResult.after,
                    hasMore = fetchResult.after != null,
                    layoutMode = initialLayout,
                    searchQuery = (currentState as? FeedUiState.Success)?.searchQuery ?: "",
                    savedPosts = savedList,
                    savedPostIds = savedList.map { it.id }.toSet()
                )
            }.onFailure { error ->
                _uiState.value = FeedUiState.Error(
                    message = error.localizedMessage ?: "Failed to load feed. Check internet connection.",
                    selectedSubreddit = currentSubreddit,
                    availableSources = enabledSources
                )
            }
        }
    }

    suspend fun fetchCommentsForPost(subreddit: String, postId: String): Result<List<RedditComment>> {
        return repository.fetchPostComments(subreddit, postId)
    }

    fun getPostById(postId: String): RedditPost? {
        val state = _uiState.value
        if (state is FeedUiState.Success) {
            val postInFeed = state.posts.firstOrNull { it.id == postId }
            if (postInFeed != null) return postInFeed
            return state.savedPosts.firstOrNull { it.id == postId }
        }
        return userPrefs?.savedPosts?.value?.firstOrNull { it.id == postId }
    }

    fun getRepository(): FeedRepository = repository
}
