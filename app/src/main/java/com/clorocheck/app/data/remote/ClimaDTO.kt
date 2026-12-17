package com.clorocheck.app.data.remote

import com.google.gson.annotations.SerializedName

/** Respuesta de la API pública Open-Meteo (https://open-meteo.com), sin API key. */
data class ClimaResponse(
    @SerializedName("current") val actual: ClimaActualDto? = null
)

data class ClimaActualDto(
    @SerializedName("time") val hora: String? = null,
    @SerializedName("temperature_2m") val temperatura: Double? = null,
    @SerializedName("relative_humidity_2m") val humedad: Int? = null,
    @SerializedName("wind_speed_10m") val viento: Double? = null
)
