package com.clorocheck.app.repository

import com.clorocheck.app.data.local.Sesion
import com.clorocheck.app.data.local.SesionStore
import com.clorocheck.app.data.remote.*
import com.clorocheck.app.data.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AuthRepositoryTest {
    private val api = mockk<AuthApiService>()
    private val store = mockk<SesionStore>(relaxed = true)
    private val respuesta = AuthResponse(
        token = "token-prueba",
        tipo = "Bearer",
        expiraEn = 3600L,
        usuario = UsuarioResponse(4, "Ana", "ana@granja.cl")
    )

    @Test fun loginGuardaSesionDevueltaPorApi() = runTest {
        coEvery { api.login(LoginRequest("ana@granja.cl", "clave")) } returns respuesta
        val repository = AuthRepository(api, store)
        val sesion = repository.login("ana@granja.cl", "clave")
        assertEquals(Sesion("token-prueba", "Ana", "ana@granja.cl", 4), sesion)
        verify(exactly = 1) { store.guardar(sesion) }
        coVerify(exactly = 1) { api.login(LoginRequest("ana@granja.cl", "clave")) }
    }

    @Test fun registrarGuardaSesionYNoExponePasswordEnSesion() = runTest {
        coEvery { api.registrar(RegisterRequest("Ana", "ana@granja.cl", "Clave1234")) } returns respuesta
        val repository = AuthRepository(api, store)
        val sesion = repository.registrar("Ana", "ana@granja.cl", "Clave1234")
        assertEquals("token-prueba", sesion.token)
        assertEquals("ana@granja.cl", sesion.email)
        verify(exactly = 1) { store.guardar(sesion) }
    }

    @Test fun sesionInicialProvieneDelAlmacen() {
        val actual = Sesion("tok", "Ana", "ana@granja.cl")
        every { store.leer() } returns actual
        assertEquals(actual, AuthRepository(api, store).sesionGuardada())
        verify(exactly = 1) { store.leer() }
    }

    @Test fun cerrarSesionLimpiaAlmacen() {
        AuthRepository(api, store).cerrarSesion()
        verify(exactly = 1) { store.limpiar() }
    }
}
