package com.serveasy.ops.ui.navigation

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.serveasy.ops.ui.auth.LoginScreen
import com.serveasy.ops.ui.bookings.detail.BookingDetailScreen
import com.serveasy.ops.ui.bookings.list.BookingListScreen
import com.serveasy.ops.ui.dashboard.DashboardScreen
import com.serveasy.ops.ui.map.MapScreen

/**
 * Root navigation graph for the entire app.
 *
 * All 6 destinations are declared here with their arguments and deep links.
 * Placeholder composables are replaced screen by screen in Blocks 11–16.
 *
 * Deep link:
 *   serveeasy-ops://bookings/{bookingId}
 *   → navigates to BOOKING_DETAIL even from a cold start (via FCM notification tap)
 *
 * @param startDestination  Routes.LOGIN or Routes.DASHBOARD — decided in MainActivity
 *                          based on whether a saved token exists.
 * @param intent            The Activity's launch intent, forwarded here so the
 *                          NavController can resolve deep links on startup.
 */
@Composable
fun AppNavigation(
    startDestination: String,
    intent: Intent?,
    navController: NavHostController = rememberNavController()
) {
    // Handle deep link from FCM notification or external source.
    // LaunchedEffect runs once when intent changes — safe against recomposition loops.
    LaunchedEffect(intent) {
        if (intent != null) {
            navController.handleDeepLink(intent)
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {

        // ── Login ─────────────────────────────────────────────────────────────
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        // ── Dashboard ─────────────────────────────────────────────────────────
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onNavigateToBookings = { navController.navigate(Routes.BOOKINGS) },
                onNavigateToMap = { navController.navigate(Routes.MAP) },
                onNavigateToCatalogue = { navController.navigate(Routes.FLUTTER_CATALOGUE) }
            )
        }

        // ── Booking List ──────────────────────────────────────────────────────
        composable(Routes.BOOKINGS) {
            BookingListScreen(
                onBookingClick = { id ->
                    navController.navigate(Routes.bookingDetailPath(id))
                },
                onBack = { navController.popBackStack() }
            )
        }

        // ── Booking Detail (with argument + deep link) ─────────────────────────
        composable(
            route = Routes.BOOKING_DETAIL_ROUTE,
            arguments = listOf(
                navArgument(Routes.ARG_BOOKING_ID) {
                    type = NavType.StringType
                    nullable = false
                    defaultValue = ""
                }
            ),
            deepLinks = listOf(
                navDeepLink { uriPattern = Routes.BOOKING_DETAIL_DEEP_LINK }
            )
        ) {
            BookingDetailScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // ── Map ───────────────────────────────────────────────────────────────
        composable(Routes.MAP) {
            MapScreen(
                onBookingClick = { id -> navController.navigate(Routes.bookingDetailPath(id)) },
                onBack = { navController.popBackStack() }
            )
        }

        // ── Flutter Service Catalogue ─────────────────────────────────────────
        composable(Routes.FLUTTER_CATALOGUE) {
            // Replaced by FlutterCatalogueScreen in Block 18
            PlaceholderScreen("Service Catalogue (Flutter)")
        }
    }
}

/** Temporary full-screen placeholder used until real screens are wired in. */
@Composable
private fun PlaceholderScreen(label: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label)
    }
}
