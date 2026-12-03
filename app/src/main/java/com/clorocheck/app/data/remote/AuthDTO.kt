package com.clorocheck.app.data.remote

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val nombre: String,
    val email: String,
    val password: String
)

data class UsuarioResponse(
    val id: Long,
    val nombre: String,
    val email: String
)

data class AuthResponse(
    val token: String,
    val tipo: String,
    val expiraEn: Long,
    val usuario: UsuarioResponse
)
