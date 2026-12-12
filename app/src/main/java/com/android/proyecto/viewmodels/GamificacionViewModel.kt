package com.android.proyecto.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.proyecto.dblocal.*
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.repository.FirebaseSyncRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class GamificacionViewModel(
    private val gamificacionDao: GamificacionDao,
    private val authRepository: AuthRepository = AuthRepository(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val firebaseSyncRepository: FirebaseSyncRepository = FirebaseSyncRepository()
) : ViewModel() {

    private val userId = authRepository.currentUser?.uid ?: authRepository.currentUserId ?: "default_user"

    val estadoGamificacion: StateFlow<UsuarioGamificacionEntity> = gamificacionDao.obtenerEstadoGamificacion(userId)
        .map { it ?: UsuarioGamificacionEntity(userId = userId) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UsuarioGamificacionEntity(userId = userId)
        )

    val retos: StateFlow<List<RetoEntity>> = gamificacionDao.obtenerRetosPorUsuario(userId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val insignias: StateFlow<List<InsigniaEntity>> = gamificacionDao.obtenerInsigniasPorUsuario(userId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch(ioDispatcher) {
            inicializarDatosPorDefecto()
            evaluarInactividadYRetosExpirados()
        }
    }

    /**
     * Inicializa retos semanales e insignias catálogo dinámicas si no existen previamente en la BD
     */
    suspend fun inicializarDatosPorDefecto() {
        val estadoExistente = gamificacionDao.obtenerEstadoGamificacionDirecto(userId)
        if (estadoExistente == null) {
            gamificacionDao.guardarEstadoGamificacion(UsuarioGamificacionEntity(userId = userId))
        }

        val retosExistentes = gamificacionDao.obtenerRetosActivosDirecto(userId)
        if (retosExistentes.isEmpty()) {
            val retosIniciales = listOf(
                RetoEntity(
                    id = "${userId}_reto_bici",
                    userId = userId,
                    titulo = "20 km en Bici",
                    descripcion = "Recorre 20 km en bicicleta durante esta semana.",
                    tipoMedio = "Bici",
                    meta = 20.0,
                    puntosRecompensa = 120
                ),
                RetoEntity(
                    id = "${userId}_reto_transporte",
                    userId = userId,
                    titulo = "Semana Sostenible",
                    descripcion = "Usa transporte público por 15 km.",
                    tipoMedio = "Transporte Público",
                    meta = 15.0,
                    puntosRecompensa = 100
                ),
                RetoEntity(
                    id = "${userId}_reto_apie",
                    userId = userId,
                    titulo = "Caminante Verde",
                    descripcion = "Camina 5 km a pie durante la semana.",
                    tipoMedio = "A pie",
                    meta = 5.0,
                    puntosRecompensa = 80
                )
            )
            gamificacionDao.insertarRetos(retosIniciales)
        }

        val insigniasExistentes = gamificacionDao.obtenerInsigniasDirecto(userId)
        if (insigniasExistentes.isEmpty()) {
            val insigniasIniciales = listOf(
                InsigniaEntity(
                    id = "primer_paso",
                    userId = userId,
                    nombre = "Primer Paso",
                    descripcion = "Registra tu primer trayecto ecológico en la aplicación.",
                    iconoNombre = "DirectionsRun",
                    puntosOtorgados = 50,
                    criterioTipo = "PRIMER_VIAJE",
                    criterioValor = 1.0
                ),
                InsigniaEntity(
                    id = "cero_emisiones",
                    userId = userId,
                    nombre = "Cero Emisiones",
                    descripcion = "Realiza un trayecto sin emisiones de CO2 caminando o en bicicleta.",
                    iconoNombre = "PedalBike",
                    puntosOtorgados = 100,
                    criterioTipo = "CERO_EMISIONES",
                    criterioValor = 1.0
                ),
                InsigniaEntity(
                    id = "transporte_publico",
                    userId = userId,
                    nombre = "Usuario Público",
                    descripcion = "Completa al menos 10 km usando transporte público.",
                    iconoNombre = "Subway",
                    puntosOtorgados = 80,
                    criterioTipo = "KM_TRANSPORTE_PUBLICO",
                    criterioValor = 10.0
                ),
                InsigniaEntity(
                    id = "ciclista_urbano",
                    userId = userId,
                    nombre = "Ciclista Urbano",
                    descripcion = "Completa al menos 10 km en un recorrido en bicicleta.",
                    iconoNombre = "PedalBike",
                    puntosOtorgados = 150,
                    criterioTipo = "KM_BICI",
                    criterioValor = 10.0
                ),
                InsigniaEntity(
                    id = "guardian_verde",
                    userId = userId,
                    nombre = "Guardián Verde",
                    descripcion = "Acumula un total de 500 XP o más demostrando constancia ecológica.",
                    iconoNombre = "Park",
                    puntosOtorgados = 200,
                    criterioTipo = "XP_TOTAL",
                    criterioValor = 500.0
                )
            )
            gamificacionDao.insertarInsignias(insigniasIniciales)
        }

        val estado = gamificacionDao.obtenerEstadoGamificacionDirecto(userId)
        val r = gamificacionDao.obtenerRetosDirecto(userId)
        val i = gamificacionDao.obtenerInsigniasDirecto(userId)
        if (estado != null) {
            firebaseSyncRepository.sincronizarGamificacion(estado, r, i)
        }
    }

    /**
     * Verifica la inactividad (> 7 días) y encoge a Planty si el usuario dejó de usar la app
     */
    suspend fun evaluarInactividadYRetosExpirados() {
        val estadoActual = gamificacionDao.obtenerEstadoGamificacionDirecto(userId) ?: return
        val ahora = System.currentTimeMillis()
        val sieteDiasMs = 7 * 24 * 60 * 60 * 1000L

        var puntos = estadoActual.puntosXP
        var escala = estadoActual.tamanoPlantaEscala
        var salud = estadoActual.saludPlanta

        // Evaluar inactividad semanal (> 7 días sin registrar o abrir app)
        if (ahora - estadoActual.ultimaConexion > sieteDiasMs) {
            puntos = (puntos - 50).coerceAtLeast(0)
            escala = (escala - 0.15f).coerceAtLeast(0.5f)
            salud = (salud - 25).coerceAtLeast(30)
        }

        // Evaluar retos expirados
        val retosActivos = gamificacionDao.obtenerRetosActivosDirecto(userId)
        retosActivos.forEach { reto ->
            if (ahora > reto.fechaFin && reto.progresoActual < reto.meta) {
                val retoFallido = reto.copy(estado = "FALLIDO")
                gamificacionDao.actualizarReto(retoFallido)

                puntos = (puntos - 20).coerceAtLeast(0)
                escala = (escala - 0.05f).coerceAtLeast(0.5f)
            }
        }

        val nuevoNivel = calcularNivel(puntos)
        val estadoActualizado = estadoActual.copy(
            puntosXP = puntos,
            nivel = nuevoNivel,
            tamanoPlantaEscala = escala,
            saludPlanta = salud,
            ultimaConexion = ahora
        )
        gamificacionDao.guardarEstadoGamificacion(estadoActualizado)

        val r = gamificacionDao.obtenerRetosDirecto(userId)
        val i = gamificacionDao.obtenerInsigniasDirecto(userId)
        firebaseSyncRepository.sincronizarGamificacion(estadoActualizado, r, i)
    }

    /**
     * Evalúa los viajes registrados contra retos e insignias, haciendo crecer a Planty
     */
    fun evaluarViajeRegistrado(viaje: ViajeEntity) {
        viewModelScope.launch(ioDispatcher) {
            evaluarViajeRegistradoInterno(viaje)
        }
    }

    suspend fun evaluarViajeRegistradoInterno(viaje: ViajeEntity) {
        val estadoActual = gamificacionDao.obtenerEstadoGamificacionDirecto(userId) ?: UsuarioGamificacionEntity(userId = userId)

        var puntosGanados = 0
        var incrementoEscala = 0.0f
        var nuevosRetosCompletados = 0

        // Puntos por medio ecológico
        when (viaje.medioTransporte) {
            "Bici", "A pie" -> puntosGanados += (viaje.distanciaKm * 10).toInt()
            "Transporte Público", "Metro", "Autobús" -> puntosGanados += (viaje.distanciaKm * 5).toInt()
            "Auto" -> if (viaje.distanciaKm > 15) puntosGanados -= 10
        }

        // Evaluar retos semanales activos
        val retosActivos = gamificacionDao.obtenerRetosActivosDirecto(userId)
        retosActivos.forEach { reto ->
            if (reto.tipoMedio == viaje.medioTransporte || (reto.tipoMedio == "Transporte Público" && (viaje.medioTransporte == "Metro" || viaje.medioTransporte == "Autobús")) || reto.tipoMedio == "Cualquiera") {
                val nuevoProgreso = reto.progresoActual + viaje.distanciaKm
                val completado = nuevoProgreso >= reto.meta

                val retoActualizado = reto.copy(
                    progresoActual = nuevoProgreso,
                    estado = if (completado) "COMPLETADO" else "ACTIVO"
                )
                gamificacionDao.actualizarReto(retoActualizado)

                if (completado && reto.estado == "ACTIVO") {
                    puntosGanados += reto.puntosRecompensa
                    incrementoEscala += 0.08f
                    nuevosRetosCompletados++
                }
            }
        }

        // Evaluar insignias dinámicamente según criterio configurado por Admin
        var nuevasInsigniasCount = 0
        val insigniasDirecto = gamificacionDao.obtenerInsigniasDirecto(userId)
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
                    gamificacionDao.actualizarInsignia(insigniaDesbloqueada)
                    puntosGanados += insignia.puntosOtorgados
                    incrementoEscala += 0.12f
                    nuevasInsigniasCount++
                }
            }
        }

        val nuevosPuntos = (estadoActual.puntosXP + puntosGanados).coerceAtLeast(0)
        val nuevaEscala = (estadoActual.tamanoPlantaEscala + incrementoEscala).coerceIn(0.5f, 2.0f)
        val nuevoNivel = calcularNivel(nuevosPuntos)

        val estadoFinal = estadoActual.copy(
            puntosXP = nuevosPuntos,
            nivel = nuevoNivel,
            tamanoPlantaEscala = nuevaEscala,
            saludPlanta = 100,
            ultimaConexion = System.currentTimeMillis(),
            retosCompletados = estadoActual.retosCompletados + nuevosRetosCompletados,
            insigniasDesbloqueadas = estadoActual.insigniasDesbloqueadas + nuevasInsigniasCount
        )

        gamificacionDao.guardarEstadoGamificacion(estadoFinal)

        val r = gamificacionDao.obtenerRetosDirecto(userId)
        val i = gamificacionDao.obtenerInsigniasDirecto(userId)
        firebaseSyncRepository.sincronizarGamificacion(estadoFinal, r, i)
    }

    private fun calcularNivel(puntos: Int): Int {
        return when {
            puntos < 150 -> 1
            puntos < 400 -> 2
            puntos < 800 -> 3
            puntos < 1500 -> 4
            else -> 5
        }
    }

    fun obtenerNombreNivel(nivel: Int): String {
        return when (nivel) {
            1 -> "Nivel 1: Semilla Verde"
            2 -> "Nivel 2: Brote Urbano"
            3 -> "Nivel 3: Plántula Sostenible"
            4 -> "Nivel 4: Explorador Ecológico"
            else -> "Nivel 5: Árbol Guardián"
        }
    }
}
