package com.example.gotravel

import androidx.compose.animation.AnimatedContentTransitionScope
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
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
 *  - переключение разделов нижнего бара — спокойный crossfade без масштаба;
 *  - переход вглубь (детали, форма входа) — горизонтальный «пуш» с лёгким fade;
 *  - возврат назад — обратный «поп» вправо;
 *  - нижний бар плавающий: плавно выезжает/уезжает и не меняет размеры экрана.
 *
 * [showClose] = true только для мини-приложения внутри TravelApp: в правом
 * верхнем углу главной появляется крестик выхода. В отдельном приложении
 * GoTravel крестик не показывается.
 */
@Composable
fun GotravelNavGraph(
    onClose: () -> Unit,
    showClose: Boolean = true,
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
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = GotravelRoute.Home,
                modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    if (isTabSwitch()) tabEnterTransition() else detailEnterTransition()
                },
                exitTransition = {
                    if (isTabSwitch()) tabExitTransition() else detailExitTransition()
                },
                popEnterTransition = {
                    if (isTabSwitch()) tabEnterTransition() else detailPopEnterTransition()
                },
                popExitTransition = {
                    if (isTabSwitch()) tabExitTransition() else detailPopExitTransition()
                }
            ) {
                composable<GotravelRoute.Home> {
                    HomeScreen(
                        navController = navController,
                        onClose = onClose,
                        showClose = showClose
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

                composable<GotravelRoute.Tickets> { entry ->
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

                composable<GotravelRoute.Security> {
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

            // Плавающая нижняя навигация: лежит поверх NavHost и не меняет
            // размеры экранов при скрытии/показе, поэтому списки не дёргаются.
            AnimatedVisibility(
                visible = !hideBottomBar && chrome.isBottomBarVisible,
                modifier = Modifier.align(Alignment.BottomCenter),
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
                        if (selectedRoute == route) {
                            // Повторный тап по активной вкладке — наверх списка.
                            chrome.requestScrollToTop()
                        } else {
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
    }
}

/** Переключение между корневыми вкладками нижнего бара (Home/Tours/Tickets/Cart/Security). */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.isTabRoot() && targetState.destination.isTabRoot()

private fun NavDestination.isTabRoot(): Boolean =
    hasRoute(GotravelRoute.Home::class) ||
        hasRoute(GotravelRoute.Tours::class) ||
        hasRoute(GotravelRoute.Tickets::class) ||
        hasRoute(GotravelRoute.Cart::class) ||
        hasRoute(GotravelRoute.Security::class)

/* ---------- Переходы между разделами нижнего бара: спокойный crossfade ---------- */

private fun tabEnterTransition(): EnterTransition =
    fadeIn(
        animationSpec = tween(
            durationMillis = 240,
            easing = GotravelMotion.Emphasized
        )
    )

private fun tabExitTransition(): ExitTransition =
    fadeOut(
        animationSpec = tween(
            durationMillis = 150,
            easing = GotravelMotion.Exit
        )
    )

/* ---------- Переходы «вглубь»: мягкий горизонтальный пуш и обратный поп ---------- */

private fun detailEnterTransition(): EnterTransition =
    slideInHorizontally(
        animationSpec = tween(
            durationMillis = 320,
            easing = GotravelMotion.Emphasized
        )
    ) { it } + fadeIn(
        animationSpec = tween(
            durationMillis = 240,
            easing = GotravelMotion.Emphasized
        )
    )

private fun detailExitTransition(): ExitTransition =
    slideOutHorizontally(
        animationSpec = tween(
            durationMillis = 320,
            easing = GotravelMotion.Emphasized
        )
    ) { -it / 4 } + fadeOut(
        animationSpec = tween(
            durationMillis = 220,
            easing = GotravelMotion.Exit
        )
    )

private fun detailPopEnterTransition(): EnterTransition =
    slideInHorizontally(
        animationSpec = tween(
            durationMillis = 320,
            easing = GotravelMotion.Emphasized
        )
    ) { -it / 4 } + fadeIn(
        animationSpec = tween(
            durationMillis = 220,
            easing = GotravelMotion.Emphasized
        )
    )

private fun detailPopExitTransition(): ExitTransition =
    slideOutHorizontally(
        animationSpec = tween(
            durationMillis = 300,
            easing = GotravelMotion.Exit
        )
    ) { it } + fadeOut(
        animationSpec = tween(
            durationMillis = 220,
            easing = GotravelMotion.Exit
        )
    )
