package com.android.proyecto.dblocal

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "viajes")
data class ViajeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: String, // ID del usuario autenticado en Firebase
    val medioTransporte: String, // ej. "Auto", "Transporte Público", "Bici", "A pie"
    val distanciaKm: Double,
    val tiempoEstimadoMin: Int,
    val emisionesCO2Kg: Double,
    val fechaRegistro: Long = System.currentTimeMillis() // Timestamp para ordenar el historial
)
