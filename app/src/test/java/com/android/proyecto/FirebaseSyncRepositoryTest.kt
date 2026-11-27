package com.android.proyecto

import com.android.proyecto.dblocal.InsigniaEntity
import com.android.proyecto.dblocal.RetoEntity
import com.android.proyecto.dblocal.UsuarioEntity
import com.android.proyecto.dblocal.UsuarioGamificacionEntity
import com.android.proyecto.dblocal.ViajeEntity
import com.android.proyecto.repository.FirebaseSyncRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

class FirebaseSyncRepositoryTest {

    private lateinit var syncRepository: FirebaseSyncRepository

    @Before
    fun setUp() {
        // En entorno de pruebas de escritorio sin SDK real de Firestore activo, firestore es null
        syncRepository = FirebaseSyncRepository(firestore = null)
    }

    @Test
    fun testSincronizarPerfilSinFirestore() = runBlocking {
        val usuario = UsuarioEntity(email = "test@eco.com", nombreUsuario = "EcoTester", passwordHash = "hash", userId = "u1")
        val resultado = syncRepository.sincronizarPerfil(usuario)
        assertFalse(resultado)
    }

    @Test
    fun testSubirViajeSinFirestore() = runBlocking {
        val viaje = ViajeEntity(userId = "u1", medioTransporte = "Bici", distanciaKm = 12.0, tiempoEstimadoMin = 30, emisionesCO2Kg = 0.0)
        val resultado = syncRepository.subirViaje(viaje)
        assertFalse(resultado)
    }

    @Test
    fun testDescargarViajesSinFirestore() = runBlocking {
        val fakeDao = FakeViajeDao()
        val descargados = syncRepository.descargarViajesRemotos("u1", fakeDao)
        assertEquals(0, descargados)
    }

    @Test
    fun testSincronizarGamificacionSinFirestore() = runBlocking {
        val estado = UsuarioGamificacionEntity(userId = "u1")
        val retos = listOf(RetoEntity(id = "r1", userId = "u1", titulo = "Reto Bici", descripcion = "Desc", tipoMedio = "Bici", meta = 10.0))
        val insignias = listOf(InsigniaEntity(id = "i1", userId = "u1", nombre = "Insignia Bici", descripcion = "Desc"))

        val resultado = syncRepository.sincronizarGamificacion(estado, retos, insignias)
        assertFalse(resultado)
    }
}
