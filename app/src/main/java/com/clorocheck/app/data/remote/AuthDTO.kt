package com.clorocheck.app.data.remote

import com.clorocheck.app.model.Rol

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
    val email: String,
    val rol: Rol = Rol.OPERADOR
)

data class AuthResponse(
    val token: String,
    val tipo: String,
    val expiraEn: Long,
    val usuario: UsuarioResponse
)

data class PerfilRequest(val nombre: String, val email: String, val passwordActual: String)
data class RolRequest(val rol: Rol)
data class ResetRequest(val email: String, val codigo: String, val password: String)
data class CodigoResponse(val codigo: String, val expiraEn: Long)
