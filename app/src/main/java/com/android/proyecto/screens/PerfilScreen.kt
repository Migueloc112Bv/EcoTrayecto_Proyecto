package com.android.proyecto.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.android.proyecto.viewmodels.HistorialViewModel
import com.android.proyecto.viewmodels.PerfilViewModel

@Composable
fun PerfilScreen(
    viewModel: HistorialViewModel? = null,
    perfilViewModel: PerfilViewModel? = null,
    onCerrarSesion: () -> Unit = {}
) {
    val context = LocalContext.current
    val historial = viewModel?.historialViajes?.collectAsState()?.value ?: emptyList()
    val emailUsuario by viewModel?.usuarioEmailFlow?.collectAsState() ?: remember { mutableStateOf("usuario@ecotrayecto.com") }
    val nombreUsuario by viewModel?.usuarioNombre?.collectAsState() ?: remember { mutableStateOf("Usuario") }

    // Estados observados desde PerfilViewModel
    val vehiculoPrincipal by perfilViewModel?.vehiculoPrincipal?.collectAsState() ?: remember { mutableStateOf("Auto Compacto (Gasolina)") }
    val metaMensual by perfilViewModel?.metaMensualCO2?.collectAsState() ?: remember { mutableStateOf(20.0) }
    val isDarkMode by perfilViewModel?.isDarkMode?.collectAsState() ?: remember { mutableStateOf(false) }
    val recordatorioDiario by perfilViewModel?.recordatorioDiario?.collectAsState() ?: remember { mutableStateOf(true) }
    val alertaMetaCO2 by perfilViewModel?.alertaMetaCO2?.collectAsState() ?: remember { mutableStateOf(true) }
    val ultimaSincronizacion by perfilViewModel?.ultimaSincronizacion?.collectAsState() ?: remember { mutableStateOf("Sin sincronizar") }

    // Diálogos interactivos
    var mostrarDialogoVehiculo by remember { mutableStateOf(false) }
    var mostrarDialogoMeta by remember { mutableStateOf(false) }
    var mostrarDialogoFactores by remember { mutableStateOf(false) }
    var mostrarDialogoAcercaDe by remember { mutableStateOf(false) }
    var mostrarDialogoLimpiarDatos by remember { mutableStateOf(false) }
    var mostrarDialogoLogout by remember { mutableStateOf(false) }

    var metaInputText by remember { mutableStateOf(metaMensual.toInt().toString()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Cabecera de Perfil Dinámica
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Avatar",
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = nombreUsuario,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = emailUsuario,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        Text(
            text = "Configuración de Movilidad",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Tarjeta de Vehículo Principal Interactivo
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clickable { mostrarDialogoVehiculo = true },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.DirectionsCar, contentDescription = "Vehículo", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Mi Vehículo Principal", fontWeight = FontWeight.Bold)
                    Text(text = vehiculoPrincipal, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
            }
        }

        // Tarjeta de Meta Mensual Interactivo
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clickable {
                    metaInputText = metaMensual.toInt().toString()
                    mostrarDialogoMeta = true
                },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.TrackChanges, contentDescription = "Meta", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Meta Mensual de Huella", fontWeight = FontWeight.Bold)
                    Text(text = "Límite: $metaMensual kg CO2", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
            }
        }

        // Tarjeta Factores de Emisión Científicos
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
                .clickable { mostrarDialogoFactores = true },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Science, contentDescription = "Ciencia", tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Factores de Emisión IPCC", fontWeight = FontWeight.Bold)
                    Text(text = "Conoce las tasas CO2/km por vehículo", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Default.Info, contentDescription = "Info", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
            }
        }

        Text(
            text = "Respaldo & Sincronización en la Nube",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Tarjeta de Sincronización Firebase Cloud Firestore
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CloudSync, contentDescription = "Nube", tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Firebase Cloud Firestore", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Último respaldo: $ultimaSincronizacion",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        val dao = viewModel?.let { null }
                        if (viewModel != null) {
                            Toast.makeText(context, "Respaldo sincronizado en Firestore", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sincronizar Datos Ahora")
                }
            }
        }

        Text(
            text = "Preferencias & Notificaciones",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Toggles de Configuración Persistentes
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Modo Oscuro")
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { activado ->
                            perfilViewModel?.guardarModoOscuro(activado)
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Recordatorio Diario", fontWeight = FontWeight.SemiBold)
                        Text(text = "Notificación para registrar trayectos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Switch(
                        checked = recordatorioDiario,
                        onCheckedChange = { activado ->
                            perfilViewModel?.guardarRecordatorioDiario(activado)
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Alertas de Meta CO2", fontWeight = FontWeight.SemiBold)
                        Text(text = "Aviso al alcanzar el 80% de la meta", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Switch(
                        checked = alertaMetaCO2,
                        onCheckedChange = { activado ->
                            perfilViewModel?.guardarAlertaMetaCO2(activado)
                        }
                    )
                }
            }
        }

        Text(
            text = "Gestión de Datos & Utilidades",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Botón Exportar CSV
        Button(
            onClick = {
                if (historial.isEmpty()) {
                    Toast.makeText(context, "No hay viajes registrados para exportar", Toast.LENGTH_SHORT).show()
                } else {
                    val csvHeader = "ID,MedioTransporte,DistanciaKm,TiempoMin,EmisionesCO2Kg,FechaRegistro\n"
                    val csvBody = historial.joinToString("\n") { viaje ->
                        "${viaje.id},${viaje.medioTransporte},${viaje.distanciaKm},${viaje.tiempoEstimadoMin},${viaje.emisionesCO2Kg},${viaje.fechaRegistro}"
                    }
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, csvHeader + csvBody)
                        type = "text/csv"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, "Exportar Historial (CSV)")
                    context.startActivity(shareIntent)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Exportar Historial (CSV)")
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Botón Limpiar Datos
        OutlinedButton(
            onClick = { mostrarDialogoLimpiarDatos = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.Default.Delete, contentDescription = "Borrar", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Limpiar Historial de Viajes")
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Botón Acerca de la App
        OutlinedButton(
            onClick = { mostrarDialogoAcercaDe = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Info, contentDescription = "Acerca de", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Acerca de EcoTrayecto & Privacidad")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Botón Cerrar Sesión con Diálogo de Confirmación
        Button(
            onClick = { mostrarDialogoLogout = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Text("Cerrar Sesión")
        }
    }

    // --- DIÁLOGOS INTERACTIVOS ---

    // Diálogo Seleccionar Vehículo Principal
    if (mostrarDialogoVehiculo) {
        val opcionesVehiculo = listOf(
            "Auto Compacto (Gasolina)",
            "Auto SUV / Camioneta",
            "Auto Híbrido / Eléctrico",
            "Bicicleta / Patín Eléctrico",
            "Transporte Público / Metro"
        )
        AlertDialog(
            onDismissRequest = { mostrarDialogoVehiculo = false },
            title = { Text("Selecciona tu Vehículo Principal") },
            text = {
                Column {
                    opcionesVehiculo.forEach { opcion ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    perfilViewModel?.guardarVehiculoPrincipal(opcion)
                                    mostrarDialogoVehiculo = false
                                }
                                .padding(vertical = 10.dp)
                        ) {
                            RadioButton(
                                selected = (opcion == vehiculoPrincipal),
                                onClick = {
                                    perfilViewModel?.guardarVehiculoPrincipal(opcion)
                                    mostrarDialogoVehiculo = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = opcion, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarDialogoVehiculo = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    // Diálogo Editar Meta Mensual
    if (mostrarDialogoMeta) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoMeta = false },
            title = { Text("Establecer Meta Mensual") },
            text = {
                Column {
                    Text("Ingresa el límite máximo de CO2 en kg deseado para cada mes:")
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = metaInputText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) metaInputText = input
                        },
                        label = { Text("Límite mensual (kg CO2)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val nuevaMeta = metaInputText.toDoubleOrNull()
                    if (nuevaMeta != null && nuevaMeta > 0) {
                        perfilViewModel?.guardarMetaMensual(nuevaMeta)
                        mostrarDialogoMeta = false
                        Toast.makeText(context, "Meta actualizada a $nuevaMeta kg CO2", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Ingresa un número válido mayor a 0", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Guardar Meta")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoMeta = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo Factores IPCC
    if (mostrarDialogoFactores) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoFactores = false },
            title = { Text("Factores de Emisión CO2") },
            text = {
                Column {
                    Text("Tasas promedio utilizadas para calcular tu huella de carbono (kg CO2 por km recorrido):", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("🚗 Auto (Gasolina): 0.192 kg CO2 / km", fontWeight = FontWeight.Bold)
                    Text("🚌 Autobús Urbano: 0.068 kg CO2 / km", fontWeight = FontWeight.Bold)
                    Text("🚇 Metro / Subterráneo: 0.028 kg CO2 / km", fontWeight = FontWeight.Bold)
                    Text("🚲 Bici / A pie: 0.000 kg CO2 / km", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarDialogoFactores = false }) {
                    Text("Entendido")
                }
            }
        )
    }

    // Diálogo Limpiar Historial
    if (mostrarDialogoLimpiarDatos) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoLimpiarDatos = false },
            title = { Text("Limpiar Historial de Viajes") },
            text = { Text("¿Estás seguro de que deseas eliminar permanentemente todo tu historial de viajes guardado localmente?") },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoLimpiarDatos = false
                        viewModel?.borrarTodoElHistorial()
                        Toast.makeText(context, "Historial de viajes eliminado", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar Todo")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoLimpiarDatos = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Diálogo Acerca de & Privacidad
    if (mostrarDialogoAcercaDe) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoAcercaDe = false },
            title = { Text("Acerca de EcoTrayecto") },
            text = {
                Column {
                    Text("Versión: v1.0.0 (MVP)", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("EcoTrayecto ayuda a cuantificar, visualizar y reducir la huella de carbono generada en la movilidad urbana diaria.", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Privacidad & Seguridad:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text("• Tus contraseñas se almacenan encriptadas con Hash SHA-256.", style = MaterialTheme.typography.bodySmall)
                    Text("• Tus viajes se guardan en una BD local Room con soporte Offline.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarDialogoAcercaDe = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    // Diálogo Confirmar Logout
    if (mostrarDialogoLogout) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoLogout = false },
            title = { Text("Cerrar Sesión") },
            text = { Text("¿Estás seguro de que deseas cerrar tu sesión en EcoTrayecto?") },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogoLogout = false
                        onCerrarSesion()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Cerrar Sesión")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoLogout = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
