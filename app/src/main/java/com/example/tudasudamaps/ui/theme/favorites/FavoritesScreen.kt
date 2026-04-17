package com.example.tudasudamaps.ui.theme.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.tudasudamaps.R
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.home.PlaceCard

@Composable
fun FavoritesScreen(
    appState: AppState,
    onPlaceClick: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (appState.favoritePlaces.isEmpty()) {
            item { Text(stringResource(R.string.favorites_empty)) }
        }

        items(items = appState.favoritePlaces, key = { it.id }) { place ->
            PlaceCard(
                place = place,
                onFavoriteClick = { appState.redactFavorite(place.id) },
                onClick = { onPlaceClick(place.id) }
            )
        }
    }
}