package com.android.proyecto.screens.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PlantyWidget(
    nombreMascota: String = "Planty",
    escala: Float,
    salud: Int,
    nivel: Int,
    nombreNivel: String,
    puntosXP: Int,
    compacto: Boolean = false
) {
    // Animación de crecimiento / encogimiento suave
    val escalaAnimada by animateFloatAsState(
        targetValue = escala.coerceIn(0.5f, 2.0f),
        animationSpec = tween(durationMillis = 800),
        label = "PlantyScale"
    )

    // Color de salud (Verde saludable vs verdoso triste)
    val colorPlanta = if (salud > 50) Color(0xFF2E7D32) else Color(0xFF8D6E63)
    val expresion = if (salud > 50) "🌱 $nombreMascota está feliz" else "🥀 $nombreMascota necesita cuidados"
    val tituloPlanta = if (nombreMascota.equals("Planty", ignoreCase = true)) "Planty la Maceta" else "$nombreMascota la Maceta"

    if (compacto) {
        // Modo compacto para InicioScreen
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getIconoPorNivel(nivel),
                        contentDescription = tituloPlanta,
                        tint = colorPlanta,
                        modifier = Modifier
                            .size(32.dp)
                            .graphicsLayer(scaleX = escalaAnimada, scaleY = escalaAnimada)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = tituloPlanta, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                    Text(text = "$expresion • $puntosXP XP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Niv. $nivel",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 12.sp
                    )
                }
            }
        }
    } else {
        // Modo completo para RetosScreen
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Mascota Virtual",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = tituloPlanta,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Contenedor gráfico animado de Planty
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = getIconoPorNivel(nivel),
                        contentDescription = tituloPlanta,
                        tint = colorPlanta,
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer(scaleX = escalaAnimada, scaleY = escalaAnimada)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = expresion,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = nombreNivel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Barra de Salud de Planty
                Row(
                    modifier = Modifier.fillMaxWidth(0.8f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Salud: $salud%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    Text(text = "XP: $puntosXP", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                LinearProgressIndicator(
                    progress = { (salud / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (salud > 50) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    trackColor = MaterialTheme.colorScheme.surface
                )
            }
        }
    }
}

private fun getIconoPorNivel(nivel: Int) = when (nivel) {
    1 -> Icons.Default.Spa // Semilla / Brote
    2 -> Icons.Default.LocalFlorist // Brote joven
    3 -> Icons.Default.Park // Planta frondosa
    4 -> Icons.Default.LocalFlorist // Planta floreciente
    else -> Icons.Default.EmojiEvents // Árbol Guardián
}
