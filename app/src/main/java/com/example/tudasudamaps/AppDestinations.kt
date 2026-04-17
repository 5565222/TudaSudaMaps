package com.example.tudasudamaps

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

enum class AppDestinations(
    val labelResId: Int,
    val icon: Int,
) {
    HOME(R.string.nav_home, R.drawable.ic_home),
    FAVORITES(R.string.nav_favorites, R.drawable.ic_favorite),
    PROFILE(R.string.nav_profile, R.drawable.ic_account_box);

    val label: String
        @Composable
        get() = stringResource(labelResId)
}