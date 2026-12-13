package com.example.gotravel

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.gotravel.auth.AuthScreen
import com.example.gotravel.cart.CartScreen
import com.example.gotravel.destinations.DestinationsScreen
import com.example.gotravel.hub.HubScreen
import com.example.gotravel.orders.OrdersScreen
import com.example.gotravel.security.SecurityScreen
import com.example.gotravel.tickets.TicketsScreen
import com.example.gotravel.tours.TourDetailScreen
import com.example.gotravel.tours.ToursScreen

/**
 * ЕДИНСТВЕННЫЙ экспортируемый composable фичи GoTravel.
 *
 * Приложение регистрирует только [com.example.common.ScreenDestination.GotravelRoot],
 * а вся навигация внутри (10 экранов) происходит здесь, в собственном NavHost.
 * Благодаря этому:
 *  - главный NavHost не разрастается;
 *  - фичу легко удалить/перенести (одна зависимость роута);
 *  - вкладки и back stack фичи не конфликтуют с остальным приложением.
 */
@Composable
fun GotravelNavGraph(
    onClose: () -> Unit
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = GotravelRoute.Hub
    ) {
        // --- меню фичи ---
        composable<GotravelRoute.Hub> {
            HubScreen(
                navController = navController,
                onClose = onClose
            )
        }

        // --- авторизация ---
        composable<GotravelRoute.Auth> {
            AuthScreen(
                onBack = { navController.popBackStack() },
                onAuthorized = { navController.popBackStack() }
            )
        }

        // --- каталог ---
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

        // --- покупки ---
        composable<GotravelRoute.Cart> {
            CartScreen(
                onBack = { navController.popBackStack() },
                onLoginClick = { navController.navigate(GotravelRoute.Auth) },
                onOpenOrders = {
                    // Корзина -> заказы: заменяем верх стека, чтобы «назад»
                    // не возвращал в пустую корзину.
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

        // --- аккаунт ---
        composable<GotravelRoute.Security> {
            SecurityScreen(
                onBack = { navController.popBackStack() },
                onLoginClick = { navController.navigate(GotravelRoute.Auth) },
                onLoggedOut = {
                    // После выхода возвращаемся в меню фичи.
                    navController.navigate(GotravelRoute.Hub) {
                        popUpTo(GotravelRoute.Hub) { inclusive = true }
                    }
                }
            )
        }
    }
}
