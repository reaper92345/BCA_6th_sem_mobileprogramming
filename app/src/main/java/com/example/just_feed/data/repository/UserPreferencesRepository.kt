package com.example.just_feed.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.just_feed.data.model.FeedSource
import com.example.just_feed.data.model.RedditPost
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class UserPreferencesRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("just_feed_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val defaultSources = listOf(
        FeedSource(id = "1", name = "popular", displayName = "r/popular", description = "Trending posts across Reddit", isDefault = true),
        FeedSource(id = "2", name = "technology", displayName = "r/technology", description = "Tech news and discussions", isDefault = true),
        FeedSource(id = "3", name = "androiddev", displayName = "r/androiddev", description = "Android App Development", isDefault = true),
        FeedSource(id = "4", name = "memes", displayName = "r/memes", description = "Funny memes and humor", isDefault = true),
        FeedSource(id = "5", name = "news", displayName = "r/news", description = "World news and headlines", isDefault = true),
        FeedSource(id = "6", name = "gaming", displayName = "r/gaming", description = "Video games & gaming culture", isDefault = true)
    )

    private val _feedSources = MutableStateFlow<List<FeedSource>>(loadFeedSources())
    val feedSources: StateFlow<List<FeedSource>> = _feedSources.asStateFlow()

    private val _savedPosts = MutableStateFlow<List<RedditPost>>(loadSavedPosts())
    val savedPosts: StateFlow<List<RedditPost>> = _savedPosts.asStateFlow()

    private val _nsfwFilterEnabled = MutableStateFlow(prefs.getBoolean(KEY_NSFW_FILTER, true))
    val nsfwFilterEnabled: StateFlow<Boolean> = _nsfwFilterEnabled.asStateFlow()

    private val _compactViewDefault = MutableStateFlow(prefs.getBoolean(KEY_COMPACT_DEFAULT, false))
    val compactViewDefault: StateFlow<Boolean> = _compactViewDefault.asStateFlow()

    private fun loadFeedSources(): List<FeedSource> {
        val json = prefs.getString(KEY_FEED_SOURCES, null) ?: return defaultSources
        return try {
            val type = object : TypeToken<List<FeedSource>>() {}.type
            val list: List<FeedSource>? = gson.fromJson(json, type)
            if (list.isNullOrEmpty()) defaultSources else list
        } catch (e: Exception) {
            defaultSources
        }
    }

    private fun saveFeedSources(sources: List<FeedSource>) {
        _feedSources.value = sources
        prefs.edit().putString(KEY_FEED_SOURCES, gson.toJson(sources)).apply()
    }

    fun addFeedSource(name: String, description: String = ""): Boolean {
        val cleanName = name.removePrefix("r/").trim()
        if (cleanName.isBlank()) return false
        val currentList = _feedSources.value
        if (currentList.any { it.name.equals(cleanName, ignoreCase = true) }) return false

        val newSource = FeedSource(
            id = System.currentTimeMillis().toString(),
            name = cleanName,
            displayName = "r/$cleanName",
            description = if (description.isNotBlank()) description else "Custom feed r/$cleanName",
            isDefault = false,
            isEnabled = true
        )
        saveFeedSources(currentList + newSource)
        return true
    }

    fun toggleFeedSource(id: String) {
        val updated = _feedSources.value.map { source ->
            if (source.id == id) source.copy(isEnabled = !source.isEnabled) else source
        }
        saveFeedSources(updated)
    }

    fun deleteFeedSource(id: String) {
        val updated = _feedSources.value.filterNot { it.id == id }
        saveFeedSources(updated)
    }

    private fun loadSavedPosts(): List<RedditPost> {
        val json = prefs.getString(KEY_SAVED_POSTS, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<RedditPost>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun toggleSavePost(post: RedditPost): Boolean {
        val currentList = _savedPosts.value
        val exists = currentList.any { it.id == post.id }
        val updatedList = if (exists) {
            currentList.filterNot { it.id == post.id }
        } else {
            listOf(post) + currentList
        }
        _savedPosts.value = updatedList
        prefs.edit().putString(KEY_SAVED_POSTS, gson.toJson(updatedList)).apply()
        return !exists
    }

    fun isPostSaved(postId: String): Boolean {
        return _savedPosts.value.any { it.id == postId }
    }

    fun setNsfwFilterEnabled(enabled: Boolean) {
        _nsfwFilterEnabled.value = enabled
        prefs.edit().putBoolean(KEY_NSFW_FILTER, enabled).apply()
    }

    fun setCompactViewDefault(enabled: Boolean) {
        _compactViewDefault.value = enabled
        prefs.edit().putBoolean(KEY_COMPACT_DEFAULT, enabled).apply()
    }

    companion object {
        private const val KEY_FEED_SOURCES = "key_feed_sources"
        private const val KEY_SAVED_POSTS = "key_saved_posts"
        private const val KEY_NSFW_FILTER = "key_nsfw_filter"
        private const val KEY_COMPACT_DEFAULT = "key_compact_default"

        @Volatile
        private var INSTANCE: UserPreferencesRepository? = null

        fun getInstance(context: Context): UserPreferencesRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UserPreferencesRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
