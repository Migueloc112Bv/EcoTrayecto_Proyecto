package com.android.proyecto.screens

import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsTransit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PedalBike
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.proyecto.ViajeViewModel
import com.android.proyecto.models.Coordenada
import com.android.proyecto.models.LugarSugerencia
import com.android.proyecto.models.RutaOpcion
import com.android.proyecto.viewmodels.PerfilViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Función auxiliar para verificar la conectividad de red del dispositivo
 */
fun esConexionRedDisponible(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val network = cm.activeNetwork ?: return false
    val cap = cm.getNetworkCapabilities(network) ?: return false
    return cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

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
    var origenInput by rememberSaveable { mutableStateOf("") }
    var destinoInput by rememberSaveable { mutableStateOf("") }
    var origenSeleccionado by remember { mutableStateOf<LugarSugerencia?>(null) }
    var destinoSeleccionado by remember { mutableStateOf<LugarSugerencia?>(null) }

    var sugerenciasOrigen by remember { mutableStateOf<List<LugarSugerencia>>(emptyList()) }
    var sugerenciasDestino by remember { mutableStateOf<List<LugarSugerencia>>(emptyList()) }

    var opcionesRuta by remember { mutableStateOf<List<RutaOpcion>>(emptyList()) }
    var rutaSeleccionada by remember { mutableStateOf<RutaOpcion?>(null) }
    var isBuscandoRutas by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    // Comprobar estado de la conexión a internet
    val hayInternet = remember(context) { esConexionRedDisponible(context) }

    // Verificar si existe una clave válida de Google Maps en AndroidManifest.xml
    val tieneApiKeyValida = remember(context) {
        try {
            val appInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA
            )
            val apiKey = appInfo.metaData?.getString("com.google.android.geo.API_KEY")
            !apiKey.isNullOrBlankKey()
        } catch (_: Exception) {
            false
        }
    }

    // Configuración de tecnología de Mapa (Solo usar Google Maps directo si hay internet y API Key válida)
    var tipoMapa by remember { mutableStateOf(MapType.NORMAL) }
    var usarGoogleMapsDirecto by remember(tieneApiKeyValida, hayInternet) { mutableStateOf(tieneApiKeyValida && hayInternet) }

    // Accesos rápidos populares para el usuario
    val accesosRapidosLugares = remember {
        listOf("Zócalo", "Paseo de la Reforma", "Polanco", "Chapultepec", "Coyoacán", "Aeropuerto AICM")
    }

    // Búsqueda asíncrona optimizada de sugerencias de origen con debounce
    LaunchedEffect(origenInput) {
        if (origenInput.trim().length >= 2 && origenSeleccionado == null) {
            delay(200)
            sugerenciasOrigen = viewModel.buscarSugerenciasLugares(origenInput)
        } else if (origenInput.isBlank()) {
            sugerenciasOrigen = emptyList()
        }
    }

    // Búsqueda asíncrona optimizada de sugerencias de destino con debounce
    LaunchedEffect(destinoInput) {
        if (destinoInput.trim().length >= 2 && destinoSeleccionado == null) {
            delay(200)
            sugerenciasDestino = viewModel.buscarSugerenciasLugares(destinoInput)
        } else if (destinoInput.isBlank()) {
            sugerenciasDestino = emptyList()
        }
    }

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
                            etiqueta = "Transporte Público",
                            seleccionado = transporteSeleccionado == "Transporte Público"
                        ) { transporteSeleccionado = "Transporte Público" }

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
                                    val msg = if (esConexionRedDisponible(context)) "Viaje guardado con éxito" else "Viaje guardado localmente (sin conexión)"
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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
                // MODO MAPA CON BÚSQUEDA DE LUGARES Y MAPA INTERACTIVO
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Calcula tu ruta y compara emisiones (México)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Aviso visual si el dispositivo no tiene conexión a internet
                    if (!hayInternet) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CloudOff, contentDescription = "Sin conexión", tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Modo sin conexión: Se usará el mapa vectorial y el catálogo de ubicaciones local.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    // Buscador de Origen con Sugerencias desplegables y botón de borrado rápido
                    Column {
                        OutlinedTextField(
                            value = origenInput,
                            onValueChange = { input ->
                                origenInput = input
                                origenSeleccionado = null
                            },
                            label = { Text("Punto de partida") },
                            leadingIcon = { Icon(Icons.Default.MyLocation, contentDescription = "Origen", tint = MaterialTheme.colorScheme.primary) },
                            trailingIcon = {
                                if (origenInput.isNotEmpty()) {
                                    IconButton(onClick = {
                                        origenInput = ""
                                        origenSeleccionado = null
                                        sugerenciasOrigen = emptyList()
                                    }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Borrar origen")
                                    }
                                }
                            },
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
                                    sugerenciasOrigen.take(6).forEach { lugar ->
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

                    // Buscador de Destino con Sugerencias desplegables y botón de borrado rápido
                    Column {
                        OutlinedTextField(
                            value = destinoInput,
                            onValueChange = { input ->
                                destinoInput = input
                                destinoSeleccionado = null
                            },
                            label = { Text("Punto de llegada") },
                            leadingIcon = { Icon(Icons.Default.Place, contentDescription = "Destino", tint = MaterialTheme.colorScheme.primary) },
                            trailingIcon = {
                                if (destinoInput.isNotEmpty()) {
                                    IconButton(onClick = {
                                        destinoInput = ""
                                        destinoSeleccionado = null
                                        sugerenciasDestino = emptyList()
                                    }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Borrar destino")
                                    }
                                }
                            },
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
                                    sugerenciasDestino.take(6).forEach { lugar ->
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

                    // Chips de destinos frecuentes para selección rápida
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Sugerencias rápidas:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(accesosRapidosLugares) { lugarNombre ->
                            FilterChip(
                                selected = destinoInput == lugarNombre,
                                onClick = {
                                    destinoInput = lugarNombre
                                    destinoSeleccionado = null
                                    sugerenciasDestino = emptyList()
                                },
                                label = { Text(lugarNombre, fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            )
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
                                coroutineScope.launch {
                                    isBuscandoRutas = true
                                    val rutas = viewModel.calcularRutasDesdeMapa(
                                        origenTexto = origenInput,
                                        destinoTexto = destinoInput,
                                        origenCoord = origenSeleccionado?.coordenada,
                                        destinoCoord = destinoSeleccionado?.coordenada
                                    )
                                    opcionesRuta = rutas
                                    val porVehiculo = rutas.firstOrNull { it.medioTransporte == transporteSeleccionado }
                                    rutaSeleccionada = porVehiculo ?: rutas.firstOrNull()
                                    isBuscandoRutas = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        enabled = !isBuscandoRutas
                    ) {
                        if (isBuscandoRutas) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Calculando Rutas...")
                        } else {
                            Icon(Icons.Default.Map, contentDescription = "Buscar")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Buscar Rutas y CO2")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Estado de Cámara de Google Maps
                    val defaultPos = LatLng(
                        origenSeleccionado?.coordenada?.latitud ?: 19.4326,
                        origenSeleccionado?.coordenada?.longitud ?: -99.1332
                    )
                    val cameraState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(defaultPos, 12f)
                    }

                    // Animación de cámara cuando cambia la ruta seleccionada
                    LaunchedEffect(rutaSeleccionada) {
                        val active = rutaSeleccionada
                        if (active != null) {
                            try {
                                val builder = LatLngBounds.builder()
                                builder.include(LatLng(active.origenCoord.latitud, active.origenCoord.longitud))
                                builder.include(LatLng(active.destinoCoord.latitud, active.destinoCoord.longitud))
                                active.puntosPolyline.forEach { p ->
                                    builder.include(LatLng(p.latitud, p.longitud))
                                }
                                val bounds = builder.build()
                                cameraState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 70))
                            } catch (_: Exception) {
                                val midLat = (active.origenCoord.latitud + active.destinoCoord.latitud) / 2
                                val midLon = (active.origenCoord.longitud + active.destinoCoord.longitud) / 2
                                cameraState.position = CameraPosition.fromLatLngZoom(LatLng(midLat, midLon), 13f)
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                    ) {
                        val activeRoute = rutaSeleccionada
                        if (activeRoute != null) {
                            if (usarGoogleMapsDirecto && tieneApiKeyValida && esConexionRedDisponible(context)) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    val latLngOrigen = LatLng(activeRoute.origenCoord.latitud, activeRoute.origenCoord.longitud)
                                    val latLngDestino = LatLng(activeRoute.destinoCoord.latitud, activeRoute.destinoCoord.longitud)

                                    // Renderizado principal con tecnología Google Maps
                                    GoogleMap(
                                        modifier = Modifier.fillMaxSize(),
                                        cameraPositionState = cameraState,
                                        properties = MapProperties(
                                            mapType = tipoMapa,
                                            isMyLocationEnabled = false
                                        ),
                                        uiSettings = MapUiSettings(
                                            zoomControlsEnabled = true,
                                            compassEnabled = true,
                                            mapToolbarEnabled = true
                                        )
                                    ) {
                                        // Dibujar rutas alternativas inactivas en gris
                                        opcionesRuta.filter { it.id != activeRoute.id }.forEach { inactiva ->
                                            val pts = inactiva.puntosPolyline.map { LatLng(it.latitud, it.longitud) }
                                            if (pts.isNotEmpty()) {
                                                Polyline(
                                                    points = pts,
                                                    color = Color.Gray.copy(alpha = 0.5f),
                                                    width = 8f
                                                )
                                            }
                                        }

                                        // Dibujar la ruta activa seleccionada con el color del vehículo
                                        val polylinePoints = activeRoute.puntosPolyline.map { LatLng(it.latitud, it.longitud) }
                                        val colorPolyline = when (activeRoute.medioTransporte) {
                                            "Auto" -> Color(0xFF1976D2)              // Azul
                                            "Transporte Público" -> Color(0xFFE65100) // Naranja
                                            "Bici" -> Color(0xFF1E8045)               // Verde
                                            else -> Color(0xFF388E3C)                 // Verde Claro
                                        }

                                        if (polylinePoints.isNotEmpty()) {
                                            Polyline(
                                                points = polylinePoints,
                                                color = colorPolyline,
                                                width = 14f
                                            )
                                        }

                                        // Marcador Verde para Origen
                                        Marker(
                                            state = MarkerState(position = latLngOrigen),
                                            title = "🟢 Origen: ${activeRoute.origenNombre}",
                                            snippet = "Punto de partida",
                                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                                        )

                                        // Marcador Rojo para Destino
                                        Marker(
                                            state = MarkerState(position = latLngDestino),
                                            title = "🔴 Destino: ${activeRoute.destinoNombre}",
                                            snippet = "Punto de llegada",
                                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                                        )
                                    }

                                    // Selector de capa de Google Maps (Mapa, Satélite, Híbrido, Terreno)
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        MapTypeChip("Mapa", seleccionado = tipoMapa == MapType.NORMAL) { tipoMapa = MapType.NORMAL }
                                        MapTypeChip("Satélite", seleccionado = tipoMapa == MapType.SATELLITE) { tipoMapa = MapType.SATELLITE }
                                        MapTypeChip("Híbrido", seleccionado = tipoMapa == MapType.HYBRID) { tipoMapa = MapType.HYBRID }
                                        MapTypeChip("Terreno", seleccionado = tipoMapa == MapType.TERRAIN) { tipoMapa = MapType.TERRAIN }
                                    }

                                    // Botón alternador de capa
                                    IconButton(
                                        onClick = { usarGoogleMapsDirecto = !usarGoogleMapsDirecto },
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), shape = RoundedCornerShape(12.dp))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Layers,
                                            contentDescription = "Cambiar vista",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            } else {
                                // Eco-Mapa Vectorial detallado con proyección de calles, marcadores y rutas
                                Box(modifier = Modifier.fillMaxSize()) {
                                    MapaVisualCanvas(
                                        route = activeRoute,
                                        todasLasRutas = opcionesRuta
                                    )

                                    // Botón para alternar a Google Maps si hay internet y API Key
                                    IconButton(
                                        onClick = {
                                            if (!esConexionRedDisponible(context)) {
                                                Toast.makeText(context, "Sin conexión a internet. No se puede cargar Google Maps.", Toast.LENGTH_SHORT).show()
                                            } else if (!tieneApiKeyValida) {
                                                Toast.makeText(context, "Para activar mapas de Google Maps, ingresa tu API Key en AndroidManifest.xml", Toast.LENGTH_LONG).show()
                                            } else {
                                                usarGoogleMapsDirecto = true
                                            }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f), shape = RoundedCornerShape(12.dp))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Layers,
                                            contentDescription = "Cambiar vista",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Map, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(44.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Selecciona origen y destino para desplegar el mapa", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Opciones de Ruta por Vehículo y Comparativa de CO2
                    if (opcionesRuta.isNotEmpty()) {
                        Text("Rutas calculadas por vehículo (selecciona uno):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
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
                                    onClick = {
                                        rutaSeleccionada = opcion
                                        transporteSeleccionado = opcion.medioTransporte
                                    }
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
                                            val mensaje = if (esConexionRedDisponible(context)) {
                                                "¡Ruta guardada en tu historial!"
                                            } else {
                                                "¡Ruta guardada localmente! (Se sincronizará al reconectarse)"
                                            }
                                            Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
                                            onNavigateBack()
                                        },
                                        onError = { error ->
                                            Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "Guardar Trayecto: ${active.medioTransporte} (${String.format(Locale.getDefault(), "%.2f", active.emisionesCO2Kg)} kg CO2)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Función de extensión para verificar si una clave de API es un marcador de posición nulo/inválido
 */
private fun String?.isNullOrBlankKey(): Boolean {
    if (this.isNullOrBlank()) return true
    val clean = this.trim()
    return clean == "YOUR_GOOGLE_MAPS_API_KEY" || clean.startsWith("YOUR_") || clean == "API_KEY"
}

@Composable
fun MapTypeChip(
    etiqueta: String,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    Text(
        text = etiqueta,
        fontSize = 10.sp,
        fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Normal,
        color = if (seleccionado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

@Composable
fun MapaVisualCanvas(
    route: RutaOpcion,
    todasLasRutas: List<RutaOpcion> = emptyList(),
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE2E7EA))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val padding = 42.dp.toPx()

            val todasCoordenadas = mutableListOf<Coordenada>()
            todasCoordenadas.add(route.origenCoord)
            todasCoordenadas.add(route.destinoCoord)
            todasCoordenadas.addAll(route.puntosPolyline)
            todasLasRutas.forEach { r ->
                todasCoordenadas.addAll(r.puntosPolyline)
            }

            val lats = todasCoordenadas.map { it.latitud }
            val lons = todasCoordenadas.map { it.longitud }

            val minLat = lats.minOrNull() ?: route.origenCoord.latitud
            val maxLat = lats.maxOrNull() ?: route.destinoCoord.latitud
            val minLon = lons.minOrNull() ?: route.origenCoord.longitud
            val maxLon = lons.maxOrNull() ?: route.destinoCoord.longitud

            val latDiff = (maxLat - minLat).coerceAtLeast(0.004)
            val lonDiff = (maxLon - minLon).coerceAtLeast(0.004)

            val pMinLat = minLat - latDiff * 0.18
            val pMaxLat = maxLat + latDiff * 0.18
            val pMinLon = minLon - lonDiff * 0.18
            val pMaxLon = maxLon + lonDiff * 0.18

            fun project(coord: Coordenada): Offset {
                val px = ((coord.longitud - pMinLon) / (pMaxLon - pMinLon) * (width - 2 * padding) + padding).toFloat()
                val py = ((pMaxLat - coord.latitud) / (pMaxLat - pMinLat) * (height - 2 * padding) + padding).toFloat()
                return Offset(px, py)
            }

            val gridStepMajor = 40.dp.toPx()
            val gridStepMinor = 20.dp.toPx()

            var gx = 0f
            while (gx < width) {
                drawLine(
                    color = Color(0xFFF5F7F8),
                    start = Offset(gx, 0f),
                    end = Offset(gx, height),
                    strokeWidth = 2f
                )
                gx += gridStepMinor
            }
            var gy = 0f
            while (gy < height) {
                drawLine(
                    color = Color(0xFFF5F7F8),
                    start = Offset(0f, gy),
                    end = Offset(width, gy),
                    strokeWidth = 2f
                )
                gy += gridStepMinor
            }

            gx = 0f
            while (gx < width) {
                drawLine(
                    color = Color.White,
                    start = Offset(gx, 0f),
                    end = Offset(gx, height),
                    strokeWidth = 6f
                )
                gx += gridStepMajor
            }
            gy = 0f
            while (gy < height) {
                drawLine(
                    color = Color.White,
                    start = Offset(0f, gy),
                    end = Offset(width, gy),
                    strokeWidth = 6f
                )
                gy += gridStepMajor
            }

            todasLasRutas.filter { it.id != route.id }.forEach { inactiva ->
                val puntosInactiva = if (inactiva.puntosPolyline.isNotEmpty()) {
                    inactiva.puntosPolyline.map { project(it) }
                } else {
                    listOf(project(inactiva.origenCoord), project(inactiva.destinoCoord))
                }

                if (puntosInactiva.size >= 2) {
                    val pathInactiva = androidx.compose.ui.graphics.Path().apply {
                        moveTo(puntosInactiva.first().x, puntosInactiva.first().y)
                        for (i in 1 until puntosInactiva.size) {
                            lineTo(puntosInactiva[i].x, puntosInactiva[i].y)
                        }
                    }
                    drawPath(
                        path = pathInactiva,
                        color = Color.Gray.copy(alpha = 0.4f),
                        style = Stroke(
                            width = 6f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }
            }

            val colorRuta = when (route.medioTransporte) {
                "Auto" -> Color(0xFF1976D2)
                "Transporte Público" -> Color(0xFFE65100)
                "Bici" -> Color(0xFF1E8045)
                else -> Color(0xFF388E3C)
            }

            val puntosActiva = if (route.puntosPolyline.isNotEmpty()) {
                route.puntosPolyline.map { project(it) }
            } else {
                listOf(project(route.origenCoord), project(route.destinoCoord))
            }

            if (puntosActiva.size >= 2) {
                val pathActiva = androidx.compose.ui.graphics.Path().apply {
                    moveTo(puntosActiva.first().x, puntosActiva.first().y)
                    for (i in 1 until puntosActiva.size) {
                        lineTo(puntosActiva[i].x, puntosActiva[i].y)
                    }
                }
                drawPath(
                    path = pathActiva,
                    color = colorRuta.copy(alpha = 0.25f),
                    style = Stroke(width = 18f, pathEffect = PathEffect.cornerPathEffect(14f))
                )
                drawPath(
                    path = pathActiva,
                    color = colorRuta,
                    style = Stroke(width = 9f, pathEffect = PathEffect.cornerPathEffect(14f))
                )

                for (i in 1 until puntosActiva.size - 1) {
                    drawCircle(color = Color.White, radius = 4f, center = puntosActiva[i])
                }
            }

            val posOrigen = project(route.origenCoord)
            val posDestino = project(route.destinoCoord)

            drawCircle(color = Color(0xFF1E8045).copy(alpha = 0.25f), radius = 22f, center = posOrigen)
            drawCircle(color = Color(0xFF1E8045), radius = 14f, center = posOrigen)
            drawCircle(color = Color.White, radius = 6f, center = posOrigen)

            drawCircle(color = Color(0xFFD32F2F).copy(alpha = 0.25f), radius = 22f, center = posDestino)
            drawCircle(color = Color(0xFFD32F2F), radius = 14f, center = posDestino)
            drawCircle(color = Color.White, radius = 6f, center = posDestino)
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("🟢 Origen: ${route.origenNombre}", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text("🔴 Destino: ${route.destinoNombre}", fontSize = 11.sp, color = MaterialTheme.colorScheme.outline, maxLines = 1)
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📍 ${route.medioTransporte} • ${route.distanciaKm} km • ${route.tiempoMin} min",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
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
        "Transporte Público", "Autobús", "Metro" -> Icons.Default.DirectionsTransit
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
