package com.example.just_feed.ui.feed

import com.example.just_feed.data.model.FeedSource
import com.example.just_feed.data.model.RedditPost

sealed interface FeedUiState {
    object Loading : FeedUiState
    data class Success(
        val posts: List<RedditPost>,
        val selectedSubreddit: String,
        val availableSources: List<FeedSource>,
        val currentSort: String = "hot",
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val afterToken: String? = null,
        val hasMore: Boolean = true,
        val layoutMode: LayoutMode = LayoutMode.CARD,
        val searchQuery: String = "",
        val savedPostIds: Set<String> = emptySet(),
        val savedPosts: List<RedditPost> = emptyList()
    ) : FeedUiState
    data class Error(
        val message: String,
        val selectedSubreddit: String,
        val availableSources: List<FeedSource>
    ) : FeedUiState
}

enum class LayoutMode {
    CARD, COMPACT
}
