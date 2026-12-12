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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.md16.politics.model.StudyBook
import com.md16.politics.ui.components.MiniPlayerBar
import com.md16.politics.ui.screens.AudioPlayerScreen
import com.md16.politics.ui.screens.BookshelfScreen
import com.md16.politics.ui.screens.FavoritesScreen
import com.md16.politics.ui.screens.HandbookDetailScreen
import com.md16.politics.ui.screens.HandbookListScreen
import com.md16.politics.ui.screens.ReciteDetailScreen
import com.md16.politics.ui.screens.StatsSettingsScreen
import com.md16.politics.ui.screens.TopicListScreen
import com.md16.politics.ui.screens.XiFocusDetailScreen
import com.md16.politics.ui.screens.XiFocusListScreen
import com.md16.politics.ui.screens.Xiao4DetailScreen
import com.md16.politics.ui.screens.Xiao4ListScreen
import com.md16.politics.ui.theme.AppMotion
import com.md16.politics.ui.theme.KaoyanPoliticsTheme
import com.md16.politics.ui.theme.LocalAppPalette
import com.md16.politics.ui.theme.resolvesDark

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
            val systemDark = isSystemInDarkTheme()
            val dark = themePref.resolvesDark(systemDark)

            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (dark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            KaoyanPoliticsTheme(preference = themePref) {
                PoliticsAppRoot(app = app)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        (application as? PoliticsApplication)?.flushAllStores()
    }
}

private enum class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    BOOKSHELF(
        route = "tab_bookshelf",
        label = "书架",
        selectedIcon = Icons.AutoMirrored.Filled.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook
    ),
    FAVORITES(
        route = "tab_favorites",
        label = "收藏夹",
        selectedIcon = Icons.Filled.Star,
        unselectedIcon = Icons.Outlined.StarOutline
    ),
    AUDIO(
        route = "tab_audio",
        label = "磨耳朵",
        selectedIcon = Icons.Filled.Headphones,
        unselectedIcon = Icons.Outlined.Headphones
    ),
    SETTINGS(
        route = "tab_settings",
        label = "进度设置",
        selectedIcon = Icons.Filled.BarChart,
        unselectedIcon = Icons.Outlined.BarChart
    )
}

private val TOP_TAB_ROUTES = TopTab.entries.map { it.route }.toSet()
private val BOOK_LIST_ROUTES = setOf("book_md16", "book_xiao4", "book_handbook", "book_xifocus")

private fun bookListRoute(book: StudyBook): String = when (book) {
    StudyBook.MD16 -> "book_md16"
    StudyBook.XIAO4 -> "book_xiao4"
    StudyBook.HANDBOOK -> "book_handbook"
    StudyBook.XI_FOCUS -> "book_xifocus"
}

@Composable
private fun PoliticsAppRoot(app: PoliticsApplication) {
    val palette = LocalAppPalette.current
    val haptics = LocalHapticFeedback.current
    val navController = rememberNavController()
    val audioState by app.audioManager.uiState.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopTab = currentRoute in TOP_TAB_ROUTES
    val isBookList = currentRoute in BOOK_LIST_ROUTES
    val showBottomBar = isTopTab || isBookList
    val showMiniPlayer = showBottomBar && currentRoute != TopTab.AUDIO.route && audioState.hasActiveSession

    fun switchTab(tab: TopTab) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (tab == TopTab.BOOKSHELF && isBookList) {
            navController.popBackStack(TopTab.BOOKSHELF.route, inclusive = false)
            return
        }
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openBookFromAnywhere(book: StudyBook) {
        navController.navigate(TopTab.BOOKSHELF.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = false
            }
            launchSingleTop = true
        }
        navController.navigate(bookListRoute(book))
    }

    // Shared Axis X transitions for hierarchical drill-in; crisp cross-through for top-level tabs.
    val tabEnter = fadeIn(tween(200, easing = AppMotion.Standard)) +
        scaleIn(initialScale = 0.985f, animationSpec = tween(220, easing = AppMotion.EmphasizedDecelerate))
    val tabExit = fadeOut(tween(140, easing = AppMotion.Standard))

    val drillEnter = slideInHorizontally(animationSpec = AppMotion.slideInTween()) { (it * 0.18f).toInt() } +
        fadeIn(tween(220, easing = AppMotion.EmphasizedDecelerate))
    val drillExit = slideOutHorizontally(animationSpec = AppMotion.slideOutTween()) { -(it * 0.08f).toInt() } +
        fadeOut(tween(180, easing = AppMotion.EmphasizedAccelerate))
    val drillPopEnter = slideInHorizontally(animationSpec = AppMotion.slideInTween()) { -(it * 0.08f).toInt() } +
        fadeIn(tween(220, easing = AppMotion.EmphasizedDecelerate))
    val drillPopExit = slideOutHorizontally(animationSpec = AppMotion.slideOutTween()) { (it * 0.18f).toInt() } +
        fadeOut(tween(180, easing = AppMotion.EmphasizedAccelerate))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        NavHost(
            navController = navController,
            startDestination = TopTab.BOOKSHELF.route,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                if (targetState.destination.route in TOP_TAB_ROUTES && initialState.destination.route in TOP_TAB_ROUTES) {
                    tabEnter
                } else {
                    drillEnter
                }
            },
            exitTransition = {
                if (targetState.destination.route in TOP_TAB_ROUTES && initialState.destination.route in TOP_TAB_ROUTES) {
                    tabExit
                } else {
                    drillExit
                }
            },
            popEnterTransition = {
                if (targetState.destination.route in TOP_TAB_ROUTES && initialState.destination.route in TOP_TAB_ROUTES) {
                    tabEnter
                } else {
                    drillPopEnter
                }
            },
            popExitTransition = {
                if (targetState.destination.route in TOP_TAB_ROUTES && initialState.destination.route in TOP_TAB_ROUTES) {
                    tabExit
                } else {
                    drillPopExit
                }
            }
        ) {
            composable(TopTab.BOOKSHELF.route) {
                BookshelfScreen(
                    store = app.studyStore,
                    xiao4Store = app.xiao4Store,
                    handbookStore = app.handbookStore,
                    xiFocusStore = app.xiFocusStore,
                    hasMiniPlayer = showMiniPlayer,
                    onOpenBook = { book ->
                        navController.navigate(bookListRoute(book))
                    },
                    onResumeMD16 = { topicId, subIndex ->
                        navController.navigate("md16_detail/$topicId/$subIndex")
                    },
                    onResumeXiao4 = { questionId, subIndex ->
                        navController.navigate("xiao4_detail/$questionId/$subIndex")
                    }
                )
            }

            composable("book_md16") {
                TopicListScreen(
                    store = app.studyStore,
                    hasMiniPlayer = showMiniPlayer,
                    onBack = { navController.popBackStack() },
                    onOpenTopic = { topicId, subIndex ->
                        navController.navigate("md16_detail/$topicId/$subIndex")
                    }
                )
            }

            composable("book_xiao4") {
                Xiao4ListScreen(
                    xiao4Store = app.xiao4Store,
                    hasMiniPlayer = showMiniPlayer,
                    onBack = { navController.popBackStack() },
                    onOpenQuestion = { questionId, subIndex ->
                        navController.navigate("xiao4_detail/$questionId/$subIndex")
                    }
                )
            }

            composable("book_handbook") {
                HandbookListScreen(
                    handbookStore = app.handbookStore,
                    hasMiniPlayer = showMiniPlayer,
                    onBack = { navController.popBackStack() },
                    onOpenTopic = { topicId ->
                        navController.navigate("handbook_detail/$topicId")
                    }
                )
            }

            composable("book_xifocus") {
                XiFocusListScreen(
                    xiFocusStore = app.xiFocusStore,
                    hasMiniPlayer = showMiniPlayer,
                    onBack = { navController.popBackStack() },
                    onOpenTopic = { topicId ->
                        navController.navigate("xifocus_detail/$topicId")
                    }
                )
            }

            composable(TopTab.FAVORITES.route) {
                FavoritesScreen(
                    store = app.studyStore,
                    xiao4Store = app.xiao4Store,
                    handbookStore = app.handbookStore,
                    xiFocusStore = app.xiFocusStore,
                    audioManager = app.audioManager,
                    hasMiniPlayer = showMiniPlayer,
                    onOpenMD16Topic = { topicId, subIndex ->
                        navController.navigate("md16_detail/$topicId/$subIndex")
                    },
                    onOpenXiao4Question = { questionId, subIndex ->
                        navController.navigate("xiao4_detail/$questionId/$subIndex")
                    },
                    onOpenHandbookTopic = { topicId ->
                        navController.navigate("handbook_detail/$topicId")
                    },
                    onOpenXiFocusTopic = { topicId ->
                        navController.navigate("xifocus_detail/$topicId")
                    },
                    onOpenBook = { book -> openBookFromAnywhere(book) },
                    onSwitchToAudioTab = { switchTab(TopTab.AUDIO) }
                )
            }

            composable(TopTab.AUDIO.route) {
                AudioPlayerScreen(
                    store = app.studyStore,
                    xiao4Store = app.xiao4Store,
                    handbookStore = app.handbookStore,
                    xiFocusStore = app.xiFocusStore,
                    audioManager = app.audioManager
                )
            }

            composable(TopTab.SETTINGS.route) {
                StatsSettingsScreen(
                    store = app.studyStore,
                    xiao4Store = app.xiao4Store,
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
                val topic = app.questionRepository.topic(topicId) ?: app.questionRepository.topics.firstOrNull()
                if (topic != null) {
                    ReciteDetailScreen(
                        initialTopic = topic,
                        initialSubIndex = subIndex,
                        store = app.studyStore,
                        audioManager = app.audioManager,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable(
                route = "xiao4_detail/{questionId}/{subIndex}",
                arguments = listOf(
                    navArgument("questionId") { type = NavType.StringType },
                    navArgument("subIndex") { type = NavType.IntType }
                )
            ) { entry ->
                val questionId = entry.arguments?.getString("questionId").orEmpty()
                val subIndex = entry.arguments?.getInt("subIndex") ?: 1
                val question = app.xiao4Repository.question(questionId) ?: app.xiao4Repository.questions.firstOrNull()
                if (question != null) {
                    Xiao4DetailScreen(
                        initialQuestion = question,
                        initialSubIndex = subIndex,
                        studyStore = app.studyStore,
                        xiao4Store = app.xiao4Store,
                        audioManager = app.audioManager,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable(
                route = "handbook_detail/{topicId}",
                arguments = listOf(
                    navArgument("topicId") { type = NavType.StringType }
                )
            ) { entry ->
                val topicId = entry.arguments?.getString("topicId").orEmpty()
                val topic = app.handbookRepository.topic(topicId) ?: app.handbookRepository.topics.firstOrNull()
                if (topic != null) {
                    HandbookDetailScreen(
                        initialTopic = topic,
                        studyStore = app.studyStore,
                        handbookStore = app.handbookStore,
                        audioManager = app.audioManager,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable(
                route = "xifocus_detail/{topicId}",
                arguments = listOf(
                    navArgument("topicId") { type = NavType.StringType }
                )
            ) { entry ->
                val topicId = entry.arguments?.getString("topicId").orEmpty()
                val topic = app.xiFocusRepository.topic(topicId) ?: app.xiFocusRepository.topics.firstOrNull()
                if (topic != null) {
                    XiFocusDetailScreen(
                        initialTopic = topic,
                        studyStore = app.studyStore,
                        xiFocusStore = app.xiFocusStore,
                        audioManager = app.audioManager,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }

        // GPU-composited bottom chrome (MiniPlayer + M3 NavigationBar) — slides smoothly with zero screen relayout jank
        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically(
                animationSpec = tween(240, easing = AppMotion.EmphasizedDecelerate)
            ) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = tween(200, easing = AppMotion.EmphasizedAccelerate)
            ) { it } + fadeOut(tween(140)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = slideInVertically(animationSpec = AppMotion.expressiveSpring()) { it } + fadeIn(tween(180)),
                    exit = slideOutVertically(animationSpec = tween(180)) { it } + fadeOut(tween(140))
                ) {
                    MiniPlayerBar(
                        audioState = audioState,
                        onOpenPlayer = { switchTab(TopTab.AUDIO) },
                        onTogglePlayPause = { app.audioManager.togglePlayPause() },
                        onNext = { app.audioManager.playNextTrack() },
                        onStop = { app.audioManager.stop() }
                    )
                }

                HorizontalDivider(
                    color = palette.border.copy(alpha = if (palette.isDark) 0.5f else 0.55f),
                    thickness = 0.5.dp
                )

                NavigationBar(
                    containerColor = palette.surface,
                    tonalElevation = 0.dp,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    TopTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route || (tab == TopTab.BOOKSHELF && isBookList)
                        val iconScale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else 1.0f,
                            animationSpec = AppMotion.expressiveSpring(),
                            label = "navIconScale_${tab.name}"
                        )
                        NavigationBarItem(
                            selected = selected,
                            onClick = { switchTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = palette.onAccentContainer,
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
    }
}
