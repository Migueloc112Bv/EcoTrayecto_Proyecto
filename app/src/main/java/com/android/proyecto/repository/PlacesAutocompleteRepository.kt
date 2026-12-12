package com.android.proyecto.repository

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.android.proyecto.models.Coordenada
import com.android.proyecto.models.LugarSugerencia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs

class PlacesAutocompleteRepository(private val context: Context? = null) {

    // Catálogo de referencia ampliado de lugares populares y puntos de interés en México (disponible 100% offline)
    private val lugaresCatalogoMexico = listOf(
        LugarSugerencia("cdmx_centro", "Centro Histórico - Zócalo", "Cuauhtémoc, Ciudad de México, México", Coordenada(19.4326, -99.1332)),
        LugarSugerencia("cdmx_reforma", "Paseo de la Reforma / Ángel", "Cuauhtémoc, Ciudad de México, México", Coordenada(19.4270, -99.1677)),
        LugarSugerencia("cdmx_chapultepec", "Bosque de Chapultepec", "Miguel Hidalgo, Ciudad de México, México", Coordenada(19.4204, -99.1819)),
        LugarSugerencia("cdmx_coyoacan", "Coyoacán Centro", "Coyoacán, Ciudad de México, México", Coordenada(19.3497, -99.1623)),
        LugarSugerencia("cdmx_polanco", "Polanco", "Miguel Hidalgo, Ciudad de México, México", Coordenada(19.4337, -99.1906)),
        LugarSugerencia("cdmx_condesa", "La Condesa", "Cuauhtémoc, Ciudad de México, México", Coordenada(19.4117, -99.1714)),
        LugarSugerencia("cdmx_santafe", "Santa Fe Centro Financiero", "Cuajimalpa, Ciudad de México, México", Coordenada(19.3621, -99.2588)),
        LugarSugerencia("cdmx_insurgentes", "Insurgentes Sur", "Benito Juárez, Ciudad de México, México", Coordenada(19.3754, -99.1782)),
        LugarSugerencia("cdmx_aeropuerto", "Aeropuerto Internacional AICM", "Venustiano Carranza, CDMX, México", Coordenada(19.4361, -99.0719)),
        LugarSugerencia("cdmx_aifa", "Aeropuerto Internacional AIFA", "Zumpango, Estado de México, México", Coordenada(19.7456, -99.0140)),
        LugarSugerencia("cdmx_unam", "Ciudad Universitaria UNAM", "Coyoacán, Ciudad de México, México", Coordenada(19.3326, -99.1873)),
        LugarSugerencia("cdmx_ipn", "IPN Zacatenco", "Gustavo A. Madero, CDMX, México", Coordenada(19.4978, -99.1269)),
        LugarSugerencia("gdl_centro", "Guadalajara Centro", "Guadalajara, Jalisco, México", Coordenada(20.6767, -103.3475)),
        LugarSugerencia("gdl_metropolitano", "Parque Metropolitano", "Zapopan, Jalisco, México", Coordenada(20.6705, -103.4332)),
        LugarSugerencia("gdl_andares", "Plaza Andares", "Zapopan, Jalisco, México", Coordenada(20.7099, -103.4116)),
        LugarSugerencia("gdl_minerva", "La Minerva", "Guadalajara, Jalisco, México", Coordenada(20.6744, -103.3874)),
        LugarSugerencia("mty_fundidora", "Parque Fundidora", "Monterrey, Nuevo León, México", Coordenada(25.6787, -100.2842)),
        LugarSugerencia("mty_macroplaza", "Macroplaza Monterrey", "Monterrey, Nuevo León, México", Coordenada(25.6692, -100.3099)),
        LugarSugerencia("mty_tec", "Tec de Monterrey (ITESM)", "Monterrey, Nuevo León, México", Coordenada(25.6514, -100.2895)),
        LugarSugerencia("qro_centro", "Querétaro Centro Histórico", "Santiago de Querétaro, Qro., México", Coordenada(20.5888, -100.3899)),
        LugarSugerencia("pue_centro", "Puebla Centro Zócalo", "Puebla de Zaragoza, Pue., México", Coordenada(19.0414, -98.2063)),
        LugarSugerencia("merida_centro", "Mérida Centro", "Mérida, Yucatán, México", Coordenada(20.9674, -89.6237)),
        LugarSugerencia("cancun_hotelera", "Zona Hotelera Cancún", "Cancún, Quintana Roo, México", Coordenada(21.1378, -86.7466)),
        LugarSugerencia("tijuana_centro", "Tijuana Centro / Cecut", "Tijuana, Baja California, México", Coordenada(32.5340, -117.0382)),
        LugarSugerencia("leon_centro", "León Centro Histórico", "León, Guanajuato, México", Coordenada(21.1221, -101.6826)),
        LugarSugerencia("toluca_centro", "Toluca Centro", "Toluca, Estado de México, México", Coordenada(19.2926, -99.6569)),
        LugarSugerencia("pachuca_reloj", "Pachuca Reloj Monumental", "Pachuca de Soto, Hidalgo, México", Coordenada(20.1264, -98.7308)),
        LugarSugerencia("cuernavaca_centro", "Cuernavaca Centro", "Cuernavaca, Morelos, México", Coordenada(18.9220, -99.2343)),
        LugarSugerencia("morelia_centro", "Morelia Catedral", "Morelia, Michoacán, México", Coordenada(19.7027, -101.1924))
    )

    /**
     * Verifica si el dispositivo cuenta con conexión activa a internet
     */
    fun tieneConexionInternet(ctx: Context? = context): Boolean {
        if (ctx == null) return false
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val cap = cm.getNetworkCapabilities(network) ?: return false
        return cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Busca sugerencias de lugares con manejo de errores offline
     */
    suspend fun buscarSugerencias(consulta: String): List<LugarSugerencia> = withContext(Dispatchers.IO) {
        val query = consulta.trim()
        if (query.length < 2) return@withContext emptyList()

        val resultadosGeo = mutableListOf<LugarSugerencia>()

        // Solo intentar consulta remota a Geocoder si hay internet activo
        if (context != null && tieneConexionInternet(context) && Geocoder.isPresent()) {
            try {
                val geocoder = Geocoder(context, Locale("es", "MX"))
                val queryMexico = if (query.contains("México", ignoreCase = true) || query.contains("Mexico", ignoreCase = true)) query else "$query, México"

                @Suppress("DEPRECATION")
                val listaPrimary = geocoder.getFromLocationName(
                    queryMexico,
                    10,
                    14.0,   // Latitud Sur México
                    -118.0, // Longitud Oeste México
                    33.0,   // Latitud Norte México
                    -86.0    // Longitud Este México
                )

                val direcciones = mutableListOf<Address>()
                if (!listaPrimary.isNullOrEmpty()) {
                    direcciones.addAll(listaPrimary)
                }

                // Búsqueda secundaria si la consulta principal arroja pocos resultados
                if (direcciones.size < 4 && !query.contains("México", ignoreCase = true)) {
                    @Suppress("DEPRECATION")
                    val listaSecundaria = geocoder.getFromLocationName(query, 6)
                    if (!listaSecundaria.isNullOrEmpty()) {
                        direcciones.addAll(listaSecundaria)
                    }
                }

                direcciones
                    .filter { address ->
                        val esCodigoMX = address.countryCode == "MX" || address.countryName?.contains("Mex", ignoreCase = true) == true
                        val esCoordenadaMX = address.latitude in 14.0..33.0 && address.longitude in -118.0..-86.0
                        esCodigoMX || esCoordenadaMX
                    }
                    .forEachIndexed { index, address ->
                        val (nombre, direccion) = formatearDireccion(address, query)
                        val sug = LugarSugerencia(
                            id = "geo_mx_${index}_${address.latitude}_${address.longitude}",
                            nombre = nombre,
                            direccion = direccion,
                            coordenada = Coordenada(address.latitude, address.longitude)
                        )
                        if (resultadosGeo.none { esDuplicado(it, sug) }) {
                            resultadosGeo.add(sug)
                        }
                    }
            } catch (_: Exception) {
                // Si falla por problemas de red, se pasa de largo al catálogo offline sin crashing
            }
        }

        // Incorporar coincidencias del catálogo local de México (disponible 100% offline)
        val resultadosCatalogo = lugaresCatalogoMexico.filter { cat ->
            cat.nombre.contains(query, ignoreCase = true) ||
            cat.direccion.contains(query, ignoreCase = true)
        }

        // Combinar catálogo local + Geocoder asegurando variedad y sin duplicados
        val listaFinal = mutableListOf<LugarSugerencia>()
        for (cat in resultadosCatalogo) {
            if (listaFinal.none { esDuplicado(it, cat) }) {
                listaFinal.add(cat)
            }
        }
        for (geo in resultadosGeo) {
            if (listaFinal.none { esDuplicado(it, geo) }) {
                listaFinal.add(geo)
            }
        }

        return@withContext listaFinal.take(10)
    }

    /**
     * Formatea de forma limpia el nombre del lugar y la dirección detallada
     */
    private fun formatearDireccion(address: Address, queryOriginal: String): Pair<String, String> {
        val calle = address.thoroughfare
        val numero = address.subThoroughfare
        val colonia = address.subLocality
        val municipioCiudad = address.locality ?: address.subAdminArea ?: address.adminArea
        val estado = address.adminArea
        val lugarEspecifico = address.featureName

        val nombre = when {
            !lugarEspecifico.isNullOrBlank() && lugarEspecifico != numero && !lugarEspecifico.all { it.isDigit() } -> lugarEspecifico
            !calle.isNullOrBlank() && !numero.isNullOrBlank() -> "$calle $numero"
            !calle.isNullOrBlank() -> calle
            !colonia.isNullOrBlank() -> colonia
            !municipioCiudad.isNullOrBlank() -> municipioCiudad
            else -> queryOriginal
        }

        val partesDireccion = listOfNotNull(
            if (nombre != calle && !calle.isNullOrBlank()) calle else null,
            colonia,
            municipioCiudad,
            estado,
            "México"
        ).distinct()

        val direccion = if (partesDireccion.isNotEmpty()) {
            partesDireccion.joinToString(", ")
        } else {
            address.getAddressLine(0) ?: "$nombre, México"
        }

        return Pair(nombre, direccion)
    }

    /**
     * Compara si dos sugerencias representan el mismo lugar aproximado
     */
    private fun esDuplicado(s1: LugarSugerencia, s2: LugarSugerencia): Boolean {
        if (s1.nombre.equals(s2.nombre, ignoreCase = true)) return true
        val latDiff = abs(s1.coordenada.latitud - s2.coordenada.latitud)
        val lonDiff = abs(s1.coordenada.longitud - s2.coordenada.longitud)
        return latDiff < 0.0015 && lonDiff < 0.0015
    }

    /**
     * Versión síncrona de respaldo para compatibilidad
     */
    fun buscarSugerenciasSync(consulta: String): List<LugarSugerencia> {
        val query = consulta.trim()
        if (query.length < 2) return emptyList()

        return lugaresCatalogoMexico.filter {
            it.nombre.contains(query, ignoreCase = true) ||
            it.direccion.contains(query, ignoreCase = true)
        }
    }
}
