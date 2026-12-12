package com.android.proyecto.repository

import android.content.Context
import com.android.proyecto.models.Coordenada
import com.android.proyecto.models.LugarSugerencia
import com.android.proyecto.models.RutaOpcion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MapRoutesRepository(
    private val context: Context? = null,
    private val placesAutocompleteRepository: PlacesAutocompleteRepository = PlacesAutocompleteRepository(context)
) {

    /**
     * Consulta el autocompletado de Google Maps Places / Geocoder para el texto ingresado de forma asíncrona
     */
    suspend fun buscarSugerenciasLugares(consulta: String): List<LugarSugerencia> {
        return placesAutocompleteRepository.buscarSugerencias(consulta)
    }

    /**
     * Versión síncrona de consulta de sugerencias para retrocompatibilidad y pruebas
     */
    fun buscarSugerenciasLugaresSync(consulta: String): List<LugarSugerencia> {
        return placesAutocompleteRepository.buscarSugerenciasSync(consulta)
    }

    /**
     * Calcula la distancia Haversine en km entre dos coordenadas
     */
    fun calcularDistanciaKm(origen: Coordenada, destino: Coordenada): Double {
        val r = 6371.0 // Radio de la Tierra en km
        val dLat = Math.toRadians(destino.latitud - origen.latitud)
        val dLon = Math.toRadians(destino.longitud - origen.longitud)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(origen.latitud)) * cos(Math.toRadians(destino.latitud)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    /**
     * Convierte una dirección o texto de ubicación a coordenadas estimadas y coherentes de forma asíncrona
     */
    suspend fun geocodificarDireccion(nombreLugar: String): Coordenada = withContext(Dispatchers.IO) {
        val sugerencias = placesAutocompleteRepository.buscarSugerencias(nombreLugar)
        if (sugerencias.isNotEmpty()) {
            return@withContext sugerencias.first().coordenada
        }
        return@withContext geocodificarDireccionSync(nombreLugar)
    }

    /**
     * Geocodificación síncrona determinista para respaldo
     */
    fun geocodificarDireccionSync(nombreLugar: String): Coordenada {
        val clean = nombreLugar.trim().lowercase()
        when {
            clean.contains("reforma") -> return Coordenada(19.4270, -99.1677)
            clean.contains("centro") || clean.contains("zocalo") -> return Coordenada(19.4326, -99.1332)
            clean.contains("chapultepec") -> return Coordenada(19.4204, -99.1819)
            clean.contains("coyoacan") -> return Coordenada(19.3497, -99.1623)
            clean.contains("polanco") -> return Coordenada(19.4337, -99.1906)
            clean.contains("insurgentes") -> return Coordenada(19.3754, -99.1782)
            clean.contains("aeropuerto") || clean.contains("aicm") -> return Coordenada(19.4361, -99.0719)
            clean.contains("zapopan") || clean.contains("metropolitano") -> return Coordenada(20.6705, -103.4332)
            clean.contains("guadalajara") -> return Coordenada(20.6767, -103.3475)
            clean.contains("monterrey") || clean.contains("fundidora") -> return Coordenada(25.6787, -100.2842)
            clean.contains("queretaro") -> return Coordenada(20.5888, -100.3899)
            clean.contains("puebla") -> return Coordenada(19.0414, -98.2063)
            clean.contains("merida") -> return Coordenada(20.9674, -89.6237)
            clean.contains("cancun") -> return Coordenada(21.1378, -86.7466)
            clean.contains("tijuana") -> return Coordenada(32.5340, -117.0382)
        }

        val hash = Math.abs(clean.hashCode())
        val latOffset = ((hash % 100) - 50) / 500.0
        val lonOffset = (((hash / 50) % 100) - 50) / 500.0

        return Coordenada(19.4326 + latOffset, -99.1332 + lonOffset)
    }

    /**
     * Genera las opciones de ruta adaptadas a cada vehículo entre origen y destino (Versión asíncrona)
     */
    suspend fun calcularRutasOpciones(
        origenTexto: String,
        destinoTexto: String,
        origenCoordInput: Coordenada? = null,
        destinoCoordInput: Coordenada? = null
    ): List<RutaOpcion> = withContext(Dispatchers.IO) {
        val coordOrigen = origenCoordInput ?: geocodificarDireccion(origenTexto)
        val coordDestino = destinoCoordInput ?: geocodificarDireccion(destinoTexto)

        calcularRutasOpcionesConCoordenadas(origenTexto, destinoTexto, coordOrigen, coordDestino)
    }

    /**
     * Genera las opciones de ruta síncronas para retrocompatibilidad
     */
    fun calcularRutasOpcionesSync(
        origenTexto: String,
        destinoTexto: String,
        origenCoordInput: Coordenada? = null,
        destinoCoordInput: Coordenada? = null
    ): List<RutaOpcion> {
        val coordOrigen = origenCoordInput ?: geocodificarDireccionSync(origenTexto)
        val coordDestino = destinoCoordInput ?: geocodificarDireccionSync(destinoTexto)
        return calcularRutasOpcionesConCoordenadas(origenTexto, destinoTexto, coordOrigen, coordDestino)
    }

    /**
     * Genera las opciones de ruta físicas y trayectorias polyline diferenciadas según el vehículo
     */
    private fun calcularRutasOpcionesConCoordenadas(
        origenTexto: String,
        destinoTexto: String,
        coordOrigen: Coordenada,
        coordDestinoInput: Coordenada
    ): List<RutaOpcion> {
        var coordDestino = coordDestinoInput

        // Ajustar offset mínimo si las coordenadas fueran casi idénticas
        var distanciaDirecta = calcularDistanciaKm(coordOrigen, coordDestino)
        if (distanciaDirecta < 0.3) {
            val hash = Math.abs(destinoTexto.trim().lowercase().hashCode())
            val offsetLat = ((hash % 30) + 12) / 1000.0
            val offsetLon = (((hash / 30) % 30) + 12) / 1000.0
            coordDestino = Coordenada(coordOrigen.latitud + offsetLat, coordOrigen.longitud + offsetLon)
            distanciaDirecta = calcularDistanciaKm(coordOrigen, coordDestino)
        }

        // Vector de dirección de origen a destino
        val dLat = coordDestino.latitud - coordOrigen.latitud
        val dLon = coordDestino.longitud - coordOrigen.longitud
        val vectorLen = sqrt(dLat * dLat + dLon * dLon).coerceAtLeast(0.0001)

        // Vector normal perpendicular para curvaturas físicamente coherentes
        val normalLat = -dLon / vectorLen
        val normalLon = dLat / vectorLen

        val opcionesTransporte = listOf(
            Triple("Auto", 1.30, 35.0),               // Factor vías principales 1.30, vel 35 km/h
            Triple("Transporte Público", 1.25, 25.0), // Factor rutas de transporte 1.25, vel 25 km/h
            Triple("Bici", 1.20, 18.0),               // Factor ciclovías 1.20, vel 18 km/h
            Triple("A pie", 1.10, 5.0)                // Factor trayecto peatonal 1.10, vel 5 km/h
        )

        return opcionesTransporte.mapIndexed { index, (medio, factorDistancia, velKmH) ->
            val distRealKm = (distanciaDirecta * factorDistancia)
            val tiempoMinutos = ((distRealKm / velKmH) * 60.0).toInt().coerceAtLeast(1)

            // Generar trayectoria polyline específica y diferenciada según el medio de transporte
            val polyline = mutableListOf<Coordenada>()
            polyline.add(coordOrigen)
            val steps = 8

            // Magnitud del desvío curvo según el vehículo seleccionado
            val amplitudDesvio = when (medio) {
                "Auto" -> 0.0045 * (if (index % 2 == 0) 1 else -1)
                "Transporte Público" -> -0.0035
                "Bici" -> 0.0025
                else -> 0.0010 // A pie: trayectoria directa por acera
            }

            for (i in 1 until steps) {
                val t = i.toDouble() / steps
                // Curvatura sinusoidal suave a lo largo del trayecto
                val curveScale = sin(t * Math.PI) * amplitudDesvio
                val lat = coordOrigen.latitud + t * dLat + normalLat * curveScale
                val lon = coordOrigen.longitud + t * dLon + normalLon * curveScale
                polyline.add(Coordenada(lat, lon))
            }
            polyline.add(coordDestino)

            RutaOpcion(
                id = "ruta_${index}_${medio.lowercase().replace(" ", "_")}",
                medioTransporte = medio,
                distanciaKm = Math.round(distRealKm * 100.0) / 100.0,
                tiempoMin = tiempoMinutos,
                origenNombre = origenTexto,
                destinoNombre = destinoTexto,
                origenCoord = coordOrigen,
                destinoCoord = coordDestino,
                puntosPolyline = polyline
            )
        }
    }
}

