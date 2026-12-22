package com.example.just_feed.data.repository

import com.example.just_feed.data.model.FeedSource
import com.example.just_feed.data.model.RedditComment
import com.example.just_feed.data.model.RedditPost
import com.example.just_feed.data.model.toDomainModel
import com.example.just_feed.data.remote.RedditApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

data class FetchFeedResult(
    val posts: List<RedditPost>,
    val after: String?
)

class FeedRepository(
    val userPreferencesRepository: UserPreferencesRepository? = null
) {

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "android:com.example.just_feed:v1.0.0 (by /u/just_feed_user)")
                .build()
            chain.proceed(request)
        }
        .build()

    private val apiService: RedditApiService = Retrofit.Builder()
        .baseUrl("https://www.reddit.com/")
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(RedditApiService::class.java)

    private val defaultSources = listOf(
        FeedSource(id = "1", name = "popular", displayName = "r/popular", description = "Trending posts across Reddit", isDefault = true),
        FeedSource(id = "2", name = "technology", displayName = "r/technology", description = "Tech news and discussions", isDefault = true),
        FeedSource(id = "3", name = "androiddev", displayName = "r/androiddev", description = "Android App Development", isDefault = true),
        FeedSource(id = "4", name = "memes", displayName = "r/memes", description = "Funny memes and humor", isDefault = true),
        FeedSource(id = "5", name = "news", displayName = "r/news", description = "World news and headlines", isDefault = true),
        FeedSource(id = "6", name = "gaming", displayName = "r/gaming", description = "Video games & gaming culture", isDefault = true)
    )

    private val _fallbackSources = MutableStateFlow(defaultSources)
    val feedSources: StateFlow<List<FeedSource>> = userPreferencesRepository?.feedSources ?: _fallbackSources.asStateFlow()

    suspend fun fetchFeedPosts(
        subreddit: String,
        sort: String = "hot",
        after: String? = null
    ): Result<FetchFeedResult> {
        return try {
            val cleanSubreddit = subreddit.removePrefix("r/").trim()
            val response = apiService.getSubredditFeed(
                subreddit = cleanSubreddit,
                sort = sort.lowercase(),
                limit = 25,
                after = after
            )

            val afterToken = response.data?.after
            var posts = response.data?.children
                ?.mapNotNull { it.data?.toDomainModel() }
                ?: emptyList()

            val nsfwFilterOn = userPreferencesRepository?.nsfwFilterEnabled?.value ?: true
            if (nsfwFilterOn) {
                posts = posts.filter { !it.over18 }
            }

            Result.success(FetchFeedResult(posts = posts, after = afterToken))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchPostComments(subreddit: String, articleId: String): Result<List<RedditComment>> {
        return try {
            val cleanSubreddit = subreddit.removePrefix("r/").trim()
            val responseList = apiService.getPostComments(
                subreddit = cleanSubreddit,
                articleId = articleId,
                limit = 20
            )

            // Comment listing is usually the second element in the returned array
            val commentsListing = responseList.getOrNull(1)
            val comments = commentsListing?.data?.children
                ?.mapNotNull { it.data?.toDomainModel() }
                ?: emptyList()

            Result.success(comments)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun addFeedSource(name: String, description: String = ""): Boolean {
        return if (userPreferencesRepository != null) {
            userPreferencesRepository.addFeedSource(name, description)
        } else {
            val cleanName = name.removePrefix("r/").trim()
            if (cleanName.isBlank()) return false
            val currentList = _fallbackSources.value
            if (currentList.any { it.name.equals(cleanName, ignoreCase = true) }) return false
            val newSource = FeedSource(
                id = System.currentTimeMillis().toString(),
                name = cleanName,
                displayName = "r/$cleanName",
                description = if (description.isNotBlank()) description else "Custom feed r/$cleanName",
                isDefault = false,
                isEnabled = true
            )
            _fallbackSources.value = currentList + newSource
            true
        }
    }

    fun toggleFeedSource(id: String) {
        if (userPreferencesRepository != null) {
            userPreferencesRepository.toggleFeedSource(id)
        } else {
            _fallbackSources.value = _fallbackSources.value.map { source ->
                if (source.id == id) source.copy(isEnabled = !source.isEnabled) else source
            }
        }
    }

    fun deleteFeedSource(id: String) {
        if (userPreferencesRepository != null) {
            userPreferencesRepository.deleteFeedSource(id)
        } else {
            _fallbackSources.value = _fallbackSources.value.filterNot { it.id == id }
        }
    }
}
