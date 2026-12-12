package com.android.proyecto

import com.android.proyecto.dblocal.UsuarioDao
import com.android.proyecto.dblocal.UsuarioEntity
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.repository.AuthResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeUsuarioDao : UsuarioDao {
    private val usuarios = mutableMapOf<String, UsuarioEntity>()

    override suspend fun insertarUsuario(usuario: UsuarioEntity) {
        usuarios[usuario.email.lowercase()] = usuario
    }

    override suspend fun obtenerUsuarioPorEmail(email: String): UsuarioEntity? {
        return usuarios[email.lowercase()]
    }

    override suspend fun obtenerUsuarioPorEmailONombre(identificador: String): UsuarioEntity? {
        val clean = identificador.lowercase()
        return usuarios.values.find { it.email.lowercase() == clean || it.nombreUsuario.lowercase() == clean }
    }

    override suspend fun obtenerUsuarioPorUserId(userId: String): UsuarioEntity? {
        return usuarios.values.find { it.userId == userId }
    }

    override fun obtenerUsuarioFlowPorUserId(userId: String): kotlinx.coroutines.flow.Flow<UsuarioEntity?> {
        return kotlinx.coroutines.flow.flowOf(usuarios.values.find { it.userId == userId })
    }

    override suspend fun existeUsuario(email: String): Boolean {
        return usuarios.containsKey(email.lowercase())
    }

    override suspend fun eliminarUsuarioPorUserId(userId: String) {
        usuarios.values.removeIf { it.userId == userId }
    }

    override suspend fun actualizarNombreUsuario(userId: String, nuevoNombre: String) {
        val user = usuarios.values.find { it.userId == userId }
        if (user != null) {
            usuarios[user.email.lowercase()] = user.copy(nombreUsuario = nuevoNombre)
        }
    }
}

class AuthRepositoryTest {

    private lateinit var fakeDao: FakeUsuarioDao
    private lateinit var authRepository: AuthRepository

    @Before
    fun setUp() {
        fakeDao = FakeUsuarioDao()
        authRepository = AuthRepository(usuarioDao = fakeDao, auth = null)
    }

    @Test
    fun testValidacionEmail() {
        assertTrue(authRepository.esEmailValido("usuario@ejemplo.com"))
        assertFalse(authRepository.esEmailValido("usuarioInvalido"))
        assertFalse(authRepository.esEmailValido("usuario@.com"))
    }

    @Test
    fun testValidacionContrasenaSegura() {
        // Corta (< 8 caracteres)
        assertNotNull(authRepository.validarContrasenaSegura("12345"))

        // Sin mayúsculas
        assertNotNull(authRepository.validarContrasenaSegura("password123"))

        // Sin minúsculas
        assertNotNull(authRepository.validarContrasenaSegura("PASSWORD123"))

        // Sin números ni símbolos
        assertNotNull(authRepository.validarContrasenaSegura("Password"))

        // Válida y segura
        assertNull(authRepository.validarContrasenaSegura("Password123!"))
    }

    @Test
    fun testHashPasswordEsDeterminista() {
        val hash1 = authRepository.hashPassword("MiContrasena123")
        val hash2 = authRepository.hashPassword("MiContrasena123")
        assertEquals(hash1, hash2)
        assertEquals(64, hash1.length) // Longitud de SHA-256 en Hex
    }

    @Test
    fun testRegistroYLoginExitoso() = runBlocking {
        val email = "nuevo@ejemplo.com"
        val pass = "Password123!"

        // Registro
        val resReg = authRepository.registro("UsuarioPrueba", email, pass, "Planty")
        assertTrue(resReg is AuthResult.Success)

        // Login correcto
        val resLogin = authRepository.login(email, pass)
        assertTrue(resLogin is AuthResult.Success)
    }

    @Test
    fun testRegistroPerfilCompleto() = runBlocking {
        val resReg = authRepository.registro("Miguel", "miguel@ejemplo.com", "Password123!", "Verdecito")
        assertTrue(resReg is AuthResult.Success)

        val usuario = fakeDao.obtenerUsuarioPorEmail("miguel@ejemplo.com")
        assertNotNull(usuario)
        assertEquals("Miguel", usuario!!.nombreUsuario)
    }

    @Test
    fun testLoginConNombreDeUsuarioExitoso() = runBlocking {
        val email = "miguel@ejemplo.com"
        val nombreUser = "MiguelAngel"
        val pass = "Password123!"

        authRepository.registro(nombreUser, email, pass, "Planty")

        // Login usando nombre de usuario
        val resLogin = authRepository.login("MiguelAngel", pass)
        assertTrue(resLogin is AuthResult.Success)
    }

    @Test
    fun testLoginEmailNoRegistradoPideCrearCuenta() = runBlocking {
        val resLogin = authRepository.login("noregistrado@ejemplo.com", "Password123!")
        assertTrue(resLogin is AuthResult.Error)
        val error = (resLogin as AuthResult.Error).exception
        assertTrue(error.message!!.contains("incorrectos"))
    }

    @Test
    fun testRegistroEmailDuplicadoPideIniciarSesion() = runBlocking {
        val email = "duplicado@ejemplo.com"
        val pass = "Password123!"

        authRepository.registro(email, pass)

        val resDuplicado = authRepository.registro(email, pass)
        assertTrue(resDuplicado is AuthResult.Error)
        val error = (resDuplicado as AuthResult.Error).exception
        assertTrue(error.message!!.contains("El correo ya está registrado"))
    }

    @Test
    fun testLoginContrasenaIncorrectaRechaza() = runBlocking {
        val email = "usuario@ejemplo.com"
        val passCorrecta = "Password123!"
        val passIncorrecta = "Password999!"

        authRepository.registro(email, passCorrecta)

        val resLogin = authRepository.login(email, passIncorrecta)
        assertTrue(resLogin is AuthResult.Error)
        val error = (resLogin as AuthResult.Error).exception
        assertTrue(error.message!!.contains("incorrectos"))
    }

    @Test
    fun testActualizarNombreUsuarioExitoso() = runBlocking {
        val email = "nombre@ejemplo.com"
        val pass = "Password123!"
        authRepository.registro("NombreViejo", email, pass, "Planty")
        authRepository.login(email, pass)

        val resActualizar = authRepository.actualizarNombreUsuario("NombreNuevo")
        assertTrue(resActualizar is AuthResult.Success)

        val usuarioActualizado = fakeDao.obtenerUsuarioPorEmail(email)
        assertNotNull(usuarioActualizado)
        assertEquals("NombreNuevo", usuarioActualizado!!.nombreUsuario)
    }
}
