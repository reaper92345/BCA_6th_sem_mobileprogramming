package com.example.just_feed.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.just_feed.data.repository.FeedRepository
import com.example.just_feed.data.repository.UserPreferencesRepository
import com.example.just_feed.ui.admin.AdminScreen
import com.example.just_feed.ui.admin.AdminViewModel
import com.example.just_feed.ui.detail.PostDetailScreen
import com.example.just_feed.ui.feed.FeedScreen
import com.example.just_feed.ui.feed.FeedViewModel
import com.example.just_feed.ui.saved.SavedPostsScreen

object NavRoutes {
    const val FEED = "feed"
    const val DETAIL = "detail/{postId}"
    const val ADMIN = "admin"
    const val SAVED = "saved"

    fun detail(postId: String) = "detail/$postId"
}

@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val repository = remember {
        val userPrefs = UserPreferencesRepository.getInstance(context)
        FeedRepository(userPrefs)
    }
    val feedViewModel = remember { FeedViewModel(repository) }
    val adminViewModel = remember { AdminViewModel(repository) }

    NavHost(
        navController = navController,
        startDestination = NavRoutes.FEED
    ) {
        composable(NavRoutes.FEED) {
            FeedScreen(
                viewModel = feedViewModel,
                onPostClick = { post ->
                    navController.navigate(NavRoutes.detail(post.id))
                },
                onAdminClick = {
                    navController.navigate(NavRoutes.ADMIN)
                },
                onSavedClick = {
                    navController.navigate(NavRoutes.SAVED)
                }
            )
        }

        composable(
            route = NavRoutes.DETAIL,
            arguments = listOf(navArgument("postId") { type = NavType.StringType })
        ) { backStackEntry ->
            val postId = backStackEntry.arguments?.getString("postId") ?: ""
            val post = feedViewModel.getPostById(postId)
            PostDetailScreen(
                post = post,
                viewModel = feedViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(NavRoutes.ADMIN) {
            AdminScreen(
                viewModel = adminViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(NavRoutes.SAVED) {
            SavedPostsScreen(
                viewModel = feedViewModel,
                onPostClick = { post ->
                    navController.navigate(NavRoutes.detail(post.id))
                },
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
