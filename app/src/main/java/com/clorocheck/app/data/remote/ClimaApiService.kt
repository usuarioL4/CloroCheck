package com.clorocheck.app.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/** API externa pública (Open-Meteo). Es independiente de los microservicios propios. */
interface ClimaApiService {

    @GET("v1/forecast")
    suspend fun climaActual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") variables: String = "temperature_2m,relative_humidity_2m,wind_speed_10m",
        @Query("timezone") zonaHoraria: String = "auto"
    ): ClimaResponse
}
