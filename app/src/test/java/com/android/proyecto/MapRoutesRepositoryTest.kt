package com.android.proyecto

import com.android.proyecto.models.Coordenada
import com.android.proyecto.repository.MapRoutesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MapRoutesRepositoryTest {

    private lateinit var mapRoutesRepository: MapRoutesRepository

    @Before
    fun setUp() {
        mapRoutesRepository = MapRoutesRepository()
    }

    @Test
    fun testCalcularDistanciaKmHaversine() {
        val origen = Coordenada(19.4326, -99.1332) // CDMX Centro
        val destino = Coordenada(19.4270, -99.1677) // Ángel de la Independencia

        val distancia = mapRoutesRepository.calcularDistanciaKm(origen, destino)
        assertTrue(distancia > 0.0)
        assertTrue(distancia < 10.0) // Distancia aproximada real ~3.6 km
    }

    @Test
    fun testGeocodificacionDeterminista() = runBlocking {
        val coord1 = mapRoutesRepository.geocodificarDireccion("Centro Histórico")
        val coord2 = mapRoutesRepository.geocodificarDireccion("Centro Histórico")

        assertEquals(coord1.latitud, coord2.latitud, 0.0001)
        assertEquals(coord1.longitud, coord2.longitud, 0.0001)
    }

    @Test
    fun testCalcularRutasOpcionesGenera4Medios() = runBlocking {
        val rutas = mapRoutesRepository.calcularRutasOpciones("Origen Test", "Destino Test")

        assertNotNull(rutas)
        assertEquals(4, rutas.size) // Auto, Transporte Público, Bici, A pie

        val medios = rutas.map { it.medioTransporte }
        assertTrue(medios.contains("Auto"))
        assertTrue(medios.contains("Transporte Público"))
        assertTrue(medios.contains("Bici"))
        assertTrue(medios.contains("A pie"))
    }
}

