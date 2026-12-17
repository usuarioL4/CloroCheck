package com.clorocheck.app.viewmodel

import com.clorocheck.app.data.remote.*
import com.clorocheck.app.data.repository.AlertaRepository
import com.clorocheck.app.data.repository.MedicionRepository
import com.clorocheck.app.model.EstadoCloro
import com.clorocheck.app.rules.MainDispatcherRule
import com.clorocheck.app.ui.viewmodel.MedicionViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MedicionViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val mediciones = mockk<MedicionRepository>()
    private val alertas = mockk<AlertaRepository>()
    private val muestra = MedicionResponse(11, "Granja Norte", "Estanque A", 3.0,
        EstadoCloro.NORMAL, 123456789L, null)

    @Test fun cargaDatosActualizaAmbosStateFlow() = runTest(main.dispatcher) {
        coEvery { mediciones.listar() } returns listOf(muestra)
        coEvery { alertas.listarAbiertas() } returns emptyList()
        val vm = MedicionViewModel(mediciones, alertas)
        vm.cargarDatos()
        advanceUntilIdle()
        assertEquals(listOf(muestra), vm.mediciones.value)
        assertTrue(vm.alertasAbiertas.value.isEmpty())
        assertFalse(vm.cargando.value)
    }

    @Test fun formularioInvalidoNoEnviaSolicitud() = runTest(main.dispatcher) {
        val vm = MedicionViewModel(mediciones, alertas)
        vm.onGranja(" ")
        vm.onPunto("Estanque A")
        vm.onNivel("-1")
        vm.guardarRegistro { fail("No debe navegar") }
        advanceUntilIdle()
        assertNotNull(vm.registro.value.errorGranja)
        assertNotNull(vm.registro.value.errorNivel)
        coVerify(exactly = 0) { mediciones.insertar(any()) }
    }

    @Test fun registroCorrectoEnviaDatosYConfirma() = runTest(main.dispatcher) {
        coEvery { mediciones.insertar(any()) } returns muestra
        coEvery { mediciones.listar() } returns listOf(muestra)
        coEvery { alertas.listarAbiertas() } returns emptyList()
        val vm = MedicionViewModel(mediciones, alertas)
        var confirmado = 0
        vm.onGranja(" Granja Norte ")
        vm.onPunto(" Estanque A ")
        vm.onNivel("3,0")
        vm.guardarRegistro { confirmado++ }
        advanceUntilIdle()
        assertEquals(1, confirmado)
        assertEquals(listOf(muestra), vm.mediciones.value)
        coVerify(exactly = 1) { mediciones.insertar(match {
            it.granja == "Granja Norte" && it.punto == "Estanque A" && it.nivel == 3.0
        }) }
    }

    @Test fun guardarCorrectamentePeroFallarRecargaNoAnulaConfirmacion() = runTest(main.dispatcher) {
        coEvery { mediciones.insertar(any()) } returns muestra
        coEvery { mediciones.listar() } throws IOException("fuera de linea")
        coEvery { alertas.listarAbiertas() } returns emptyList()
        val vm = MedicionViewModel(mediciones, alertas)
        var exito = false
        vm.onGranja("Granja Norte")
        vm.onPunto("Estanque A")
        vm.onNivel("3")
        vm.guardarRegistro { exito = true }
        advanceUntilIdle()
        assertTrue(exito)
        assertTrue(vm.error.value!!.contains("Guardado realizado"))
    }

    @Test fun errorDeRedNoConfirmaRegistro() = runTest(main.dispatcher) {
        coEvery { mediciones.insertar(any()) } throws IOException("sin servidor")
        val vm = MedicionViewModel(mediciones, alertas)
        var exito = false
        vm.onGranja("Granja Norte")
        vm.onPunto("Estanque A")
        vm.onNivel("3")
        vm.guardarRegistro { exito = true }
        advanceUntilIdle()
        assertFalse(exito)
        assertTrue(vm.error.value!!.contains("conectar"))
    }

    @Test fun accionInvalidaSeRechazaAntesDeApi() = runTest(main.dispatcher) {
        val vm = MedicionViewModel(mediciones, alertas)
        vm.guardarAccionMedicion(11, "abc")
        advanceUntilIdle()
        assertNotNull(vm.erroresAccion.value["medicion-11"])
        coVerify(exactly = 0) { mediciones.actualizarAccion(any(), any()) }
    }

    @Test fun eliminarMedicionExitosamenteActualizaEstado() = runTest(main.dispatcher) {
        coEvery { mediciones.listar() } returns listOf(muestra) andThen emptyList()
        coEvery { alertas.listarAbiertas() } returns emptyList()
        coEvery { mediciones.eliminarPorId(11) } returns Unit
        val vm = MedicionViewModel(mediciones, alertas)
        vm.cargarDatos()
        advanceUntilIdle()
        var confirmado = false
        vm.eliminarMedicion(11) { confirmado = true }
        advanceUntilIdle()
        assertTrue(confirmado)
        assertTrue(vm.mediciones.value.isEmpty())
        coVerify(exactly = 1) { mediciones.eliminarPorId(11) }
    }
    @Test fun editarMedicionUsaPutYConservaAccion() = runTest(main.dispatcher) {
        val original = muestra.copy(accionCorrectiva = "Revisión realizada")
        coEvery { mediciones.buscarPorId(11) } returns original
        coEvery { mediciones.actualizar(11, any()) } returns original.copy(nivel = 4.0)
        coEvery { mediciones.listar() } returns listOf(original.copy(nivel = 4.0))
        coEvery { alertas.listarAbiertas() } returns emptyList()
        val vm = MedicionViewModel(mediciones, alertas)
        vm.prepararEdicion(original)
        vm.onNivel("4")
        var exito = false
        vm.guardarEdicion(11) { exito = true }
        advanceUntilIdle()
        assertTrue(exito)
        coVerify(exactly = 1) { mediciones.actualizar(11, match { it.nivel == 4.0 && it.accionCorrectiva == "Revisión realizada" }) }
        coVerify(exactly = 0) { mediciones.insertar(any()) }
    }
}
