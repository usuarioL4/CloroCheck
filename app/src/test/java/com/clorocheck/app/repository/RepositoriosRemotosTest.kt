package com.clorocheck.app.repository

import com.clorocheck.app.data.remote.*
import com.clorocheck.app.data.repository.AlertaRepository
import com.clorocheck.app.data.repository.MedicionRepository
import com.clorocheck.app.model.EstadoCloro
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class RepositoriosRemotosTest {
    private val ejemplo = MedicionResponse(3, "Granja", "Punto", 4.0,
        EstadoCloro.ADVERTENCIA, 42L, null)

    @Test fun listarYBuscarMedicionesDeleganEnApi() = runTest {
        val api = mockk<MedicionApiService>()
        coEvery { api.listar() } returns listOf(ejemplo)
        coEvery { api.buscarPorId(3) } returns ejemplo
        val repository = MedicionRepository(api)
        assertEquals(listOf(ejemplo), repository.listar())
        assertEquals(ejemplo, repository.buscarPorId(3))
        coVerify(exactly = 1) { api.listar() }
        coVerify(exactly = 1) { api.buscarPorId(3) }
    }

    @Test fun registrarYActualizarEnvianDatosCorrectos() = runTest {
        val api = mockk<MedicionApiService>()
        val request = MedicionRequest("Granja", "Punto", 4.0)
        coEvery { api.registrar(request) } returns ejemplo
        coEvery { api.actualizar(3, request) } returns ejemplo
        val repository = MedicionRepository(api)
        assertEquals(ejemplo, repository.insertar(request))
        assertEquals(ejemplo, repository.actualizar(3, request))
        coVerify(exactly = 1) { api.registrar(request) }
        coVerify(exactly = 1) { api.actualizar(3, request) }
    }

    @Test fun eliminarMedicionInvocaDeleteUnaVez() = runTest {
        val api = mockk<MedicionApiService>()
        coEvery { api.eliminarPorId(3) } returns Unit
        MedicionRepository(api).eliminarPorId(3)
        coVerify(exactly = 1) { api.eliminarPorId(3) }
    }

    @Test fun listarAlertasAbiertasYActualizarAccionDelegan() = runTest {
        val api = mockk<AlertaApiService>()
        val alerta = AlertaResponse(2, 3, "Granja", "Punto", 4.0,
            "ADVERTENCIA", 42L, true)
        val request = ActualizarAccionAlertaRequest("Se ajustó la dosis")
        coEvery { api.listarAbiertas() } returns listOf(alerta)
        coEvery { api.actualizarAccion(2, request) } returns alerta
        val repo = AlertaRepository(api)
        assertEquals(listOf(alerta), repo.listarAbiertas())
        repo.actualizarAccion(2, request)
        coVerify(exactly = 1) { api.actualizarAccion(2, request) }
    }
}
