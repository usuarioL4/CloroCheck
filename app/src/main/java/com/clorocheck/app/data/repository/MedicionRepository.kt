package com.clorocheck.app.data.repository


import com.clorocheck.app.data.remote.ActualizarAccionMedicionRequest
import com.clorocheck.app.data.remote.MedicionApiService
import com.clorocheck.app.data.remote.MedicionRequest
import com.clorocheck.app.data.remote.MedicionResponse
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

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
    suspend fun adjuntarFoto(id: Long, imagen: ByteArray): MedicionResponse {
        val body = imagen.toRequestBody("image/jpeg".toMediaType())
        val archivo = MultipartBody.Part.createFormData("archivo", "captura.jpg", body)
        return api.adjuntarFoto(id, archivo)
    }

    suspend fun eliminarPorId(id: Long) {
        api.eliminarPorId(id)
    }
}
