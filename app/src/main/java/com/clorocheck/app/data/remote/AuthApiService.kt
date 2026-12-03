package com.clorocheck.app.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApiService {

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("api/v1/auth/register")
    suspend fun registrar(@Body request: RegisterRequest): AuthResponse

    @GET("api/v1/auth/me")
    suspend fun perfil(): UsuarioResponse
}
