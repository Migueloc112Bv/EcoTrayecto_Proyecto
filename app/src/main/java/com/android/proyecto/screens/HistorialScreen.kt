package com.android.proyecto.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.proyecto.dblocal.ViajeEntity
import com.android.proyecto.viewmodels.HistorialViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(viewModel: HistorialViewModel) {
    val historial by viewModel.historialViajesFiltrado.collectAsState()
    val filtroPeriodo by viewModel.filtroPeriodo.collectAsState()
    val filtroTransporte by viewModel.filtroTransporte.collectAsState()

    val totalViajes = remember(historial) { historial.size }
    val distanciaTotal = remember(historial) { historial.sumOf { it.distanciaKm } }
    val emisionesTotales = remember(historial) { historial.sumOf { it.emisionesCO2Kg } }

    var viajeAEditar by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<ViajeEntity?>(null) }
    var nuevaDistanciaText by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var nuevoTiempoText by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text("Tu Historial", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(12.dp))

        // Filtros por Período y Medio de Transporte (RF11)
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = filtroPeriodo == "TODOS",
                    onClick = { viewModel.cambiarFiltroPeriodo("TODOS") },
                    label = { Text("Todo") }
                )
            }
            item {
                FilterChip(
                    selected = filtroPeriodo == "SEMANA",
                    onClick = { viewModel.cambiarFiltroPeriodo("SEMANA") },
                    label = { Text("Esta Semana") }
                )
            }
            item {
                FilterChip(
                    selected = filtroPeriodo == "MES",
                    onClick = { viewModel.cambiarFiltroPeriodo("MES") },
                    label = { Text("Este Mes") }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf("TODOS", "Auto", "Transporte Público", "Bici", "A pie").forEach { medio ->
                item {
                    FilterChip(
                        selected = filtroTransporte == medio,
                        onClick = { viewModel.cambiarFiltroTransporte(medio) },
                        label = { Text(if (medio == "TODOS") "Todos los vehículos" else medio) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tarjeta Resumen Analítico de Rendimiento
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Resumen de Movilidad",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "$totalViajes", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(text = "Viajes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(Locale.getDefault(), "%.1f km", distanciaTotal),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = "Distancia", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(Locale.getDefault(), "%.1f kg", emisionesTotales),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(text = "CO2 Total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Desglose de Viajes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        // Lista dinámica optimizada con keying
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (historial.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.DirectionsRun, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No se encontraron viajes con los filtros seleccionados.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            } else {
                items(historial, key = { it.id }) { viaje ->
                    TarjetaViaje(
                        viaje = viaje,
                        onDelete = { viewModel.eliminarViaje(viaje) },
                        onEdit = {
                            viajeAEditar = viaje
                            nuevaDistanciaText = viaje.distanciaKm.toString()
                            nuevoTiempoText = viaje.tiempoEstimadoMin.toString()
                        }
                    )
                }
            }
        }
    }

    // Diálogo de Edición de Viaje (RF11)
    viajeAEditar?.let { viaje ->
        AlertDialog(
            onDismissRequest = { viajeAEditar = null },
            title = { Text("Editar Trayecto (${viaje.medioTransporte})") },
            text = {
                Column {
                    OutlinedTextField(
                        value = nuevaDistanciaText,
                        onValueChange = { nuevaDistanciaText = it },
                        label = { Text("Distancia (km)") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = nuevoTiempoText,
                        onValueChange = { nuevoTiempoText = it },
                        label = { Text("Tiempo estimado (min)") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val dist = nuevaDistanciaText.toDoubleOrNull()
                    val tiempo = nuevoTiempoText.toIntOrNull()
                    if (dist != null && tiempo != null && dist > 0 && tiempo > 0) {
                        viewModel.actualizarViaje(viaje, dist, tiempo)
                        viajeAEditar = null
                    }
                }) {
                    Text("Guardar Cambios")
                }
            },
            dismissButton = {
                TextButton(onClick = { viajeAEditar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// COMPONENTE REUTILIZABLE para las tarjetas de las listas
@Composable
fun TarjetaViaje(
    viaje: ViajeEntity,
    onDelete: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null
) {
    val icono = when (viaje.medioTransporte) {
        "Auto" -> Icons.Default.DirectionsCar
        "Autobús" -> Icons.Default.DirectionsTransit
        "Metro" -> Icons.Default.Subway
        "Bici" -> Icons.Default.PedalBike
        else -> Icons.Default.DirectionsRun
    }

    val fechaString = remember(viaje.fechaRegistro) {
        val formatoFecha = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        formatoFecha.format(Date(viaje.fechaRegistro))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icono, contentDescription = viaje.medioTransporte, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = viaje.medioTransporte, fontWeight = FontWeight.Bold)
                Text(text = "${String.format(Locale.getDefault(), "%.2f", viaje.emisionesCO2Kg)} kg CO2", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = "${viaje.distanciaKm} km (${viaje.tiempoEstimadoMin} min)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                Text(text = fechaString, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
            if (onEdit != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar viaje",
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }
            if (onDelete != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Eliminar viaje",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
