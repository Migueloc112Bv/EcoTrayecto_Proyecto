package com.android.proyecto.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.proyecto.dblocal.ViajeDao
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.repository.FirebaseSyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PerfilViewModel(
    context: Context,
    private val authRepository: AuthRepository = AuthRepository(),
    private val firebaseSyncRepository: FirebaseSyncRepository = FirebaseSyncRepository()
) : ViewModel() {

    private val prefs = context.getSharedPreferences("ecotrayecto_perfil_prefs", Context.MODE_PRIVATE)

    private val _vehiculoPrincipal = MutableStateFlow(
        prefs.getString("vehiculo_principal", "Auto Compacto (Gasolina)") ?: "Auto Compacto (Gasolina)"
    )
    val vehiculoPrincipal: StateFlow<String> = _vehiculoPrincipal.asStateFlow()

    private val _metaMensualCO2 = MutableStateFlow(
        prefs.getFloat("meta_mensual_co2", 20.0f).toDouble()
    )
    val metaMensualCO2: StateFlow<Double> = _metaMensualCO2.asStateFlow()

    private val _isDarkMode = MutableStateFlow(
        prefs.getBoolean("modo_oscuro", false)
    )
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _recordatorioDiario = MutableStateFlow(
        prefs.getBoolean("recordatorio_diario", true)
    )
    val recordatorioDiario: StateFlow<Boolean> = _recordatorioDiario.asStateFlow()

    private val _alertaMetaCO2 = MutableStateFlow(
        prefs.getBoolean("alerta_meta_co2", true)
    )
    val alertaMetaCO2: StateFlow<Boolean> = _alertaMetaCO2.asStateFlow()

    private val _ultimaSincronizacion = MutableStateFlow(
        prefs.getString("ultima_sincronizacion", "Sin sincronizar") ?: "Sin sincronizar"
    )
    val ultimaSincronizacion: StateFlow<String> = _ultimaSincronizacion.asStateFlow()

    fun obtenerCategoriaVehiculo(): String {
        val vehiculo = _vehiculoPrincipal.value
        return when {
            vehiculo.contains("Bicicleta", ignoreCase = true) || vehiculo.contains("Patín", ignoreCase = true) -> "Bici"
            vehiculo.contains("Público", ignoreCase = true) || vehiculo.contains("Metro", ignoreCase = true) || vehiculo.contains("Autobús", ignoreCase = true) -> "Transporte Público"
            vehiculo.contains("A pie", ignoreCase = true) || vehiculo.contains("Caminar", ignoreCase = true) -> "A pie"
            else -> "Auto"
        }
    }

    fun guardarVehiculoPrincipal(nuevoVehiculo: String) {
        prefs.edit().putString("vehiculo_principal", nuevoVehiculo).apply()
        _vehiculoPrincipal.value = nuevoVehiculo
    }

    fun guardarMetaMensual(nuevaMeta: Double) {
        if (nuevaMeta > 0) {
            prefs.edit().putFloat("meta_mensual_co2", nuevaMeta.toFloat()).apply()
            _metaMensualCO2.value = nuevaMeta
        }
    }

    fun guardarModoOscuro(activado: Boolean) {
        prefs.edit().putBoolean("modo_oscuro", activado).apply()
        _isDarkMode.value = activado
    }

    fun guardarRecordatorioDiario(activado: Boolean) {
        prefs.edit().putBoolean("recordatorio_diario", activado).apply()
        _recordatorioDiario.value = activado
    }

    fun guardarAlertaMetaCO2(activado: Boolean) {
        prefs.edit().putBoolean("alerta_meta_co2", activado).apply()
        _alertaMetaCO2.value = activado
    }

    fun guardarUltimaSincronizacion(fecha: String) {
        prefs.edit().putString("ultima_sincronizacion", fecha).apply()
        _ultimaSincronizacion.value = fecha
    }

    fun sincronizarNubeManual(
        viajeDao: ViajeDao,
        onResultado: (Boolean, String) -> Unit
    ) {
        val userId = authRepository.currentUser?.uid ?: authRepository.currentUserId ?: "default_user"
        viewModelScope.launch {
            val descargados = firebaseSyncRepository.descargarViajesRemotos(userId, viajeDao)
            val fechaActual = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date())
            guardarUltimaSincronizacion(fechaActual)

            onResultado(true, "Respaldo sincronizado en Firestore ($descargados datos remotos actualizados)")
        }
    }

    fun actualizarNombreUsuario(nuevoNombre: String, onResultado: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            when (val res = authRepository.actualizarNombreUsuario(nuevoNombre)) {
                is com.android.proyecto.repository.AuthResult.Success -> onResultado(true, "Nombre actualizado con éxito.")
                is com.android.proyecto.repository.AuthResult.Error -> onResultado(false, res.exception.message ?: "Error al actualizar el nombre.")
            }
        }
    }

    fun eliminarCuentaDefinitiva(contrasena: String, onResultado: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            when (val res = authRepository.eliminarCuentaDefinitiva(contrasena)) {
                is com.android.proyecto.repository.AuthResult.Success -> onResultado(true, "Cuenta eliminada definitivamente.")
                is com.android.proyecto.repository.AuthResult.Error -> onResultado(false, res.exception.message ?: "Error al eliminar la cuenta.")
            }
        }
    }
}
