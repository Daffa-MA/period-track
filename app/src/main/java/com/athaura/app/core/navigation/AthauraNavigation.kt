package com.athaura.app.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.athaura.app.core.animation.Motion
import com.athaura.app.core.ui.AppSnackbar
import com.athaura.app.feature.calendar.CalendarScreen
import com.athaura.app.feature.education.ArticleScreen
import com.athaura.app.feature.education.EducationScreen
import com.athaura.app.feature.home.HomeScreen
import com.athaura.app.feature.insights.InsightsScreen
import com.athaura.app.feature.profile.ProfileScreen
import com.athaura.app.feature.tracking.DailyTrackingScreen

@Composable
fun AthauraNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(AppSnackbar.hostState) },
        bottomBar = {
            AthauraBottomNavigation(
                currentRoute = currentRoute ?: Screen.Home.route,
                onNavigate = { route ->
                    if (route == Screen.DailyTracking.baseRoute) {
                        navController.openLog()
                    } else {
                        navController.navigateToTab(route)
                    }
                }
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier
                .padding(innerPadding)
                .imePadding(),
            enterTransition = {
                if (targetState.destination.route?.startsWith(Screen.DailyTracking.baseRoute) == true) {
                    // Detail screens rise from the bottom, like a sheet.
                    slideInVertically(
                        initialOffsetY = { it / 14 },
                        animationSpec = tween(Motion.DetailMs, easing = Motion.Easing)
                    ) + fadeIn(animationSpec = tween(Motion.DetailMs, easing = Motion.Easing))
                } else {
                    fadeIn(animationSpec = tween(Motion.TabMs, easing = Motion.Easing))
                }
            },
            exitTransition = {
                fadeOut(animationSpec = tween(Motion.TabMs, easing = Motion.Easing))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(Motion.TabMs, easing = Motion.Easing))
            },
            popExitTransition = {
                slideOutVertically(
                    targetOffsetY = { it / 14 },
                    animationSpec = tween(Motion.DetailMs, easing = Motion.Easing)
                ) + fadeOut(animationSpec = tween(Motion.DetailMs, easing = Motion.Easing))
            }
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    onQuickLogClick = { navController.navigate(Screen.DailyTracking.baseRoute) },
                    onCalendarClick = { navController.navigateToTab(Screen.Calendar.route) },
                    onProfileClick = { navController.navigateToTab(Screen.Profile.route) }
                )
            }

            composable(Screen.Calendar.route) {
                CalendarScreen(
                    onDateSelected = { date ->
                        navController.navigate("${Screen.DailyTracking.baseRoute}?date=$date")
                    }
                )
            }

            composable(
                route = Screen.DailyTracking.route,
                arguments = listOf(
                    navArgument("date") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                DailyTrackingScreen(
                    dateIso = entry.arguments?.getString("date"),
                    onSave = { navController.popOnceFrom(Screen.DailyTracking.baseRoute) },
                    onCancel = { navController.popOnceFrom(Screen.DailyTracking.baseRoute) }
                )
            }

            composable(Screen.Insights.route) {
                InsightsScreen(
                    onOpenLog = { navController.navigate(Screen.DailyTracking.baseRoute) },
                    onOpenEducation = { navController.navigate(Screen.Education.route) }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    onOpenEducation = { navController.navigate(Screen.Education.route) }
                )
            }

            composable(Screen.Education.route) {
                EducationScreen(
                    onBack = { navController.popBackStack() },
                    onOpenArticle = { id -> navController.navigate(Screen.Article.route(id)) }
                )
            }

            composable(
                route = Screen.Article.route,
                arguments = listOf(navArgument("articleId") { type = NavType.StringType })
            ) { entry ->
                val articleId = entry.arguments?.getString("articleId").orEmpty()
                val article = com.athaura.app.data.education.Articles.byId(articleId)
                if (article == null) {
                    // A stale link should never leave a blank screen behind.
                    navController.popBackStack()
                } else {
                    ArticleScreen(article = article, onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

/** Pop only while this screen is still on top, so a double tap cannot pop twice. */
private fun NavHostController.popOnceFrom(baseRoute: String) {
    val current = currentBackStackEntry?.destination?.route?.substringBefore("?")
    if (current == baseRoute) popBackStack()
}

/** The Log button is a detail screen, not a tab: opening it twice must not stack copies. */
private fun NavHostController.openLog() {
    val current = currentDestination?.route?.substringBefore("?")
    if (current == Screen.DailyTracking.baseRoute) return
    navigate(Screen.DailyTracking.baseRoute) { launchSingleTop = true }
}

private fun NavHostController.navigateToTab(route: String) {
    // A detail screen (Daily Log) is not part of any tab. Saving its state into the tab
    // that happens to be underneath would make that tab restore the log screen later.
    val onDetail = currentDestination?.route?.substringBefore("?") == Screen.DailyTracking.baseRoute
    // In a flat graph the popped stack is saved under the graph's start id, so restoring
    // "home" would re-open the tab you just left. Home therefore never restores state.
    val restoringHome = route == Screen.Home.route
    navigate(route) {
        popUpTo(Screen.Home.route) { saveState = !onDetail }
        restoreState = !onDetail && !restoringHome
        launchSingleTop = true
    }
}
