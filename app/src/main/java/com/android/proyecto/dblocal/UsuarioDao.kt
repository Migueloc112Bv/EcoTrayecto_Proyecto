package com.android.proyecto.dblocal

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UsuarioDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertarUsuario(usuario: UsuarioEntity)

    @Query("SELECT * FROM usuarios WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun obtenerUsuarioPorEmail(email: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE LOWER(email) = LOWER(:identificador) OR LOWER(nombreUsuario) = LOWER(:identificador) LIMIT 1")
    suspend fun obtenerUsuarioPorEmailONombre(identificador: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE userId = :userId LIMIT 1")
    suspend fun obtenerUsuarioPorUserId(userId: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE userId = :userId LIMIT 1")
    fun obtenerUsuarioFlowPorUserId(userId: String): kotlinx.coroutines.flow.Flow<UsuarioEntity?>

    @Query("SELECT EXISTS(SELECT 1 FROM usuarios WHERE LOWER(email) = LOWER(:email))")
    suspend fun existeUsuario(email: String): Boolean

    @Query("DELETE FROM usuarios WHERE userId = :userId")
    suspend fun eliminarUsuarioPorUserId(userId: String)

    @Query("UPDATE usuarios SET nombreUsuario = :nuevoNombre WHERE userId = :userId")
    suspend fun actualizarNombreUsuario(userId: String, nuevoNombre: String)
}
