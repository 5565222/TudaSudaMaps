package com.example.tudasudamaps

enum class AppDestinations(
    val label: String,
    val icon: Int,
) {
    HOME("Главная", R.drawable.ic_home),
    FAVORITES("Избранное", R.drawable.ic_favorite),
    PROFILE("Профиль", R.drawable.ic_account_box),
}