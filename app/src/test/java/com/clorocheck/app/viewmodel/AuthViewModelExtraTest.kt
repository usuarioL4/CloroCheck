package com.clorocheck.app.viewmodel

import com.clorocheck.app.data.local.Sesion
import com.clorocheck.app.data.remote.CodigoResponse
import com.clorocheck.app.data.remote.UsuarioResponse
import com.clorocheck.app.data.repository.AuthRepository
import com.clorocheck.app.model.Rol
import com.clorocheck.app.rules.MainDispatcherRule
import com.clorocheck.app.ui.viewmodel.AuthViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelExtraTest {
    @get:Rule val main = MainDispatcherRule()
    private val repository = mockk<AuthRepository>()
    private val ana = Sesion("jwt", "Ana", "ana@granja.cl", 1, Rol.ADMINISTRADOR)
    private val usuario = UsuarioResponse(2, "Luis", "luis@granja.cl", Rol.OPERADOR)

    private fun viewModel(sesion: Sesion? = null): AuthViewModel {
        every { repository.sesionGuardada() } returns sesion
        return AuthViewModel(repository)
    }

    private fun httpError(codigo: Int, json: String): HttpException =
        HttpException(Response.error<Any>(codigo, json.toResponseBody("application/json".toMediaType())))

    @Test fun loginRechazadoConCredencialesInvalidasMuestraMensajeDelServidor() = runTest(main.dispatcher) {
        coEvery { repository.login(any(), any()) } throws
            httpError(401, """{"status":401,"mensaje":"Credenciales inválidas"}""")
        val vm = viewModel()
        vm.onLoginEmail("ana@granja.cl"); vm.onLoginPassword("mala")
        vm.iniciarSesion()
        advanceUntilIdle()
        assertEquals("Credenciales inválidas", vm.login.value.errorGeneral)
        assertNull(vm.sesion.value)
    }

    @Test fun loginConErroresDeValidacionDelServidorLosMuestraPorCampo() = runTest(main.dispatcher) {
        coEvery { repository.login(any(), any()) } throws
            httpError(400, """{"status":400,"detalles":{"email":"Correo no válido"}}""")
        val vm = viewModel()
        vm.onLoginEmail("ana@granja.cl"); vm.onLoginPassword("x")
        vm.iniciarSesion()
        advanceUntilIdle()
        assertEquals("Correo no válido", vm.login.value.errorEmail)
    }

    @Test fun registroConCorreoExistenteMarcaElCampoCorreo() = runTest(main.dispatcher) {
        coEvery { repository.registrar(any(), any(), any()) } throws
            httpError(409, """{"status":409,"mensaje":"Correo ya registrado"}""")
        val vm = viewModel()
        vm.onCuentaNombre("Ana"); vm.onCuentaEmail("ana@granja.cl")
        vm.onCuentaPassword("Clave1234"); vm.onCuentaConfirmar("Clave1234")
        vm.crearCuenta()
        advanceUntilIdle()
        assertEquals("Correo ya registrado", vm.cuenta.value.errorEmail)
        assertNull(vm.sesion.value)
    }

    @Test fun registroSinConexionMuestraErrorGeneral() = runTest(main.dispatcher) {
        coEvery { repository.registrar(any(), any(), any()) } throws IOException("sin red")
        val vm = viewModel()
        vm.onCuentaNombre("Ana"); vm.onCuentaEmail("ana@granja.cl")
        vm.onCuentaPassword("Clave1234"); vm.onCuentaConfirmar("Clave1234")
        vm.crearCuenta()
        advanceUntilIdle()
        assertTrue(vm.cuenta.value.errorGeneral!!.contains("conectar"))
    }

    @Test fun cerrarSesionLimpiaAlmacenYSesion() = runTest(main.dispatcher) {
        every { repository.cerrarSesion() } returns Unit
        val vm = viewModel(ana)
        assertEquals(ana, vm.sesion.value)
        vm.cerrarSesion()
        assertNull(vm.sesion.value)
        verify(exactly = 1) { repository.cerrarSesion() }
    }

    @Test fun perfilSinContrasenaActualNoLlamaApi() = runTest(main.dispatcher) {
        val vm = viewModel(ana)
        vm.prepararGestion(true)
        assertEquals("Ana", vm.gestion.value.nombre)
        vm.actualizarPerfil()
        assertNotNull(vm.gestion.value.errores["password"])
        coVerify(exactly = 0) { repository.actualizarPerfil(any(), any(), any()) }
    }

    @Test fun perfilValidoActualizaLaSesion() = runTest(main.dispatcher) {
        val nueva = ana.copy(nombre = "Ana María")
        coEvery { repository.actualizarPerfil("Ana María", "ana@granja.cl", "Clave1234") } returns nueva
        val vm = viewModel(ana)
        vm.prepararGestion(true)
        vm.campoGestion("nombre", "Ana María")
        vm.campoGestion("password", "Clave1234")
        vm.actualizarPerfil()
        advanceUntilIdle()
        assertEquals(nueva, vm.sesion.value)
        assertEquals("Perfil actualizado", vm.gestion.value.mensaje)
        assertEquals("", vm.gestion.value.password)
    }

    @Test fun recuperarSinCodigoMuestraErrorYNoLlamaApi() = runTest(main.dispatcher) {
        val vm = viewModel()
        vm.campoGestion("email", "ana@granja.cl")
        vm.campoGestion("password", "Clave1234")
        vm.recuperar()
        assertNotNull(vm.gestion.value.errores["codigo"])
        coVerify(exactly = 0) { repository.recuperar(any(), any(), any()) }
    }

    @Test fun recuperarConCodigoValidoRestableceLaContrasena() = runTest(main.dispatcher) {
        coEvery { repository.recuperar("ana@granja.cl", "ABC123", "Clave1234") } returns Unit
        val vm = viewModel()
        vm.campoGestion("email", "ana@granja.cl")
        vm.campoGestion("codigo", "ABC123")
        vm.campoGestion("password", "Clave1234")
        vm.recuperar()
        advanceUntilIdle()
        assertTrue(vm.gestion.value.mensaje!!.contains("Contraseña actualizada"))
        coVerify(exactly = 1) { repository.recuperar("ana@granja.cl", "ABC123", "Clave1234") }
    }

    @Test fun administradorListaUsuariosYCambiaRoles() = runTest(main.dispatcher) {
        coEvery { repository.usuarios() } returns listOf(usuario)
        coEvery { repository.cambiarRol(2, Rol.SUPERVISOR) } returns usuario.copy(rol = Rol.SUPERVISOR)
        val vm = viewModel(ana)
        vm.listarUsuarios()
        advanceUntilIdle()
        assertEquals(listOf(usuario), vm.gestion.value.usuarios)
        vm.cambiarRol(2, Rol.SUPERVISOR)
        advanceUntilIdle()
        assertEquals(Rol.SUPERVISOR, vm.gestion.value.usuarios.first().rol)
        assertFalse(vm.gestion.value.ocupado)
    }

    @Test fun administradorEmiteCodigoDeRecuperacion() = runTest(main.dispatcher) {
        coEvery { repository.emitirCodigo(2) } returns CodigoResponse("XYZ789", 99L)
        val vm = viewModel(ana)
        vm.emitirCodigo(2)
        advanceUntilIdle()
        assertEquals("XYZ789", vm.gestion.value.codigoEmitido)
    }

    @Test fun errorDeRedEnGestionMuestraMensaje() = runTest(main.dispatcher) {
        coEvery { repository.usuarios() } throws IOException("sin red")
        val vm = viewModel(ana)
        vm.listarUsuarios()
        advanceUntilIdle()
        assertEquals("No se pudo conectar", vm.gestion.value.mensaje)
        assertFalse(vm.gestion.value.ocupado)
    }
}
