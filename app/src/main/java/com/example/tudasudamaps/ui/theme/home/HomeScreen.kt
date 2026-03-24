package com.example.tudasudamaps.ui.theme.home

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudasudamaps.models.FoodPlace
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.ErrorRed
import com.example.tudasudamaps.ui.theme.SuccessGreen

@Composable
fun HomeScreen(
    appState: AppState,
    onNavigateToRoute: () -> Unit,
    onNavigateToFood: () -> Unit,
    onNavigateToCoworking: () -> Unit,
    onNavigateToNeural: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = appState.searchQuery,
                onValueChange = { appState.updateSearchQuery(it) },
                placeholder = { Text("Найти заведение...") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNavigateToRoute,
                    modifier = Modifier.weight(1f)
                ) { Text("Карта") }

                Button(
                    onClick = onNavigateToFood,
                    modifier = Modifier.weight(1f)
                ) { Text("Обед") }

                Button(
                    onClick = onNavigateToCoworking,
                    modifier = Modifier.weight(1f)
                ) { Text("Учёба") }
            }
        }

        item {
            Button(
                onClick = onNavigateToNeural,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Оставить оценку заведению")
            }
        }

        item {
            Text(
                text = "Заведения",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(
            items = appState.filteredPlaces,
            key = { it.id }
        ) { place ->
            PlaceCard(
                place = place,
                onFavoriteClick = { appState.redactFavorite(place.id) }
            )
        }
    }
}

@Composable
fun PlaceCard(
    place: FoodPlace,
    onFavoriteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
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
                    text = place.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = place.menu.joinToString(", "),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${place.openHour}:00 — ${place.closeHour}:00",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (place.hasDisposableWare) {
                    Text(
                        text = "Одноразовая посуда",
                        fontSize = 11.sp,
                        color = SuccessGreen
                    )
                }
            }

            IconButton(onClick = onFavoriteClick) {
                Icon(
                    imageVector = if (place.isFavorite)
                        Icons.Default.Favorite
                    else
                        Icons.Default.FavoriteBorder,
                    contentDescription = "Избранное",
                    tint = if (place.isFavorite)
                        ErrorRed
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}