package com.clorocheck.app.viewmodel

import com.clorocheck.app.data.repository.FuenteClima
import com.clorocheck.app.model.Clima
import com.clorocheck.app.rules.MainDispatcherRule
import com.clorocheck.app.ui.viewmodel.ClimaViewModel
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
class ClimaViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = mockk<FuenteClima>()
    private val clima = Clima(24.5, 55, 12.0, "2026-12-16T15:00")

    @Test fun cargaCorrectaPublicaElClima() = runTest(main.dispatcher) {
        coEvery { repo.obtener(any(), any()) } returns clima
        val vm = ClimaViewModel(repo)
        vm.cargar()
        advanceUntilIdle()
        assertEquals(clima, vm.estado.value.clima)
        assertFalse(vm.estado.value.cargando)
        assertNull(vm.estado.value.error)
    }

    @Test fun usaLaUbicacionPredeterminadaSiNoSeIndica() = runTest(main.dispatcher) {
        coEvery { repo.obtener(any(), any()) } returns clima
        val vm = ClimaViewModel(repo)
        vm.cargar()
        advanceUntilIdle()
        coVerify(exactly = 1) {
            repo.obtener(ClimaViewModel.LATITUD_PREDETERMINADA, ClimaViewModel.LONGITUD_PREDETERMINADA)
        }
    }

    @Test fun sinConexionMuestraErrorYNoClima() = runTest(main.dispatcher) {
        coEvery { repo.obtener(any(), any()) } throws IOException("sin red")
        val vm = ClimaViewModel(repo)
        vm.cargar()
        advanceUntilIdle()
        assertNull(vm.estado.value.clima)
        assertTrue(vm.estado.value.error!!.contains("conexión"))
        assertFalse(vm.estado.value.cargando)
    }

    @Test fun errorInesperadoMuestraMensajeGenerico() = runTest(main.dispatcher) {
        coEvery { repo.obtener(any(), any()) } throws IllegalStateException("sin datos")
        val vm = ClimaViewModel(repo)
        vm.cargar()
        advanceUntilIdle()
        assertEquals("No se pudo obtener el clima", vm.estado.value.error)
    }

    @Test fun reintentarTrasUnErrorLimpiaElError() = runTest(main.dispatcher) {
        coEvery { repo.obtener(any(), any()) } throws IOException("sin red")
        val vm = ClimaViewModel(repo)
        vm.cargar()
        advanceUntilIdle()
        assertNotNull(vm.estado.value.error)
        coEvery { repo.obtener(any(), any()) } returns clima
        vm.cargar()
        advanceUntilIdle()
        assertNull(vm.estado.value.error)
        assertEquals(clima, vm.estado.value.clima)
    }
}
