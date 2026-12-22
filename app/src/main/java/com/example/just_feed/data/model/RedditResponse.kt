package com.example.just_feed.data.model

import com.google.gson.annotations.SerializedName

data class RedditListingResponse(
    @SerializedName("kind") val kind: String?,
    @SerializedName("data") val data: RedditListingData?
)

data class RedditListingData(
    @SerializedName("after") val after: String?,
    @SerializedName("before") val before: String?,
    @SerializedName("children") val children: List<RedditPostChild>?
)

data class RedditPostChild(
    @SerializedName("kind") val kind: String?,
    @SerializedName("data") val data: RedditPostData?
)

data class RedditPostData(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("subreddit") val subreddit: String,
    @SerializedName("author") val author: String,
    @SerializedName("score") val score: Int = 0,
    @SerializedName("num_comments") val numComments: Int = 0,
    @SerializedName("thumbnail") val thumbnail: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("url_overridden_by_dest") val urlOverriddenByDest: String? = null,
    @SerializedName("selftext") val selftext: String? = null,
    @SerializedName("permalink") val permalink: String = "",
    @SerializedName("created_utc") val createdUtc: Long = 0L,
    @SerializedName("over_18") val over18: Boolean = false,
    @SerializedName("post_hint") val postHint: String? = null,
    @SerializedName("preview") val preview: RedditPreviewData? = null
)

data class RedditPreviewData(
    @SerializedName("images") val images: List<RedditImageData>? = null
)

data class RedditImageData(
    @SerializedName("source") val source: RedditImageSource? = null
)

data class RedditImageSource(
    @SerializedName("url") val url: String? = null,
    @SerializedName("width") val width: Int = 0,
    @SerializedName("height") val height: Int = 0
)

fun RedditPostData.toDomainModel(): RedditPost {
    val rawImage = preview?.images?.firstOrNull()?.source?.url
        ?.replace("&amp;", "&")
        ?: urlOverriddenByDest
        ?: url

    val validImageUrl = if (rawImage != null && (
                rawImage.endsWith(".jpg") || rawImage.endsWith(".png") ||
                rawImage.endsWith(".jpeg") || rawImage.endsWith(".gif") ||
                rawImage.contains("i.redd.it") || rawImage.contains("imgur.com")
            )) {
        rawImage
    } else null

    val validThumbnail = if (thumbnail != null && (thumbnail.startsWith("http://") || thumbnail.startsWith("https://"))) {
        thumbnail
    } else null

    return RedditPost(
        id = id,
        title = title,
        subreddit = if (subreddit.startsWith("r/")) subreddit else "r/$subreddit",
        author = if (author.startsWith("u/")) author else "u/$author",
        score = score,
        numComments = numComments,
        thumbnail = validThumbnail,
        imageUrl = validImageUrl ?: validThumbnail,
        selfText = selftext?.takeIf { it.isNotBlank() },
        permalink = if (permalink.startsWith("http")) permalink else "https://www.reddit.com$permalink",
        createdUtc = createdUtc,
        over18 = over18,
        postHint = postHint
    )
}
