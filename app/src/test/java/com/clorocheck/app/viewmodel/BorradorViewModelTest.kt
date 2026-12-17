package com.clorocheck.app.viewmodel
import com.clorocheck.app.data.local.Borrador
import com.clorocheck.app.data.remote.*
import com.clorocheck.app.data.repository.*
import com.clorocheck.app.model.EstadoCloro
import com.clorocheck.app.rules.MainDispatcherRule
import com.clorocheck.app.ui.viewmodel.BorradorViewModel
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class BorradorViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val local = mockk<FuenteBorradores>()
    private val remoto = mockk<FuenteMediciones>()
    private val b = Borrador(1, "Norte", "A", 4.0)
    @Test fun guardarValidoPersisteLocalSinRed() = runTest(main.dispatcher) {
        coEvery { local.listar(7) } returns emptyList() andThen listOf(b)
        coEvery { local.guardar(7, null, any()) } returns Unit
        val vm = BorradorViewModel(local, remoto)
        vm.abrir(7); advanceUntilIdle()
        vm.campo("granja", "Norte"); vm.campo("punto", "A"); vm.campo("nivel", "4")
        vm.guardar(); advanceUntilIdle()
        assertEquals(listOf(b), vm.estado.value.lista)
        coVerify { local.guardar(7, null, MedicionRequest("Norte", "A", 4.0)) }
        coVerify(exactly = 0) { remoto.insertar(any()) }
    }
    @Test fun envioFallidoNoBorraBorrador() = runTest(main.dispatcher) {
        coEvery { local.listar(7) } returns listOf(b)
        coEvery { remoto.insertar(any()) } throws IOException("sin conexión")
        val vm = BorradorViewModel(local, remoto)
        vm.abrir(7); advanceUntilIdle()
        vm.enviar(b) { fail("No se debe confirmar") }; advanceUntilIdle()
        assertEquals(listOf(b), vm.estado.value.lista)
        coVerify(exactly = 0) { local.eliminar(any(), any()) }
    }
    @Test fun envioExitosoEliminaBorrador() = runTest(main.dispatcher) {
        coEvery { local.listar(7) } returns listOf(b) andThen emptyList()
        coEvery { remoto.insertar(any()) } returns MedicionResponse(9,"Norte","A",4.0,EstadoCloro.NORMAL,1,null)
        coEvery { local.eliminar(7,1) } returns Unit
        val vm = BorradorViewModel(local, remoto)
        vm.abrir(7); advanceUntilIdle()
        var confirmado = false
        vm.enviar(b) { confirmado = true }; advanceUntilIdle()
        assertTrue(confirmado); assertTrue(vm.estado.value.lista.isEmpty())
        coVerify(exactly = 1) { local.eliminar(7,1) }
    }
    @Test fun formularioInvalidoNoGuarda() = runTest(main.dispatcher) {
        coEvery { local.listar(7) } returns emptyList()
        val vm = BorradorViewModel(local, remoto)
        vm.abrir(7); advanceUntilIdle(); vm.guardar()
        assertNotNull(vm.estado.value.form.errorNivel)
        coVerify(exactly = 0) { local.guardar(any(),any(),any()) }
    }

    @Test fun eliminarBorradorLlamaLocalYActualizaLaLista() = runTest(main.dispatcher) {
        coEvery { local.listar(7) } returns listOf(b) andThen emptyList()
        coEvery { local.eliminar(7, 1) } returns Unit
        val vm = BorradorViewModel(local, remoto)
        vm.abrir(7); advanceUntilIdle()
        vm.eliminar(b); advanceUntilIdle()
        coVerify(exactly = 1) { local.eliminar(7, 1) }
        assertTrue(vm.estado.value.lista.isEmpty())
        assertEquals("Borrador eliminado", vm.estado.value.mensaje)
    }

    @Test fun editarCargaElFormularioYGuardaLaActualizacion() = runTest(main.dispatcher) {
        coEvery { local.listar(7) } returns listOf(b)
        coEvery { local.guardar(7, 1L, any()) } returns Unit
        val vm = BorradorViewModel(local, remoto)
        vm.abrir(7); advanceUntilIdle()
        vm.editar(b)
        assertEquals("Norte", vm.estado.value.form.granja)
        assertEquals(1L, vm.estado.value.editando)
        vm.campo("nivel", "4.5")
        vm.guardar(); advanceUntilIdle()
        coVerify(exactly = 1) { local.guardar(7, 1L, MedicionRequest("Norte", "A", 4.5)) }
    }

    @Test fun cambiarDeUsuarioLimpiaElEstado() = runTest(main.dispatcher) {
        coEvery { local.listar(7) } returns listOf(b)
        val vm = BorradorViewModel(local, remoto)
        vm.abrir(7); advanceUntilIdle()
        assertEquals(listOf(b), vm.estado.value.lista)
        vm.abrir(null)
        assertTrue(vm.estado.value.lista.isEmpty())
    }
}
