package com.example.myapplication.data.remote

import retrofit2.http.*

interface AlertaApiService {

    @GET("api/v1/alertas")
    suspend fun listar(): List<AlertaResponse>

    @GET("api/v1/alertas/abiertas")
    suspend fun listarAbiertas(): List<AlertaResponse>

    @GET("api/v1/alertas/{id}")
    suspend fun buscarPorId(
        @Path("id") id: Long
    ): AlertaResponse

    @POST("api/v1/alertas")
    suspend fun registrar(
        @Body alerta: AlertaRequest
    ): AlertaResponse

    @PATCH("api/v1/alertas/{id}/accion")
    suspend fun actualizarAccion(
        @Path("id") id: Long,
        @Body request: ActualizarAccionAlertaRequest
    ): AlertaResponse

    @PATCH("api/v1/alertas/{id}/cerrar")
    suspend fun cerrarAlerta(
        @Path("id") id: Long
    ): AlertaResponse

    @DELETE("api/v1/alertas/{id}")
    suspend fun eliminarPorId(
        @Path("id") id: Long
    )

    @DELETE("api/v1/alertas/medicion/{medicionId}")
    suspend fun eliminarPorMedicionId(
        @Path("medicionId") medicionId: Long
    )
}