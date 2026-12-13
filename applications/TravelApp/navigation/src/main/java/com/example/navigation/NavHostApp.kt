package com.example.navigation


import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.common.ScreenDestination
import com.example.gotravel.GotravelNavGraph
import com.example.home.HomeScreen
import com.example.search.SearchScreen


@Composable
fun NavHostApp(
    navHostController: NavHostController
) {
    NavHost(navController = navHostController,
        startDestination = ScreenDestination.HomeScreen){

        composable<ScreenDestination.HomeScreen>{
            HomeScreen(
                navHostController = navHostController,
            )
        }

        composable<ScreenDestination.SearchScreen>{
            SearchScreen(
                navHostController = navHostController
            )
        }

        // Единственный роут фичи GoTravel. Внутри него — свой NavHost
        // со всеми экранами (регистрация, туры, билеты, корзина и т.д.).
        composable<ScreenDestination.GotravelRoot>{
            GotravelNavGraph(
                onClose = { navHostController.popBackStack() }
            )
        }
    }
}
