package com.android.proyecto.dblocal

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GamificacionDao {

    // --- Usuario Gamificación ---
    @Query("SELECT * FROM usuario_gamificacion WHERE userId = :userId LIMIT 1")
    fun obtenerEstadoGamificacion(userId: String): Flow<UsuarioGamificacionEntity?>

    @Query("SELECT * FROM usuario_gamificacion WHERE userId = :userId LIMIT 1")
    suspend fun obtenerEstadoGamificacionDirecto(userId: String): UsuarioGamificacionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarEstadoGamificacion(estado: UsuarioGamificacionEntity)

    // --- Retos Semanales ---
    @Query("SELECT * FROM retos WHERE userId = :userId ORDER BY fechaFin ASC")
    fun obtenerRetosPorUsuario(userId: String): Flow<List<RetoEntity>>

    @Query("SELECT * FROM retos WHERE userId = :userId AND estado = 'ACTIVO'")
    suspend fun obtenerRetosActivosDirecto(userId: String): List<RetoEntity>

    @Query("SELECT * FROM retos WHERE userId = :userId")
    suspend fun obtenerRetosDirecto(userId: String): List<RetoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarRetos(retos: List<RetoEntity>)

    @Update
    suspend fun actualizarReto(reto: RetoEntity)

    // --- Insignias ---
    @Query("SELECT * FROM insignias WHERE userId = :userId")
    fun obtenerInsigniasPorUsuario(userId: String): Flow<List<InsigniaEntity>>

    @Query("SELECT * FROM insignias WHERE userId = :userId")
    suspend fun obtenerInsigniasDirecto(userId: String): List<InsigniaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarInsignias(insignias: List<InsigniaEntity>)

    @Update
    suspend fun actualizarInsignia(insignia: InsigniaEntity)
}
