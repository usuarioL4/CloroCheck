package com.clorocheck.app.data.repository


import com.clorocheck.app.data.remote.ActualizarAccionMedicionRequest
import com.clorocheck.app.data.remote.MedicionApiService
import com.clorocheck.app.data.remote.MedicionRequest
import com.clorocheck.app.data.remote.MedicionResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

interface FuenteMediciones {
    suspend fun listar(): List<MedicionResponse>
    suspend fun buscarPorId(id: Long): MedicionResponse
    suspend fun insertar(medicion: MedicionRequest): MedicionResponse
    suspend fun actualizar(id: Long, medicion: MedicionRequest): MedicionResponse
    suspend fun actualizarAccion(id: Long, accion: ActualizarAccionMedicionRequest)
    suspend fun adjuntarFoto(id: Long, imagen: ByteArray): MedicionResponse
    suspend fun eliminarPorId(id: Long)
}

class MedicionRepository(
    private val api: MedicionApiService
) : FuenteMediciones {
    override suspend fun listar(): List<MedicionResponse> =
        api.listar()

    override suspend fun buscarPorId(id: Long): MedicionResponse =
        api.buscarPorId(id)

    override suspend fun insertar(medicion: MedicionRequest): MedicionResponse =
        api.registrar(medicion)
    override suspend fun actualizar(id: Long, medicion: MedicionRequest): MedicionResponse =
        api.actualizar(id, medicion)

    override suspend fun actualizarAccion(id: Long, accion: ActualizarAccionMedicionRequest) =
        api.actualizarAccion(id, accion)
    override suspend fun adjuntarFoto(id: Long, imagen: ByteArray): MedicionResponse {
        val body = imagen.toRequestBody("image/jpeg".toMediaType())
        val archivo = MultipartBody.Part.createFormData("archivo", "captura.jpg", body)
        return api.adjuntarFoto(id, archivo)
    }

    override suspend fun eliminarPorId(id: Long) {
        api.eliminarPorId(id)
    }
}
