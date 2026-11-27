package com.android.proyecto.dblocal

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ViajeDao {

    // Insertar un nuevo viaje
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarViaje(viaje: ViajeEntity)

    // Eliminar un viaje específico del historial
    @Delete
    suspend fun eliminarViaje(viaje: ViajeEntity)

    // Eliminar todo el historial de viajes de un usuario
    @Query("DELETE FROM viajes WHERE userId = :userId")
    suspend fun borrarTodoElHistorialPorUsuario(userId: String)

    // Obtener todos los viajes de un usuario específico ordenados por fecha (más recientes primero)
    @Query("SELECT * FROM viajes WHERE userId = :userId ORDER BY fechaRegistro DESC")
    fun obtenerViajesPorUsuario(userId: String): Flow<List<ViajeEntity>>

    // Obtener la suma total de emisiones de un usuario
    @Query("SELECT SUM(emisionesCO2Kg) FROM viajes WHERE userId = :userId")
    fun obtenerEmisionesTotales(userId: String): Flow<Double?>
}
