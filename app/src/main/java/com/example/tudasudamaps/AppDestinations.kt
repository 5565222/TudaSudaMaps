package com.example.tudasudamaps

enum class AppDestinations(
    val label: String,
    val icon: Int,
) {
    HOME("Выбрать вид деятельности", R.drawable.ic_home),
    FAVORITES("Избранное", R.drawable.ic_favorite),
    PROFILE("Места списком", R.drawable.ic_account_box),
}