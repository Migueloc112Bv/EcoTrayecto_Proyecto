package com.android.proyecto.models

data class Coordenada(val latitud: Double, val longitud: Double)

data class RutaOpcion(
    val id: String,
    val medioTransporte: String, // "Auto", "Transporte Público", "Bici", "A pie"
    val distanciaKm: Double,
    val tiempoMin: Int,
    val emisionesCO2Kg: Double = 0.0,
    val origenNombre: String,
    val destinoNombre: String,
    val origenCoord: Coordenada,
    val destinoCoord: Coordenada,
    val puntosPolyline: List<Coordenada> = emptyList()
)
