package com.android.proyecto.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.proyecto.dblocal.InsigniaEntity
import com.android.proyecto.dblocal.RetoEntity
import com.android.proyecto.screens.components.PlantyWidget
import com.android.proyecto.viewmodels.GamificacionViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RetosScreen(
    viewModel: GamificacionViewModel? = null
) {
    val estadoGamificacion = viewModel?.estadoGamificacion?.collectAsState()?.value
    val retos = viewModel?.retos?.collectAsState()?.value ?: emptyList()
    val insignias = viewModel?.insignias?.collectAsState()?.value ?: emptyList()

    val nombreMascota = estadoGamificacion?.nombreMascota ?: "Planty"
    val escalaPlanta = estadoGamificacion?.tamanoPlantaEscala ?: 1.0f
    val saludPlanta = estadoGamificacion?.saludPlanta ?: 100
    val nivel = estadoGamificacion?.nivel ?: 1
    val puntosXP = estadoGamificacion?.puntosXP ?: 0
    val nombreNivel = viewModel?.obtenerNombreNivel(nivel) ?: "Nivel 1: Semilla Verde"

    // Diálogos de detalle
    var insigniaSeleccionada by remember { mutableStateOf<InsigniaEntity?>(null) }
    var retoSeleccionado by remember { mutableStateOf<RetoEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Título de la Pantalla
        item {
            Text(
                text = "Retos y Gamificación",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Widget de Mascota Virtual "Planty la Maceta"
        item {
            PlantyWidget(
                nombreMascota = nombreMascota,
                escala = escalaPlanta,
                salud = saludPlanta,
                nivel = nivel,
                nombreNivel = nombreNivel,
                puntosXP = puntosXP,
                compacto = false
            )
        }

        // Sección de Retos Semanales
        item {
            Text(
                text = "Retos Semanales",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (retos.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Cargando retos semanales...",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        } else {
            items(retos, key = { it.id }) { reto ->
                TarjetaReto(
                    reto = reto,
                    onClick = { retoSeleccionado = reto }
                )
            }
        }

        // Sección de Insignias y Logros
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Insignias y Logros",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            val unloackedCount = insignias.count { it.desbloqueada }
            Text(
                text = "Desbloqueadas: $unloackedCount / ${insignias.size}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }

        item {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
            ) {
                items(insignias, key = { it.id }) { insignia ->
                    TarjetaInsignia(
                        insignia = insignia,
                        onClick = { insigniaSeleccionada = insignia }
                    )
                }
            }
        }
    }

    // --- DIÁLOGOS DE DETALLE DE INSIGNIAS Y RETOS ---

    // Diálogo de Detalle de Insignia
    insigniaSeleccionada?.let { insignia ->
        val icono = when (insignia.iconoNombre) {
            "PedalBike" -> Icons.Default.PedalBike
            "Subway" -> Icons.Default.Subway
            "DirectionsRun" -> Icons.Default.DirectionsRun
            "Park" -> Icons.Default.Park
            else -> Icons.Default.Eco
        }

        AlertDialog(
            onDismissRequest = { insigniaSeleccionada = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (insignia.desbloqueada) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icono,
                            contentDescription = insignia.nombre,
                            tint = if (insignia.desbloqueada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(text = insignia.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (insignia.desbloqueada) "¡Insignia Desbloqueada! 🎉" else "Insignia Bloqueada 🔒",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (insignia.desbloqueada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                }
            },
            text = {
                Column {
                    Text(text = "Cómo obtener esta insignia:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = insignia.descripcion, style = MaterialTheme.typography.bodyMedium)

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Recompensa:", style = MaterialTheme.typography.labelMedium)
                        Text(text = "+${insignia.puntosOtorgados} XP", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    if (insignia.desbloqueada && insignia.fechaDesbloqueo != null) {
                        val fechaStr = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(insignia.fechaDesbloqueo))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Obtenida el: $fechaStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { insigniaSeleccionada = null }) {
                    Text("Entendido")
                }
            }
        )
    }

    // Diálogo de Detalle de Reto Semanal
    retoSeleccionado?.let { reto ->
        val esCompletado = reto.estado == "COMPLETADO"
        val esFallido = reto.estado == "FALLIDO"

        AlertDialog(
            onDismissRequest = { retoSeleccionado = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = reto.titulo,
                        tint = if (esCompletado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = reto.titulo, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(text = "Descripción del reto:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = reto.descripcion, style = MaterialTheme.typography.bodyMedium)

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Progreso actual:", style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = String.format(Locale.getDefault(), "%.1f / %.1f km", reto.progresoActual, reto.meta),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Recompensa:", style = MaterialTheme.typography.labelMedium)
                        Text(text = "+${reto.puntosRecompensa} XP", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when {
                            esCompletado -> "Estado: ¡Completado con éxito! 🎉"
                            esFallido -> "Estado: Expirado ❌"
                            else -> "Estado: En progreso durante la semana"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (esCompletado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
            },
            confirmButton = {
                Button(onClick = { retoSeleccionado = null }) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@Composable
fun TarjetaReto(
    reto: RetoEntity,
    onClick: () -> Unit = {}
) {
    val progresoNormalizado = (reto.progresoActual / reto.meta).toFloat().coerceIn(0f, 1f)
    val esCompletado = reto.estado == "COMPLETADO"
    val esFallido = reto.estado == "FALLIDO"

    val colorTarjeta = when {
        esCompletado -> MaterialTheme.colorScheme.primaryContainer
        esFallido -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val iconoTransporte = when (reto.tipoMedio) {
        "Bici" -> Icons.Default.PedalBike
        "Metro", "Autobús" -> Icons.Default.Subway
        "A pie" -> Icons.Default.DirectionsRun
        else -> Icons.Default.Eco
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = colorTarjeta),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = iconoTransporte,
                        contentDescription = reto.titulo,
                        tint = if (esCompletado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = reto.titulo,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (esCompletado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "+${reto.puntosRecompensa} XP",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        color = if (esCompletado) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = reto.descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(
                        Locale.getDefault(),
                        "%.1f / %.1f km",
                        reto.progresoActual,
                        reto.meta
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        esCompletado -> "¡Completado! 🎉"
                        esFallido -> "Expirado ❌"
                        else -> "En progreso"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (esCompletado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            LinearProgressIndicator(
                progress = { progresoNormalizado },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = if (esCompletado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
fun TarjetaInsignia(
    insignia: InsigniaEntity,
    onClick: () -> Unit = {}
) {
    val icono = when (insignia.iconoNombre) {
        "PedalBike" -> Icons.Default.PedalBike
        "Subway" -> Icons.Default.Subway
        "DirectionsRun" -> Icons.Default.DirectionsRun
        "Park" -> Icons.Default.Park
        else -> Icons.Default.Eco
    }

    val colorFondo = if (insignia.desbloqueada) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    val colorIcono = if (insignia.desbloqueada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = colorFondo),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp).fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icono,
                contentDescription = insignia.nombre,
                tint = colorIcono,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = insignia.nombre,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (insignia.desbloqueada) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.outline,
                maxLines = 1
            )
            Text(
                text = if (insignia.desbloqueada) "+${insignia.puntosOtorgados} XP" else "Bloqueada",
                fontSize = 9.sp,
                color = if (insignia.desbloqueada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        }
    }
}
