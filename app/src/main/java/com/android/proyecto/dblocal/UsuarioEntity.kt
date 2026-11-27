package com.android.proyecto.dblocal

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey
    val email: String, // Correo en minúsculas y sin espacios como clave primaria
    val nombreUsuario: String = "", // Nombre de usuario personalizado
    val passwordHash: String, // Contraseña encriptada (Hash SHA-256)
    val userId: String, // Identificador único del usuario
    val fechaRegistro: Long = System.currentTimeMillis()
)
