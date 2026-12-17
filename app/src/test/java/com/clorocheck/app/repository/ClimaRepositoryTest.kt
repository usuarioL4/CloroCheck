package com.clorocheck.app.repository

import com.clorocheck.app.data.remote.ClimaActualDto
import com.clorocheck.app.data.remote.ClimaApiService
import com.clorocheck.app.data.remote.ClimaResponse
import com.clorocheck.app.data.repository.ClimaRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class ClimaRepositoryTest {
    private val api = mockk<ClimaApiService>()

    @Test fun mapeaLaRespuestaDeLaApiAlModelo() = runTest {
        coEvery { api.climaActual(-33.45, -70.66) } returns
            ClimaResponse(ClimaActualDto("2026-12-16T15:00", 24.5, 55, 12.0))
        val clima = ClimaRepository(api).obtener(-33.45, -70.66)
        assertEquals(24.5, clima.temperaturaC, 0.001)
        assertEquals(55, clima.humedadPct)
        assertEquals(12.0, clima.vientoKmh, 0.001)
        assertEquals("2026-12-16T15:00", clima.hora)
        coVerify(exactly = 1) { api.climaActual(-33.45, -70.66) }
    }

    @Test fun usaValoresPorDefectoSiFaltanHumedadVientoYHora() = runTest {
        coEvery { api.climaActual(1.0, 2.0) } returns ClimaResponse(ClimaActualDto(temperatura = 20.0))
        val clima = ClimaRepository(api).obtener(1.0, 2.0)
        assertEquals(0, clima.humedadPct)
        assertEquals(0.0, clima.vientoKmh, 0.001)
        assertEquals("", clima.hora)
    }

    @Test fun sinBloqueActualLanzaError() = runTest {
        coEvery { api.climaActual(1.0, 2.0) } returns ClimaResponse(null)
        try {
            ClimaRepository(api).obtener(1.0, 2.0)
            fail("Debía lanzar IllegalStateException")
        } catch (e: IllegalStateException) {
            assertNotNull(e.message)
        }
    }

    @Test fun sinTemperaturaLanzaError() = runTest {
        coEvery { api.climaActual(1.0, 2.0) } returns ClimaResponse(ClimaActualDto(humedad = 40))
        try {
            ClimaRepository(api).obtener(1.0, 2.0)
            fail("Debía lanzar IllegalStateException")
        } catch (e: IllegalStateException) {
            assertNotNull(e.message)
        }
    }
}
