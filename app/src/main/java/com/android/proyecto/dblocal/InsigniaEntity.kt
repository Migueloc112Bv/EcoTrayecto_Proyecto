package com.android.proyecto.dblocal

import androidx.room.Entity

@Entity(tableName = "insignias", primaryKeys = ["id", "userId"])
data class InsigniaEntity(
    val id: String, // ej. "primer_paso", "cero_emisiones", "ciclista_urbano", "guardian_verde"
    val userId: String,
    val nombre: String,
    val descripcion: String, // Explicación detallada de cómo obtenerla
    val iconoNombre: String = "Eco",
    val puntosOtorgados: Int = 100,
    val desbloqueada: Boolean = false,
    val fechaDesbloqueo: Long? = null,
    val criterioTipo: String = "SISTEMA", // Configurable por panel Admin ("PRIMER_VIAJE", "KM_BICI", "KM_TRANSPORTE_PUBLICO", "CERO_EMISIONES", "XP_TOTAL")
    val criterioValor: Double = 1.0 // Meta requerida configurada dinámicamente
)
