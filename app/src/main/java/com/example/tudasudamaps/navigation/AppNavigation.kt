package com.example.tudasudamaps.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.coworking.CoworkingScreen
import com.example.tudasudamaps.ui.theme.food.FoodScreen
import com.example.tudasudamaps.ui.theme.home.HomeScreen
import com.example.tudasudamaps.ui.theme.home.PlaceDetailScreen
import com.example.tudasudamaps.ui.theme.map.MapScreen
import com.example.tudasudamaps.ui.theme.neural.NeuralScreen
import com.example.tudasudamaps.ui.theme.route.RouteScreen

object Routes {
    const val HOME = "home"
    const val ROUTE = "route"
    const val FOOD = "food"
    const val COWORKING = "coworking"
    const val NEURAL = "neural"
    const val MAP = "map?targetX={targetX}&targetY={targetY}"
    const val MAP_BASE = "map"
    fun mapWithTarget(x: Int, y: Int) = "map?targetX=$x&targetY=$y"
    const val PLACE_DETAIL = "place_detail/{placeId}"
}

@Composable
fun AppNavigation(
    appState: AppState,
    navController: NavHostController
) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                appState = appState,
                navController = navController,
                onNavigateToRoute = { navController.navigate(Routes.MAP_BASE) },
                onNavigateToFood = { navController.navigate(Routes.FOOD) },
                onNavigateToCoworking = { navController.navigate(Routes.COWORKING) },
                onNavigateToNeural = { navController.navigate(Routes.NEURAL) }
            )
        }
        composable(
            route = Routes.MAP,
            arguments = listOf(
                navArgument("targetX") {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument("targetY") {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val tx = backStackEntry.arguments?.getInt("targetX") ?: -1
            val ty = backStackEntry.arguments?.getInt("targetY") ?: -1
            MapScreen(
                onBack = { navController.popBackStack() },
                targetX = tx,
                targetY = ty
            )
        }
        composable(Routes.ROUTE) {
            RouteScreen(
                appState = appState,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.FOOD) {
            FoodScreen(
                appState = appState,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.COWORKING) {
            CoworkingScreen(
                appState = appState,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.NEURAL) {
            NeuralScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.PLACE_DETAIL) { backStackEntry ->
            val placeId = backStackEntry.arguments
                ?.getString("placeId")?.toIntOrNull()
            val place = appState.places.find { it.id == placeId }
            PlaceDetailScreen(
                place = place,
                onBack = { navController.popBackStack() },
                onFavoriteClick = {
                    if (place != null) appState.redactFavorite(place.id)
                },
                onNavigateToMap = { x, y ->
                    navController.navigate(Routes.mapWithTarget(x, y))
                }
            )
        }
    }
}