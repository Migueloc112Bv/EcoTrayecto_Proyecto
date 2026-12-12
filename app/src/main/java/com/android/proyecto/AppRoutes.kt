package com.android.proyecto

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

// Definición de las rutas principales del menú inferior
sealed class BottomNavItem(var title: String, var icon: ImageVector, var route: String) {
    object Inicio : BottomNavItem("Inicio", Icons.Default.Home, "inicio")
    object Historial : BottomNavItem("Historial", Icons.Default.DateRange, "historial")
    object Retos : BottomNavItem("Retos", Icons.Default.Star, "retos")
    object Ranking : BottomNavItem("Ranking", Icons.Default.EmojiEvents, "ranking")
    object Perfil : BottomNavItem("Perfil", Icons.Default.Person, "perfil")
}

// Rutas generales de la app
object AppRoutes {
    const val AUTH = "auth"
    const val REGISTRO = "registro"
    const val MAIN = "main" // Contenedor del Bottom Nav
    const val NUEVO_TRAYECTO = "nuevo_trayecto"
}
