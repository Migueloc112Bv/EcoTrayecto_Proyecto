package com.android.proyecto.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = VerdePrincipalClaro,
    onPrimary = VerdeSobrePrincipalClaro,
    primaryContainer = VerdeContenedorPrincipalClaro,
    onPrimaryContainer = SobreContenedorPrincipalClaro,

    secondary = VerdeSecundarioClaro,
    secondaryContainer = VerdeContenedorSecundarioClaro,
    onSecondaryContainer = SobreContenedorSecundarioClaro,

    background = FondoClaro,
    onBackground = SobreFondoClaro,
    surface = SuperficieClara,
    onSurface = SobreFondoClaro,
    surfaceVariant = SuperficieVarianteClara
)

private val DarkColorScheme = darkColorScheme(
    primary = VerdePrincipalOscuro,
    onPrimary = VerdeSobrePrincipalOscuro,
    primaryContainer = VerdeContenedorPrincipalOscuro,
    onPrimaryContainer = SobreContenedorPrincipalOscuro,

    secondary = VerdeSecundarioOscuro,
    secondaryContainer = VerdeContenedorSecundarioOscuro,
    onSecondaryContainer = SobreContenedorSecundarioOscuro,

    background = FondoOscuro,
    onBackground = SobreFondoOscuro,
    surface = SuperficieOscura,
    onSurface = SobreFondoOscuro,
    surfaceVariant = SuperficieVarianteOscura
)

@Composable
fun CustomTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Los colores dinámicos (Android 12+) adaptan la app al fondo de pantalla del usuario.
    // Para forzar que tu app SIEMPRE use tu paleta verde, ponlo en 'false'
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb() // Pinta la barra de notificaciones del color de fondo
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        // typography = Typography, // Descomenta si defines tipografías personalizadas
        content = content
    )
}