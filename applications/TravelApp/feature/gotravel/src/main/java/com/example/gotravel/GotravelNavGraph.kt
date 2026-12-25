package com.example.gotravel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.gotravel.auth.AuthScreen
import com.example.gotravel.cart.CartScreen
import com.example.gotravel.common.GotravelMotion
import com.example.gotravel.components.GotravelBottomBar
import com.example.gotravel.destinations.DestinationsScreen
import com.example.gotravel.home.HomeScreen
import com.example.gotravel.orders.OrdersScreen
import com.example.gotravel.security.SecurityScreen
import com.example.gotravel.tickets.TicketsScreen
import com.example.gotravel.tours.TourDetailScreen
import com.example.gotravel.tours.ToursScreen

/**
 * Единственный экспортируемый composable фичи GoTravel.
 *
 * Открывается из отдельной [GotravelActivity]. Внутри живёт собственный
 * NavHost со всеми экранами, нижней навигацией и анимациями переходов:
 *  - переключение разделов нижнего бара — мягкий fade + подъём на пару dp;
 *  - переход вглубь (детали, форма входа) — «пуш» влево с fade;
 *  - возврат назад — обратный «поп» вправо;
 *  - нижний бар плавно выезжает/уезжает на экранах без табов.
 */
@Composable
fun GotravelNavGraph(
    onClose: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val hideBottomBar = destination?.hasRoute(GotravelRoute.Auth::class) == true ||
        destination?.hasRoute(GotravelRoute.TourDetail::class) == true ||
        destination?.hasRoute(GotravelRoute.Orders::class) == true

    val selectedRoute: GotravelRoute = when {
        destination?.hasRoute(GotravelRoute.Tours::class) == true -> GotravelRoute.Tours()
        destination?.hasRoute(GotravelRoute.Tickets::class) == true -> GotravelRoute.Tickets
        destination?.hasRoute(GotravelRoute.Cart::class) == true -> GotravelRoute.Cart
        destination?.hasRoute(GotravelRoute.Security::class) == true -> GotravelRoute.Security
        else -> GotravelRoute.Home
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        // Отступы системных баров обрабатывают сами экраны (TopAppBar / statusBarsPadding),
        // иначе статус-бар учитывался бы дважды.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = !hideBottomBar,
                enter = slideInVertically(
                    animationSpec = tween(GotravelMotion.DURATION_MEDIUM, easing = GotravelMotion.Emphasized)
                ) { it } + fadeIn(tween(GotravelMotion.DURATION_FAST)),
                exit = slideOutVertically(
                    animationSpec = tween(GotravelMotion.DURATION_FAST, easing = GotravelMotion.Exit)
                ) { it } + fadeOut(tween(140))
            ) {
                GotravelBottomBar(
                    currentRoute = selectedRoute,
                    onSelect = { route ->
                        if (selectedRoute != route) {
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = GotravelRoute.Home,
            modifier = Modifier.padding(padding),
            enterTransition = { detailEnterTransition() },
            exitTransition = { detailExitTransition() },
            popEnterTransition = { detailPopEnterTransition() },
            popExitTransition = { detailPopExitTransition() }
        ) {
            composable<GotravelRoute.Home>(
                enterTransition = { tabEnterTransition() },
                exitTransition = { tabExitTransition() },
                popEnterTransition = { tabEnterTransition() },
                popExitTransition = { tabExitTransition() }
            ) {
                HomeScreen(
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

            composable<GotravelRoute.Tours>(
                enterTransition = { tabEnterTransition() },
                exitTransition = { tabExitTransition() },
                popEnterTransition = { tabEnterTransition() },
                popExitTransition = { tabExitTransition() }
            ) { entry ->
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
                    onOpenCart = {
                        navController.navigate(GotravelRoute.Cart) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            composable<GotravelRoute.Tickets>(
                enterTransition = { tabEnterTransition() },
                exitTransition = { tabExitTransition() },
                popEnterTransition = { tabEnterTransition() },
                popExitTransition = { tabExitTransition() }
            ) {
                TicketsScreen(onBack = { navController.popBackStack() })
            }

            composable<GotravelRoute.Cart>(
                enterTransition = { tabEnterTransition() },
                exitTransition = { tabExitTransition() },
                popEnterTransition = { tabEnterTransition() },
                popExitTransition = { tabExitTransition() }
            ) {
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

            composable<GotravelRoute.Security>(
                enterTransition = { tabEnterTransition() },
                exitTransition = { tabExitTransition() },
                popEnterTransition = { tabEnterTransition() },
                popExitTransition = { tabExitTransition() }
            ) {
                SecurityScreen(
                    onBack = { navController.popBackStack() },
                    onLoginClick = { navController.navigate(GotravelRoute.Auth) },
                    onLoggedOut = {
                        navController.navigate(GotravelRoute.Home) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    }
}

/* ---------- Переходы между разделами нижнего бара: мягкий fade + подъём ---------- */

private fun tabEnterTransition(): EnterTransition =
    fadeIn(
        animationSpec = tween(
            durationMillis = GotravelMotion.DURATION_MEDIUM,
            easing = GotravelMotion.Emphasized
        )
    ) + slideInVertically(
        animationSpec = tween(
            durationMillis = GotravelMotion.DURATION_SLOW,
            easing = GotravelMotion.Emphasized
        ),
        initialOffsetY = { it / 28 }
    )

private fun tabExitTransition(): ExitTransition =
    fadeOut(
        animationSpec = tween(
            durationMillis = GotravelMotion.DURATION_FAST,
            easing = GotravelMotion.Exit
        )
    )

/* ---------- Переходы «вглубь»: пуш влево и обратный поп вправо ---------- */

private fun detailEnterTransition(): EnterTransition =
    fadeIn(
        animationSpec = tween(
            durationMillis = 260,
            easing = GotravelMotion.Emphasized
        )
    ) + slideInHorizontally(
        animationSpec = tween(
            durationMillis = 320,
            easing = GotravelMotion.Emphasized
        )
    ) { it / 5 }

private fun detailExitTransition(): ExitTransition =
    fadeOut(
        animationSpec = tween(
            durationMillis = 200,
            easing = GotravelMotion.Exit
        )
    ) + slideOutHorizontally(
        animationSpec = tween(
            durationMillis = 260,
            easing = GotravelMotion.Exit
        )
    ) { -it / 14 }

private fun detailPopEnterTransition(): EnterTransition =
    fadeIn(
        animationSpec = tween(
            durationMillis = 240,
            easing = GotravelMotion.Emphasized
        )
    ) + slideInHorizontally(
        animationSpec = tween(
            durationMillis = 300,
            easing = GotravelMotion.Emphasized
        )
    ) { -it / 6 }

private fun detailPopExitTransition(): ExitTransition =
    fadeOut(
        animationSpec = tween(
            durationMillis = 200,
            easing = GotravelMotion.Exit
        )
    ) + slideOutHorizontally(
        animationSpec = tween(
            durationMillis = 280,
            easing = GotravelMotion.Exit
        )
    ) { it / 5 }
