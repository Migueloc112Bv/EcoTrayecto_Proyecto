package com.android.proyecto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.proyecto.dblocal.GamificacionDao
import com.android.proyecto.dblocal.UsuarioGamificacionEntity
import com.android.proyecto.dblocal.ViajeDao
import com.android.proyecto.dblocal.ViajeEntity
import com.android.proyecto.models.Coordenada
import com.android.proyecto.models.LugarSugerencia
import com.android.proyecto.models.RutaOpcion
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.repository.FirebaseSyncRepository
import com.android.proyecto.repository.MapRoutesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RangoVelocidad(val minKmH: Double, val maxKmH: Double, val descripcion: String)

class ViajeViewModel(
    private val viajeDao: ViajeDao,
    private val authRepository: AuthRepository = AuthRepository(),
    private val gamificacionDao: GamificacionDao? = null,
    private val mapRoutesRepository: MapRoutesRepository = MapRoutesRepository(),
    private val firebaseSyncRepository: FirebaseSyncRepository = FirebaseSyncRepository()
) : ViewModel() {

    // Diccionario con los factores de emisión promedio (kg CO2 / km por pasajero)
    val factoresEmision = mapOf(
        "Auto" to 0.192,
        "Transporte Público" to 0.048,
        "Bici" to 0.0,
        "A pie" to 0.0
    )

    // Rangos de velocidad razonables para transporte urbano (km/h)
    val rangosVelocidad = mapOf(
        "A pie" to RangoVelocidad(1.0, 15.0, "1 a 15 km/h"),
        "Bici" to RangoVelocidad(5.0, 45.0, "5 a 45 km/h"),
        "Transporte Público" to RangoVelocidad(5.0, 100.0, "5 a 100 km/h"),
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
     * Consulta las sugerencias de lugares específicos para Autocomplete / Geocoding API de forma asíncrona
     */
    suspend fun buscarSugerenciasLugares(consulta: String): List<LugarSugerencia> = withContext(Dispatchers.IO) {
        mapRoutesRepository.buscarSugerenciasLugares(consulta)
    }

    /**
     * Calcula las opciones de ruta alternativas desde el Mapa e inyecta la huella de CO2 calculada de forma asíncrona
     */
    suspend fun calcularRutasDesdeMapa(
        origenTexto: String,
        destinoTexto: String,
        origenCoord: Coordenada? = null,
        destinoCoord: Coordenada? = null
    ): List<RutaOpcion> = withContext(Dispatchers.IO) {
        if (origenTexto.isBlank() || destinoTexto.isBlank()) return@withContext emptyList()

        val opcionesBasicas = mapRoutesRepository.calcularRutasOpciones(
            origenTexto = origenTexto,
            destinoTexto = destinoTexto,
            origenCoordInput = origenCoord,
            destinoCoordInput = destinoCoord
        )
        opcionesBasicas.map { opcion ->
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
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Verificar límite diario de 15 trayectos (RF8)
                val cal = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }
                val viajesHoy = viajeDao.contarViajesDelDia(userId, cal.timeInMillis)
                if (viajesHoy >= 15) {
                    withContext(Dispatchers.Main) {
                        onError("Has alcanzado el límite máximo de 15 trayectos registrados por día.")
                    }
                    return@launch
                }

                viajeDao.insertarViaje(nuevoViaje)
                firebaseSyncRepository.subirViaje(nuevoViaje)

                if (gamificacionDao != null) {
                    actualizarGamificacionTrasViaje(nuevoViaje, userId)
                }
                withContext(Dispatchers.Main) {
                    onSuccess()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError("Error al guardar el viaje: ${e.message}")
                }
            }
        }
    }

    private suspend fun actualizarGamificacionTrasViaje(viaje: ViajeEntity, userId: String) {
        val gDao = gamificacionDao ?: return
        val estadoActual = gDao.obtenerEstadoGamificacionDirecto(userId) ?: UsuarioGamificacionEntity(userId = userId)

        var puntosGanados = 0
        var incrementoEscala = 0.0f
        var nuevosRetosCompletados = 0

        when (viaje.medioTransporte) {
            "Bici", "A pie" -> puntosGanados += (viaje.distanciaKm * 10).toInt()
            "Transporte Público", "Metro", "Autobús" -> puntosGanados += (viaje.distanciaKm * 5).toInt()
            "Auto" -> if (viaje.distanciaKm > 15) puntosGanados -= 10
        }

        val retosActivos = gDao.obtenerRetosActivosDirecto(userId)
        retosActivos.forEach { reto ->
            if (reto.tipoMedio == viaje.medioTransporte || (reto.tipoMedio == "Transporte Público" && (viaje.medioTransporte == "Metro" || viaje.medioTransporte == "Autobús")) || reto.tipoMedio == "Cualquiera") {
                val nuevoProgreso = reto.progresoActual + viaje.distanciaKm
                val completado = nuevoProgreso >= reto.meta

                val retoActualizado = reto.copy(
                    progresoActual = nuevoProgreso,
                    estado = if (completado) "COMPLETADO" else "ACTIVO"
                )
                gDao.actualizarReto(retoActualizado)

                if (completado && reto.estado == "ACTIVO") {
                    puntosGanados += reto.puntosRecompensa
                    incrementoEscala += 0.08f
                    nuevosRetosCompletados++
                }
            }
        }

        var nuevasInsigniasCount = 0
        val insigniasDirecto = gDao.obtenerInsigniasDirecto(userId)
        insigniasDirecto.forEach { insignia ->
            if (!insignia.desbloqueada) {
                val cumplir = when (insignia.criterioTipo) {
                    "PRIMER_VIAJE" -> true
                    "CERO_EMISIONES" -> (viaje.medioTransporte == "Bici" || viaje.medioTransporte == "A pie") && viaje.distanciaKm >= insignia.criterioValor
                    "KM_TRANSPORTE_PUBLICO", "KM_METRO_BUS" -> (viaje.medioTransporte == "Transporte Público" || viaje.medioTransporte == "Metro" || viaje.medioTransporte == "Autobús") && viaje.distanciaKm >= insignia.criterioValor
                    "KM_BICI" -> viaje.medioTransporte == "Bici" && viaje.distanciaKm >= insignia.criterioValor
                    "XP_TOTAL" -> (estadoActual.puntosXP + puntosGanados) >= insignia.criterioValor
                    else -> false
                }

                if (cumplir) {
                    val insigniaDesbloqueada = insignia.copy(desbloqueada = true, fechaDesbloqueo = System.currentTimeMillis())
                    gDao.actualizarInsignia(insigniaDesbloqueada)
                    puntosGanados += insignia.puntosOtorgados
                    incrementoEscala += 0.12f
                    nuevasInsigniasCount++
                }
            }
        }

        val nuevosPuntos = (estadoActual.puntosXP + puntosGanados).coerceAtLeast(0)
        val nuevaEscala = (estadoActual.tamanoPlantaEscala + incrementoEscala).coerceIn(0.5f, 2.0f)
        val nuevoNivel = when {
            nuevosPuntos < 150 -> 1
            nuevosPuntos < 400 -> 2
            nuevosPuntos < 800 -> 3
            nuevosPuntos < 1500 -> 4
            else -> 5
        }

        val estadoFinal = estadoActual.copy(
            puntosXP = nuevosPuntos,
            nivel = nuevoNivel,
            tamanoPlantaEscala = nuevaEscala,
            saludPlanta = 100,
            ultimaConexion = System.currentTimeMillis(),
            retosCompletados = estadoActual.retosCompletados + nuevosRetosCompletados,
            insigniasDesbloqueadas = estadoActual.insigniasDesbloqueadas + nuevasInsigniasCount
        )

        gDao.guardarEstadoGamificacion(estadoFinal)

        val r = gDao.obtenerRetosDirecto(userId)
        val i = gDao.obtenerInsigniasDirecto(userId)
        firebaseSyncRepository.sincronizarGamificacion(estadoFinal, r, i)
    }
}

