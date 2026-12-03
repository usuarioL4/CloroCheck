package com.clorocheck.app.viewmodel

import com.clorocheck.app.data.local.Sesion
import com.clorocheck.app.data.repository.AuthRepository
import com.clorocheck.app.rules.MainDispatcherRule
import com.clorocheck.app.ui.viewmodel.AuthViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repository = mockk<AuthRepository>()

    private fun viewModel(): AuthViewModel {
        every { repository.sesionGuardada() } returns null
        return AuthViewModel(repository)
    }

    @Test fun loginInvalidoMuestraErroresSinLlamarBackend() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.onLoginEmail("correo-invalido")
        vm.iniciarSesion()
        assertNotNull(vm.login.value.errorEmail)
        assertNotNull(vm.login.value.errorPassword)
        coVerify(exactly = 0) { repository.login(any(), any()) }
    }

    @Test fun loginCorrectoActualizaSesion() = runTest(main.dispatcher) {
        val sesion = Sesion("jwt-prueba", "Ana", "ana@granja.cl")
        coEvery { repository.login("ana@granja.cl", "clave") } returns sesion
        val vm = viewModel()
        vm.onLoginEmail(" ana@granja.cl ")
        vm.onLoginPassword("clave")
        vm.iniciarSesion()
        advanceUntilIdle()
        assertEquals(sesion, vm.sesion.value)
        assertFalse(vm.login.value.cargando)
        coVerify(exactly = 1) { repository.login("ana@granja.cl", "clave") }
    }

    @Test fun falloDeConexionMuestraErrorSinCrearSesion() = runTest(main.dispatcher) {
        coEvery { repository.login(any(), any()) } throws IOException("sin internet")
        val vm = viewModel()
        vm.onLoginEmail("ana@granja.cl")
        vm.onLoginPassword("clave")
        vm.iniciarSesion()
        advanceUntilIdle()
        assertNull(vm.sesion.value)
        assertTrue(vm.login.value.errorGeneral!!.contains("conectar"))
        assertFalse(vm.login.value.cargando)
    }

    @Test fun registroInvalidoNoLlamaApi() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.crearCuenta()
        assertNotNull(vm.cuenta.value.errorNombre)
        assertNotNull(vm.cuenta.value.errorEmail)
        coVerify(exactly = 0) { repository.registrar(any(), any(), any()) }
    }

    @Test fun registroValidoCreaSesion() = runTest(main.dispatcher) {
        val sesion = Sesion("jwt", "Ana", "ana@granja.cl")
        coEvery { repository.registrar("Ana", "ana@granja.cl", "Clave1234") } returns sesion
        val vm = viewModel()
        vm.onCuentaNombre(" Ana ")
        vm.onCuentaEmail(" ana@granja.cl ")
        vm.onCuentaPassword("Clave1234")
        vm.onCuentaConfirmar("Clave1234")
        vm.crearCuenta()
        advanceUntilIdle()
        assertEquals(sesion, vm.sesion.value)
        coVerify(exactly = 1) { repository.registrar("Ana", "ana@granja.cl", "Clave1234") }
    }
}
