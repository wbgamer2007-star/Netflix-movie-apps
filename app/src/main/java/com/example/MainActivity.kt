package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.ui.screen.DetailScreen
import com.example.ui.screen.HomeScreen
import com.example.ui.screen.PlayerScreen
import com.example.ui.screen.SearchScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.glassyBackground
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SearchViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import dev.chrisbanes.haze.HazeStyle

const val ROUTE_HOME = "home"
const val ROUTE_SEARCH = "search"
const val ROUTE_DETAIL = "detail/{movieId}"
const val ROUTE_PLAYER = "player/{movieId}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Enable edge to edge for seamless full-bleed fluid gradients and safe status bar handling
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val mainViewModel: MainViewModel = viewModel()
                val searchViewModel: SearchViewModel = viewModel()
                val hazeState = remember { HazeState() }

                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                // Hide the navigation pill when in Detail or Player screens
                val showBottomBar = currentRoute == ROUTE_HOME || currentRoute == ROUTE_SEARCH

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent, // Let liquid animations draw underneath Scaffold
                    bottomBar = {
                        AnimatedVisibility(
                            visible = showBottomBar,
                            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                        ) {
                            FrostedNavigationCapsule(
                                currentRoute = currentRoute ?: ROUTE_HOME,
                                hazeState = hazeState,
                                onNavigate = { targetRoute ->
                                    navController.navigate(targetRoute) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    val isPlayerOrDetail = currentRoute?.startsWith("player") == true || currentRoute?.startsWith("detail") == true
                    Box(
                        modifier = if (isPlayerOrDetail) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxSize()
                                .haze(hazeState)
                        }
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    viewModel = mainViewModel,
                                    onMovieClick = { movie ->
                                        navController.navigate("detail/${movie.id}")
                                    },
                                    onPlayHeroClick = { movie ->
                                        navController.navigate("player/${movie.id}")
                                    }
                                )
                            }

                            composable(ROUTE_SEARCH) {
                                SearchScreen(
                                    viewModel = searchViewModel,
                                    onMovieClick = { movie ->
                                        navController.navigate("detail/${movie.id}")
                                    }
                                )
                            }

                            composable(
                                route = ROUTE_DETAIL,
                                arguments = listOf(navArgument("movieId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val movieId = backStackEntry.arguments?.getString("movieId")
                                val moviesList by mainViewModel.allMovies.collectAsState()
                                val movie = moviesList.find { it.id == movieId }

                                if (movie != null) {
                                    DetailScreen(
                                        movie = movie,
                                        onBackClick = { navController.popBackStack() },
                                        onPlayClick = {
                                            navController.navigate("player/${movie.id}")
                                        }
                                    )
                                } else {
                                    // Graceful loading/empty display
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }

                            composable(
                                route = ROUTE_PLAYER,
                                arguments = listOf(navArgument("movieId") { type = NavType.StringType })
                            ) { backStackEntry ->
                                val movieId = backStackEntry.arguments?.getString("movieId")
                                val moviesList by mainViewModel.allMovies.collectAsState()
                                val movie = moviesList.find { it.id == movieId }

                                if (movie != null) {
                                    PlayerScreen(
                                        movie = movie,
                                        onBackClick = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FrostedNavigationCapsule(
    currentRoute: String,
    hazeState: HazeState,
    onNavigate: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = 24.dp), // Floating offset above gesture bar
        contentAlignment = Alignment.Center
    ) {
        val shape = RoundedCornerShape(32.dp)
        Row(
            modifier = Modifier
                .width(240.dp)
                .height(64.dp)
                .hazeChild(
                    state = hazeState,
                    shape = shape,
                    style = HazeStyle(
                        tint = Color.White.copy(alpha = 0.20f),
                        blurRadius = 32.dp,
                        noiseFactor = 0.15f
                    )
                )
                .glassyBackground(shape, borderWidth = 1.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val homeActive = currentRoute == ROUTE_HOME
            val searchActive = currentRoute == ROUTE_SEARCH

            NavigationCapsuleItem(
                isSelected = homeActive,
                icon = if (homeActive) Icons.Filled.Home else Icons.Outlined.Home,
                label = "Home",
                onClick = { onNavigate(ROUTE_HOME) },
                testTag = "nav_home_button"
            )

            NavigationCapsuleItem(
                isSelected = searchActive,
                icon = if (searchActive) Icons.Filled.Search else Icons.Outlined.Search,
                label = "Explore",
                onClick = { onNavigate(ROUTE_SEARCH) },
                testTag = "nav_search_button"
            )
        }
    }
}

@Composable
fun NavigationCapsuleItem(
    isSelected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    
    Column(
        modifier = Modifier
            .width(80.dp)
            .fillMaxHeight()
            .clickable(
                interactionSource = interactionSource,
                indication = null, // No distracting full rectangle ripple
                onClick = onClick
            )
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.5f),
            fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium
        )
    }
}
