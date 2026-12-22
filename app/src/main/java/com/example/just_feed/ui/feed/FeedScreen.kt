package com.example.just_feed.ui.feed

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.just_feed.data.model.RedditPost
import com.example.just_feed.ui.components.PostCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    onPostClick: (RedditPost) -> Unit,
    onAdminClick: () -> Unit,
    onSavedClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchActive) {
                        val searchQuery = (uiState as? FeedUiState.Success)?.searchQuery ?: ""
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            placeholder = { Text("Search feed...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = {
                                    viewModel.onSearchQueryChange("")
                                    isSearchActive = false
                                }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close search")
                                }
                            }
                        )
                    } else {
                        Column {
                            Text("Just Feed", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            val subText = when (val state = uiState) {
                                is FeedUiState.Success -> "r/${state.selectedSubreddit}"
                                is FeedUiState.Error -> "r/${state.selectedSubreddit}"
                                else -> "Loading..."
                            }
                            Text(subText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                actions = {
                    if (!isSearchActive) {
                        // Search Button
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search")
                        }

                        // Saved Posts Button
                        IconButton(onClick = onSavedClick) {
                            Icon(imageVector = Icons.Default.Bookmark, contentDescription = "Saved Posts")
                        }

                        // Layout Toggle
                        val isCompact = (uiState as? FeedUiState.Success)?.layoutMode == LayoutMode.COMPACT
                        IconButton(onClick = { viewModel.toggleLayoutMode() }) {
                            Icon(
                                imageVector = if (isCompact) Icons.Default.GridView else Icons.Default.List,
                                contentDescription = "Toggle Layout Mode"
                            )
                        }

                        // Sort Menu
                        Box {
                            IconButton(onClick = { sortMenuExpanded = true }) {
                                Icon(imageVector = Icons.Default.Sort, contentDescription = "Sort Options")
                            }
                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                listOf("hot", "new", "top", "rising").forEach { sort ->
                                    DropdownMenuItem(
                                        text = { Text(sort.replaceFirstChar { it.uppercase() }) },
                                        onClick = {
                                            viewModel.selectSort(sort)
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Refresh Button
                        IconButton(onClick = { viewModel.refreshFeed() }) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh")
                        }

                        // Admin Button
                        IconButton(onClick = onAdminClick) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "Admin View",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Subreddit Horizontal Filter Chips
            val sources = when (val state = uiState) {
                is FeedUiState.Success -> state.availableSources
                is FeedUiState.Error -> state.availableSources
                else -> emptyList()
            }
            val selectedSub = when (val state = uiState) {
                is FeedUiState.Success -> state.selectedSubreddit
                is FeedUiState.Error -> state.selectedSubreddit
                else -> "popular"
            }

            if (sources.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sources.forEach { source ->
                        FilterChip(
                            selected = source.name.equals(selectedSub, ignoreCase = true),
                            onClick = { viewModel.selectSubreddit(source.name) },
                            label = { Text(source.displayName) }
                        )
                    }
                }
            }

            // Main Feed Content
            when (val state = uiState) {
                is FeedUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Fetching Reddit Feed...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                is FeedUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = "Unable to Load Feed",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = state.message, style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.refreshFeed() }) {
                                Text("Retry")
                            }
                        }
                    }
                }
                is FeedUiState.Success -> {
                    val filteredPosts = if (state.searchQuery.isNotBlank()) {
                        state.posts.filter { it.title.contains(state.searchQuery, ignoreCase = true) }
                    } else {
                        state.posts
                    }

                    if (filteredPosts.isEmpty() && !state.isRefreshing) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (state.searchQuery.isNotBlank()) "No posts matching '${state.searchQuery}'"
                                else "No posts found in r/${state.selectedSubreddit}"
                            )
                        }
                    } else {
                        val listState = rememberLazyListState()

                        // Detect infinite scroll bottom
                        val shouldLoadMore = remember {
                            derivedStateOf {
                                val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                lastVisibleIndex >= filteredPosts.size - 3
                            }
                        }

                        LaunchedEffect(shouldLoadMore.value) {
                            if (shouldLoadMore.value && !state.isLoadingMore && state.hasMore && state.searchQuery.isBlank()) {
                                viewModel.loadMorePosts()
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = filteredPosts,
                                key = { it.id }
                            ) { post ->
                                val isSaved = state.savedPostIds.contains(post.id)
                                PostCard(
                                    post = post,
                                    layoutMode = state.layoutMode,
                                    isSaved = isSaved,
                                    onSaveClick = { viewModel.toggleSavePost(post) },
                                    onPostClick = onPostClick
                                )
                            }

                            if (state.isLoadingMore && state.searchQuery.isBlank()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.width(24.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
