package com.bangxstream.app.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bangxstream.app.BangxStreamApplication
import com.bangxstream.app.data.remote.RetrofitProvider
import com.bangxstream.app.ui.screens.AnimeDetailScreen
import com.bangxstream.app.ui.screens.AnimeDetailViewModel
import com.bangxstream.app.ui.screens.HomeScreen
import com.bangxstream.app.ui.screens.HomeViewModel
import com.bangxstream.app.ui.screens.LibraryScreen
import com.bangxstream.app.ui.screens.ScheduleScreen
import com.bangxstream.app.ui.screens.ScheduleViewModel
import com.bangxstream.app.ui.screens.SearchScreen
import com.bangxstream.app.ui.screens.SearchViewModel
import com.bangxstream.app.ui.screens.WatchScreen
import com.bangxstream.app.ui.screens.WatchViewModel
import com.bangxstream.app.ui.theme.CardSurface

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val SCHEDULE = "schedule"
    const val LIBRARY = "library"
    const val DETAIL = "detail/{animeId}"
    const val WATCH = "watch/{episodeId}?poster={poster}"

    fun detail(animeId: String) = "detail/${Uri.encode(animeId)}"
    fun watch(episodeId: String, poster: String = "") =
        "watch/${Uri.encode(episodeId)}?poster=${Uri.encode(poster)}"
}

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Beranda", Icons.Rounded.Home),
    BottomTab(Routes.SEARCH, "Cari", Icons.Rounded.Search),
    BottomTab(Routes.SCHEDULE, "Jadwal", Icons.Rounded.CalendarMonth),
    BottomTab(Routes.LIBRARY, "Koleksi", Icons.Rounded.Bookmark)
)

@Composable
fun BangxStreamApp(app: BangxStreamApplication) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }
    val apiBaseUrl by app.localStorage.baseUrlFlow.collectAsStateWithLifecycle(
        initialValue = RetrofitProvider.DEFAULT_BASE_URL
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = CardSurface) {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(app.animeSource))
                HomeScreen(
                    viewModel = vm,
                    apiBaseUrl = apiBaseUrl,
                    onEpisodeClick = { card ->
                        navController.navigate(Routes.watch(card.episodeId, card.poster))
                    }
                )
            }

            composable(Routes.SEARCH) {
                val vm: SearchViewModel = viewModel(factory = SearchViewModel.Factory(app.animeSource))
                SearchScreen(
                    viewModel = vm,
                    onAnimeClick = { slug -> navController.navigate(Routes.detail(slug)) }
                )
            }

            composable(Routes.SCHEDULE) {
                val vm: ScheduleViewModel = viewModel(factory = ScheduleViewModel.Factory(app.animeSource))
                ScheduleScreen(
                    viewModel = vm,
                    onAnimeClick = { slug -> navController.navigate(Routes.detail(slug)) }
                )
            }

            composable(Routes.LIBRARY) {
                LibraryScreen(
                    storage = app.localStorage,
                    onAnimeClick = { slug -> navController.navigate(Routes.detail(slug)) },
                    onHistoryClick = { item ->
                        navController.navigate(Routes.watch(item.episodeId, item.poster))
                    }
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("animeId") { type = NavType.StringType })
            ) { entry ->
                val animeId = entry.arguments?.getString("animeId").orEmpty()
                val vm: AnimeDetailViewModel = viewModel(
                    key = "detail_$animeId",
                    factory = AnimeDetailViewModel.Factory(animeId, app.animeSource, app.localStorage)
                )
                AnimeDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onEpisodeClick = { episodeId, poster ->
                        navController.navigate(Routes.watch(episodeId, poster))
                    }
                )
            }

            composable(
                route = Routes.WATCH,
                arguments = listOf(
                    navArgument("episodeId") { type = NavType.StringType },
                    navArgument("poster") {
                        type = NavType.StringType
                        defaultValue = ""
                    }
                )
            ) { entry ->
                val episodeId = entry.arguments?.getString("episodeId").orEmpty()
                val poster = entry.arguments?.getString("poster").orEmpty()
                val vm: WatchViewModel = viewModel(
                    key = "watch_$episodeId",
                    factory = WatchViewModel.Factory(episodeId, poster, app.animeSource, app.localStorage)
                )
                WatchScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onNavigateEpisode = { nextId ->
                        navController.navigate(Routes.watch(nextId, poster)) {
                            popUpTo(entry.id) { inclusive = true }
                        }
                    },
                    onOpenAnimeDetail = { slug ->
                        navController.navigate(Routes.detail(slug))
                    }
                )
            }
        }
    }
}
