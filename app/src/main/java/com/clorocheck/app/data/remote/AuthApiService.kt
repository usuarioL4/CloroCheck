package com.clorocheck.app.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.PATCH
import retrofit2.http.Path

interface AuthApiService {

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("api/v1/auth/register")
    suspend fun registrar(@Body request: RegisterRequest): AuthResponse

    @GET("api/v1/auth/me")
    suspend fun perfil(): UsuarioResponse
    @PUT("api/v1/auth/perfil")
    suspend fun actualizarPerfil(@Body request: PerfilRequest): AuthResponse
    @GET("api/v1/auth/usuarios")
    suspend fun usuarios(): List<UsuarioResponse>
    @PATCH("api/v1/auth/usuarios/{id}/rol")
    suspend fun cambiarRol(@Path("id") id: Long, @Body request: RolRequest): UsuarioResponse
    @POST("api/v1/auth/usuarios/{id}/codigo")
    suspend fun emitirCodigo(@Path("id") id: Long): CodigoResponse
    @POST("api/v1/auth/reset-password")
    suspend fun recuperar(@Body request: ResetRequest)
}
