package com.example.gotravel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.gotravel.admin.AdminScreen
import com.example.gotravel.auth.AuthScreen
import com.example.gotravel.cart.CartScreen
import com.example.gotravel.common.GotravelChromeController
import com.example.gotravel.common.GotravelMotion
import com.example.gotravel.common.LocalGotravelChrome
import com.example.gotravel.components.GotravelBottomBar
import com.example.gotravel.destinations.DestinationDetailScreen
import com.example.gotravel.destinations.DestinationsScreen
import com.example.gotravel.developer.DeveloperScreen
import com.example.gotravel.diagnostics.DiagnosticsScreen
import com.example.gotravel.events.EventsScreen
import com.example.gotravel.home.HomeScreen
import com.example.gotravel.more.MoreScreen
import com.example.gotravel.orders.OrderDetailScreen
import com.example.gotravel.orders.OrdersScreen
import com.example.gotravel.passkeys.PasskeysScreen
import com.example.gotravel.realtime.RealtimeScreen
import com.example.gotravel.security.DeviceDetailScreen
import com.example.gotravel.security.SecurityScreen
import com.example.gotravel.tickets.TicketDetailScreen
import com.example.gotravel.tickets.TicketsScreen
import com.example.gotravel.tours.TourDetailScreen
import com.example.gotravel.tours.ToursScreen
import com.example.gotravel.vouchers.VoucherDetailScreen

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
    onClose: () -> Unit,
    deepLink: GotravelRoute? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    // Переход по внешней ссылке (share / App Links / gotravel://):
    // открываем нужный экран поверх главной, чтобы «Назад» вёл на главную.
    LaunchedEffect(deepLink) {
        val route = deepLink ?: return@LaunchedEffect
        if (route is GotravelRoute.Home) {
            navController.navigate(GotravelRoute.Home) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
                launchSingleTop = true
            }
        }
        onDeepLinkConsumed()
    }

    // Общий контроллер нижнего бара: экраны прячут его при скролле вниз.
    val chrome = remember { GotravelChromeController() }
    // На каждом новом экране нижний бар снова виден.
    LaunchedEffect(backStackEntry) { chrome.showBottomBar() }

    val hideBottomBar = destination?.hasRoute(GotravelRoute.Auth::class) == true ||
        destination?.hasRoute(GotravelRoute.TourDetail::class) == true ||
        destination?.hasRoute(GotravelRoute.TicketDetail::class) == true ||
        destination?.hasRoute(GotravelRoute.VoucherDetail::class) == true ||
        destination?.hasRoute(GotravelRoute.DestinationDetail::class) == true ||
        destination?.hasRoute(GotravelRoute.Orders::class) == true ||
        destination?.hasRoute(GotravelRoute.OrderDetail::class) == true ||
        destination?.hasRoute(GotravelRoute.DeviceDetail::class) == true ||
        destination?.hasRoute(GotravelRoute.Destinations::class) == true ||
        destination?.hasRoute(GotravelRoute.More::class) == true ||
        destination?.hasRoute(GotravelRoute.Events::class) == true ||
        destination?.hasRoute(GotravelRoute.Passkeys::class) == true ||
        destination?.hasRoute(GotravelRoute.Developer::class) == true ||
        destination?.hasRoute(GotravelRoute.Admin::class) == true ||
        destination?.hasRoute(GotravelRoute.Diagnostics::class) == true ||
        destination?.hasRoute(GotravelRoute.Realtime::class) == true

    val selectedRoute: GotravelRoute = when {
        destination?.hasRoute(GotravelRoute.Tours::class) == true -> GotravelRoute.Tours()
        destination?.hasRoute(GotravelRoute.Tickets::class) == true -> GotravelRoute.Tickets()
        destination?.hasRoute(GotravelRoute.Cart::class) == true -> GotravelRoute.Cart
        destination?.hasRoute(GotravelRoute.Security::class) == true -> GotravelRoute.Security
        else -> GotravelRoute.Home
    }

    CompositionLocalProvider(LocalGotravelChrome provides chrome) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            // Отступы системных баров обрабатывают сами экраны (TopAppBar / statusBarsPadding),
            // иначе статус-бар учитывался бы дважды.
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                AnimatedVisibility(
                    visible = !hideBottomBar && chrome.isBottomBarVisible,
                    enter = slideInVertically(
                        animationSpec = tween(
                            GotravelMotion.DURATION_MEDIUM,
                            easing = GotravelMotion.Emphasized
                        )
                    ) { it } + fadeIn(tween(GotravelMotion.DURATION_FAST)),
                    exit = slideOutVertically(
                        animationSpec = tween(
                            GotravelMotion.DURATION_MEDIUM,
                            easing = GotravelMotion.Exit
                        )
                    ) { it } + fadeOut(tween(180))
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
                        onOpenDestination = { destinationId, city ->
                            navController.navigate(
                                GotravelRoute.DestinationDetail(
                                    destinationId = destinationId,
                                    city = city
                                )
                            )
                        }
                    )
                }

                composable<GotravelRoute.DestinationDetail> { entry ->
                    val route = entry.toRoute<GotravelRoute.DestinationDetail>()
                    DestinationDetailScreen(
                        destinationId = route.destinationId,
                        cityHint = route.city,
                        onBack = { navController.popBackStack() },
                        onOpenTour = { tourId ->
                            navController.navigate(GotravelRoute.TourDetail(tourId))
                        },
                        onOpenVoucher = { voucherId ->
                            navController.navigate(GotravelRoute.VoucherDetail(voucherId))
                        },
                        onOpenTicket = { ticketId ->
                            navController.navigate(GotravelRoute.TicketDetail(ticketId))
                        },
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
                        },
                        onOpenTour = { tourId ->
                            navController.navigate(GotravelRoute.TourDetail(tourId))
                        },
                        onOpenDestination = { destinationId, city ->
                            navController.navigate(
                                GotravelRoute.Tours(destinationId = destinationId, city = city)
                            )
                        },
                        onOpenVoucher = { voucherId ->
                            navController.navigate(GotravelRoute.VoucherDetail(voucherId))
                        }
                    )
                }

                composable<GotravelRoute.TicketDetail> { entry ->
                    val route = entry.toRoute<GotravelRoute.TicketDetail>()
                    TicketDetailScreen(
                        ticketId = route.ticketId,
                        onBack = { navController.popBackStack() },
                        onOpenTicket = { ticketId ->
                            navController.navigate(GotravelRoute.TicketDetail(ticketId))
                        }
                    )
                }

                composable<GotravelRoute.VoucherDetail> { entry ->
                    val route = entry.toRoute<GotravelRoute.VoucherDetail>()
                    VoucherDetailScreen(
                        voucherId = route.voucherId,
                        onBack = { navController.popBackStack() },
                        onOpenTour = { tourId ->
                            navController.navigate(GotravelRoute.TourDetail(tourId))
                        },
                        onOpenVoucher = { voucherId ->
                            navController.navigate(GotravelRoute.VoucherDetail(voucherId))
                        },
                        onOpenDestination = { destinationId, city ->
                            navController.navigate(
                                GotravelRoute.DestinationDetail(destinationId, city)
                            )
                        },
                        onOpenTours = { destinationId, city ->
                            navController.navigate(
                                GotravelRoute.Tours(destinationId = destinationId, city = city)
                            )
                        }
                    )
                }

                composable<GotravelRoute.Tickets>(
                    enterTransition = { tabEnterTransition() },
                    exitTransition = { tabExitTransition() },
                    popEnterTransition = { tabEnterTransition() },
                    popExitTransition = { tabExitTransition() }
                ) { entry ->
                    val route = entry.toRoute<GotravelRoute.Tickets>()
                    TicketsScreen(
                        initialOrigin = route.origin,
                        initialDestination = route.destination,
                        onBack = { navController.popBackStack() },
                        onOpenTicket = { ticketId ->
                            navController.navigate(GotravelRoute.TicketDetail(ticketId))
                        }
                    )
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
                        onLoginClick = { navController.navigate(GotravelRoute.Auth) },
                        onOpenOrder = { orderId ->
                            navController.navigate(GotravelRoute.OrderDetail(orderId))
                        }
                    )
                }

                composable<GotravelRoute.OrderDetail> { entry ->
                    val route = entry.toRoute<GotravelRoute.OrderDetail>()
                    OrderDetailScreen(
                        orderId = route.orderId,
                        onBack = { navController.popBackStack() },
                        onOpenTour = { tourId ->
                            navController.navigate(GotravelRoute.TourDetail(tourId))
                        }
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
                        },
                        onOpenDevice = { deviceId ->
                            navController.navigate(GotravelRoute.DeviceDetail(deviceId))
                        },
                        onOpenMore = { navController.navigate(GotravelRoute.More) }
                    )
                }

                composable<GotravelRoute.DeviceDetail> { entry ->
                    val route = entry.toRoute<GotravelRoute.DeviceDetail>()
                    DeviceDetailScreen(
                        deviceId = route.deviceId,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<GotravelRoute.More> {
                    MoreScreen(
                        onBack = { navController.popBackStack() },
                        onOpenEvents = { navController.navigate(GotravelRoute.Events) },
                        onOpenPasskeys = { navController.navigate(GotravelRoute.Passkeys) },
                        onOpenDeveloper = { navController.navigate(GotravelRoute.Developer) },
                        onOpenAdmin = { navController.navigate(GotravelRoute.Admin) },
                        onOpenDiagnostics = { navController.navigate(GotravelRoute.Diagnostics) },
                        onOpenRealtime = { navController.navigate(GotravelRoute.Realtime) },
                        onOpenOrders = { navController.navigate(GotravelRoute.Orders) },
                        onOpenSecurity = {
                            navController.navigate(GotravelRoute.Security) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onLoginClick = { navController.navigate(GotravelRoute.Auth) }
                    )
                }

                composable<GotravelRoute.Events> {
                    EventsScreen(onBack = { navController.popBackStack() })
                }

                composable<GotravelRoute.Passkeys> {
                    PasskeysScreen(
                        onBack = { navController.popBackStack() },
                        onLoginClick = { navController.navigate(GotravelRoute.Auth) }
                    )
                }

                composable<GotravelRoute.Developer> {
                    DeveloperScreen(
                        onBack = { navController.popBackStack() },
                        onOpenAuth = { navController.navigate(GotravelRoute.Auth) }
                    )
                }

                composable<GotravelRoute.Admin> {
                    AdminScreen(
                        onBack = { navController.popBackStack() },
                        onLoginClick = { navController.navigate(GotravelRoute.Auth) }
                    )
                }

                composable<GotravelRoute.Diagnostics> {
                    DiagnosticsScreen(onBack = { navController.popBackStack() })
                }

                composable<GotravelRoute.Realtime> {
                    RealtimeScreen(onBack = { navController.popBackStack() })
                }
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
    ) + scaleIn(
        animationSpec = tween(
            durationMillis = GotravelMotion.DURATION_SLOW,
            easing = GotravelMotion.Emphasized
        ),
        initialScale = 0.985f
    )

private fun tabExitTransition(): ExitTransition =
    fadeOut(
        animationSpec = tween(
            durationMillis = GotravelMotion.DURATION_FAST,
            easing = GotravelMotion.Exit
        )
    ) + scaleOut(
        animationSpec = tween(
            durationMillis = GotravelMotion.DURATION_MEDIUM,
            easing = GotravelMotion.Exit
        ),
        targetScale = 0.99f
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
            durationMillis = 340,
            easing = GotravelMotion.Emphasized
        )
    ) { it / 5 } + scaleIn(
        animationSpec = tween(
            durationMillis = 340,
            easing = GotravelMotion.Emphasized
        ),
        initialScale = 0.94f
    )

private fun detailExitTransition(): ExitTransition =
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
    ) { -it / 14 } + scaleOut(
        animationSpec = tween(
            durationMillis = 280,
            easing = GotravelMotion.Exit
        ),
        targetScale = 0.96f
    )

private fun detailPopEnterTransition(): EnterTransition =
    fadeIn(
        animationSpec = tween(
            durationMillis = 240,
            easing = GotravelMotion.Emphasized
        )
    ) + slideInHorizontally(
        animationSpec = tween(
            durationMillis = 320,
            easing = GotravelMotion.Emphasized
        )
    ) { -it / 6 } + scaleIn(
        animationSpec = tween(
            durationMillis = 320,
            easing = GotravelMotion.Emphasized
        ),
        initialScale = 0.97f
    )

private fun detailPopExitTransition(): ExitTransition =
    fadeOut(
        animationSpec = tween(
            durationMillis = 200,
            easing = GotravelMotion.Exit
        )
    ) + slideOutHorizontally(
        animationSpec = tween(
            durationMillis = 300,
            easing = GotravelMotion.Exit
        )
    ) { it / 5 } + scaleOut(
        animationSpec = tween(
            durationMillis = 300,
            easing = GotravelMotion.Exit
        ),
        targetScale = 0.95f
    )
