package com.android.proyecto.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.repository.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Estado inmutable para la UI
sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    object Authenticated : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel(private val repository: AuthRepository = AuthRepository()) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        // Verificar si el usuario ya inició sesión previamente
        if (repository.currentUser != null || repository.currentUserId != null) {
            _authState.value = AuthState.Authenticated
        }
    }

    fun resetState() {
        _authState.value = AuthState.Idle
    }

    fun login(email: String, contrasena: String) {
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            when (val result = repository.login(email, contrasena)) {
                is AuthResult.Success -> _authState.value = AuthState.Authenticated
                is AuthResult.Error -> _authState.value = AuthState.Error(result.exception.message ?: "Error de autenticación")
            }
        }
    }

    fun registrar(
        nombreUsuario: String,
        email: String,
        contrasena: String,
        nombreMascota: String
    ) {
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            when (val result = repository.registro(nombreUsuario, email, contrasena, nombreMascota)) {
                is AuthResult.Success -> _authState.value = AuthState.Authenticated
                is AuthResult.Error -> _authState.value = AuthState.Error(result.exception.message ?: "Error al registrar")
            }
        }
    }

    fun registrar(email: String, contrasena: String) {
        registrar(email.substringBefore("@"), email, contrasena, "Planty")
    }

    fun cerrarSesion() {
        repository.cerrarSesion()
        _authState.value = AuthState.Idle
    }

    fun restablecerContrasena(email: String, onResultado: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.restablecerContrasena(email)) {
                is AuthResult.Success -> onResultado(true, "Se ha enviado un correo con las instrucciones para restablecer tu contraseña.")
                is AuthResult.Error -> onResultado(false, res.exception.message ?: "Error al enviar correo de recuperación")
            }
        }
    }

    fun actualizarNombreUsuario(nuevoNombre: String, onResultado: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.actualizarNombreUsuario(nuevoNombre)) {
                is AuthResult.Success -> onResultado(true, "Nombre de usuario actualizado con éxito")
                is AuthResult.Error -> onResultado(false, res.exception.message ?: "Error al actualizar nombre")
            }
        }
    }

    fun eliminarCuentaDefinitiva(contrasena: String, onResultado: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.eliminarCuentaDefinitiva(contrasena)) {
                is AuthResult.Success -> {
                    _authState.value = AuthState.Idle
                    onResultado(true, "Tu cuenta ha sido eliminada definitivamente.")
                }
                is AuthResult.Error -> onResultado(false, res.exception.message ?: "Error al eliminar la cuenta")
            }
        }
    }
}
