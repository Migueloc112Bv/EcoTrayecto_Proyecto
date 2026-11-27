package com.android.proyecto

import com.android.proyecto.dblocal.*
import com.android.proyecto.repository.AuthRepository
import com.android.proyecto.viewmodels.GamificacionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FakeGamificacionDao : GamificacionDao {
    var usuarioState = MutableStateFlow<UsuarioGamificacionEntity?>(null)
    val retosList = mutableListOf<RetoEntity>()
    val insigniasList = mutableListOf<InsigniaEntity>()

    override fun obtenerEstadoGamificacion(userId: String): Flow<UsuarioGamificacionEntity?> = usuarioState

    override suspend fun obtenerEstadoGamificacionDirecto(userId: String): UsuarioGamificacionEntity? {
        return usuarioState.value
    }

    override suspend fun guardarEstadoGamificacion(estado: UsuarioGamificacionEntity) {
        usuarioState.value = estado
    }

    override fun obtenerRetosPorUsuario(userId: String): Flow<List<RetoEntity>> = MutableStateFlow(retosList)

    override suspend fun obtenerRetosActivosDirecto(userId: String): List<RetoEntity> {
        return retosList.filter { it.estado == "ACTIVO" }
    }

    override suspend fun obtenerRetosDirecto(userId: String): List<RetoEntity> {
        return retosList
    }

    override suspend fun insertarRetos(retos: List<RetoEntity>) {
        retosList.addAll(retos)
    }

    override suspend fun actualizarReto(reto: RetoEntity) {
        val index = retosList.indexOfFirst { it.id == reto.id }
        if (index >= 0) retosList[index] = reto else retosList.add(reto)
    }

    override fun obtenerInsigniasPorUsuario(userId: String): Flow<List<InsigniaEntity>> = MutableStateFlow(insigniasList)

    override suspend fun obtenerInsigniasDirecto(userId: String): List<InsigniaEntity> {
        return insigniasList
    }

    override suspend fun insertarInsignias(insignias: List<InsigniaEntity>) {
        insigniasList.addAll(insignias)
    }

    override suspend fun actualizarInsignia(insignia: InsigniaEntity) {
        val index = insigniasList.indexOfFirst { it.id == insignia.id }
        if (index >= 0) insigniasList[index] = insignia else insigniasList.add(insignia)
    }
}

class GamificacionViewModelTest {

    private lateinit var fakeGamificacionDao: FakeGamificacionDao
    private lateinit var viewModel: GamificacionViewModel

    @Before
    fun setUp() {
        fakeGamificacionDao = FakeGamificacionDao()
        val authRepo = AuthRepository(auth = null)
        viewModel = GamificacionViewModel(
            gamificacionDao = fakeGamificacionDao,
            authRepository = authRepo,
            ioDispatcher = Dispatchers.Unconfined
        )
    }

    @Test
    fun testEvaluacionViajeEnBiciIncrementeXP() = runBlocking {
        viewModel.inicializarDatosPorDefecto()

        val viajeBici = ViajeEntity(
            userId = "default_user",
            medioTransporte = "Bici",
            distanciaKm = 10.0,
            tiempoEstimadoMin = 30,
            emisionesCO2Kg = 0.0
        )

        viewModel.evaluarViajeRegistradoInterno(viajeBici)

        val estadoFinal = fakeGamificacionDao.obtenerEstadoGamificacionDirecto("default_user")
        assertNotNull(estadoFinal)
        assertTrue(estadoFinal!!.puntosXP > 0)
        assertTrue(estadoFinal.tamanoPlantaEscala >= 1.0f)
    }

    @Test
    fun testCumplirRetoOtorgaRecompensa() = runBlocking {
        viewModel.inicializarDatosPorDefecto()

        val viajeReto = ViajeEntity(
            userId = "default_user",
            medioTransporte = "Bici",
            distanciaKm = 25.0, // Supera los 20 km del reto
            tiempoEstimadoMin = 60,
            emisionesCO2Kg = 0.0
        )

        viewModel.evaluarViajeRegistradoInterno(viajeReto)

        val retoBici = fakeGamificacionDao.retosList.find { it.tipoMedio == "Bici" }

        assertNotNull(retoBici)
        assertEquals("COMPLETADO", retoBici!!.estado)
    }

    @Test
    fun testDesbloqueoInsigniaPrimerPaso() = runBlocking {
        viewModel.inicializarDatosPorDefecto()

        val viaje = ViajeEntity(
            userId = "default_user",
            medioTransporte = "A pie",
            distanciaKm = 2.0,
            tiempoEstimadoMin = 20,
            emisionesCO2Kg = 0.0
        )

        viewModel.evaluarViajeRegistradoInterno(viaje)

        val insignias = fakeGamificacionDao.obtenerInsigniasDirecto("default_user")
        val primerPaso = insignias.find { it.id == "primer_paso" }

        assertNotNull(primerPaso)
        assertTrue(primerPaso!!.desbloqueada)
    }
}
