package com.example.tudasudamaps.ui.theme.food

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tudasudamaps.R
import com.example.tudasudamaps.ml.GeneticIteration
import com.example.tudasudamaps.ml.GeneticTSP
import com.example.tudasudamaps.models.FoodItem
import com.example.tudasudamaps.models.FoodPlace
import com.example.tudasudamaps.models.PriceLevel
import com.example.tudasudamaps.state.AppState
import com.example.tudasudamaps.ui.theme.ErrorRed
import com.example.tudasudamaps.ui.theme.SuccessGreen
import com.example.tudasudamaps.ui.theme.TsuBlue
import com.example.tudasudamaps.ui.theme.TsuGold
import com.example.tudasudamaps.ui.theme.WarningOrange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class FoodScreenState { SELECT_FOOD, RUNNING, RESULT }

@Composable
fun FoodScreen(
    appState: AppState,
    onBack: () -> Unit,
    onNavigateToMap: (waypointsX: List<Int>, waypointsY: List<Int>) -> Unit = { _, _ -> }
) {
    var screenState by remember { mutableStateOf(FoodScreenState.SELECT_FOOD) }
    var currentIteration by remember { mutableStateOf<GeneticIteration?>(null) }
    var finalRoute by remember { mutableStateOf<List<FoodPlace>>(emptyList()) }
    var generation by remember { mutableIntStateOf(0) }
    val totalGenerations = 200

    LaunchedEffect(screenState) {
        if (screenState != FoodScreenState.RUNNING) return@LaunchedEffect
        val userPos = appState.userPosition
        val requiredPlaces = if (userPos != null)
            appState.nearestRequiredPlaces(userPos.x, userPos.y)
        else
            appState.requiredPlaces
        if (requiredPlaces.isEmpty()) {
            screenState = FoodScreenState.SELECT_FOOD
            return@LaunchedEffect
        }
        val result = withContext(Dispatchers.Default) {
            GeneticTSP.run(
                places = requiredPlaces,
                startPos = userPos,
                generations = totalGenerations,
                onIteration = { iter ->
                    currentIteration = iter
                    generation = iter.generation
                }
            )
        }
        finalRoute = result
        screenState = FoodScreenState.RESULT
    }

    Scaffold(
        topBar = {
            CustomTopAppBar(
                title = stringResource(R.string.food_title),
                navigationIcon = {
                    IconButton(onClick = {
                        when (screenState) {
                            FoodScreenState.SELECT_FOOD -> onBack()
                            else -> {
                                screenState = FoodScreenState.SELECT_FOOD
                                currentIteration = null
                                finalRoute = emptyList()
                                generation = 0
                            }
                        }
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        }
    ) { padding ->
        when (screenState) {
            FoodScreenState.SELECT_FOOD -> FoodSelectionContent(
                appState = appState,
                paddingValues = padding,
                onStartAlgorithm = { screenState = FoodScreenState.RUNNING }
            )

            FoodScreenState.RUNNING -> RunningContent(
                paddingValues = padding,
                iteration = currentIteration,
                generation = generation,
                totalGenerations = totalGenerations
            )

            FoodScreenState.RESULT -> ResultContent(
                paddingValues = padding,
                route = finalRoute,
                onReset = {
                    screenState = FoodScreenState.SELECT_FOOD
                    currentIteration = null
                    finalRoute = emptyList()
                    generation = 0
                },
                onShowOnMap = {
                    onNavigateToMap(finalRoute.map { it.x }, finalRoute.map { it.y })
                }
            )
        }
    }
}

@Composable
private fun CustomTopAppBar(
    title: String,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (navigationIcon != null) {
                navigationIcon()
                Spacer(modifier = Modifier.width(4.dp))
            }

            Text(
                text = title,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = if (navigationIcon == null) 16.dp else 0.dp),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            actions()
        }
    }
}

@Composable
private fun FoodSelectionContent(
    appState: AppState,
    paddingValues: PaddingValues,
    onStartAlgorithm: () -> Unit
) {
    val selectedIds = appState.selectedFoodIds
    val userPos = appState.userPosition
    val requiredPlaces = if (userPos != null)
        appState.nearestRequiredPlaces(userPos.x, userPos.y)
    else
        appState.requiredPlaces

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.food_select_dishes),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (userPos != null)
                    stringResource(R.string.food_route_from_location)
                else
                    stringResource(R.string.food_specify_location),
                fontSize = 13.sp,
                color = if (userPos != null) MaterialTheme.colorScheme.onSurfaceVariant
                else WarningOrange
            )
        }

        items(items = appState.foodItems, key = { it.id }) { foodItem ->
            FoodItemCard(
                item = foodItem,
                isSelected = foodItem.id in selectedIds,
                places = appState.places.filter { it.id in foodItem.idFoodPlace },
                onToggle = { appState.redactFoodItem(foodItem.id) }
            )
        }

        if (selectedIds.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.food_selected_places) +
                                    if (userPos != null) " ${stringResource(R.string.food_nearest_to_you)}" else ":",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 13.sp
                        )
                        requiredPlaces.forEach { place ->
                            Text(
                                text = "• ${place.name}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onStartAlgorithm,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TsuBlue)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.food_find_route))
                }
            }
        } else {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.food_select_at_least_one),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun FoodItemCard(
    item: FoodItem,
    isSelected: Boolean,
    places: List<FoodPlace>,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) TsuBlue else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onToggle() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name.replaceFirstChar { it.uppercase() },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (isSelected)
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else
                        MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "~${item.price} ${stringResource(R.string.rubles)}  •  ${
                        places.joinToString {
                            it.name.take(
                                12
                            )
                        }
                    }",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(TsuBlue, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RunningContent(
    paddingValues: PaddingValues,
    iteration: GeneticIteration?,
    generation: Int,
    totalGenerations: Int
) {
    val progress by animateFloatAsState(
        targetValue = if (totalGenerations > 0) generation.toFloat() / totalGenerations else 0f,
        label = "progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.food_genetic_algorithm),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "${stringResource(R.string.food_generation)} $generation / $totalGenerations",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = TsuBlue,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (iteration != null) {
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
                    Text(
                        text = stringResource(R.string.food_best_route, iteration.generation),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(iteration.bestRoute) { index, place ->
                            Box(
                                modifier = Modifier
                                    .background(TsuBlue, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${index + 1}. ${place.name.take(10)}",
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (index < iteration.bestRoute.size - 1) {
                                Text(
                                    "→",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${iteration.bestDistance.toInt()} ${stringResource(R.string.pixels_short)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TsuBlue
                            )
                            Text(
                                text = stringResource(R.string.food_distance),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "~${iteration.bestTime.toInt()} ${stringResource(R.string.minutes_short)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TsuBlue
                            )
                            Text(
                                text = stringResource(R.string.food_travel_time),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${iteration.bestRoute.size}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TsuBlue
                            )
                            Text(
                                text = stringResource(R.string.food_places_count),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultContent(
    paddingValues: PaddingValues,
    route: List<FoodPlace>,
    onReset: () -> Unit,
    onShowOnMap: () -> Unit
) {
    val totalDist = GeneticTSP.routeDistance(route)
    val totalTime = (totalDist * 0.85 / 1.4 / 60).toInt()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = TsuBlue)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.food_optimal_route_found),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.food_places_and_time, route.size, totalTime),
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            Button(
                onClick = onShowOnMap,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = TsuBlue)
            ) {
                Text(stringResource(R.string.food_show_on_map))
            }
        }

        item {
            Text(
                text = stringResource(R.string.food_visit_order),
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        itemsIndexed(route) { index, place ->
            val (openH, closeH) = place.getCurrentHours()
            val cal = java.util.Calendar.getInstance()
            val nowH = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val isOpen = closeH != 0 && nowH >= openH && nowH < closeH
            val closeSoon = isOpen && (closeH - nowH) <= 1
            val isLast = index == route.size - 1

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        !isOpen -> MaterialTheme.colorScheme.errorContainer
                        closeSoon -> Color(0xFFFFF3E0)
                        else -> MaterialTheme.colorScheme.surface
                    }
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(if (isLast) SuccessGreen else TsuBlue, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = place.name,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = when (place.priceLevel) {
                                    PriceLevel.Low -> stringResource(R.string.rubles)
                                    PriceLevel.Medium -> stringResource(R.string.rubles_two)
                                    PriceLevel.High -> stringResource(R.string.rubles_three)
                                },
                                fontSize = 11.sp,
                                color = TsuGold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (closeH == 0) stringResource(R.string.food_closed_today) else "${openH}:00–${closeH}:00",
                                fontSize = 11.sp,
                                color = when {
                                    !isOpen -> ErrorRed
                                    closeSoon -> WarningOrange
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (closeSoon) {
                            Text(
                                text = stringResource(R.string.food_closing_soon),
                                fontSize = 10.sp,
                                color = WarningOrange,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (!isOpen) {
                            Text(
                                text = stringResource(R.string.food_closed_today),
                                fontSize = 10.sp,
                                color = ErrorRed
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.food_taken_into_account),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = stringResource(R.string.food_nearest_places_item),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = stringResource(R.string.food_euclidean_distance_item),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = stringResource(R.string.food_working_hours_item),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = stringResource(R.string.food_walking_speed_item),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        item {
            OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.food_choose_other))
            }
        }
    }
}