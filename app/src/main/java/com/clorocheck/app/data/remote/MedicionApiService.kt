package com.clorocheck.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Multipart
import retrofit2.http.Part
import okhttp3.MultipartBody




interface MedicionApiService{
    @GET("api/v1/mediciones")
    suspend fun listar() : List<MedicionResponse>

    @GET("api/v1/mediciones/{id}")
    suspend fun buscarPorId( @Path("id") id: Long) : MedicionResponse

    @POST("api/v1/mediciones")
    suspend fun registrar(@Body medicion: MedicionRequest) : MedicionResponse

    @PUT("api/v1/mediciones/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body accionCorrectiva: MedicionRequest) : MedicionResponse

    @PATCH("api/v1/mediciones/{id}/accion")
    suspend fun actualizarAccion(@Path("id") id: Long, @Body accionCorrectiva: ActualizarAccionMedicionRequest)
    @Multipart
    @POST("api/v1/mediciones/{id}/foto")
    suspend fun adjuntarFoto(
        @Path("id") id: Long,
        @Part archivo: MultipartBody.Part
    ): MedicionResponse

    @DELETE("api/v1/mediciones/{id}")
    suspend fun eliminarPorId(@Path("id") id: Long)
}