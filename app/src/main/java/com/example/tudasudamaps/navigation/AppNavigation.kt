package com.example.tudasudamaps.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.coworking.CoworkingScreen
import com.example.tudasudamaps.ui.theme.food.FoodScreen
import com.example.tudasudamaps.ui.theme.home.HomeScreen
import com.example.tudasudamaps.ui.theme.map.MapScreen
import com.example.tudasudamaps.ui.theme.neural.NeuralScreen
import com.example.tudasudamaps.ui.theme.route.RouteScreen

object Routes{
    const val HOME = "home"
    const val ROUTE = "route"
    const val FOOD = "food"
    const val COWORKING = "coworking"
    const val NEURAL = "neural"
    const val MAP = "map"
}

@Composable
fun AppNavigation (appState: AppState){
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ){
        composable(Routes.HOME){
            HomeScreen(
                appState = appState,
                onNavigateToRoute = {navController.navigate(Routes.MAP)},
                onNavigateToFood = {navController.navigate(Routes.FOOD)},
                onNavigateToCoworking = {navController.navigate(Routes.COWORKING)},
                onNavigateToNeural = { navController.navigate(Routes.NEURAL)}
            )
        }
        composable(Routes.MAP){
            MapScreen(
                onBack = {navController.popBackStack()}
            )
        }
        composable(Routes.ROUTE){
            RouteScreen(
                appState = appState,
                onBack = {navController.popBackStack()}
            )
        }
        composable(Routes.FOOD){
            FoodScreen(
                appState = appState,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.COWORKING){
            CoworkingScreen(
                appState = appState,
                onBack = {navController.popBackStack()}
            )
        }
        composable(Routes.NEURAL) {
            NeuralScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}