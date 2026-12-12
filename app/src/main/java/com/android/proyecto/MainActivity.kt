package com.android.proyecto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.android.proyecto.dblocal.EcoTrayectoDatabase
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.screens.AuthScreen
import com.android.proyecto.screens.NuevoTrayectoScreen
import com.android.proyecto.screens.RegistroScreen
import com.android.proyecto.ui.theme.CustomTheme
import com.android.proyecto.viewmodels.AppViewModelFactory
import com.android.proyecto.viewmodels.AuthViewModel
import com.android.proyecto.viewmodels.PerfilViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // 1. Inicializar Base de Datos Local (Room)
        val database = EcoTrayectoDatabase.getDatabase(applicationContext)
        val viajeDao = database.viajeDao()
        val usuarioDao = database.usuarioDao()
        val gamificacionDao = database.gamificacionDao()

        // 2. Inicializar Repositorio de Autenticación con el DAO de Usuarios
        val authRepository = AuthRepository(usuarioDao = usuarioDao, gamificacionDao = gamificacionDao)

        // 3. Crear el Factory para inyectar dependencias
        val viewModelFactory = AppViewModelFactory(viajeDao, gamificacionDao, authRepository, applicationContext)

        // Comprobar si ya hay sesión para decidir la pantalla inicial
        val startRoute = if (authRepository.currentUser != null || authRepository.currentUserId != null) "main" else "auth"

        setContent {
            val perfilViewModel: PerfilViewModel = viewModel(factory = viewModelFactory)
            val isDarkMode by perfilViewModel.isDarkMode.collectAsState()

            CustomTheme(darkTheme = isDarkMode) {
                AppNavigation(
                    factory = viewModelFactory,
                    startDestination = startRoute,
                    perfilViewModel = perfilViewModel
                )
            }
        }
    }
}

@Composable
fun AppNavigation(
    factory: AppViewModelFactory,
    startDestination: String,
    perfilViewModel: PerfilViewModel
) {
    val rootNavController = rememberNavController()

    NavHost(navController = rootNavController, startDestination = startDestination) {

        // Pantalla de Autenticación (Login)
        composable("auth") {
            val authViewModel: AuthViewModel = viewModel(factory = factory)
            AuthScreen(
                viewModel = authViewModel,
                onNavigateToMain = {
                    rootNavController.navigate("main") {
                        popUpTo("auth") { inclusive = true }
                    }
                },
                onNavigateToRegistro = {
                    rootNavController.navigate("registro")
                }
            )
        }

        // Pantalla de Registro (Crear Nuevo Perfil)
        composable("registro") {
            val authViewModel: AuthViewModel = viewModel(factory = factory)
            RegistroScreen(
                viewModel = authViewModel,
                onNavigateToMain = {
                    rootNavController.navigate("main") {
                        popUpTo("auth") { inclusive = true }
                    }
                },
                onNavigateBack = {
                    rootNavController.popBackStack()
                }
            )
        }

        // Contenedor Principal (Dashboard, Historial, Retos, Perfil)
        composable("main") {
            MainScaffold(
                rootNavController = rootNavController,
                factory = factory,
                perfilViewModel = perfilViewModel
            )
        }

        // Pantalla de Nuevo Trayecto (Oculta el Bottom Navigation)
        composable("nuevo_trayecto") {
            val viajeViewModel: ViajeViewModel = viewModel(factory = factory)
            NuevoTrayectoScreen(
                viewModel = viajeViewModel,
                perfilViewModel = perfilViewModel,
                onNavigateBack = { rootNavController.popBackStack() }
            )
        }
    }
}
