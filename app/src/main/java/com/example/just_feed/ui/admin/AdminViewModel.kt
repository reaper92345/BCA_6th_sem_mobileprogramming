package com.example.just_feed.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.just_feed.data.repository.FeedRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AdminViewModel(
    private val repository: FeedRepository
) : ViewModel() {

    private val userPrefs = repository.userPreferencesRepository

    private val _uiState = MutableStateFlow(
        AdminUiState(
            nsfwFilterEnabled = userPrefs?.nsfwFilterEnabled?.value ?: true,
            compactViewDefault = userPrefs?.compactViewDefault?.value ?: false
        )
    )
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.feedSources.collectLatest { sources ->
                _uiState.value = _uiState.value.copy(sources = sources)
            }
        }
        userPrefs?.let { prefs ->
            viewModelScope.launch {
                prefs.nsfwFilterEnabled.collectLatest { enabled ->
                    _uiState.value = _uiState.value.copy(nsfwFilterEnabled = enabled)
                }
            }
            viewModelScope.launch {
                prefs.compactViewDefault.collectLatest { enabled ->
                    _uiState.value = _uiState.value.copy(compactViewDefault = enabled)
                }
            }
        }
    }

    fun onSubredditNameChange(name: String) {
        _uiState.value = _uiState.value.copy(
            newSubredditName = name,
            testResultMessage = null
        )
    }

    fun onSubredditDescChange(desc: String) {
        _uiState.value = _uiState.value.copy(newSubredditDesc = desc)
    }

    fun testAndAddSubreddit() {
        val name = _uiState.value.newSubredditName.trim()
        val desc = _uiState.value.newSubredditDesc.trim()
        if (name.isBlank()) {
            _uiState.value = _uiState.value.copy(
                testResultMessage = "Subreddit name cannot be empty.",
                isTestSuccess = false
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTestingFeed = true, testResultMessage = null)
            val result = repository.fetchFeedPosts(name, "hot", null)
            result.onSuccess { fetchResult ->
                if (fetchResult.posts.isNotEmpty()) {
                    val added = repository.addFeedSource(name, desc)
                    if (added) {
                        _uiState.value = _uiState.value.copy(
                            isTestingFeed = false,
                            newSubredditName = "",
                            newSubredditDesc = "",
                            testResultMessage = "Successfully verified & added r/${name.removePrefix("r/")}!",
                            isTestSuccess = true
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isTestingFeed = false,
                            testResultMessage = "r/${name.removePrefix("r/")} already exists in feed list.",
                            isTestSuccess = false
                        )
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        isTestingFeed = false,
                        testResultMessage = "Subreddit r/${name.removePrefix("r/")} returned 0 posts or does not exist.",
                        isTestSuccess = false
                    )
                }
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isTestingFeed = false,
                    testResultMessage = "Failed to verify r/${name.removePrefix("r/")}: ${error.localizedMessage}",
                    isTestSuccess = false
                )
            }
        }
    }

    fun toggleSource(id: String) {
        repository.toggleFeedSource(id)
    }

    fun deleteSource(id: String) {
        repository.deleteFeedSource(id)
    }

    fun toggleNsfwFilter() {
        val newStatus = !_uiState.value.nsfwFilterEnabled
        userPrefs?.setNsfwFilterEnabled(newStatus)
        _uiState.value = _uiState.value.copy(nsfwFilterEnabled = newStatus)
    }

    fun toggleCompactDefault() {
        val newStatus = !_uiState.value.compactViewDefault
        userPrefs?.setCompactViewDefault(newStatus)
        _uiState.value = _uiState.value.copy(compactViewDefault = newStatus)
    }
}
