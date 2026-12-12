package com.android.proyecto.repository

import com.android.proyecto.dblocal.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirebaseSyncRepository(
    private val firestore: FirebaseFirestore? = try { FirebaseFirestore.getInstance() } catch (_: Exception) { null }
) {

    /**
     * Sincroniza el perfil de usuario local hacia Cloud Firestore
     */
    suspend fun sincronizarPerfil(usuario: UsuarioEntity): Boolean {
        val db = firestore ?: return false
        return try {
            val datos = mapOf(
                "userId" to usuario.userId,
                "email" to usuario.email,
                "nombreUsuario" to usuario.nombreUsuario,
                "fechaRegistro" to usuario.fechaRegistro
            )
            db.collection("usuarios").document(usuario.userId).set(datos).await()
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Descarga el perfil de usuario desde Cloud Firestore por su userId
     */
    suspend fun obtenerPerfilRemoto(userId: String): UsuarioEntity? {
        val db = firestore ?: return null
        return try {
            val doc = db.collection("usuarios").document(userId).get().await()
            if (doc.exists()) {
                val email = doc.getString("email") ?: return null
                val nombreUsuario = doc.getString("nombreUsuario") ?: email.substringBefore("@")
                val fechaRegistro = doc.getLong("fechaRegistro") ?: System.currentTimeMillis()
                UsuarioEntity(
                    userId = userId,
                    email = email,
                    nombreUsuario = nombreUsuario,
                    passwordHash = "",
                    fechaRegistro = fechaRegistro
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Busca el correo electrónico asociado a un nombre de usuario en Firestore
     */
    suspend fun obtenerEmailPorNombreUsuarioRemoto(nombreUsuario: String): String? {
        val db = firestore ?: return null
        return try {
            val snapshot = db.collection("usuarios")
                .whereEqualTo("nombreUsuario", nombreUsuario)
                .get()
                .await()
            snapshot.documents.firstOrNull()?.getString("email")
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Sube un viaje recién registrado a Cloud Firestore
     */
    suspend fun subirViaje(viaje: ViajeEntity): Boolean {
        val db = firestore ?: return false
        return try {
            val docId = "${viaje.userId}_${viaje.id}_${viaje.fechaRegistro}"
            val datos = mapOf(
                "id" to viaje.id,
                "userId" to viaje.userId,
                "medioTransporte" to viaje.medioTransporte,
                "distanciaKm" to viaje.distanciaKm,
                "tiempoEstimadoMin" to viaje.tiempoEstimadoMin,
                "emisionesCO2Kg" to viaje.emisionesCO2Kg,
                "fechaRegistro" to viaje.fechaRegistro
            )
            db.collection("viajes").document(docId).set(datos).await()
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Descarga los viajes respaldados en Cloud Firestore y los guarda en la BD Room local
     */
    suspend fun descargarViajesRemotos(userId: String, viajeDao: ViajeDao): Int {
        val db = firestore ?: return 0
        return try {
            val snapshot = db.collection("viajes")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            var viajesDescargados = 0
            for (doc in snapshot.documents) {
                val medio = doc.getString("medioTransporte") ?: continue
                val dist = doc.getDouble("distanciaKm") ?: continue
                val tiempo = doc.getLong("tiempoEstimadoMin")?.toInt() ?: continue
                val emisiones = doc.getDouble("emisionesCO2Kg") ?: continue
                val fecha = doc.getLong("fechaRegistro") ?: System.currentTimeMillis()

                val viajeEntity = ViajeEntity(
                    userId = userId,
                    medioTransporte = medio,
                    distanciaKm = dist,
                    tiempoEstimadoMin = tiempo,
                    emisionesCO2Kg = emisiones,
                    fechaRegistro = fecha
                )
                viajeDao.insertarViaje(viajeEntity)
                viajesDescargados++
            }
            viajesDescargados
        } catch (_: Exception) {
            0
        }
    }

    /**
     * Sincroniza el estado de gamificación, retos e insignias hacia Cloud Firestore
     */
    suspend fun sincronizarGamificacion(
        estado: UsuarioGamificacionEntity,
        retos: List<RetoEntity>,
        insignias: List<InsigniaEntity>
    ): Boolean {
        val db = firestore ?: return false
        return try {
            // 1. Estado Gamificación & Planty
            val datosGamificacion = mapOf(
                "userId" to estado.userId,
                "nombreMascota" to estado.nombreMascota,
                "puntosXP" to estado.puntosXP,
                "nivel" to estado.nivel,
                "tamanoPlantaEscala" to estado.tamanoPlantaEscala,
                "saludPlanta" to estado.saludPlanta,
                "ultimaConexion" to estado.ultimaConexion,
                "retosCompletados" to estado.retosCompletados,
                "insigniasDesbloqueadas" to estado.insigniasDesbloqueadas
            )
            db.collection("usuario_gamificacion").document(estado.userId).set(datosGamificacion).await()

            // 2. Sincronizar Retos
            retos.forEach { reto ->
                val datosReto = mapOf(
                    "id" to reto.id,
                    "userId" to reto.userId,
                    "titulo" to reto.titulo,
                    "descripcion" to reto.descripcion,
                    "tipoMedio" to reto.tipoMedio,
                    "meta" to reto.meta,
                    "progresoActual" to reto.progresoActual,
                    "puntosRecompensa" to reto.puntosRecompensa,
                    "fechaInicio" to reto.fechaInicio,
                    "fechaFin" to reto.fechaFin,
                    "estado" to reto.estado
                )
                db.collection("retos").document("${reto.userId}_${reto.id}").set(datosReto).await()
            }

            // 3. Sincronizar Insignias
            insignias.forEach { insignia ->
                val datosInsignia = mapOf(
                    "id" to insignia.id,
                    "userId" to insignia.userId,
                    "nombre" to insignia.nombre,
                    "descripcion" to insignia.descripcion,
                    "iconoNombre" to insignia.iconoNombre,
                    "puntosOtorgados" to insignia.puntosOtorgados,
                    "desbloqueada" to insignia.desbloqueada,
                    "fechaDesbloqueo" to insignia.fechaDesbloqueo,
                    "criterioTipo" to insignia.criterioTipo,
                    "criterioValor" to insignia.criterioValor
                )
                db.collection("insignias").document("${insignia.userId}_${insignia.id}").set(datosInsignia).await()
            }

            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Consulta el ranking global de usuarios desde Cloud Firestore (RF15)
     */
    suspend fun obtenerRankingGlobalRemoto(
        localUserId: String? = null,
        localNombre: String? = null,
        localXP: Int = 0,
        localNivel: Int = 1,
        localMascota: String = "Planty"
    ): List<RankingUsuarioItem> {
        val db = firestore
        val listaRanking = mutableListOf<RankingUsuarioItem>()

        if (db != null) {
            try {
                // 1. Obtener todos los perfiles de usuario registrados
                val usuariosSnapshot = try {
                    db.collection("usuarios").get().await()
                } catch (_: Exception) {
                    null
                }

                // 2. Obtener todos los datos de gamificación registrados
                val gamSnapshot = try {
                    db.collection("usuario_gamificacion").get().await()
                } catch (_: Exception) {
                    null
                }

                val userProfiles = mutableMapOf<String, String>()
                if (usuariosSnapshot != null && !usuariosSnapshot.isEmpty) {
                    for (doc in usuariosSnapshot.documents) {
                        val uid = doc.getString("userId") ?: doc.id
                        val email = doc.getString("email") ?: ""
                        val nombre = doc.getString("nombreUsuario")?.takeIf { it.isNotBlank() }
                            ?: email.substringBefore("@").takeIf { it.isNotBlank() }
                            ?: if (uid == localUserId) (localNombre ?: "Tú") else "Usuario"
                        userProfiles[uid] = nombre
                    }
                }

                val gamDataMap = mutableMapOf<String, Triple<Int, Int, String>>()
                if (gamSnapshot != null && !gamSnapshot.isEmpty) {
                    for (doc in gamSnapshot.documents) {
                        val uid = doc.getString("userId") ?: doc.id
                        val puntos = doc.getLong("puntosXP")?.toInt() ?: 0
                        val nivel = doc.getLong("nivel")?.toInt() ?: 1
                        val mascota = doc.getString("nombreMascota") ?: "Planty"
                        gamDataMap[uid] = Triple(puntos, nivel, mascota)
                    }
                }

                // Unir todos los IDs de usuarios conocidos en Firestore
                val allUserIds = (userProfiles.keys + gamDataMap.keys).toSet()

                for (uid in allUserIds) {
                    val nombre = userProfiles[uid] ?: if (uid == localUserId) (localNombre ?: "Tú") else "Usuario"
                    val (gamPuntos, gamNivel, gamMascota) = gamDataMap[uid] ?: Triple(0, 1, "Planty")

                    var puntos = gamPuntos
                    var nivel = gamNivel
                    var mascota = gamMascota

                    if (uid == localUserId) {
                        puntos = maxOf(puntos, localXP)
                        nivel = maxOf(nivel, localNivel)
                        if (mascota.isBlank() || mascota == "Planty") mascota = localMascota
                    }

                    listaRanking.add(
                        RankingUsuarioItem(
                            posicion = 0,
                            userId = uid,
                            nombreUsuario = nombre,
                            nombreMascota = mascota,
                            nivelMascota = nivel,
                            puntosXP = puntos,
                            co2EvitadoKg = puntos * 0.15
                        )
                    )
                }
            } catch (_: Exception) {}
        }

        // 3. Si encontramos usuarios reales en la nube, los ordenamos por XP y asignamos las posiciones reales
        if (listaRanking.isNotEmpty()) {
            return listaRanking
                .distinctBy { it.userId }
                .sortedByDescending { it.puntosXP }
                .mapIndexed { index, item -> item.copy(posicion = index + 1) }
        }

        // Si no hay conexión o no hay datos, mostrar lista de demostración de respaldo
        val uid = localUserId ?: "usuario_actual"
        val miNombre = localNombre ?: "Tú (Usuario)"

        val demoList = listOf(
            RankingUsuarioItem(1, "u1", "Sofía Mendoza", "Verdecito", 4, 1420, 213.0),
            RankingUsuarioItem(2, "u2", "Carlos Ruiz", "Planty Pro", 4, 1180, 177.0),
            RankingUsuarioItem(3, uid, "$miNombre ⭐", localMascota, localNivel, localXP, localXP * 0.15),
            RankingUsuarioItem(4, "u3", "Ana Guerrero", "Brotecito", 3, 620, 93.0),
            RankingUsuarioItem(5, "u4", "David López", "Semillita", 2, 340, 51.0),
            RankingUsuarioItem(6, "u5", "Mariana Torres", "EcoPlant", 2, 210, 31.5)
        )

        return demoList.sortedByDescending { it.puntosXP }
            .mapIndexed { i, item -> item.copy(posicion = i + 1) }
    }
}

data class RankingUsuarioItem(
    val posicion: Int = 0,
    val userId: String,
    val nombreUsuario: String,
    val nombreMascota: String,
    val nivelMascota: Int,
    val puntosXP: Int,
    val co2EvitadoKg: Double = 0.0
)
