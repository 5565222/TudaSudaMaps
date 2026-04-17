package com.example.tudasudamaps.models

data class MapPoint (
    val x: Int,
    val y: Int
)

enum class CellType{
    Walkable,
    Obstacle,
    Start,
    End,
    Path,
    Visited,
    Frontier
}

data class MapCell(
    val point: MapPoint,
    val type: CellType = CellType.Walkable
)

data class FoodPlace(
    val id: Int,
    val name: String,
    val x: Int,
    val y: Int,
    val weekdayOpen: Int,
    val weekdayClose: Int,
    val weekendOpen: Int,
    val weekendClose: Int,
    val menu: List<String>,
    val priceLevel: PriceLevel = PriceLevel.Medium,
    val isFavorite: Boolean = false,
    val hasDisposableWare: Boolean = false,
    val rating: Float = 0f,
    val ratingCount: Int = 0
) {
    fun getCurrentHours(): Pair<Int, Int> {
        val calendar = java.util.Calendar.getInstance()
        val dayOfWeek = calendar.get(java.util.Calendar.DAY_OF_WEEK)
        val isWeekend = dayOfWeek == java.util.Calendar.SATURDAY ||
                dayOfWeek == java.util.Calendar.SUNDAY

        return if (isWeekend) {
            Pair(weekendOpen, weekendClose)
        } else {
            Pair(weekdayOpen, weekdayClose)
        }
    }
}

enum class PriceLevel {
    Low,
    Medium,
    High
}

data class Landmark(
    val id: Int,
    val name: String,
    val x: Int,
    val y: Int,
    val description: String = "",
    val isSelected: Boolean = false
)

data class Coworking(
    val id: Int,
    val name: String,
    val x: Int,
    val y: Int,
    val capacity: Int,
    val comfort: Int,
    val isOpen: Boolean = true,
    val isFavorite: Boolean = false
)

data class FoodItem(
    val id: Int,
    val name: String,
    val price: Int,
    val idFoodPlace: List<Int>
)