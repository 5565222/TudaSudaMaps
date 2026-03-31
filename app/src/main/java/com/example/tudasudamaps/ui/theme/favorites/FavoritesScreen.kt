package com.example.tudasudamaps.ui.theme.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.home.PlaceCard

@Composable
fun FavoritesScreen(appState: AppState, navController: NavHostController) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (appState.favoritePlaces.isEmpty()) {
            item { Text("Нет избранных заведений") }
        }

        items(
            items = appState.favoritePlaces,
            key = { it.id }
        ) { place ->
            PlaceCard(
                place = place,
                onFavoriteClick = { appState.redactFavorite(place.id) },
                onClick = { navController.navigate("place_detail/${place.id}") }
            )
        }
    }
}