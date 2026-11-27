package com.android.proyecto.screens

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Subway
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.proyecto.ViajeViewModel
import com.android.proyecto.models.LugarSugerencia
import com.android.proyecto.models.RutaOpcion
import com.android.proyecto.viewmodels.PerfilViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevoTrayectoScreen(
    onNavigateBack: () -> Unit,
    viewModel: ViajeViewModel,
    perfilViewModel: PerfilViewModel? = null
) {
    var selectedTabIndex by remember { mutableStateOf(0) }

    // Modo Manual
    val vehiculoHabitual = remember { perfilViewModel?.obtenerCategoriaVehiculo() ?: "Auto" }
    var transporteSeleccionado by remember { mutableStateOf(vehiculoHabitual) }
    var distanciaInput by remember { mutableStateOf("") }
    var tiempoInput by remember { mutableStateOf("") }

    // Modo Mapa con Búsqueda de Lugares (Autocomplete / Geocoding API)
    var origenInput by remember { mutableStateOf("") }
    var destinoInput by remember { mutableStateOf("") }
    var origenSeleccionado by remember { mutableStateOf<LugarSugerencia?>(null) }
    var destinoSeleccionado by remember { mutableStateOf<LugarSugerencia?>(null) }

    var sugerenciasOrigen by remember { mutableStateOf<List<LugarSugerencia>>(emptyList()) }
    var sugerenciasDestino by remember { mutableStateOf<List<LugarSugerencia>>(emptyList()) }

    var opcionesRuta by remember { mutableStateOf<List<RutaOpcion>>(emptyList()) }
    var rutaSeleccionada by remember { mutableStateOf<RutaOpcion?>(null) }

    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo Trayecto") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Regresar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Pestañas (Tabs)
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(selected = selectedTabIndex == 0, onClick = { selectedTabIndex = 0 }, text = { Text("Manual") })
                Tab(selected = selectedTabIndex == 1, onClick = { selectedTabIndex = 1 }, text = { Text("Mapa") })
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTabIndex == 0) {
                // MODO MANUAL
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Selecciona tu vehículo", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        BotonTransporte(
                            icono = Icons.Default.DirectionsCar,
                            etiqueta = "Auto",
                            seleccionado = transporteSeleccionado == "Auto"
                        ) { transporteSeleccionado = "Auto" }

                        BotonTransporte(
                            icono = Icons.Default.DirectionsTransit,
                            etiqueta = "Autobús",
                            seleccionado = transporteSeleccionado == "Autobús"
                        ) { transporteSeleccionado = "Autobús" }

                        BotonTransporte(
                            icono = Icons.Default.Subway,
                            etiqueta = "Metro",
                            seleccionado = transporteSeleccionado == "Metro"
                        ) { transporteSeleccionado = "Metro" }

                        BotonTransporte(
                            icono = Icons.Default.PedalBike,
                            etiqueta = "Bici",
                            seleccionado = transporteSeleccionado == "Bici"
                        ) { transporteSeleccionado = "Bici" }

                        BotonTransporte(
                            icono = Icons.Default.DirectionsRun,
                            etiqueta = "A pie",
                            seleccionado = transporteSeleccionado == "A pie"
                        ) { transporteSeleccionado = "A pie" }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    OutlinedTextField(
                        value = distanciaInput,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                                distanciaInput = input
                            }
                        },
                        label = { Text("Distancia aproximada (km)") },
                        singleLine = true,
                        maxLines = 1,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = tiempoInput,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) {
                                tiempoInput = input
                            }
                        },
                        label = { Text("Tiempo estimado (min)") },
                        singleLine = true,
                        maxLines = 1,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val distanciaDouble = distanciaInput.toDoubleOrNull() ?: 0.0
                    val tiempoInt = tiempoInput.toIntOrNull() ?: 0
                    val errorVelocidad = viewModel.validarVelocidad(transporteSeleccionado, distanciaDouble, tiempoInt)
                    val velocidadKmH = if (distanciaDouble > 0 && tiempoInt > 0) (distanciaDouble * 60.0) / tiempoInt else 0.0
                    val emisionesPreview = viewModel.calcularEmisiones(transporteSeleccionado, distanciaDouble)

                    if (distanciaDouble > 0 && tiempoInt > 0) {
                        Spacer(modifier = Modifier.height(16.dp))
                        if (errorVelocidad != null) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "⚠️ $errorVelocidad",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Velocidad estimada: ${String.format(Locale.getDefault(), "%.1f", velocidadKmH)} km/h",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Emisiones estimadas: ${String.format(Locale.getDefault(), "%.2f", emisionesPreview)} kg CO2",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = {
                            keyboardController?.hide()
                            viewModel.guardarViaje(
                                medioTransporte = transporteSeleccionado,
                                distanciaStr = distanciaInput,
                                tiempoStr = tiempoInput,
                                onSuccess = {
                                    Toast.makeText(context, "Viaje guardado con éxito", Toast.LENGTH_SHORT).show()
                                    onNavigateBack()
                                },
                                onError = { errorMsg ->
                                    Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = distanciaDouble > 0 && tiempoInt > 0 && errorVelocidad == null
                    ) {
                        Text("Calcular y Guardar Viaje")
                    }
                }
            } else {
                // MODO MAPA CON BÚSQUEDA DE LUGARES Y GOOGLE MAPS
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Calcula tu ruta y compara emisiones", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Buscador de Origen con Sugerencias desplegables
                    Column {
                        OutlinedTextField(
                            value = origenInput,
                            onValueChange = { input ->
                                origenInput = input
                                origenSeleccionado = null
                                sugerenciasOrigen = if (input.length >= 2) viewModel.buscarSugerenciasLugares(input) else emptyList()
                            },
                            label = { Text("Punto de partida (Origen)") },
                            placeholder = { Text("ej. Centro Histórico o Reforma") },
                            leadingIcon = { Icon(Icons.Default.MyLocation, contentDescription = "Origen", tint = MaterialTheme.colorScheme.primary) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (sugerenciasOrigen.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Column {
                                    sugerenciasOrigen.take(4).forEach { lugar ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    origenInput = lugar.nombre
                                                    origenSeleccionado = lugar
                                                    sugerenciasOrigen = emptyList()
                                                }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(text = lugar.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                Text(text = lugar.direccion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                            }
                                        }
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Buscador de Destino con Sugerencias desplegables
                    Column {
                        OutlinedTextField(
                            value = destinoInput,
                            onValueChange = { input ->
                                destinoInput = input
                                destinoSeleccionado = null
                                sugerenciasDestino = if (input.length >= 2) viewModel.buscarSugerenciasLugares(input) else emptyList()
                            },
                            label = { Text("Punto de llegada (Destino)") },
                            placeholder = { Text("ej. Coyoacán o Parque Chapultepec") },
                            leadingIcon = { Icon(Icons.Default.Place, contentDescription = "Destino", tint = MaterialTheme.colorScheme.primary) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (sugerenciasDestino.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                            ) {
                                Column {
                                    sugerenciasDestino.take(4).forEach { lugar ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    destinoInput = lugar.nombre
                                                    destinoSeleccionado = lugar
                                                    sugerenciasDestino = emptyList()
                                                }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(text = lugar.nombre, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                                Text(text = lugar.direccion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                            }
                                        }
                                        HorizontalDivider(modifier = Modifier.padding(horizontal = 8.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            keyboardController?.hide()
                            sugerenciasOrigen = emptyList()
                            sugerenciasDestino = emptyList()

                            if (origenInput.isBlank() || destinoInput.isBlank()) {
                                Toast.makeText(context, "Por favor selecciona punto de partida y llegada", Toast.LENGTH_SHORT).show()
                            } else {
                                val rutas = viewModel.calcularRutasDesdeMapa(
                                    origenTexto = origenInput,
                                    destinoTexto = destinoInput,
                                    origenCoord = origenSeleccionado?.coordenada,
                                    destinoCoord = destinoSeleccionado?.coordenada
                                )
                                opcionesRuta = rutas
                                rutaSeleccionada = rutas.firstOrNull()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Map, contentDescription = "Buscar")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Buscar Rutas y CO2")
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Estado de Cámara del Mapa
                    val defaultPos = LatLng(
                        origenSeleccionado?.coordenada?.latitud ?: 19.4326,
                        origenSeleccionado?.coordenada?.longitud ?: -99.1332
                    )
                    val cameraState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(defaultPos, 12f)
                    }

                    // Actualizar posición de cámara al cambiar de ruta seleccionada
                    LaunchedEffect(rutaSeleccionada) {
                        val active = rutaSeleccionada
                        if (active != null) {
                            val midLat = (active.origenCoord.latitud + active.destinoCoord.latitud) / 2
                            val midLon = (active.origenCoord.longitud + active.destinoCoord.longitud) / 2
                            cameraState.position = CameraPosition.fromLatLngZoom(LatLng(midLat, midLon), 13f)
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    ) {
                        val activeRoute = rutaSeleccionada
                        if (activeRoute != null) {
                            val latLngOrigen = LatLng(activeRoute.origenCoord.latitud, activeRoute.origenCoord.longitud)
                            val latLngDestino = LatLng(activeRoute.destinoCoord.latitud, activeRoute.destinoCoord.longitud)
                            val polylinePoints = activeRoute.puntosPolyline.map { LatLng(it.latitud, it.longitud) }

                            Box(modifier = Modifier.fillMaxSize()) {
                                // Capa Visual Primaria Vector Canvas (Garantiza representación cartográfica 100% visible)
                                MapaVisualCanvas(route = activeRoute)

                                // Capa GoogleMaps Compose (Para renderizar capas si la API Key está activa)
                                GoogleMap(
                                    modifier = Modifier.fillMaxSize(),
                                    cameraPositionState = cameraState,
                                    uiSettings = MapUiSettings(zoomControlsEnabled = true)
                                ) {
                                    Marker(
                                        state = MarkerState(position = latLngOrigen),
                                        title = "Origen: ${activeRoute.origenNombre}"
                                    )
                                    Marker(
                                        state = MarkerState(position = latLngDestino),
                                        title = "Destino: ${activeRoute.destinoNombre}"
                                    )
                                    if (polylinePoints.isNotEmpty()) {
                                        Polyline(
                                            points = polylinePoints,
                                            color = Color(0xFF1E8045),
                                            width = 10f
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Map, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(40.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Selecciona origen y destino para visualizar el mapa", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Opciones de Ruta y Comparativa de CO2
                    if (opcionesRuta.isNotEmpty()) {
                        Text("Compara la huella de CO2 por vehículo:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(8.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(opcionesRuta) { opcion ->
                                val esSeleccionada = rutaSeleccionada?.id == opcion.id
                                TarjetaRutaMapa(
                                    opcion = opcion,
                                    seleccionada = esSeleccionada,
                                    onClick = { rutaSeleccionada = opcion }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        val active = rutaSeleccionada
                        if (active != null) {
                            Button(
                                onClick = {
                                    viewModel.guardarRutaSeleccionada(
                                        rutaSeleccionada = active,
                                        onSuccess = {
                                            Toast.makeText(context, "¡Ruta guardada en tu historial!", Toast.LENGTH_SHORT).show()
                                            onNavigateBack()
                                        },
                                        onError = { error ->
                                            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Confirmar y Guardar Trayecto (${String.format(Locale.getDefault(), "%.2f", active.emisionesCO2Kg)} kg CO2)")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MapaVisualCanvas(
    route: RutaOpcion,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val padding = 45.dp.toPx()

            // Dibujar cuadrícula de calles del mapa
            val gridSpacing = 35.dp.toPx()
            var x = 0f
            while (x < width) {
                drawLine(
                    color = Color.LightGray.copy(alpha = 0.35f),
                    start = androidx.compose.ui.geometry.Offset(x, 0f),
                    end = androidx.compose.ui.geometry.Offset(x, height),
                    strokeWidth = 2f
                )
                x += gridSpacing
            }
            var y = 0f
            while (y < height) {
                drawLine(
                    color = Color.LightGray.copy(alpha = 0.35f),
                    start = androidx.compose.ui.geometry.Offset(0f, y),
                    end = androidx.compose.ui.geometry.Offset(width, y),
                    strokeWidth = 2f
                )
                y += gridSpacing
            }

            // Proyección de puntos Origen y Destino
            val pOrigen = androidx.compose.ui.geometry.Offset(padding, height - padding)
            val pDestino = androidx.compose.ui.geometry.Offset(width - padding, padding)
            val pMid = androidx.compose.ui.geometry.Offset((width / 2) + 25f, (height / 2) - 25f)

            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(pOrigen.x, pOrigen.y)
                quadraticTo(pMid.x, pMid.y, pDestino.x, pDestino.y)
            }

            // Trazo de la ruta
            drawPath(
                path = path,
                color = Color(0xFF1E8045),
                style = Stroke(
                    width = 8f,
                    pathEffect = PathEffect.cornerPathEffect(12f)
                )
            )

            // Marcador Origen (Verde)
            drawCircle(color = Color(0xFF1E8045), radius = 16f, center = pOrigen)
            drawCircle(color = Color.White, radius = 7f, center = pOrigen)

            // Marcador Destino (Naranja/Rojo)
            drawCircle(color = Color(0xFFE65100), radius = 16f, center = pDestino)
            drawCircle(color = Color.White, radius = 7f, center = pDestino)
        }

        // Información superpuesta de la ruta
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text("📍 Origen: ${route.origenNombre}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("🏁 Destino: ${route.destinoNombre}", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline)
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = "${route.medioTransporte} • ${route.distanciaKm} km • ${route.tiempoMin} min",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun TarjetaRutaMapa(
    opcion: RutaOpcion,
    seleccionada: Boolean,
    onClick: () -> Unit
) {
    val icono = when (opcion.medioTransporte) {
        "Auto" -> Icons.Default.DirectionsCar
        "Autobús" -> Icons.Default.DirectionsTransit
        "Metro" -> Icons.Default.Subway
        "Bici" -> Icons.Default.PedalBike
        else -> Icons.Default.DirectionsRun
    }

    val colorTarjeta = if (seleccionada) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val colorIcono = if (seleccionada) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        modifier = Modifier
            .width(160.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = colorTarjeta),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, contentDescription = opcion.medioTransporte, tint = colorIcono, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = opcion.medioTransporte, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(text = "${opcion.distanciaKm} km • ${opcion.tiempoMin} min", style = MaterialTheme.typography.bodySmall)

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = String.format(Locale.getDefault(), "%.2f kg CO2", opcion.emisionesCO2Kg),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )

            if (opcion.emisionesCO2Kg == 0.0) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Cero Emisiones 🌱",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// Componente reutilizable para los botones de selección de transporte
@Composable
fun BotonTransporte(
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    etiqueta: String,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    val colorFondo = if (seleccionado) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val colorIcono = if (seleccionado) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.background(colorFondo, shape = RoundedCornerShape(12.dp))
        ) {
            Icon(icono, contentDescription = etiqueta, tint = colorIcono)
        }
        Text(text = etiqueta, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
    }
}
