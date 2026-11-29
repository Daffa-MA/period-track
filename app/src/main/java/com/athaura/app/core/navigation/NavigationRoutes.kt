package com.athaura.app.core.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Calendar : Screen("calendar")
    object DailyTracking : Screen("daily_tracking?date={date}")
    object Insights : Screen("insights")
    object Profile : Screen("profile")
    object Education : Screen("education")
    object Plus : Screen("plus")
    object Article : Screen("article/{articleId}") {
        fun route(articleId: String) = "article/$articleId"
    }

    /** Route without query arguments: used for tab navigation and nav-bar highlighting. */
    val baseRoute: String get() = route.substringBefore("?")
}

object NavigationConstants {
    const val BOTTOM_NAV_ROUTE = "bottom_nav"
}
