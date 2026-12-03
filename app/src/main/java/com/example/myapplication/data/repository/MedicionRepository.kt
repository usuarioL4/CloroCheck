package com.example.myapplication.data.repository


import com.example.myapplication.data.remote.ActualizarAccionMedicionRequest
import com.example.myapplication.data.remote.MedicionApiService
import com.example.myapplication.data.remote.MedicionRequest
import com.example.myapplication.data.remote.MedicionResponse

class MedicionRepository(
    private val api: MedicionApiService
) {
    suspend fun listar(): List<MedicionResponse> =
        api.listar()

    suspend fun buscarPorId(id: Long): MedicionResponse =
        api.buscarPorId(id)

    suspend fun insertar(medicion: MedicionRequest): MedicionResponse =
        api.registrar(medicion)
    suspend fun actualizar(id: Long, medicion: MedicionRequest): MedicionResponse =
        api.actualizar(id, medicion)

    suspend fun actualizarAccion(id: Long, accion: ActualizarAccionMedicionRequest) =
        api.actualizarAccion(id, accion)
    suspend fun eliminarPorId(id: Long) {
        api.eliminarPorId(id)
    }
}
