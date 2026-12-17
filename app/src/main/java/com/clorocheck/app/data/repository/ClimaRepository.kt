package com.clorocheck.app.data.repository

import com.clorocheck.app.data.remote.ClimaApiService
import com.clorocheck.app.model.Clima

interface FuenteClima {
    suspend fun obtener(latitud: Double, longitud: Double): Clima
}

class ClimaRepository(private val api: ClimaApiService) : FuenteClima {
    override suspend fun obtener(latitud: Double, longitud: Double): Clima {
        val actual = api.climaActual(latitud, longitud).actual
            ?: throw IllegalStateException("La API de clima no entregó datos")
        return Clima(
            temperaturaC = actual.temperatura ?: throw IllegalStateException("Sin temperatura"),
            humedadPct = actual.humedad ?: 0,
            vientoKmh = actual.viento ?: 0.0,
            hora = actual.hora.orEmpty()
        )
    }
}
