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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.tudasudamaps.R
import com.example.tudasudamaps.models.FoodPlace
import com.example.tudasudamaps.models.PriceLevel
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.ErrorRed
import com.example.tudasudamaps.ui.theme.SuccessGreen
import com.example.tudasudamaps.ui.theme.TsuBlue
import com.example.tudasudamaps.ui.theme.TsuWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceDetailScreen(
    place: FoodPlace?,
    appState: AppState,
    navController: NavHostController,
    onBack: () -> Unit,
    onFavoriteClick: () -> Unit,
    onNavigateToMap: (x: Int, y: Int) -> Unit = { _, _ -> },
    paddingValues: PaddingValues = PaddingValues()
) {
    if (place == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.place_not_found))
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onBack) { Text(stringResource(R.string.back)) }
        }
        return
    }

    Scaffold(
        modifier = Modifier.padding(paddingValues),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = place.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onFavoriteClick) {
                        Icon(
                            imageVector = if (place.isFavorite)
                                Icons.Default.Favorite
                            else
                                Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(R.string.nav_favorites),
                            tint = if (place.isFavorite)
                                ErrorRed
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.place_rating),
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Star,
                                    null,
                                    tint = TsuWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (place.ratingCount > 0)
                                        "${
                                            String.format(
                                                "%.1f",
                                                place.rating
                                            )
                                        } (${place.ratingCount})"
                                    else stringResource(R.string.place_no_ratings),
                                    fontSize = 14.sp
                                )
                            }
                        }

                        val (weekdayOpen, weekdayClose) = Pair(
                            place.weekdayOpen,
                            place.weekdayClose
                        )
                        val (weekendOpen, weekendClose) = Pair(
                            place.weekendOpen,
                            place.weekendClose
                        )

                        InfoRow(
                            label = stringResource(R.string.place_mon_fri),
                            value = stringResource(R.string.hours_format, weekdayOpen, weekdayClose)
                        )
                        InfoRow(
                            label = stringResource(R.string.place_sat),
                            value = stringResource(R.string.hours_format, weekendOpen, weekendClose)
                        )
                        InfoRow(
                            label = stringResource(R.string.place_price_level),
                            value = when (place.priceLevel) {
                                PriceLevel.Low -> stringResource(R.string.place_price_low)
                                PriceLevel.Medium -> stringResource(R.string.place_price_medium)
                                PriceLevel.High -> stringResource(R.string.place_price_high)
                            }
                        )
                        if (place.hasDisposableWare) {
                            Row {
                                Text(
                                    text = "${stringResource(R.string.disposable_ware)}:",
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.place_disposable_available),
                                    color = SuccessGreen
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onNavigateToMap(place.x, place.y) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.place_build_route))
                    }
                    Button(
                        onClick = { navController.navigate("neural_rating/${place.id}") },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = TsuBlue)
                    ) {
                        Text(stringResource(R.string.place_rate))
                    }
                }
            }

            if (place.menu.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.place_menu),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(place.menu) { menuItem ->
                    MenuItemCard(menuItem = menuItem)
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.place_menu_unavailable),
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun MenuItemCard(menuItem: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Text(
            text = menuItem,
            modifier = Modifier.padding(12.dp),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}