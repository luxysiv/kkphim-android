package com.kkphim.app.ui

import android.net.Uri
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kkphim.app.ui.browse.BrowseScreen
import com.kkphim.app.ui.detail.DetailScreen
import com.kkphim.app.ui.home.HomeScreen
import com.kkphim.app.ui.library.LibraryScreen
import com.kkphim.app.ui.player.PlayerScreen
import com.kkphim.app.ui.search.SearchScreen
import com.kkphim.app.ui.theme.Primary
import com.kkphim.app.ui.theme.SurfaceDark
import com.kkphim.app.ui.theme.TextSecondary

object Routes {
    const val HOME = "home"
    const val BROWSE_BASE = "browse"
    const val BROWSE = "browse?type={type}&category={category}&country={country}&year={year}"
    const val SEARCH = "search"
    const val LIBRARY = "library"
    const val DETAIL = "detail/{slug}"
    const val PLAYER = "player/{slug}/{serverIndex}/{episodeIndex}"

    fun browse(
        type: String = "",
        category: String = "",
        country: String = "",
        year: Int = 0,
    ): String {
        val params = buildList {
            if (type.isNotBlank()) add("type=${Uri.encode(type)}")
            if (category.isNotBlank()) add("category=${Uri.encode(category)}")
            if (country.isNotBlank()) add("country=${Uri.encode(country)}")
            if (year > 0) add("year=$year")
        }
        return if (params.isEmpty()) {
            BROWSE_BASE
        } else {
            "browse?${params.joinToString("&")}"
        }
    }

    fun detail(slug: String): String = "detail/${Uri.encode(slug)}"

    fun player(slug: String, serverIndex: Int, episodeIndex: Int): String =
        "player/${Uri.encode(slug)}/$serverIndex/$episodeIndex"
}

@Composable
fun AppRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val baseRoute = currentRoute?.substringBefore("?")

    val showBottomBar = baseRoute != null && baseRoute in setOf(
        Routes.HOME,
        Routes.BROWSE_BASE,
        Routes.SEARCH,
        Routes.LIBRARY,
    )

    // Bấm logo KKPhim ở bất kỳ trang nào: quay về trang chủ, giữ nguyên trạng thái trang chủ.
    val goHome: () -> Unit = {
        navController.navigate(Routes.HOME) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = false
            }
            launchSingleTop = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                AppBottomBar(
                    navController = navController,
                    currentBaseRoute = baseRoute,
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onMovieClick = { movie ->
                        if (movie.slug.isNotBlank()) {
                            navController.navigate(Routes.detail(movie.slug))
                        }
                    },
                    onSeeAll = { type ->
                        if (type.isNullOrBlank()) {
                            navController.navigate(Routes.BROWSE_BASE)
                        } else {
                            navController.navigate(Routes.browse(type = type))
                        }
                    },
                )
            }

            composable(
                route = Routes.BROWSE,
                arguments = listOf(
                    navArgument("type") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("category") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("country") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                    navArgument("year") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                ),
            ) {
                BrowseScreen(
                    onHome = goHome,
                    onMovieClick = { movie ->
                        if (movie.slug.isNotBlank()) {
                            navController.navigate(Routes.detail(movie.slug))
                        }
                    },
                )
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    onHome = goHome,
                    onMovieClick = { movie ->
                        if (movie.slug.isNotBlank()) {
                            navController.navigate(Routes.detail(movie.slug))
                        }
                    },
                )
            }

            composable(Routes.LIBRARY) {
                LibraryScreen(
                    onHome = goHome,
                    onMovieClick = { movie ->
                        if (movie.slug.isNotBlank()) {
                            navController.navigate(Routes.detail(movie.slug))
                        }
                    },
                    onResume = { entry ->
                        if (entry.movie.slug.isNotBlank()) {
                            navController.navigate(
                                Routes.player(
                                    slug = entry.movie.slug,
                                    serverIndex = entry.serverIndex,
                                    episodeIndex = entry.episodeIndex,
                                ),
                            )
                        }
                    },
                )
            }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(
                    navArgument("slug") { type = NavType.StringType },
                ),
            ) { entry ->
                val slug = entry.arguments?.getString("slug").orEmpty()
                DetailScreen(
                    onHome = goHome,
                    onPlay = { _, serverIndex, episodeIndex ->
                        if (slug.isNotBlank()) {
                            navController.navigate(
                                Routes.player(
                                    slug = slug,
                                    serverIndex = serverIndex,
                                    episodeIndex = episodeIndex,
                                ),
                            )
                        }
                    },
                )
            }

            composable(
                route = Routes.PLAYER,
                arguments = listOf(
                    navArgument("slug") { type = NavType.StringType },
                    navArgument("serverIndex") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                    navArgument("episodeIndex") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                ),
            ) {
                PlayerScreen(onHome = goHome)
            }
        }
    }
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val bottomTabs = listOf(
    BottomTab(Routes.HOME, "Trang chủ", Icons.Rounded.Home),
    BottomTab(Routes.BROWSE_BASE, "Khám phá", Icons.Rounded.Explore),
    BottomTab(Routes.SEARCH, "Tìm kiếm", Icons.Rounded.Search),
    BottomTab(Routes.LIBRARY, "Thư viện", Icons.Rounded.Bookmark),
)

@Composable
private fun AppBottomBar(
    navController: NavHostController,
    currentBaseRoute: String?,
) {
    NavigationBar(
        containerColor = SurfaceDark,
        tonalElevation = 0.dp,
    ) {
        bottomTabs.forEach { tab ->
            val selected = currentBaseRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Primary,
                    indicatorColor = Primary,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                ),
            )
        }
    }
}
