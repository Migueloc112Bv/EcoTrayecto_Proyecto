package com.android.proyecto.repository

import com.android.proyecto.dblocal.GamificacionDao
import com.android.proyecto.dblocal.UsuarioDao
import com.android.proyecto.dblocal.UsuarioEntity
import com.android.proyecto.dblocal.UsuarioGamificacionEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

// Definición de estados posibles para la autenticación
sealed class AuthResult<out T> {
    data class Success<out T>(val data: T) : AuthResult<T>()
    data class Error(val exception: Exception) : AuthResult<Nothing>()
}

class AuthRepository(
    private val usuarioDao: UsuarioDao? = null,
    private val gamificacionDao: GamificacionDao? = null,
    private val auth: FirebaseAuth? = try { FirebaseAuth.getInstance() } catch (_: Exception) { null },
    private val firebaseSyncRepository: FirebaseSyncRepository = FirebaseSyncRepository()
) {

    private var mockUserId: String? = null

    // Comprobar si ya hay una sesión activa
    val currentUser: FirebaseUser?
        get() = try { auth?.currentUser } catch (_: Exception) { null }

    val currentUserId: String?
        get() = try { auth?.currentUser?.uid } catch (_: Exception) { null } ?: mockUserId

    /**
     * Encripta la contraseña ingresada utilizando SHA-256
     */
    fun hashPassword(contrasena: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(contrasena.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Valida si la cadena ingresada cumple con el formato estándar de correo electrónico
     */
    fun esEmailValido(email: String): Boolean {
        val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        return email.isNotBlank() && emailRegex.matches(email)
    }

    /**
     * Valida que la contraseña cumpla con los requisitos mínimos de seguridad al crear una cuenta
     */
    fun validarContrasenaSegura(contrasena: String): String? {
        if (contrasena.length < 8) {
            return "La contraseña debe tener al menos 8 caracteres."
        }
        if (!contrasena.any { it.isUpperCase() }) {
            return "La contraseña debe incluir al menos una letra mayúscula (A-Z)."
        }
        if (!contrasena.any { it.isLowerCase() }) {
            return "La contraseña debe incluir al menos una letra minúscula (a-z)."
        }
        if (!contrasena.any { it.isDigit() } && !contrasena.any { "!@#$%^&*()_+-=[]{}|;:,.<>?".contains(it) }) {
            return "La contraseña debe incluir al menos un número o símbolo especial."
        }
        return null
    }

    /**
     * Obtiene el perfil de usuario actual almacenado en la BD
     */
    suspend fun obtenerUsuarioActual(): UsuarioEntity? {
        val uid = currentUserId ?: return null
        return usuarioDao?.obtenerUsuarioPorUserId(uid) ?: usuarioDao?.obtenerUsuarioPorEmailONombre(uid)
    }

    /**
     * Obtiene un flujo reactivo del perfil de usuario actual almacenado en la BD
     */
    fun obtenerUsuarioActualFlow(): kotlinx.coroutines.flow.Flow<UsuarioEntity?> {
        val uid = currentUserId ?: return kotlinx.coroutines.flow.flowOf(null)
        return usuarioDao?.obtenerUsuarioFlowPorUserId(uid) ?: kotlinx.coroutines.flow.flowOf(null)
    }

    /**
     * Inicia sesión verificando credenciales en Firebase Cloud Auth y sincronizando el perfil localmente
     */
    suspend fun login(identificador: String, contrasena: String): AuthResult<String> {
        val cleanId = identificador.trim().lowercase()

        if (cleanId.isBlank()) {
            return AuthResult.Error(IllegalArgumentException("Ingresa tu correo electrónico o nombre de usuario."))
        }

        if (contrasena.isBlank()) {
            return AuthResult.Error(IllegalArgumentException("Ingresa tu contraseña."))
        }

        val passHash = hashPassword(contrasena)
        val firebaseAuth = auth

        // 1. Si Firebase Auth está activo, autenticar prioritariamente en la nube
        if (firebaseAuth != null) {
            val emailParaAuth = if (esEmailValido(cleanId)) {
                cleanId
            } else {
                val localUser = usuarioDao?.obtenerUsuarioPorEmailONombre(cleanId)
                localUser?.email ?: firebaseSyncRepository.obtenerEmailPorNombreUsuarioRemoto(cleanId) ?: cleanId
            }

            return try {
                val result = firebaseAuth.signInWithEmailAndPassword(emailParaAuth, contrasena).await()
                val userId = result.user?.uid ?: "firebase_user"
                mockUserId = userId

                // Sincronizar el perfil del usuario localmente en Room si es un nuevo dispositivo, y asegurar copia en Firestore
                if (usuarioDao != null) {
                    val localUser = usuarioDao.obtenerUsuarioPorUserId(userId)
                    if (localUser == null) {
                        val perfilRemoto = firebaseSyncRepository.obtenerPerfilRemoto(userId)
                        val nuevoUsuarioLocal = UsuarioEntity(
                            email = result.user?.email ?: emailParaAuth,
                            nombreUsuario = perfilRemoto?.nombreUsuario ?: result.user?.displayName ?: emailParaAuth.substringBefore("@"),
                            passwordHash = passHash,
                            userId = userId,
                            fechaRegistro = perfilRemoto?.fechaRegistro ?: System.currentTimeMillis()
                        )
                        usuarioDao.insertarUsuario(nuevoUsuarioLocal)
                        firebaseSyncRepository.sincronizarPerfil(nuevoUsuarioLocal)
                    } else {
                        firebaseSyncRepository.sincronizarPerfil(localUser)
                    }
                }

                // Garantizar la inicialización del estado de gamificación local en Room y sincronización en Firestore
                if (gamificacionDao != null) {
                    var estadoGam = gamificacionDao.obtenerEstadoGamificacionDirecto(userId)
                    if (estadoGam == null) {
                        estadoGam = UsuarioGamificacionEntity(userId = userId)
                        gamificacionDao.guardarEstadoGamificacion(estadoGam)
                    }
                    firebaseSyncRepository.sincronizarGamificacion(estadoGam, emptyList(), emptyList())
                }

                AuthResult.Success(userId)
            } catch (e: FirebaseAuthInvalidUserException) {
                AuthResult.Error(IllegalArgumentException("Correo/usuario o contraseña incorrectos. Verifica tus datos."))
            } catch (e: FirebaseAuthInvalidCredentialsException) {
                AuthResult.Error(IllegalArgumentException("Correo/usuario o contraseña incorrectos. Verifica tus datos."))
            } catch (e: Exception) {
                // Si falla por problemas de red/sin conexión, intentar autenticar con Room local si ya existía el perfil
                val usuarioEnBD = usuarioDao?.obtenerUsuarioPorEmailONombre(cleanId)
                if (usuarioEnBD != null && usuarioEnBD.passwordHash == passHash) {
                    mockUserId = usuarioEnBD.userId
                    AuthResult.Success(usuarioEnBD.userId)
                } else {
                    AuthResult.Error(IllegalArgumentException("Correo/usuario o contraseña incorrectos. Verifica tus datos."))
                }
            }
        }

        // 2. Si Firebase Auth no está disponible (ej. entorno de pruebas unitarias o desarrollo offline)
        val usuarioEnBD = usuarioDao?.obtenerUsuarioPorEmailONombre(cleanId)
        if (usuarioDao != null) {
            if (usuarioEnBD == null || usuarioEnBD.passwordHash != passHash) {
                return AuthResult.Error(IllegalArgumentException("Correo/usuario o contraseña incorrectos. Verifica tus datos."))
            }
            val userId = usuarioEnBD.userId
            mockUserId = userId
            return AuthResult.Success(userId)
        }

        val userId = cleanId.hashCode().toString()
        mockUserId = userId
        return AuthResult.Success(userId)
    }

    /**
     * Sobrecarga para compatibilidad previa
     */
    suspend fun registro(email: String, contrasena: String): AuthResult<String> {
        return registro(email.substringBefore("@"), email, contrasena, "Planty")
    }

    /**
     * Registra un nuevo usuario creando su perfil con nombre de usuario, correo, contraseña encriptada y mascota personalizada
     */
    suspend fun registro(
        nombreUsuario: String,
        email: String,
        contrasena: String,
        nombreMascota: String = "Planty"
    ): AuthResult<String> {
        if (nombreUsuario.isBlank()) {
            return AuthResult.Error(IllegalArgumentException("Por favor ingresa tu nombre de usuario."))
        }

        val cleanEmail = email.trim().lowercase()
        if (!esEmailValido(cleanEmail)) {
            return AuthResult.Error(IllegalArgumentException("Ingresa un correo electrónico válido (ejemplo: usuario@dominio.com)"))
        }

        val errorContrasena = validarContrasenaSegura(contrasena)
        if (errorContrasena != null) {
            return AuthResult.Error(IllegalArgumentException(errorContrasena))
        }

        // Verificar si ya existe en la base de datos local
        if (usuarioDao != null && usuarioDao.existeUsuario(cleanEmail)) {
            return AuthResult.Error(IllegalArgumentException("El correo ya está registrado. Por favor inicia sesión."))
        }

        val petName = if (nombreMascota.isBlank()) "Planty" else nombreMascota.trim()
        val passHash = hashPassword(contrasena)
        val generatedUserId = java.util.UUID.randomUUID().toString()

        val firebaseAuth = auth
        if (firebaseAuth == null) {
            val nuevoUsuario = UsuarioEntity(
                email = cleanEmail,
                nombreUsuario = nombreUsuario.trim(),
                passwordHash = passHash,
                userId = generatedUserId
            )
            val estadoGam = UsuarioGamificacionEntity(
                userId = generatedUserId,
                nombreMascota = petName
            )
            try {
                usuarioDao?.insertarUsuario(nuevoUsuario)
                gamificacionDao?.guardarEstadoGamificacion(estadoGam)
                firebaseSyncRepository.sincronizarPerfil(nuevoUsuario)
                firebaseSyncRepository.sincronizarGamificacion(estadoGam, emptyList(), emptyList())
            } catch (e: Exception) {
                return AuthResult.Error(IllegalArgumentException("Error al registrar el usuario en la base de datos: ${e.message}"))
            }
            mockUserId = generatedUserId
            return AuthResult.Success(generatedUserId)
        }

        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, contrasena).await()
            val userId = result.user?.uid ?: generatedUserId

            val nuevoUsuario = UsuarioEntity(
                email = cleanEmail,
                nombreUsuario = nombreUsuario.trim(),
                passwordHash = passHash,
                userId = userId
            )
            val estadoGam = UsuarioGamificacionEntity(
                userId = userId,
                nombreMascota = petName
            )
            usuarioDao?.insertarUsuario(nuevoUsuario)
            gamificacionDao?.guardarEstadoGamificacion(estadoGam)
            firebaseSyncRepository.sincronizarPerfil(nuevoUsuario)
            firebaseSyncRepository.sincronizarGamificacion(estadoGam, emptyList(), emptyList())

            mockUserId = userId
            AuthResult.Success(userId)
        } catch (e: FirebaseAuthUserCollisionException) {
            AuthResult.Error(IllegalArgumentException("El correo ya está registrado. Por favor inicia sesión."))
        } catch (e: Exception) {
            AuthResult.Error(e)
        }
    }

    fun cerrarSesion() {
        mockUserId = null
        try {
            auth?.signOut()
        } catch (_: Exception) {}
    }

    /**
     * Envía un correo con el enlace para restablecer la contraseña mediante Firebase Auth (RF3)
     */
    suspend fun restablecerContrasena(email: String): AuthResult<Unit> {
        val cleanEmail = email.trim().lowercase()
        if (!esEmailValido(cleanEmail)) {
            return AuthResult.Error(IllegalArgumentException("Ingresa un correo electrónico válido."))
        }
        val firebaseAuth = auth
        if (firebaseAuth != null) {
            return try {
                firebaseAuth.sendPasswordResetEmail(cleanEmail).await()
                AuthResult.Success(Unit)
            } catch (e: Exception) {
                AuthResult.Error(IllegalArgumentException("Error al enviar el correo de recuperación: ${e.message}"))
            }
        }
        return AuthResult.Success(Unit)
    }

    /**
     * Actualiza el nombre de usuario local y remotamente (RF6)
     */
    suspend fun actualizarNombreUsuario(nuevoNombre: String): AuthResult<Unit> {
        val cleanNombre = nuevoNombre.trim()
        if (cleanNombre.isBlank()) {
            return AuthResult.Error(IllegalArgumentException("El nombre de usuario no puede estar vacío."))
        }
        val uid = currentUserId ?: return AuthResult.Error(IllegalArgumentException("No hay sesión activa."))
        try {
            usuarioDao?.actualizarNombreUsuario(uid, cleanNombre)

            val firebaseAuth = auth
            if (firebaseAuth != null && currentUser != null) {
                try {
                    val profileUpdates = com.google.firebase.auth.UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanNombre)
                        .build()
                    currentUser?.updateProfile(profileUpdates)?.await()
                } catch (_: Exception) {}
            }

            val usuario = usuarioDao?.obtenerUsuarioPorUserId(uid)
                ?: UsuarioEntity(userId = uid, email = currentUser?.email ?: "", nombreUsuario = cleanNombre, passwordHash = "")
            firebaseSyncRepository.sincronizarPerfil(usuario)

            return AuthResult.Success(Unit)
        } catch (e: Exception) {
            return AuthResult.Error(IllegalArgumentException("Error al actualizar el nombre de usuario: ${e.message}"))
        }
    }

    /**
     * Elimina definitivamente la cuenta del usuario autenticado de Firebase y de la BD local (RF17)
     */
    suspend fun eliminarCuentaDefinitiva(contrasena: String): AuthResult<Unit> {
        val uid = currentUserId ?: return AuthResult.Error(IllegalArgumentException("No hay una sesión activa."))
        val passHash = hashPassword(contrasena)

        val firebaseAuth = auth
        if (firebaseAuth != null && currentUser != null) {
            try {
                val email = currentUser?.email ?: ""
                if (email.isNotBlank()) {
                    firebaseAuth.signInWithEmailAndPassword(email, contrasena).await()
                }
                currentUser?.delete()?.await()
            } catch (e: Exception) {
                return AuthResult.Error(IllegalArgumentException("Contraseña incorrecta o error al eliminar cuenta: ${e.message}"))
            }
        } else {
            val userLocal = usuarioDao?.obtenerUsuarioPorUserId(uid)
            if (userLocal != null && userLocal.passwordHash != passHash) {
                return AuthResult.Error(IllegalArgumentException("Contraseña incorrecta."))
            }
        }

        try {
            usuarioDao?.eliminarUsuarioPorUserId(uid)
        } catch (_: Exception) {}

        cerrarSesion()
        return AuthResult.Success(Unit)
    }
}
