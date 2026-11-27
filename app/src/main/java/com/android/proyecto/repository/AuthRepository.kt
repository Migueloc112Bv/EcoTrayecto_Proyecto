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
    private val auth: FirebaseAuth? = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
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
     * Inicia sesión verificando que el correo o nombre de usuario esté registrado y validando la contraseña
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

        // Verificación en la base de datos local (Room) por Correo o Nombre de Usuario
        val usuarioEnBD = usuarioDao?.obtenerUsuarioPorEmailONombre(cleanId)
        if (usuarioDao != null) {
            if (usuarioEnBD == null) {
                return AuthResult.Error(IllegalArgumentException("El correo o nombre de usuario no está registrado. Por favor crea una cuenta primero."))
            }
            if (usuarioEnBD.passwordHash != passHash) {
                return AuthResult.Error(IllegalArgumentException("Contraseña incorrecta. Verifica tus datos."))
            }
        }

        val emailParaAuth = usuarioEnBD?.email ?: cleanId
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            val userId = usuarioEnBD?.userId ?: cleanId.hashCode().toString()
            mockUserId = userId
            return AuthResult.Success(userId)
        }

        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(emailParaAuth, contrasena).await()
            val userId = result.user?.uid ?: "firebase_user"
            mockUserId = userId
            AuthResult.Success(userId)
        } catch (e: FirebaseAuthInvalidUserException) {
            AuthResult.Error(IllegalArgumentException("El correo o nombre de usuario no está registrado. Por favor crea una cuenta primero."))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            AuthResult.Error(IllegalArgumentException("Contraseña incorrecta. Verifica tus datos."))
        } catch (e: Exception) {
            AuthResult.Error(e)
        }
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
        val generatedUserId = cleanEmail.hashCode().toString()

        val firebaseAuth = auth
        if (firebaseAuth == null) {
            val nuevoUsuario = UsuarioEntity(
                email = cleanEmail,
                nombreUsuario = nombreUsuario.trim(),
                passwordHash = passHash,
                userId = generatedUserId
            )
            try {
                usuarioDao?.insertarUsuario(nuevoUsuario)
                gamificacionDao?.guardarEstadoGamificacion(
                    UsuarioGamificacionEntity(
                        userId = generatedUserId,
                        nombreMascota = petName
                    )
                )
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
            usuarioDao?.insertarUsuario(nuevoUsuario)
            gamificacionDao?.guardarEstadoGamificacion(
                UsuarioGamificacionEntity(
                    userId = userId,
                    nombreMascota = petName
                )
            )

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
}
