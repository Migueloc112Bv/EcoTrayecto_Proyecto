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
}
