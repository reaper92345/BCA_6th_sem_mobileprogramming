package com.example.just_feed.data.model

import com.google.gson.annotations.SerializedName

data class RedditComment(
    val id: String,
    val author: String,
    val body: String,
    val score: Int,
    val createdUtc: Long
)

data class RedditCommentListingResponse(
    @SerializedName("kind") val kind: String?,
    @SerializedName("data") val data: RedditCommentListingData?
)

data class RedditCommentListingData(
    @SerializedName("children") val children: List<RedditCommentChild>?
)

data class RedditCommentChild(
    @SerializedName("kind") val kind: String?,
    @SerializedName("data") val data: RedditCommentData?
)

data class RedditCommentData(
    @SerializedName("id") val id: String? = null,
    @SerializedName("author") val author: String? = null,
    @SerializedName("body") val body: String? = null,
    @SerializedName("score") val score: Int = 0,
    @SerializedName("created_utc") val createdUtc: Long = 0L
)

fun RedditCommentData.toDomainModel(): RedditComment? {
    val commentBody = body?.takeIf { it.isNotBlank() && it != "[deleted]" && it != "[removed]" } ?: return null
    val commentAuthor = author?.takeIf { it.isNotBlank() } ?: "[deleted]"
    return RedditComment(
        id = id ?: System.currentTimeMillis().toString(),
        author = if (commentAuthor.startsWith("u/")) commentAuthor else "u/$commentAuthor",
        body = commentBody,
        score = score,
        createdUtc = createdUtc
    )
}
