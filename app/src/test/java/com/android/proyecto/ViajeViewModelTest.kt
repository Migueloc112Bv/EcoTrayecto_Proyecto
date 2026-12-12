package com.android.proyecto

import com.android.proyecto.dblocal.ViajeDao
import com.android.proyecto.dblocal.ViajeEntity
import com.android.proyecto.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class FakeViajeDao : ViajeDao {
    override suspend fun insertarViaje(viaje: ViajeEntity) {}
    override suspend fun eliminarViaje(viaje: ViajeEntity) {}
    override suspend fun borrarTodoElHistorialPorUsuario(userId: String) {}
    override fun obtenerViajesPorUsuario(userId: String): Flow<List<ViajeEntity>> = flowOf(emptyList())
    override fun obtenerEmisionesTotales(userId: String): Flow<Double?> = flowOf(0.0)
    override suspend fun contarViajesDelDia(userId: String, inicioDiaMs: Long): Int = 0
    override suspend fun actualizarViaje(viaje: ViajeEntity) {}
}

class ViajeViewModelTest {

    private lateinit var viewModel: ViajeViewModel

    @Before
    fun setUp() {
        val fakeDao = FakeViajeDao()
        val authRepo = AuthRepository(auth = null)
        viewModel = ViajeViewModel(fakeDao, authRepo)
    }

    @Test
    fun testVelocidadCoherenteEnBici() {
        // 10 km en 30 min => 20 km/h (rango 5 - 45 km/h)
        val resultado = viewModel.validarVelocidad("Bici", 10.0, 30)
        assertNull(resultado)
    }

    @Test
    fun testVelocidadIncoherenteEnBiciAlta() {
        // 50 km en 10 min => 300 km/h (supera los 45 km/h de la Bici)
        val resultado = viewModel.validarVelocidad("Bici", 50.0, 10)
        assertNotNull(resultado)
    }

    @Test
    fun testVelocidadIncoherenteAPieAlta() {
        // 10 km en 10 min => 60 km/h (supera los 15 km/h de A pie)
        val resultado = viewModel.validarVelocidad("A pie", 10.0, 10)
        assertNotNull(resultado)
    }

    @Test
    fun testCalcularEmisionesAuto() {
        val emisiones = viewModel.calcularEmisiones("Auto", 10.0)
        assertEquals(1.92, emisiones, 0.001)
    }

    @Test
    fun testCalcularEmisionesBiciEsCero() {
        val emisiones = viewModel.calcularEmisiones("Bici", 15.0)
        assertEquals(0.0, emisiones, 0.001)
    }
}
