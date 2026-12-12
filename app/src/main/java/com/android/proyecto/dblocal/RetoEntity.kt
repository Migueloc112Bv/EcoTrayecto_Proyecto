package com.android.proyecto.dblocal

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "retos")
data class RetoEntity(
    @PrimaryKey
    val id: String, // ej. "reto_bici_20km"
    val userId: String,
    val titulo: String,
    val descripcion: String,
    val tipoMedio: String, // "Bici", "Transporte Público", "A pie", "Auto", "Cualquiera"
    val meta: Double, // Meta en km o número de viajes
    val progresoActual: Double = 0.0,
    val puntosRecompensa: Int = 100,
    val fechaInicio: Long = System.currentTimeMillis(),
    val fechaFin: Long = System.currentTimeMillis() + (7 * 24 * 60 * 60 * 1000L), // 7 días
    val estado: String = "ACTIVO" // "ACTIVO", "COMPLETADO", "FALLIDO"
)
