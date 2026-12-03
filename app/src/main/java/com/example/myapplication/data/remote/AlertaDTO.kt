package com.example.myapplication.data.remote

data class AlertaRequest(
    val medicionId: Long,
    val granja: String,
    val punto: String,
    val nivel: Double,
    val estado: String
)

data class AlertaResponse(
    val id: Long,
    val medicionId: Long,
    val granja: String,
    val punto: String,
    val nivel: Double,
    val estado: String,
    val fechaCreacion: Long,
    val abierta: Boolean,
    val accionCorrectiva: String? = null,
    val fechaCierre: Long? = null
)

data class ActualizarAccionAlertaRequest(
    val accionCorrectiva: String
)