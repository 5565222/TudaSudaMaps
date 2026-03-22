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
    val openHour: Int,
    val closeHour: Int,
    val menu: List<String>,
    val priceLevel: PriceLevel = PriceLevel.Medium,
    val isFavorite: Boolean = false,
    val hasDisposableWare: Boolean = false
)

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
) {
}
