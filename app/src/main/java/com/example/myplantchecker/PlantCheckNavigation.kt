package com.example.myplantchecker

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private const val ADD_PLANT = "add_plant"

private enum class Tab(val route: String, @param:StringRes val label: Int, val icon: ImageVector) {
    Home("home", R.string.home, Icons.Outlined.Home),
    Plants("plants", R.string.my_plants, Icons.AutoMirrored.Outlined.List),
    Settings("settings", R.string.settings, Icons.Outlined.Settings)
}

@Composable
fun PlantCheckNavigation(createPlantModel: () -> PlantViewModel) {
    val navController = rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()

    val openPlant: (Long) -> Unit = { id ->
        navController.navigate("plant/$id") { launchSingleTop = true }
    }
    val addPlant: () -> Unit = { navController.navigate(ADD_PLANT) { launchSingleTop = true } }

    Scaffold(
        bottomBar = bottomBar@{
            if (Tab.entries.none { it.route == currentEntry?.destination?.route }) return@bottomBar
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.entries.forEach { tab ->
                    val selected = currentEntry?.destination?.route == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (!selected) {
                                navController.navigate(tab.route) {
                                    // Back from either secondary tab returns to Home.
                                    popUpTo(Tab.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.label)) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Home.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(Tab.Home.route) {
                val model = viewModel { createPlantModel() }
                val plants by model.dashboard.collectAsStateWithLifecycle(initialValue = null)
                HomeScreen(plants, addPlant, openPlant)
            }
            composable(Tab.Plants.route) {
                PlantListScreen(
                    model = viewModel { createPlantModel() },
                    onAdd = addPlant,
                    onPlantSelected = openPlant
                )
            }
            composable(
                route = "plant/{plantId}",
                arguments = listOf(navArgument("plantId") { type = NavType.LongType })
            ) { entry ->
                val id = requireNotNull(entry.arguments).getLong("plantId")
                PlantDetailsScreen(
                    model = viewModel { createPlantModel() },
                    plantId = id,
                    onCheckLight = { navController.navigate("plant/$id/light") { launchSingleTop = true } },
                    onCamera = { navController.navigate("plant/$id/camera") { launchSingleTop = true } },
                    onEdit = { navController.navigate("plant/$id/edit") { launchSingleTop = true } },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "plant/{plantId}/edit",
                arguments = listOf(navArgument("plantId") { type = NavType.LongType })
            ) { entry ->
                PlantFormScreen(
                    model = viewModel { createPlantModel() },
                    plantId = requireNotNull(entry.arguments).getLong("plantId"),
                    onClose = { navController.popBackStack() }
                )
            }
            composable(
                route = "plant/{plantId}/camera",
                arguments = listOf(navArgument("plantId") { type = NavType.LongType })
            ) { entry ->
                val id = requireNotNull(entry.arguments).getLong("plantId")
                CameraScreen(id) { navController.popBackStack() }
            }
            composable(
                route = "plant/{plantId}/light",
                arguments = listOf(navArgument("plantId") { type = NavType.LongType })
            ) { entry ->
                val id = requireNotNull(entry.arguments).getLong("plantId")
                LightCheckScreen(viewModel { createPlantModel() }, id) { navController.popBackStack() }
            }
            composable(ADD_PLANT) {
                PlantFormScreen(viewModel { createPlantModel() }) { navController.popBackStack() }
            }
            composable(Tab.Settings.route) {
                SettingsScreen()
            }
        }
    }
}
