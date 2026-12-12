package com.android.proyecto

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.android.proyecto.screens.*
import com.android.proyecto.viewmodels.AppViewModelFactory
import com.android.proyecto.viewmodels.AuthViewModel
import com.android.proyecto.viewmodels.GamificacionViewModel
import com.android.proyecto.viewmodels.HistorialViewModel
import com.android.proyecto.viewmodels.PerfilViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    rootNavController: NavHostController,
    factory: AppViewModelFactory,
    perfilViewModel: PerfilViewModel
) {
    val bottomNavController = rememberNavController()

    val bottomNavItems = listOf(
        BottomNavItem.Inicio,
        BottomNavItem.Historial,
        BottomNavItem.Retos,
        BottomNavItem.Ranking,
        BottomNavItem.Perfil
    )

    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                bottomNavItems.forEach { item ->
                    NavigationBarItem(
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(text = item.title) },
                        selected = currentRoute == item.route,
                        onClick = {
                            bottomNavController.navigate(item.route) {
                                popUpTo(bottomNavController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == BottomNavItem.Inicio.route) {
                FloatingActionButton(
                    // Navegamos usando el rootNavController para ocultar el menú inferior
                    onClick = { rootNavController.navigate("nuevo_trayecto") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Añadir Trayecto")
                }
            }
        }
    ) { paddingValues ->
        // Instanciamos los ViewModels usando el factory compartido
        val historialViewModel: HistorialViewModel = viewModel(factory = factory)
        val authViewModel: AuthViewModel = viewModel(factory = factory)
        val gamificacionViewModel: GamificacionViewModel = viewModel(factory = factory)
        val rankingViewModel: com.android.proyecto.viewmodels.RankingViewModel = viewModel(factory = factory)

        NavHost(
            navController = bottomNavController,
            startDestination = BottomNavItem.Inicio.route,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(BottomNavItem.Inicio.route) {
                InicioScreen(
                    viewModel = historialViewModel,
                    gamificacionViewModel = gamificacionViewModel,
                    perfilViewModel = perfilViewModel
                )
            }
            composable(BottomNavItem.Historial.route) {
                HistorialScreen(viewModel = historialViewModel)
            }
            composable(BottomNavItem.Retos.route) {
                RetosScreen(viewModel = gamificacionViewModel)
            }
            composable(BottomNavItem.Ranking.route) {
                RankingScreen(viewModel = rankingViewModel)
            }
            composable(BottomNavItem.Perfil.route) {
                PerfilScreen(
                    viewModel = historialViewModel,
                    perfilViewModel = perfilViewModel,
                    onCerrarSesion = {
                        authViewModel.cerrarSesion()
                        rootNavController.navigate("auth") {
                            popUpTo("main") { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
