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
    private val viajeDao: ViajeDao,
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

    // Flujo que contiene la suma total de emisiones
    val emisionesTotales: StateFlow<Double> = viajeDao.obtenerEmisionesTotales(userId)
        .map { it ?: 0.0 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

    val usuarioNombre: StateFlow<String> = flow {
        val u = authRepository.obtenerUsuarioActual()
        val nombre = u?.nombreUsuario?.takeIf { it.isNotBlank() }
            ?: authRepository.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: authRepository.currentUser?.email?.substringBefore("@")
            ?: "Usuario"
        emit(nombre)
    }.stateIn(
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
