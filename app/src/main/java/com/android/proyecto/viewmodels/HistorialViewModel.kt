package com.android.proyecto.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.proyecto.dblocal.ViajeDao
import com.android.proyecto.dblocal.ViajeEntity
import com.android.proyecto.repository.AuthRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistorialViewModel(
    val viajeDao: ViajeDao,
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val userId = authRepository.currentUser?.uid ?: authRepository.currentUserId ?: "default_user"

    // Flujo que contiene toda la lista de viajes del usuario
    val historialViajes: StateFlow<List<ViajeEntity>> = viajeDao.obtenerViajesPorUsuario(userId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _filtroPeriodo = kotlinx.coroutines.flow.MutableStateFlow("TODOS")
    val filtroPeriodo: StateFlow<String> = _filtroPeriodo

    private val _filtroTransporte = kotlinx.coroutines.flow.MutableStateFlow("TODOS")
    val filtroTransporte: StateFlow<String> = _filtroTransporte

    val historialViajesFiltrado: StateFlow<List<ViajeEntity>> = kotlinx.coroutines.flow.combine(
        historialViajes,
        _filtroPeriodo,
        _filtroTransporte
    ) { viajes, periodo, transporte ->
        val ahora = System.currentTimeMillis()
        val sieteDiasMs = 7 * 24 * 60 * 60 * 1000L
        val treintaDiasMs = 30L * 24 * 60 * 60 * 1000L

        viajes.filter { viaje ->
            val cumplePeriodo = when (periodo) {
                "SEMANA" -> (ahora - viaje.fechaRegistro) <= sieteDiasMs
                "MES" -> (ahora - viaje.fechaRegistro) <= treintaDiasMs
                else -> true
            }
            val cumpleTransporte = when (transporte) {
                "TODOS" -> true
                else -> viaje.medioTransporte.equals(transporte, ignoreCase = true) ||
                        (transporte == "Transporte Público" && (viaje.medioTransporte == "Metro" || viaje.medioTransporte == "Autobús"))
            }
            cumplePeriodo && cumpleTransporte
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun cambiarFiltroPeriodo(periodo: String) {
        _filtroPeriodo.value = periodo
    }

    fun cambiarFiltroTransporte(transporte: String) {
        _filtroTransporte.value = transporte
    }

    fun actualizarViaje(viaje: ViajeEntity, nuevaDistanciaKm: Double, nuevoTiempoMin: Int) {
        if (nuevaDistanciaKm <= 0 || nuevoTiempoMin <= 0) return
        val factor = when (viaje.medioTransporte) {
            "Auto" -> 0.192
            "Transporte Público", "Metro", "Autobús" -> 0.048
            else -> 0.0
        }
        val nuevasEmisiones = nuevaDistanciaKm * factor
        val viajeActualizado = viaje.copy(
            distanciaKm = nuevaDistanciaKm,
            tiempoEstimadoMin = nuevoTiempoMin,
            emisionesCO2Kg = nuevasEmisiones
        )
        viewModelScope.launch {
            viajeDao.actualizarViaje(viajeActualizado)
        }
    }

    // Flujo que contiene la suma total de emisiones
    val emisionesTotales: StateFlow<Double> = viajeDao.obtenerEmisionesTotales(userId)
        .map { it ?: 0.0 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

    val usuarioNombre: StateFlow<String> = authRepository.obtenerUsuarioActualFlow()
        .map { usuario ->
            usuario?.nombreUsuario?.takeIf { it.isNotBlank() }
                ?: authRepository.currentUser?.displayName?.takeIf { it.isNotBlank() }
                ?: authRepository.currentUser?.email?.substringBefore("@")
                ?: "Usuario"
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "Usuario"
        )

    val usuarioEmailFlow: StateFlow<String> = flow {
        val u = authRepository.obtenerUsuarioActual()
        val email = u?.email
            ?: authRepository.currentUser?.email
            ?: "usuario@ecotrayecto.com"
        emit(email)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = authRepository.currentUser?.email ?: "usuario@ecotrayecto.com"
    )

    val usuarioEmail: String
        get() = authRepository.currentUser?.email ?: "usuario@ecotrayecto.com"

    /**
     * Elimina un viaje del historial del usuario
     */
    fun eliminarViaje(viaje: ViajeEntity) {
        viewModelScope.launch {
            viajeDao.eliminarViaje(viaje)
        }
    }

    /**
     * Limpia completamente todo el historial de viajes del usuario
     */
    fun borrarTodoElHistorial() {
        viewModelScope.launch {
            viajeDao.borrarTodoElHistorialPorUsuario(userId)
        }
    }
}
