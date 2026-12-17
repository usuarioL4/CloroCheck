package com.clorocheck.app.data.repository

import com.clorocheck.app.data.local.Sesion
import com.clorocheck.app.data.local.SesionStore
import com.clorocheck.app.data.remote.AuthApiService
import com.clorocheck.app.data.remote.AuthResponse
import com.clorocheck.app.data.remote.LoginRequest
import com.clorocheck.app.data.remote.RegisterRequest
import com.clorocheck.app.data.remote.*
import com.clorocheck.app.model.Rol

class AuthRepository(
    private val api: AuthApiService,
    private val store: SesionStore
) {
    fun sesionGuardada(): Sesion? = store.leer()

    suspend fun login(email: String, password: String): Sesion =
        guardar(api.login(LoginRequest(email, password)))

    suspend fun registrar(nombre: String, email: String, password: String): Sesion =
        guardar(api.registrar(RegisterRequest(nombre, email, password)))

    suspend fun actualizarPerfil(nombre: String, email: String, password: String) =
        guardar(api.actualizarPerfil(PerfilRequest(nombre, email, password)))
    suspend fun usuarios() = api.usuarios()
    suspend fun cambiarRol(id: Long, rol: Rol) = api.cambiarRol(id, RolRequest(rol))
    suspend fun emitirCodigo(id: Long) = api.emitirCodigo(id)
    suspend fun recuperar(email: String, codigo: String, password: String) = api.recuperar(ResetRequest(email, codigo, password))

    fun cerrarSesion() = store.limpiar()

    private fun guardar(r: AuthResponse): Sesion {
        val sesion = Sesion(r.token, r.usuario.nombre, r.usuario.email, r.usuario.id, r.usuario.rol)
        store.guardar(sesion)
        return sesion
    }
}
