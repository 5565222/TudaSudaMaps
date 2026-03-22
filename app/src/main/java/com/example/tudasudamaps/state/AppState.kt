package com.example.tudasudamaps.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.tudasudamaps.models.Coworking
import com.example.tudasudamaps.models.FoodItem
import com.example.tudasudamaps.models.FoodPlace
import com.example.tudasudamaps.models.Landmark
import com.example.tudasudamaps.models.MapPoint
import com.example.tudasudamaps.models.PriceLevel


class AppState (
    initialPlaces: List<FoodPlace>,
    initialLandmarks: List<Landmark>,
    initialCoworkings: List<Coworking>,
    initialFoodItems: List<FoodItem>
){
    var places by mutableStateOf(initialPlaces)
        private set
    var landmarks by mutableStateOf(initialLandmarks)
        private set
    var coworkings by mutableStateOf(initialCoworkings)
        private set
    var foodItems by mutableStateOf(initialFoodItems)
        private set
    var userPosition by mutableStateOf<MapPoint?>(null)
        private set
    var searchQuery by mutableStateOf("")
        private set
    var selectedFoodIds by mutableStateOf<Set<Int>>(emptySet())
        private set
    var studentsCount by mutableStateOf(1)
        private set

    fun redactFavorite(placeId: Int) {
        places = places.map { place ->
            if (place.id == placeId)
                place.copy(isFavorite = !place.isFavorite)
            else place
        }
    }
    fun redactLandmark(landmarkId: Int) {
        landmarks = landmarks.map { landmark ->
            if (landmark.id == landmarkId)
                landmark.copy(isSelected = !landmark.isSelected)
            else landmark
        }
    }
    fun redactFoodItem(foodId: Int) {
        selectedFoodIds = if (foodId in selectedFoodIds)
            selectedFoodIds - foodId
        else selectedFoodIds + foodId
    }

    fun updateUserPosition(position: MapPoint) {
        userPosition = position
    }
    fun updateSearchQuery(query: String) {
        searchQuery = query
    }
    fun updateStudentsCount(count: Int) {
        studentsCount = count.coerceAtLeast(1)
    }

    val favoritePlaces: List<FoodPlace>
        get() = places.filter { it.isFavorite }
    val filteredPlaces: List<FoodPlace>
        get() = if (searchQuery.isEmpty()) places
        else places.filter { it.name.contains(searchQuery, ignoreCase = true) }

    val selectedFoodItems: List<FoodItem>
        get() = foodItems.filter { it.id in selectedFoodIds }
    val selectedLandmarks: List<Landmark>
        get() = landmarks.filter { it.isSelected }

    val requiredPlaces: List<FoodPlace>
        get() {
            val requiredPlaceIds = selectedFoodItems
                .flatMap { it.idFoodPlace }
                .toSet()
            return places.filter { it.id in requiredPlaceIds }
        }
}

fun createAppState() = AppState(
    initialPlaces = listOf(
        FoodPlace(
            id = 1,
            name = "Сибирские блины",
            x = 10,
            y = 10,
            openHour = 9,
            closeHour = 20,
            menu = listOf("Блины", "Выпечка", "Чай"),
            priceLevel = PriceLevel.Low
        )
    ),
    initialLandmarks = listOf(
        Landmark(1, "Главный корпус ТГУ", 15, 10, "Основное здание университета")
    ),
    initialCoworkings = listOf(
        Coworking(1, "Читальный зал библиотеки", 20, 8, capacity = 50, comfort = 9)
    ),
    initialFoodItems = listOf(
        FoodItem(1, "блины", price = 200, idFoodPlace = listOf(1))
    )
)

@Composable
fun rememberAppState(): AppState{
    return remember{createAppState()}
}
