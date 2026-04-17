package com.example.tudasudamaps.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.aco.AcoScreen
import com.example.tudasudamaps.ui.theme.clustering.ClusteringScreen
import com.example.tudasudamaps.ui.theme.coworking.CoworkingScreen
import com.example.tudasudamaps.ui.theme.decisiontree.DecisionTreeScreen
import com.example.tudasudamaps.ui.theme.favorites.FavoritesScreen
import com.example.tudasudamaps.ui.theme.food.FoodScreen
import com.example.tudasudamaps.ui.theme.home.HomeScreen
import com.example.tudasudamaps.ui.theme.home.PlaceDetailScreen
import com.example.tudasudamaps.ui.theme.map.MapScreen
import com.example.tudasudamaps.ui.theme.neural.NeuralRatingScreen
import com.example.tudasudamaps.ui.theme.neural.NeuralScreen

object Routes {
    const val HOME = "home"
    const val ROUTE = "route"
    const val FOOD = "food"
    const val COWORKING = "coworking"
    const val NEURAL = "neural"
    const val DECISION_TREE = "decision_tree"
    const val MAP =
        "map?targetX={targetX}&targetY={targetY}&waypointsX={waypointsX}&waypointsY={waypointsY}"
    const val MAP_BASE = "map"
    const val PLACE_DETAIL = "place_detail/{placeId}"
    const val CLUSTERING = "clustering"
    const val FAVORITES = "favorites"
    const val FAVORITE_DETAIL = "favorite_detail/{placeId}"
    const val NEURAL_RATING = "neural_rating/{placeId}"
    const val ACO = "aco"

    fun mapWithTarget(x: Int, y: Int) = "map?targetX=$x&targetY=$y&waypointsX=&waypointsY="

    fun mapWithWaypoints(waypointsX: List<Int>, waypointsY: List<Int>): String {
        val wx = waypointsX.joinToString(",")
        val wy = waypointsY.joinToString(",")
        return "map?targetX=-1&targetY=-1&waypointsX=$wx&waypointsY=$wy"
    }

    fun placeDetail(id: Int) = "place_detail/$id"
    fun favoriteDetail(id: Int) = "favorite_detail/$id"
}

@Composable
fun AppNavigation(
    appState: AppState,
    navController: NavHostController,
    paddingValues: PaddingValues = PaddingValues()
) {
    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                appState = appState,
                navController = navController,
                paddingValues = paddingValues,
                onNavigateToRoute = { navController.navigate(Routes.MAP_BASE) },
                onNavigateToFood = { navController.navigate(Routes.FOOD) },
                onNavigateToCoworking = { navController.navigate(Routes.COWORKING) },
                onNavigateToDecisionTree = { navController.navigate(Routes.DECISION_TREE) },
                onNavigateToClustering = { navController.navigate(Routes.CLUSTERING) },
                onPlaceClick = { id -> navController.navigate(Routes.placeDetail(id)) },
                onNavigateToAco = { navController.navigate(Routes.ACO) }
            )
        }

        composable(
            route = Routes.MAP,
            arguments = listOf(
                navArgument("targetX") { type = NavType.IntType; defaultValue = -1 },
                navArgument("targetY") { type = NavType.IntType; defaultValue = -1 },
                navArgument("waypointsX") { type = NavType.StringType; defaultValue = "" },
                navArgument("waypointsY") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val tx = backStackEntry.arguments?.getInt("targetX") ?: -1
            val ty = backStackEntry.arguments?.getInt("targetY") ?: -1
            val wxStr = backStackEntry.arguments?.getString("waypointsX") ?: ""
            val wyStr = backStackEntry.arguments?.getString("waypointsY") ?: ""
            val waypointsX = if (wxStr.isNotEmpty()) wxStr.split(",")
                .mapNotNull { it.toIntOrNull() } else emptyList()
            val waypointsY = if (wyStr.isNotEmpty()) wyStr.split(",")
                .mapNotNull { it.toIntOrNull() } else emptyList()

            MapScreen(
                appState = appState,
                onBack = { navController.popBackStack() },
                targetX = tx,
                targetY = ty,
                waypointsX = waypointsX,
                waypointsY = waypointsY
            )
        }

        composable(Routes.ROUTE) {
            MapScreen(
                appState = appState,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.FOOD) {
            FoodScreen(
                appState = appState,
                onBack = { navController.popBackStack() },
                onNavigateToMap = { wx, wy ->
                    navController.navigate(Routes.mapWithWaypoints(wx, wy))
                }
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
                appState = appState,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.DECISION_TREE) {
            DecisionTreeScreen(
                appState = appState,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.PLACE_DETAIL,
            arguments = listOf(navArgument("placeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val placeIdStr = backStackEntry.arguments?.getString("placeId")
            val placeId = placeIdStr?.toIntOrNull()
            val place = appState.places.find { it.id == placeId }
            PlaceDetailScreen(
                place = place,
                appState = appState,
                navController = navController,
                onBack = { navController.popBackStack() },
                onFavoriteClick = { if (placeId != null) appState.redactFavorite(placeId) },
                onNavigateToMap = { x, y -> navController.navigate(Routes.mapWithTarget(x, y)) },
                paddingValues = paddingValues
            )
        }

        composable(Routes.CLUSTERING) {
            ClusteringScreen(
                appState = appState,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.FAVORITES) {
            FavoritesScreen(
                appState = appState,
                onPlaceClick = { id -> navController.navigate(Routes.favoriteDetail(id)) }
            )
        }

        composable(
            route = Routes.FAVORITE_DETAIL,
            arguments = listOf(navArgument("placeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val placeIdStr = backStackEntry.arguments?.getString("placeId")
            val placeId = placeIdStr?.toIntOrNull()
            val place = appState.places.find { it.id == placeId }
            PlaceDetailScreen(
                place = place,
                appState = appState,
                navController = navController,
                onBack = { navController.popBackStack() },
                onFavoriteClick = { if (placeId != null) appState.redactFavorite(placeId) },
                onNavigateToMap = { x, y ->
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                    navController.navigate(Routes.mapWithTarget(x, y))
                },
                paddingValues = paddingValues
            )
        }

        composable(
            route = Routes.NEURAL_RATING,
            arguments = listOf(navArgument("placeId") { type = NavType.IntType })
        ) { backStackEntry ->
            val placeId = backStackEntry.arguments?.getInt("placeId") ?: 0
            val place = appState.places.find { it.id == placeId }
            if (place != null) {
                NeuralRatingScreen(
                    placeId = placeId,
                    placeName = place.name,
                    appState = appState,
                    onBack = { navController.popBackStack() },
                    onRatingSubmitted = { navController.popBackStack() }
                )
            } else {
                navController.popBackStack()
            }
        }

        composable(Routes.ACO) {
            AcoScreen(
                appState = appState,
                paddingValues = paddingValues,
                onBack = { navController.popBackStack() }
            )
        }
    }
}