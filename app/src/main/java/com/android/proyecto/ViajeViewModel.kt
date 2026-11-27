package com.android.proyecto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.proyecto.dblocal.GamificacionDao
import com.android.proyecto.dblocal.ViajeDao
import com.android.proyecto.dblocal.ViajeEntity
import com.android.proyecto.models.Coordenada
import com.android.proyecto.models.LugarSugerencia
import com.android.proyecto.models.RutaOpcion
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.repository.FirebaseSyncRepository
import com.android.proyecto.repository.MapRoutesRepository
import com.android.proyecto.viewmodels.GamificacionViewModel
import kotlinx.coroutines.launch

data class RangoVelocidad(val minKmH: Double, val maxKmH: Double, val descripcion: String)

class ViajeViewModel(
    private val viajeDao: ViajeDao,
    private val authRepository: AuthRepository = AuthRepository(),
    private val gamificacionDao: GamificacionDao? = null,
    private val mapRoutesRepository: MapRoutesRepository = MapRoutesRepository(),
    private val firebaseSyncRepository: FirebaseSyncRepository = FirebaseSyncRepository()
) : ViewModel() {

    // Diccionario con los factores de emisión promedio (kg CO2 / km por pasajero)
    // Estos valores pueden ajustarse según la normativa local o fuentes científicas (ej. IPCC).
    val factoresEmision = mapOf(
        "Auto" to 0.192,
        "Autobús" to 0.068,
        "Metro" to 0.028,
        "Bici" to 0.0,
        "A pie" to 0.0
    )

    // Rangos de velocidad razonables para transporte urbano (km/h)
    val rangosVelocidad = mapOf(
        "A pie" to RangoVelocidad(1.0, 15.0, "1 a 15 km/h"),
        "Bici" to RangoVelocidad(5.0, 45.0, "5 a 45 km/h"),
        "Metro" to RangoVelocidad(10.0, 120.0, "10 a 120 km/h"),
        "Autobús" to RangoVelocidad(5.0, 90.0, "5 a 90 km/h"),
        "Auto" to RangoVelocidad(5.0, 160.0, "5 a 160 km/h")
    )

    /**
     * Valida si la velocidad promedio (distancia / tiempo) es coherente con el medio de transporte seleccionado.
     * Retorna null si es coherente, o un mensaje descriptivo si la velocidad fuera inusualmente alta o baja.
     */
    fun validarVelocidad(medioTransporte: String, distanciaKm: Double, tiempoMin: Int): String? {
        if (distanciaKm <= 0 || tiempoMin <= 0) return null

        val velocidadKmH = (distanciaKm * 60.0) / tiempoMin
        val rango = rangosVelocidad[medioTransporte] ?: return null

        return when {
            velocidadKmH < rango.minKmH -> {
                String.format(
                    java.util.Locale.getDefault(),
                    "Velocidad incoherente: %.1f km/h es muy lenta para '%s' (rango esperado: %s).",
                    velocidadKmH, medioTransporte, rango.descripcion
                )
            }
            velocidadKmH > rango.maxKmH -> {
                String.format(
                    java.util.Locale.getDefault(),
                    "Velocidad incoherente: %.1f km/h es muy alta para '%s' (rango esperado: %s).",
                    velocidadKmH, medioTransporte, rango.descripcion
                )
            }
            else -> null
        }
    }

    /**
     * Calcula las emisiones basadas en la distancia y el medio de transporte
     */
    fun calcularEmisiones(medioTransporte: String, distanciaKm: Double): Double {
        val factor = factoresEmision[medioTransporte] ?: 0.0
        return distanciaKm * factor
    }

    /**
     * Consulta las sugerencias de lugares específicos para Autocomplete / Geocoding API
     */
    fun buscarSugerenciasLugares(consulta: String): List<LugarSugerencia> {
        return mapRoutesRepository.buscarSugerenciasLugares(consulta)
    }

    /**
     * Calcula las opciones de ruta alternativas desde el Mapa e inyecta la huella de CO2 calculada
     */
    fun calcularRutasDesdeMapa(
        origenTexto: String,
        destinoTexto: String,
        origenCoord: Coordenada? = null,
        destinoCoord: Coordenada? = null
    ): List<RutaOpcion> {
        if (origenTexto.isBlank() || destinoTexto.isBlank()) return emptyList()

        val opcionesBasicas = mapRoutesRepository.calcularRutasOpciones(
            origenTexto = origenTexto,
            destinoTexto = destinoTexto,
            origenCoordInput = origenCoord,
            destinoCoordInput = destinoCoord
        )
        return opcionesBasicas.map { opcion ->
            val emisiones = calcularEmisiones(opcion.medioTransporte, opcion.distanciaKm)
            opcion.copy(emisionesCO2Kg = emisiones)
        }
    }

    /**
     * Guarda la ruta seleccionada desde la vista del Mapa en la base de datos local (Room) y sincroniza en la nube
     */
    fun guardarRutaSeleccionada(
        rutaSeleccionada: RutaOpcion,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        guardarViaje(
            medioTransporte = rutaSeleccionada.medioTransporte,
            distanciaStr = rutaSeleccionada.distanciaKm.toString(),
            tiempoStr = rutaSeleccionada.tiempoMin.toString(),
            onSuccess = onSuccess,
            onError = onError
        )
    }

    /**
     * Guarda el viaje en la base de datos local (Room) y lo respalda en Firebase Cloud Firestore
     */
    fun guardarViaje(
        medioTransporte: String,
        distanciaStr: String,
        tiempoStr: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val distanciaKm = distanciaStr.toDoubleOrNull()
        val tiempoMin = tiempoStr.toIntOrNull()

        if (distanciaKm == null || tiempoMin == null || distanciaKm <= 0 || tiempoMin <= 0) {
            onError("Por favor ingresa valores numéricos válidos mayores a cero.")
            return
        }

        // Validación de coherencia de velocidad según el medio elegido
        val errorVelocidad = validarVelocidad(medioTransporte, distanciaKm, tiempoMin)
        if (errorVelocidad != null) {
            onError(errorVelocidad)
            return
        }

        val userId = authRepository.currentUser?.uid ?: authRepository.currentUserId ?: "default_user"

        val emisionesCalculadas = calcularEmisiones(medioTransporte, distanciaKm)

        // Crear la entidad para Room
        val nuevoViaje = ViajeEntity(
            userId = userId,
            medioTransporte = medioTransporte,
            distanciaKm = distanciaKm,
            tiempoEstimadoMin = tiempoMin,
            emisionesCO2Kg = emisionesCalculadas
        )

        // Ejecutar en una corrutina para no bloquear la UI
        viewModelScope.launch {
            try {
                viajeDao.insertarViaje(nuevoViaje)
                firebaseSyncRepository.subirViaje(nuevoViaje)

                if (gamificacionDao != null) {
                    val gamificacionViewModel = GamificacionViewModel(gamificacionDao, authRepository)
                    gamificacionViewModel.evaluarViajeRegistrado(nuevoViaje)
                }
                onSuccess() // Llamar al callback para cerrar la pantalla o mostrar éxito
            } catch (e: Exception) {
                onError("Error al guardar el viaje: ${e.message}")
            }
        }
    }
}
