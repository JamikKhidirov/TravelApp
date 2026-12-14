package com.example.gotravel

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.gotravel.auth.AuthScreen
import com.example.gotravel.cart.CartScreen
import com.example.gotravel.components.GotravelBottomBar
import com.example.gotravel.destinations.DestinationsScreen
import com.example.gotravel.hub.HubScreen
import com.example.gotravel.orders.OrdersScreen
import com.example.gotravel.security.SecurityScreen
import com.example.gotravel.tickets.TicketsScreen
import com.example.gotravel.tours.TourDetailScreen
import com.example.gotravel.tours.ToursScreen

/**
 * Единственный экспортируемый composable фичи GoTravel.
 *
 * Снаружи приложение знает только один роут — GotravelRoot (или открывает
 * GotravelActivity). Внутри живёт собственный NavHost со всеми экранами,
 * нижней навигацией и анимациями переходов.
 */
@Composable
fun GotravelNavGraph(
    onClose: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val routeName = backStackEntry?.destination?.route ?: ""

    val hideBottomBar = routeName.contains("Auth") || routeName.contains("TourDetail")

    val selectedRoute = when {
        routeName.contains("Tours") -> GotravelRoute.Tours()
        routeName.contains("Tickets") -> GotravelRoute.Tickets
        routeName.contains("Cart") -> GotravelRoute.Cart
        routeName.contains("Security") -> GotravelRoute.Security
        else -> GotravelRoute.Hub
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!hideBottomBar) {
                GotravelBottomBar(
                    currentRoute = selectedRoute,
                    onSelect = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { padding ->

        NavHost(
            navController = navController,
            startDestination = GotravelRoute.Hub,
            modifier = Modifier.padding(padding),
            enterTransition = {
                fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 10 }
            },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = {
                fadeIn(tween(200)) + slideInHorizontally(tween(200)) { -it / 10 }
            },
            popExitTransition = {
                fadeOut(tween(160)) + slideOutHorizontally(tween(200)) { it / 10 }
            }
        ) {
            composable<GotravelRoute.Hub> {
                HubScreen(
                    navController = navController,
                    onClose = onClose
                )
            }

            composable<GotravelRoute.Auth> {
                AuthScreen(
                    onBack = { navController.popBackStack() },
                    onAuthorized = { navController.popBackStack() }
                )
            }

            composable<GotravelRoute.Destinations> {
                DestinationsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenTours = { destinationId, city ->
                        navController.navigate(
                            GotravelRoute.Tours(destinationId = destinationId, city = city)
                        )
                    }
                )
            }

            composable<GotravelRoute.Tours> { entry ->
                val route = entry.toRoute<GotravelRoute.Tours>()
                ToursScreen(
                    destinationId = route.destinationId,
                    city = route.city,
                    onBack = { navController.popBackStack() },
                    onOpenTour = { tourId ->
                        navController.navigate(GotravelRoute.TourDetail(tourId))
                    }
                )
            }

            composable<GotravelRoute.TourDetail> { entry ->
                val route = entry.toRoute<GotravelRoute.TourDetail>()
                TourDetailScreen(
                    tourId = route.tourId,
                    onBack = { navController.popBackStack() },
                    onLoginClick = { navController.navigate(GotravelRoute.Auth) },
                    onOpenCart = { navController.navigate(GotravelRoute.Cart) }
                )
            }

            composable<GotravelRoute.Tickets> {
                TicketsScreen(onBack = { navController.popBackStack() })
            }

            composable<GotravelRoute.Cart> {
                CartScreen(
                    onBack = { navController.popBackStack() },
                    onLoginClick = { navController.navigate(GotravelRoute.Auth) },
                    onOpenOrders = {
                        navController.navigate(GotravelRoute.Orders) {
                            popUpTo(GotravelRoute.Cart) { inclusive = true }
                        }
                    }
                )
            }

            composable<GotravelRoute.Orders> {
                OrdersScreen(
                    onBack = { navController.popBackStack() },
                    onLoginClick = { navController.navigate(GotravelRoute.Auth) }
                )
            }

            composable<GotravelRoute.Security> {
                SecurityScreen(
                    onBack = { navController.popBackStack() },
                    onLoginClick = { navController.navigate(GotravelRoute.Auth) },
                    onLoggedOut = {
                        navController.navigate(GotravelRoute.Hub) {
                            popUpTo(GotravelRoute.Hub) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
