package com.android.proyecto.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.proyecto.screens.components.PlantyWidget
import com.android.proyecto.viewmodels.GamificacionViewModel
import com.android.proyecto.viewmodels.HistorialViewModel
import com.android.proyecto.viewmodels.PerfilViewModel

@Composable
fun InicioScreen(
    viewModel: HistorialViewModel,
    gamificacionViewModel: GamificacionViewModel? = null,
    perfilViewModel: PerfilViewModel? = null
) {
    val emisionesTotales by viewModel.emisionesTotales.collectAsState()
    val historial by viewModel.historialViajes.collectAsState()

    val estadoGamificacion = gamificacionViewModel?.estadoGamificacion?.collectAsState()?.value
    val escalaPlanta = estadoGamificacion?.tamanoPlantaEscala ?: 1.0f
    val saludPlanta = estadoGamificacion?.saludPlanta ?: 100
    val nivel = estadoGamificacion?.nivel ?: 1
    val puntosXP = estadoGamificacion?.puntosXP ?: 0
    val nombreNivel = gamificacionViewModel?.obtenerNombreNivel(nivel) ?: "Nivel 1: Semilla Verde"

    val metaMensual = perfilViewModel?.metaMensualCO2?.collectAsState()?.value ?: 20.0
    val progreso = (emisionesTotales / metaMensual).toFloat().coerceIn(0f, 1f)
    val nombreUsuario by viewModel.usuarioNombre.collectAsState()

    // Equivalencia: 1 árbol absorbe aprox. 20 kg de CO2 al año
    val arbolesEquivalentes = remember(emisionesTotales) { (emisionesTotales / 20.0).coerceAtLeast(0.0) }

    // Cálculo optimizado con remember para la gráfica de distribución por transporte
    val kmAuto = remember(historial) { historial.filter { it.medioTransporte == "Auto" }.sumOf { it.distanciaKm } }
    val kmPublico = remember(historial) { historial.filter { it.medioTransporte in listOf("Transporte Público", "Autobús", "Metro") }.sumOf { it.distanciaKm } }
    val kmVerde = remember(historial) { historial.filter { it.medioTransporte in listOf("Bici", "A pie") }.sumOf { it.distanciaKm } }
    val kmTotalMovilidad = remember(kmAuto, kmPublico, kmVerde) { (kmAuto + kmPublico + kmVerde).coerceAtLeast(0.001) }

    val pctAuto = (kmAuto / kmTotalMovilidad).toFloat()
    val pctPublico = (kmPublico / kmTotalMovilidad).toFloat()
    val pctVerde = (kmVerde / kmTotalMovilidad).toFloat()

    val ultimoViaje = historial.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Cabecera con Nombre de la Aplicación en grande
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "EcoTrayecto",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Hola, $nombreUsuario",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Perfil",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Widget compacto de Planty la Mascota
        item {
            PlantyWidget(
                nombreMascota = estadoGamificacion?.nombreMascota ?: "Planty",
                escala = escalaPlanta,
                salud = saludPlanta,
                nivel = nivel,
                nombreNivel = nombreNivel,
                puntosXP = puntosXP,
                compacto = true
            )
        }

        // Anillo de progreso central AUMENTADO Y RESPONSIVO
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                CircularProgressIndicator(
                    progress = { progreso },
                    modifier = Modifier
                        .sizeIn(minWidth = 240.dp, minHeight = 240.dp, maxWidth = 300.dp, maxHeight = 300.dp)
                        .aspectRatio(1f),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 20.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format(java.util.Locale.getDefault(), "%.1f kg", emisionesTotales),
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "CO2 GENERADO",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Meta mensual: ${metaMensual.toInt()} kg",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }

        // Gráfica Responsiva de Distribución de Movilidad (Debajo de la Meta)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Distribución de Movilidad",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (kmTotalMovilidad > 0.01) String.format(java.util.Locale.getDefault(), "%.1f km total", kmTotalMovilidad) else "0.0 km",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Barra segmentada responsiva
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        if (kmTotalMovilidad <= 0.01) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                        } else {
                            if (pctVerde > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight(pctVerde.coerceAtLeast(0.01f))
                                        .background(Color(0xFF2E7D32))
                                )
                            }
                            if (pctPublico > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight(pctPublico.coerceAtLeast(0.01f))
                                        .background(Color(0xFF0288D1))
                                )
                            }
                            if (pctAuto > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight(pctAuto.coerceAtLeast(0.01f))
                                        .background(Color(0xFFE65100))
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Leyenda
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF2E7D32)))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Bici/Pie: ${(pctVerde * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF0288D1)))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Público: ${(pctPublico * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFE65100)))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Auto: ${(pctAuto * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Tarjeta de Impacto Ecológico / Equivalencias
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Park,
                        contentDescription = "Árboles",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Equivalencia Ecológica",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = String.format(java.util.Locale.getDefault(), "Se necesitan %.1f árbol(es) al año para absorber tu huella actual.", arbolesEquivalentes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Sección ÚLTIMO VIAJE (Muestra sólo un viaje y SIN botón de borrar)
        item {
            Text("Último Viaje Realizado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (ultimoViaje == null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "Aún no has registrado ningún viaje. ¡Pulsa el botón + para comenzar!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            item {
                TarjetaViaje(
                    viaje = ultimoViaje,
                    onDelete = null // SIN BOTÓN DE BORRAR EN ESTA PANTALLA
                )
            }
        }
    }
}
