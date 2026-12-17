package com.clorocheck.app.viewmodel

import android.content.ContentResolver
import android.net.Uri
import com.clorocheck.app.data.remote.*
import com.clorocheck.app.data.repository.AlertaRepository
import com.clorocheck.app.data.repository.MedicionRepository
import com.clorocheck.app.model.EstadoCloro
import com.clorocheck.app.rules.MainDispatcherRule
import com.clorocheck.app.ui.viewmodel.MedicionViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.ByteArrayInputStream

@OptIn(ExperimentalCoroutinesApi::class)
class MedicionViewModelExtraTest {
    @get:Rule val main = MainDispatcherRule()
    private val mediciones = mockk<MedicionRepository>()
    private val alertas = mockk<AlertaRepository>()
    private val muestra = MedicionResponse(11, "Granja Norte", "Estanque A", 3.0,
        EstadoCloro.NORMAL, 123456789L, null)
    private val alerta = AlertaResponse(5, 11, "Granja Norte", "Estanque A", 1.0,
        "CRITICO", 123L, true)

    private fun httpError(codigo: Int, json: String = ""): HttpException =
        HttpException(Response.error<Any>(codigo, json.toResponseBody("application/json".toMediaType())))

    @Test fun errorDelServidorMuestraMensajeConCodigo() = runTest(main.dispatcher) {
        coEvery { mediciones.listar() } throws httpError(500)
        val vm = MedicionViewModel(mediciones, alertas)
        vm.cargarDatos()
        advanceUntilIdle()
        assertEquals("Error del servidor (500)", vm.error.value)
        assertFalse(vm.cargando.value)
    }

    @Test fun accesoDenegadoYNoEncontradoTienenMensajeEspecifico() = runTest(main.dispatcher) {
        coEvery { mediciones.listar() } throws httpError(403)
        val vm = MedicionViewModel(mediciones, alertas)
        vm.cargarDatos()
        advanceUntilIdle()
        assertEquals("Acceso denegado", vm.error.value)
        coEvery { mediciones.listar() } throws httpError(404)
        vm.cargarDatos()
        advanceUntilIdle()
        assertEquals("Recurso no encontrado", vm.error.value)
    }

    @Test fun servidorRechazaRegistroYMuestraErroresPorCampo() = runTest(main.dispatcher) {
        val json = """{"status":400,"mensaje":"Datos inválidos","detalles":{"granja":"Granja no válida","nivel":"Nivel fuera de rango"}}"""
        coEvery { mediciones.insertar(any()) } throws httpError(400, json)
        val vm = MedicionViewModel(mediciones, alertas)
        vm.onGranja("Granja Norte"); vm.onPunto("Estanque A"); vm.onNivel("3")
        var navego = false
        vm.guardarRegistro { navego = true }
        advanceUntilIdle()
        assertFalse(navego)
        assertEquals("Granja no válida", vm.registro.value.errorGranja)
        assertEquals("Nivel fuera de rango", vm.registro.value.errorNivel)
        assertNull(vm.error.value)
    }

    @Test fun accionValidaDeMedicionSeEnviaYSeRecarga() = runTest(main.dispatcher) {
        coEvery { mediciones.actualizarAccion(11, any()) } returns Unit
        coEvery { mediciones.listar() } returns listOf(muestra)
        val vm = MedicionViewModel(mediciones, alertas)
        vm.guardarAccionMedicion(11, "Se ajustó la dosis")
        advanceUntilIdle()
        coVerify(exactly = 1) { mediciones.actualizarAccion(11, ActualizarAccionMedicionRequest("Se ajustó la dosis")) }
        assertTrue(vm.erroresAccion.value.isEmpty())
        assertEquals(listOf(muestra), vm.mediciones.value)
    }

    @Test fun accionValidaDeAlertaSeEnviaYRecargaAlertas() = runTest(main.dispatcher) {
        coEvery { alertas.actualizarAccion(5, any()) } returns Unit
        coEvery { alertas.listarAbiertas() } returns listOf(alerta)
        val vm = MedicionViewModel(mediciones, alertas)
        vm.guardarAccionAlerta(5, "Se aplicó corrección")
        advanceUntilIdle()
        coVerify(exactly = 1) { alertas.actualizarAccion(5, ActualizarAccionAlertaRequest("Se aplicó corrección")) }
        assertEquals(listOf(alerta), vm.alertasAbiertas.value)
    }

    @Test fun servidorRechazaAccionYMuestraMensajeEnElCampo() = runTest(main.dispatcher) {
        val json = """{"status":400,"mensaje":"Datos inválidos","detalles":{"accionCorrectiva":"Acción demasiado corta"}}"""
        coEvery { mediciones.actualizarAccion(11, any()) } throws httpError(400, json)
        val vm = MedicionViewModel(mediciones, alertas)
        vm.guardarAccionMedicion(11, "Acción válida")
        advanceUntilIdle()
        assertEquals("Acción demasiado corta", vm.erroresAccion.value["medicion-11"])
        vm.limpiarErrorAccion("medicion-11")
        assertNull(vm.erroresAccion.value["medicion-11"])
    }

    @Test fun cerrarAlertaLlamaApiYRecargaAlertas() = runTest(main.dispatcher) {
        coEvery { alertas.cerrarAlerta(5) } returns alerta.copy(abierta = false)
        coEvery { alertas.listarAbiertas() } returns emptyList()
        val vm = MedicionViewModel(mediciones, alertas)
        vm.cerrarAlerta(5)
        advanceUntilIdle()
        coVerify(exactly = 1) { alertas.cerrarAlerta(5) }
        assertTrue(vm.alertasAbiertas.value.isEmpty())
    }

    @Test fun limpiarBorraLosDatosDelUsuarioAnterior() = runTest(main.dispatcher) {
        coEvery { mediciones.listar() } returns listOf(muestra)
        coEvery { alertas.listarAbiertas() } returns listOf(alerta)
        val vm = MedicionViewModel(mediciones, alertas)
        vm.cargarDatos()
        advanceUntilIdle()
        assertFalse(vm.mediciones.value.isEmpty())
        vm.limpiar()
        assertTrue(vm.mediciones.value.isEmpty())
        assertTrue(vm.alertasAbiertas.value.isEmpty())
        assertNull(vm.error.value)
    }

    @Test fun cargarMedicionesSoloActualizaElHistorial() = runTest(main.dispatcher) {
        coEvery { mediciones.listar() } returns listOf(muestra)
        val vm = MedicionViewModel(mediciones, alertas)
        vm.cargarMediciones()
        advanceUntilIdle()
        assertEquals(listOf(muestra), vm.mediciones.value)
        coVerify(exactly = 0) { alertas.listarAbiertas() }
    }

    @Test fun refrescarTrasBorradorAvisaDeAlertasNuevas() = runTest(main.dispatcher) {
        coEvery { mediciones.listar() } returns listOf(muestra)
        coEvery { alertas.listarAbiertas() } returns emptyList() andThen listOf(alerta)
        val vm = MedicionViewModel(mediciones, alertas)
        vm.cargarDatos()
        advanceUntilIdle()
        val recibidas = mutableListOf<AlertaResponse>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.nuevasAlertas.collect { recibidas += it }
        }
        vm.refrescarTrasBorrador()
        advanceUntilIdle()
        assertEquals(listOf(alerta), recibidas)
    }

    private fun esperarFin(vm: MedicionViewModel, avanzar: () -> Unit) {
        var intentos = 0
        while (vm.cargando.value && intentos++ < 300) {
            Thread.sleep(10)
            avanzar()
        }
    }

    @Test fun fotoCapturadaSeLeeYSeSubeAlBackend() = runTest(main.dispatcher) {
        val uri = mockk<Uri>()
        val resolver = mockk<ContentResolver>()
        every { resolver.openInputStream(uri) } returns ByteArrayInputStream(ByteArray(1024) { 1 })
        coEvery { mediciones.adjuntarFoto(11, any()) } returns muestra.copy(fotoDisponible = true)
        coEvery { mediciones.listar() } returns listOf(muestra.copy(fotoDisponible = true))
        val vm = MedicionViewModel(mediciones, alertas)
        vm.adjuntarFoto(11, uri, resolver)
        advanceUntilIdle()
        esperarFin(vm) { advanceUntilIdle() }
        coVerify(exactly = 1) { mediciones.adjuntarFoto(11, match { it.size == 1024 }) }
        assertTrue(vm.mediciones.value.first().fotoDisponible)
    }

    @Test fun fotoMayorACincoMegasSeRechaza() = runTest(main.dispatcher) {
        val uri = mockk<Uri>()
        val resolver = mockk<ContentResolver>()
        every { resolver.openInputStream(uri) } returns ByteArrayInputStream(ByteArray(5_000_001))
        val vm = MedicionViewModel(mediciones, alertas)
        vm.adjuntarFoto(11, uri, resolver)
        advanceUntilIdle()
        esperarFin(vm) { advanceUntilIdle() }
        assertEquals("La fotografía no puede superar 5 MB", vm.error.value)
        coVerify(exactly = 0) { mediciones.adjuntarFoto(any(), any()) }
    }
}
