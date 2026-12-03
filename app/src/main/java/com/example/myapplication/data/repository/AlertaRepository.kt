package com.example.myapplication.data.repository

import com.example.myapplication.data.remote.ActualizarAccionAlertaRequest
import com.example.myapplication.data.remote.AlertaApiService
import com.example.myapplication.data.remote.AlertaRequest
import com.example.myapplication.data.remote.AlertaResponse

class AlertaRepository(
    private val api: AlertaApiService
) {
    suspend fun insertar(alerta: AlertaRequest): AlertaResponse =
       api.registrar(alerta)

    suspend fun actualizarAccion(id: Long, accion: ActualizarAccionAlertaRequest) {
        api.actualizarAccion(id, accion)
    }

    suspend fun listar(): List<AlertaResponse> =
        api.listar()

    suspend fun listarAbiertas(): List<AlertaResponse> =
        api.listarAbiertas()

    suspend fun cerrarAlerta(id: Long) {
        api.cerrarAlerta(id)
    }
    suspend fun eliminarPorMedicionId(medicionId: Long) {
        api.eliminarPorMedicionId(medicionId)
    }
    suspend fun eliminarPorId(id: Long){
        api.eliminarPorId(id)
    }
}
