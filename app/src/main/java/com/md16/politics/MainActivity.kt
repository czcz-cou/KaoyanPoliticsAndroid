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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.md16.politics.ui.screens.XiFocusDetailScreen
import com.md16.politics.ui.screens.XiFocusListScreen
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
    MD16("tab_md16", "16题", Icons.AutoMirrored.Filled.MenuBook),
    HANDBOOK("tab_handbook", "手册", Icons.Filled.Book),
    XI_FOCUS("tab_xifocus", "习思想", Icons.Filled.Flag),
    FAVORITES("tab_favorites", "收藏", Icons.Filled.Star),
    AUDIO("tab_audio", "磨耳朵", Icons.Filled.Headphones),
    SETTINGS("tab_settings", "设置", Icons.Filled.BarChart)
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
                SixTabBottomBar(
                    currentRoute = currentRoute,
                    onSelectTab = { switchTab(it) }
                )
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

                composable(TopTab.XI_FOCUS.route) {
                    XiFocusListScreen(
                        xiFocusStore = app.xiFocusStore,
                        hasMiniPlayer = showMiniPlayer,
                        onOpenTopic = { topicId ->
                            navController.navigate("xifocus_detail/$topicId")
                        }
                    )
                }

                composable(TopTab.FAVORITES.route) {
                    FavoritesScreen(
                        store = app.studyStore,
                        handbookStore = app.handbookStore,
                        xiFocusStore = app.xiFocusStore,
                        audioManager = app.audioManager,
                        hasMiniPlayer = showMiniPlayer,
                        onOpenMD16Topic = { topicId, subIndex ->
                            navController.navigate("md16_detail/$topicId/$subIndex")
                        },
                        onOpenHandbookTopic = { topicId ->
                            navController.navigate("handbook_detail/$topicId")
                        },
                        onOpenXiFocusTopic = { topicId ->
                            navController.navigate("xifocus_detail/$topicId")
                        },
                        onSwitchToMD16Tab = { switchTab(TopTab.MD16) },
                        onSwitchToHandbookTab = { switchTab(TopTab.HANDBOOK) },
                        onSwitchToXiFocusTab = { switchTab(TopTab.XI_FOCUS) },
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
                        xiFocusStore = app.xiFocusStore,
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

                composable(
                    route = "xifocus_detail/{topicId}",
                    arguments = listOf(
                        navArgument("topicId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val topicId = entry.arguments?.getString("topicId").orEmpty()
                    val topic = app.xiFocusRepository.topic(topicId) ?: app.xiFocusRepository.topics.first()
                    XiFocusDetailScreen(
                        initialTopic = topic,
                        studyStore = app.studyStore,
                        xiFocusStore = app.xiFocusStore,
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

@Composable
private fun SixTabBottomBar(
    currentRoute: String?,
    onSelectTab: (TopTab) -> Unit
) {
    val palette = LocalAppPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HorizontalDivider(thickness = 0.8.dp, color = palette.border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val interaction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(if (selected) palette.accentSoft else androidx.compose.ui.graphics.Color.Transparent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) palette.accent else palette.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) palette.accent else palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
