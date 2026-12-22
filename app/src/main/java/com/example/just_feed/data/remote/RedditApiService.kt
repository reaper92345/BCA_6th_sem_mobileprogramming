package com.example.just_feed.data.remote

import com.example.just_feed.data.model.RedditCommentListingResponse
import com.example.just_feed.data.model.RedditListingResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface RedditApiService {

    @GET("r/{subreddit}/{sort}.json")
    suspend fun getSubredditFeed(
        @Path("subreddit") subreddit: String,
        @Path("sort") sort: String = "hot",
        @Query("limit") limit: Int = 25,
        @Query("after") after: String? = null
    ): RedditListingResponse

    @GET("r/{subreddit}/comments/{article}.json")
    suspend fun getPostComments(
        @Path("subreddit") subreddit: String,
        @Path("article") articleId: String,
        @Query("limit") limit: Int = 20
    ): List<RedditCommentListingResponse>
}
