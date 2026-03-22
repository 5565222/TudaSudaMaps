package com.example.tudasudamaps

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import com.example.tudasudamaps.navigation.AppNavigation
import com.example.tudasudamaps.state.rememberAppState
import com.example.tudasudamaps.ui.theme.favorites.FavoritesScreen
import com.example.tudasudamaps.ui.theme.profile.ProfileScreen

@Composable
fun TudaSudaMapsApp() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }
    val appState = rememberAppState()

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach { destination ->
                item(
                    icon = {
                        Icon(
                            painterResource(destination.icon),
                            contentDescription = destination.label
                        )
                    },
                    label = { Text(destination.label) },
                    selected = destination == currentDestination,
                    onClick = { currentDestination = destination }
                )
            }
        }
    ) {
        when (currentDestination) {
            AppDestinations.HOME -> AppNavigation(appState = appState)
            AppDestinations.FAVORITES -> FavoritesScreen(appState = appState)
            AppDestinations.PROFILE -> ProfileScreen()
        }
    }
}