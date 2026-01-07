package com.example.moviepostermanagementapp.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.moviepostermanagementapp.data.model.ContentType
import com.example.moviepostermanagementapp.data.preferences.SettingsDataStore
import com.example.moviepostermanagementapp.ui.screens.AddContentScreenNew
import com.example.moviepostermanagementapp.ui.screens.ContentDetailScreenRedesigned
import com.example.moviepostermanagementapp.ui.screens.ContentTypeSelectionScreen
import com.example.moviepostermanagementapp.ui.screens.MainScreen
import com.example.moviepostermanagementapp.ui.screens.SearchScreen
import com.example.moviepostermanagementapp.ui.screens.SettingsScreen


// PERFORMANCE: Toggle shared transitions off by default to avoid extra composition/measurement cost
private const val ENABLE_SHARED_TRANSITIONS = false

// PERFORMANCE: Lean animation duration to cut jank on lower-end devices
private const val ANIMATION_DURATION = 180

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun CineVaultNavigation(
    navController: NavHostController,
    settingsDataStore: SettingsDataStore
) {
    if (ENABLE_SHARED_TRANSITIONS) {
        SharedTransitionLayout {
            CineVaultNavHost(
                navController = navController,
                settingsDataStore = settingsDataStore,
                sharedTransitionScope = this,
                animatedVisibilityScope = null // Provided per-composable below
            )
        }
    } else {
        CineVaultNavHost(
            navController = navController,
            settingsDataStore = settingsDataStore,
            sharedTransitionScope = null,
            animatedVisibilityScope = null
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun CineVaultNavHost(
    navController: NavHostController,
    settingsDataStore: SettingsDataStore,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedContentTransitionScope<NavBackStackEntry>?
) {
    NavHost(
        navController = navController,
        startDestination = "main",
        // Default enter transition: slide in from right with fade
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(ANIMATION_DURATION))
        },
        // Default exit transition: slide out to left with fade
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(ANIMATION_DURATION))
        },
        // Pop enter transition (going back): slide in from left with fade
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(ANIMATION_DURATION))
        },
        // Pop exit transition (going back): slide out to right with fade
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(ANIMATION_DURATION))
        }
    ) {

        composable(
            route = "main",
            enterTransition = {
                fadeIn(animationSpec = tween(ANIMATION_DURATION))
            },
            exitTransition = {
                fadeOut(animationSpec = tween(ANIMATION_DURATION))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(ANIMATION_DURATION))
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(ANIMATION_DURATION))
            }
        ) {
            MainScreen(
                onNavigateToAddContent = {
                    navController.navigate("add_content/${ContentType.MOVIE.name}")
                },
                onNavigateToContentDetail = { contentId ->
                    navController.navigate("content_detail/$contentId")
                },
                onNavigateToSearch = {
                    navController.navigate("search") {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },

                onNavigateToSettings = {
                    navController.navigate("settings") {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                settingsDataStore = settingsDataStore,
                sharedTransitionScope = if (ENABLE_SHARED_TRANSITIONS) sharedTransitionScope else null,
                animatedVisibilityScope = if (ENABLE_SHARED_TRANSITIONS) this@composable else null
            )
        }

        composable(
            route = "settings",
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(600, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(600))
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(600, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(600))
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(600, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(600))
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(600, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(600))
            }
        ) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(route = "search") {
            SearchScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToContentDetail = { contentId ->
                    navController.navigate("content_detail/$contentId")
                },
                sharedTransitionScope = if (ENABLE_SHARED_TRANSITIONS) sharedTransitionScope else null,
                animatedVisibilityScope = if (ENABLE_SHARED_TRANSITIONS) this@composable else null
            )
        }
        


        composable(route = "select_content_type") {
            ContentTypeSelectionScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onContentTypeSelected = { contentType ->
                    navController.navigate("add_content/${contentType.name}")
                }
            )
        }

        composable(route = "add_content/{contentType}") { backStackEntry ->
            val contentTypeString = backStackEntry.arguments?.getString("contentType") ?: ContentType.MOVIE.name
            val contentType = try {
                ContentType.valueOf(contentTypeString)
            } catch (e: IllegalArgumentException) {
                ContentType.MOVIE
            }

            AddContentScreenNew(
                initialContentType = contentType,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Edit content route - loads existing content for editing
        composable(route = "edit_content/{contentId}") { backStackEntry ->
            val contentId = backStackEntry.arguments?.getString("contentId") ?: ""
            AddContentScreenNew(
                editContentId = contentId,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // Content detail screen with smooth poster-expansion transition
        // PERFORMANCE: Using subtle scale (0.95 instead of 0.92) to reduce GPU load
        composable(
            route = "content_detail/{contentId}",
            enterTransition = {
                // Scale up with fade for a smooth "poster expanding" effect
                fadeIn(animationSpec = tween(ANIMATION_DURATION)) +
                scaleIn(
                    initialScale = 0.95f,
                    animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
                )
            },
            exitTransition = {
                // When navigating further (to edit), slide out
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(ANIMATION_DURATION))
            },
            popEnterTransition = {
                // Returning from edit screen
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Right,
                    animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(ANIMATION_DURATION))
            },
            popExitTransition = {
                // Going back to main - scale down with fade
                fadeOut(animationSpec = tween(ANIMATION_DURATION)) +
                scaleOut(
                    targetScale = 0.95f,
                    animationSpec = tween(ANIMATION_DURATION, easing = FastOutSlowInEasing)
                )
            }
        ) { backStackEntry ->
            val contentId = backStackEntry.arguments?.getString("contentId") ?: ""
            ContentDetailScreenRedesigned(
                contentId = contentId,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToEdit = { id ->
                    navController.navigate("edit_content/$id")
                },
                sharedTransitionScope = if (ENABLE_SHARED_TRANSITIONS) sharedTransitionScope else null,
                animatedVisibilityScope = if (ENABLE_SHARED_TRANSITIONS) this@composable else null
            )
        }
    }
}
