package com.example.tudasudamaps.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.favorites.FavoritesScreen
import com.example.tudasudamaps.ui.theme.home.PlaceDetailScreen

@Composable
fun FavoritesNavigation(
    appState: AppState,
    navController: NavHostController,
    paddingValues: PaddingValues = PaddingValues(),
    onNavigateToMap: (x: Int, y: Int) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = "favorites_list"
    ) {
        composable("favorites_list") {
            FavoritesScreen(
                appState = appState,
                onPlaceClick = { placeId ->
                    navController.navigate("favorites_detail/$placeId")
                }
            )
        }
        composable(
            route = "favorites_detail/{placeId}",
            arguments = listOf(navArgument("placeId") { type = NavType.IntType })
        ) { backStackEntry ->
            val placeId = backStackEntry.arguments?.getInt("placeId")
            val place = appState.places.find { it.id == placeId }
            PlaceDetailScreen(
                place = place,
                appState = appState,
                navController = navController,
                onBack = { navController.popBackStack() },
                onFavoriteClick = {
                    placeId?.let { appState.redactFavorite(it) }
                },
                onNavigateToMap = { x, y ->
                    onNavigateToMap(x, y)
                },
                paddingValues = paddingValues
            )
        }
    }
}