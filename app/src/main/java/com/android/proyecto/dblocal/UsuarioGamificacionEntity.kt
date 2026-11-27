package com.android.proyecto.dblocal

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usuario_gamificacion")
data class UsuarioGamificacionEntity(
    @PrimaryKey
    val userId: String,
    val nombreMascota: String = "Planty", // Nombre personalizado de la planta
    val puntosXP: Int = 0,
    val nivel: Int = 1,
    val tamanoPlantaEscala: Float = 1.0f, // Escala de Planty (ej. 0.5f a 2.0f)
    val saludPlanta: Int = 100, // Porcentaje de salud (0 a 100)
    val ultimaConexion: Long = System.currentTimeMillis(),
    val retosCompletados: Int = 0,
    val insigniasDesbloqueadas: Int = 0
)
