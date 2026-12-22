package com.example.just_feed.data.model

data class FeedSource(
    val id: String,
    val name: String,
    val displayName: String,
    val description: String = "",
    val isDefault: Boolean = false,
    val isEnabled: Boolean = true
)
