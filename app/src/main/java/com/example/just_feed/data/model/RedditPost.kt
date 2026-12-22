package com.example.just_feed.data.model

data class RedditPost(
    val id: String,
    val title: String,
    val subreddit: String,
    val author: String,
    val score: Int,
    val numComments: Int,
    val thumbnail: String?,
    val imageUrl: String?,
    val selfText: String?,
    val permalink: String,
    val createdUtc: Long,
    val over18: Boolean,
    val postHint: String?
)
