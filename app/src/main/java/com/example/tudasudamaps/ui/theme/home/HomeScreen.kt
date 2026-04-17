package com.example.tudasudamaps.ui.theme.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.tudasudamaps.R
import com.example.tudasudamaps.models.FoodPlace
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.ErrorRed
import com.example.tudasudamaps.ui.theme.SuccessGreen

@Composable
fun HomeScreen(
    appState: AppState,
    navController: NavHostController,
    paddingValues: PaddingValues = PaddingValues(),
    onNavigateToRoute: () -> Unit,
    onNavigateToFood: () -> Unit,
    onNavigateToCoworking: () -> Unit,
    onNavigateToNeural: () -> Unit,
    onNavigateToDecisionTree: () -> Unit,
    onNavigateToClustering: () -> Unit,
    onNavigateToAco: () -> Unit,
    onPlaceClick: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentPadding = PaddingValues(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = appState.searchQuery,
                onValueChange = { appState.updateSearchQuery(it) },
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onNavigateToRoute, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.button_map))
                }
                Button(onClick = onNavigateToFood, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.button_lunch))
                }
                Button(onClick = onNavigateToCoworking, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.button_study))
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onNavigateToNeural, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.button_rate))
                }
                Button(onClick = onNavigateToDecisionTree, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.button_where_to_go))
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNavigateToClustering,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.button_clusters))
                }
                Button(
                    onClick = onNavigateToAco,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Маршрут по роще")
                }
            }
        }
        item {
            Text(
                text = stringResource(R.string.section_places),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        items(items = appState.filteredPlaces, key = { it.id }) { place ->
            PlaceCard(
                place = place,
                onFavoriteClick = { appState.redactFavorite(place.id) },
                onClick = { navController.navigate("place_detail/${place.id}") }
            )
        }
    }
}

@Composable
fun PlaceCard(
    place: FoodPlace,
    onFavoriteClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    place.name, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                val (openHour, closeHour) = place.getCurrentHours()
                Text(
                    stringResource(R.string.hours_format, openHour, closeHour),
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (place.hasDisposableWare) {
                    Text(
                        stringResource(R.string.disposable_ware),
                        fontSize = 11.sp,
                        color = SuccessGreen
                    )
                }
            }
            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (place.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = stringResource(R.string.nav_favorites),
                    tint = if (place.isFavorite) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
