package com.md16.politics

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.md16.politics.ui.components.MiniPlayerBar
import com.md16.politics.ui.screens.AudioPlayerScreen
import com.md16.politics.ui.screens.FavoritesScreen
import com.md16.politics.ui.screens.HandbookDetailScreen
import com.md16.politics.ui.screens.HandbookListScreen
import com.md16.politics.ui.screens.ReciteDetailScreen
import com.md16.politics.ui.screens.StatsSettingsScreen
import com.md16.politics.ui.screens.TopicListScreen
import com.md16.politics.ui.theme.KaoyanPoliticsTheme
import com.md16.politics.ui.theme.LocalAppPalette

class MainActivity : ComponentActivity() {

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Best-effort for Android 13+ lockscreen media notification */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val app = application as PoliticsApplication
        setContent {
            val studyState by app.studyStore.state.collectAsState()
            val themePref = studyState.settings.themePreference

            LaunchedEffect(themePref) {
                val dark = themePref == com.md16.politics.model.AppThemePreference.DARK
                enableEdgeToEdge(
                    statusBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
            }

            KaoyanPoliticsTheme(preference = themePref) {
                PoliticsAppRoot(app = app)
            }
        }
    }
}

private enum class TopTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    MD16("tab_md16", "魔笛16题", Icons.AutoMirrored.Filled.MenuBook),
    HANDBOOK("tab_handbook", "背诵手册", Icons.Filled.Book),
    FAVORITES("tab_favorites", "收藏夹", Icons.Filled.Star),
    AUDIO("tab_audio", "磨耳朵", Icons.Filled.Headphones),
    SETTINGS("tab_settings", "进度设置", Icons.Filled.BarChart)
}

@Composable
private fun PoliticsAppRoot(app: PoliticsApplication) {
    val palette = LocalAppPalette.current
    val navController = rememberNavController()
    val audioState by app.audioManager.uiState.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopTab = TopTab.entries.any { it.route == currentRoute }
    val showMiniPlayer = isTopTab && currentRoute != TopTab.AUDIO.route && audioState.hasActiveSession

    fun switchTab(tab: TopTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (isTopTab) {
                NavigationBar(
                    containerColor = palette.surface,
                    tonalElevation = 0.dp
                ) {
                    TopTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { switchTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.accent,
                                selectedTextColor = palette.accent,
                                unselectedIconColor = palette.secondaryText,
                                unselectedTextColor = palette.secondaryText,
                                indicatorColor = palette.accentSoft
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = TopTab.MD16.route
            ) {
                composable(TopTab.MD16.route) {
                    TopicListScreen(
                        store = app.studyStore,
                        hasMiniPlayer = showMiniPlayer,
                        onOpenTopic = { topicId, subIndex ->
                            navController.navigate("md16_detail/$topicId/$subIndex")
                        }
                    )
                }

                composable(TopTab.HANDBOOK.route) {
                    HandbookListScreen(
                        handbookStore = app.handbookStore,
                        hasMiniPlayer = showMiniPlayer,
                        onOpenTopic = { topicId ->
                            navController.navigate("handbook_detail/$topicId")
                        }
                    )
                }

                composable(TopTab.FAVORITES.route) {
                    FavoritesScreen(
                        store = app.studyStore,
                        handbookStore = app.handbookStore,
                        audioManager = app.audioManager,
                        hasMiniPlayer = showMiniPlayer,
                        onOpenMD16Topic = { topicId, subIndex ->
                            navController.navigate("md16_detail/$topicId/$subIndex")
                        },
                        onOpenHandbookTopic = { topicId ->
                            navController.navigate("handbook_detail/$topicId")
                        },
                        onSwitchToMD16Tab = { switchTab(TopTab.MD16) },
                        onSwitchToHandbookTab = { switchTab(TopTab.HANDBOOK) },
                        onSwitchToAudioTab = { switchTab(TopTab.AUDIO) }
                    )
                }

                composable(TopTab.AUDIO.route) {
                    AudioPlayerScreen(
                        store = app.studyStore,
                        audioManager = app.audioManager
                    )
                }

                composable(TopTab.SETTINGS.route) {
                    StatsSettingsScreen(
                        store = app.studyStore,
                        handbookStore = app.handbookStore,
                        audioManager = app.audioManager,
                        hasMiniPlayer = showMiniPlayer
                    )
                }

                composable(
                    route = "md16_detail/{topicId}/{subIndex}",
                    arguments = listOf(
                        navArgument("topicId") { type = NavType.IntType },
                        navArgument("subIndex") { type = NavType.IntType }
                    )
                ) { entry ->
                    val topicId = entry.arguments?.getInt("topicId") ?: 1
                    val subIndex = entry.arguments?.getInt("subIndex") ?: 1
                    val topic = app.questionRepository.topic(topicId) ?: app.questionRepository.topics.first()
                    ReciteDetailScreen(
                        topic = topic,
                        initialSubIndex = subIndex,
                        store = app.studyStore,
                        audioManager = app.audioManager,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = "handbook_detail/{topicId}",
                    arguments = listOf(
                        navArgument("topicId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val topicId = entry.arguments?.getString("topicId").orEmpty()
                    val topic = app.handbookRepository.topic(topicId) ?: app.handbookRepository.topics.first()
                    HandbookDetailScreen(
                        initialTopic = topic,
                        studyStore = app.studyStore,
                        handbookStore = app.handbookStore,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            AnimatedVisibility(
                visible = showMiniPlayer,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                MiniPlayerBar(
                    audioState = audioState,
                    onOpenPlayer = { switchTab(TopTab.AUDIO) },
                    onTogglePlayPause = { app.audioManager.togglePlayPause() },
                    onNext = { app.audioManager.playNextTrack() },
                    onStop = { app.audioManager.stop() }
                )
            }
        }
    }
}
