package com.clorocheck.app.model

import org.junit.Assert.assertTrue
import org.junit.Test

class ClimaTest {
    private fun clima(temp: Double) = Clima(temp, 50, 10.0, "2026-12-16T15:00")

    @Test fun conCalorRecomiendaMedirMasSeguido() {
        assertTrue(clima(30.0).recomendacion().contains("calor"))
        assertTrue(clima(Clima.UMBRAL_CALOR).recomendacion().contains("calor"))
    }

    @Test fun conFrioRecomiendaFrecuenciaHabitual() {
        assertTrue(clima(5.0).recomendacion().contains("baja"))
        assertTrue(clima(Clima.UMBRAL_FRIO).recomendacion().contains("baja"))
    }

    @Test fun conTemperaturaIntermediaEsNormal() {
        assertTrue(clima(20.0).recomendacion().contains("normales"))
    }
}
