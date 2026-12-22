package com.example.just_feed.ui.admin

import com.example.just_feed.data.model.FeedSource

data class AdminUiState(
    val sources: List<FeedSource> = emptyList(),
    val newSubredditName: String = "",
    val newSubredditDesc: String = "",
    val isTestingFeed: Boolean = false,
    val testResultMessage: String? = null,
    val isTestSuccess: Boolean = false,
    val compactViewDefault: Boolean = false,
    val nsfwFilterEnabled: Boolean = true
)
