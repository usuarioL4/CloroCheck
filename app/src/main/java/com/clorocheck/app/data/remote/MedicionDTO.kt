package com.clorocheck.app.data.remote

import com.clorocheck.app.model.EstadoCloro

data class MedicionRequest(
    val granja: String,
    val punto: String,
    val nivel: Double,
    val accionCorrectiva: String = "Ninguna aplicada"
)

data class ActualizarAccionMedicionRequest( val accionCorrectiva: String? = null)
data class MedicionResponse(
    val id: Long,
    val granja: String,
    val punto: String,
    val nivel: Double,
    val estado: EstadoCloro,
    val fechaRegistro: Long,
    val accionCorrectiva: String?,
    val fotoDisponible: Boolean = false
)