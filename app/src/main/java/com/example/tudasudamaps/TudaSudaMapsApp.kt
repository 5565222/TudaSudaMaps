package com.example.tudasudamaps

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.navigation.compose.rememberNavController
import com.example.tudasudamaps.navigation.AppNavigation
import com.example.tudasudamaps.navigation.Routes
import com.example.tudasudamaps.state.rememberAppState
import com.example.tudasudamaps.ui.theme.profile.ProfileScreen

@Composable
fun TudaSudaMapsApp() {
    var showSplash by remember { mutableStateOf(true) }

    if (showSplash) {
        SplashScreen(onFinish = { showSplash = false })
    } else {
        MainAppContent()
    }
}

@Composable
private fun MainAppContent() {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }
    val appState = rememberAppState()
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppDestinations.entries.forEach { destination ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painterResource(destination.icon),
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) },
                        selected = destination == currentDestination,
                        onClick = {
                            currentDestination = destination
                            when (destination) {
                                AppDestinations.HOME -> navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.HOME) { inclusive = true }
                                }

                                AppDestinations.FAVORITES -> navController.navigate(Routes.FAVORITES) {
                                    popUpTo(Routes.FAVORITES) { inclusive = true }
                                }

                                AppDestinations.PROFILE -> {}
                            }
                        }
                    )
                }
            }
        }
    ) { paddingValues ->
        when (currentDestination) {
            AppDestinations.HOME -> AppNavigation(
                appState = appState,
                navController = navController,
                paddingValues = paddingValues
            )

            AppDestinations.FAVORITES -> AppNavigation(
                appState = appState,
                navController = navController,
                paddingValues = paddingValues
            )

            AppDestinations.PROFILE -> ProfileScreen(
                paddingValues = paddingValues
            )
        }
    }
}