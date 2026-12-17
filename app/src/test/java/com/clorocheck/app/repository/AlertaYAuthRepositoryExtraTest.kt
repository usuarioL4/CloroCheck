package com.clorocheck.app.repository

import com.clorocheck.app.data.local.SesionStore
import com.clorocheck.app.data.remote.*
import com.clorocheck.app.data.repository.AlertaRepository
import com.clorocheck.app.data.repository.AuthRepository
import com.clorocheck.app.model.Rol
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AlertaYAuthRepositoryExtraTest {
    private val alerta = AlertaResponse(2, 3, "Granja", "Punto", 1.5, "CRITICO", 42L, true)

    @Test fun alertaRepositoryDelegaTodasLasOperacionesEnLaApi() = runTest {
        val api = mockk<AlertaApiService>()
        val request = AlertaRequest(3, "Granja", "Punto", 1.5, "CRITICO")
        coEvery { api.registrar(request) } returns alerta
        coEvery { api.listar() } returns listOf(alerta)
        coEvery { api.cerrarAlerta(2) } returns alerta.copy(abierta = false)
        coEvery { api.eliminarPorMedicionId(3) } returns Unit
        coEvery { api.eliminarPorId(2) } returns Unit
        val repo = AlertaRepository(api)
        assertEquals(alerta, repo.insertar(request))
        assertEquals(listOf(alerta), repo.listar())
        repo.cerrarAlerta(2)
        repo.eliminarPorMedicionId(3)
        repo.eliminarPorId(2)
        coVerify(exactly = 1) { api.cerrarAlerta(2) }
        coVerify(exactly = 1) { api.eliminarPorMedicionId(3) }
        coVerify(exactly = 1) { api.eliminarPorId(2) }
    }

    @Test fun authRepositoryActualizaPerfilYGuardaSesion() = runTest {
        val api = mockk<AuthApiService>()
        val store = mockk<SesionStore>(relaxed = true)
        val usuario = UsuarioResponse(5, "Ana", "ana@granja.cl", Rol.SUPERVISOR)
        coEvery { api.actualizarPerfil(PerfilRequest("Ana", "ana@granja.cl", "Clave1234")) } returns
            AuthResponse("jwt-nuevo", "Bearer", 900000L, usuario)
        val sesion = AuthRepository(api, store).actualizarPerfil("Ana", "ana@granja.cl", "Clave1234")
        assertEquals("jwt-nuevo", sesion.token)
        assertEquals(Rol.SUPERVISOR, sesion.rol)
        assertEquals(5L, sesion.id)
        verify(exactly = 1) { store.guardar(sesion) }
    }

    @Test fun authRepositoryDelegaAdministracionYRecuperacion() = runTest {
        val api = mockk<AuthApiService>()
        val store = mockk<SesionStore>(relaxed = true)
        val usuario = UsuarioResponse(1, "Ana", "ana@granja.cl", Rol.OPERADOR)
        coEvery { api.usuarios() } returns listOf(usuario)
        coEvery { api.cambiarRol(1, RolRequest(Rol.CONSULTOR)) } returns usuario.copy(rol = Rol.CONSULTOR)
        coEvery { api.emitirCodigo(1) } returns CodigoResponse("ABC123", 99L)
        coEvery { api.recuperar(ResetRequest("ana@granja.cl", "ABC123", "Clave1234")) } returns Unit
        val repo = AuthRepository(api, store)
        assertEquals(listOf(usuario), repo.usuarios())
        assertEquals(Rol.CONSULTOR, repo.cambiarRol(1, Rol.CONSULTOR).rol)
        assertEquals("ABC123", repo.emitirCodigo(1).codigo)
        repo.recuperar("ana@granja.cl", "ABC123", "Clave1234")
        coVerify(exactly = 1) { api.recuperar(ResetRequest("ana@granja.cl", "ABC123", "Clave1234")) }
    }
}
