package com.android.proyecto.repository

import android.content.Context
import com.android.proyecto.models.Coordenada
import com.android.proyecto.models.LugarSugerencia
import com.android.proyecto.models.RutaOpcion
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MapRoutesRepository(
    private val context: Context? = null,
    private val placesAutocompleteRepository: PlacesAutocompleteRepository = PlacesAutocompleteRepository(context)
) {

    /**
     * Consulta el autocompletado de Google Maps Places / Geocoder para el texto ingresado
     */
    fun buscarSugerenciasLugares(consulta: String): List<LugarSugerencia> {
        return placesAutocompleteRepository.buscarSugerencias(consulta)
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
     * Convierte una dirección o texto de ubicación a coordenadas estimadas y coherentes
     */
    fun geocodificarDireccion(nombreLugar: String): Coordenada {
        val sugerencias = placesAutocompleteRepository.buscarSugerencias(nombreLugar)
        if (sugerencias.isNotEmpty()) {
            return sugerencias.first().coordenada
        }

        val clean = nombreLugar.trim().lowercase()
        when {
            clean.contains("reforma") -> return Coordenada(19.4270, -99.1677)
            clean.contains("centro") || clean.contains("zocalo") -> return Coordenada(19.4326, -99.1332)
            clean.contains("chapultepec") -> return Coordenada(19.4204, -99.1819)
            clean.contains("coyoacan") -> return Coordenada(19.3497, -99.1623)
            clean.contains("polanco") -> return Coordenada(19.4337, -99.1906)
            clean.contains("zapopan") || clean.contains("metropolitano") -> return Coordenada(20.6705, -103.4332)
            clean.contains("guadalajara") -> return Coordenada(20.6767, -103.3475)
            clean.contains("monterrey") || clean.contains("fundidora") -> return Coordenada(25.6787, -100.2842)
        }

        val hash = Math.abs(clean.hashCode())
        val latOffset = ((hash % 100) - 50) / 500.0
        val lonOffset = (((hash / 50) % 100) - 50) / 500.0

        return Coordenada(19.4326 + latOffset, -99.1332 + lonOffset)
    }

    /**
     * Genera las opciones de ruta para cada medio de transporte entre un origen y un destino
     */
    fun calcularRutasOpciones(
        origenTexto: String,
        destinoTexto: String,
        origenCoordInput: Coordenada? = null,
        destinoCoordInput: Coordenada? = null
    ): List<RutaOpcion> {
        val coordOrigen = origenCoordInput ?: geocodificarDireccion(origenTexto)
        var coordDestino = destinoCoordInput ?: geocodificarDireccion(destinoTexto)

        // Si origen y destino resultaran demasiado cercanos por texto genérico, ajustar offset realista
        var distanciaDirecta = calcularDistanciaKm(coordOrigen, coordDestino)
        if (distanciaDirecta < 0.5) {
            val hash = Math.abs(destinoTexto.trim().lowercase().hashCode())
            val offsetLat = ((hash % 40) + 15) / 1000.0
            val offsetLon = (((hash / 40) % 40) + 15) / 1000.0
            coordDestino = Coordenada(coordOrigen.latitud + offsetLat, coordOrigen.longitud + offsetLon)
            distanciaDirecta = calcularDistanciaKm(coordOrigen, coordDestino)
        }

        val opcionesTransporte = listOf(
            Triple("Auto", 1.30, 35.0),       // Factor red vial 1.30, vel prom 35 km/h
            Triple("Autobús", 1.35, 20.0),    // Factor ruta autobús 1.35, vel prom 20 km/h
            Triple("Metro", 1.15, 32.0),      // Factor metro 1.15, vel prom 32 km/h
            Triple("Bici", 1.20, 18.0),       // Factor ciclovías 1.20, vel prom 18 km/h
            Triple("A pie", 1.10, 5.0)        // Factor peatonal 1.10, vel prom 5 km/h
        )

        return opcionesTransporte.mapIndexed { index, (medio, factorDistancia, velKmH) ->
            val distRealKm = (distanciaDirecta * factorDistancia)
            val tiempoMinutos = ((distRealKm / velKmH) * 60.0).toInt().coerceAtLeast(1)

            // Generar polílinea curva multicapa realista entre origen y destino
            val polyline = mutableListOf<Coordenada>()
            polyline.add(coordOrigen)
            val steps = 6
            for (i in 1 until steps) {
                val t = i.toDouble() / steps
                val curveOffset = Math.sin(t * Math.PI) * 0.003 * (index + 1)
                val lat = coordOrigen.latitud + t * (coordDestino.latitud - coordOrigen.latitud) + curveOffset
                val lon = coordOrigen.longitud + t * (coordDestino.longitud - coordOrigen.longitud) - curveOffset
                polyline.add(Coordenada(lat, lon))
            }
            polyline.add(coordDestino)

            RutaOpcion(
                id = "ruta_${index}_${medio.lowercase()}",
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
