package com.android.proyecto.repository

import android.content.Context
import android.location.Geocoder
import com.android.proyecto.models.Coordenada
import com.android.proyecto.models.LugarSugerencia
import java.util.Locale

class PlacesAutocompleteRepository(private val context: Context? = null) {

    // Catálogo de referencia de lugares populares
    private val lugaresCatalogo = listOf(
        LugarSugerencia("cdmx_centro", "Centro Histórico", "Ciudad de México, CDMX", Coordenada(19.4326, -99.1332)),
        LugarSugerencia("cdmx_reforma", "Paseo de la Reforma", "Cuauhtémoc, Ciudad de México", Coordenada(19.4270, -99.1677)),
        LugarSugerencia("cdmx_chapultepec", "Bosque de Chapultepec", "Miguel Hidalgo, Ciudad de México", Coordenada(19.4204, -99.1819)),
        LugarSugerencia("cdmx_coyoacan", "Coyoacán Centro", "Coyoacán, Ciudad de México", Coordenada(19.3497, -99.1623)),
        LugarSugerencia("cdmx_polanco", "Polanco", "Miguel Hidalgo, Ciudad de México", Coordenada(19.4337, -99.1906)),
        LugarSugerencia("gdl_centro", "Guadalajara Centro", "Guadalajara, Jalisco", Coordenada(20.6767, -103.3475)),
        LugarSugerencia("gdl_metropolitano", "Parque Metropolitano", "Zapopan, Jalisco", Coordenada(20.6705, -103.4332)),
        LugarSugerencia("mty_fundidora", "Parque Fundidora", "Monterrey, Nuevo León", Coordenada(25.6787, -100.2842))
    )

    /**
     * Busca lugares coincidentes usando Geocoder o el catálogo predefinido
     */
    fun buscarSugerencias(consulta: String): List<LugarSugerencia> {
        val query = consulta.trim()
        if (query.length < 2) return emptyList()

        if (context != null && Geocoder.isPresent()) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocationName(query, 5)
                if (!addresses.isNullOrEmpty()) {
                    return addresses.mapIndexed { index, address ->
                        val nombre = address.featureName ?: address.locality ?: query
                        val direccion = address.getAddressLine(0) ?: "${address.locality ?: ""}, ${address.countryName ?: ""}"
                        LugarSugerencia(
                            id = "geo_${index}_${address.latitude}",
                            nombre = nombre,
                            direccion = direccion,
                            coordenada = Coordenada(address.latitude, address.longitude)
                        )
                    }
                }
            } catch (_: Exception) {}
        }

        // Búsqueda en catálogo como respaldo
        return lugaresCatalogo.filter {
            it.nombre.contains(query, ignoreCase = true) ||
            it.direccion.contains(query, ignoreCase = true)
        }
    }
}
