package com.clorocheck.app

import com.clorocheck.app.validation.Validadores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidadoresTest {

    @Test fun emailValidoEInvalido() {
        assertNull(Validadores.email("ana@granja.cl"))
        assertNotNull(Validadores.email(""))
        assertNotNull(Validadores.email("ana@"))
        assertNotNull(Validadores.email("sin-arroba.cl"))
    }

    @Test fun passwordExigeLargoLetrasYNumeros() {
        assertNull(Validadores.password("Cloro2026"))
        assertNotNull(Validadores.password("corta1"))
        assertNotNull(Validadores.password("sinnumeros"))
        assertNotNull(Validadores.password("12345678"))
    }

    @Test fun confirmacionDebeCoincidir() {
        assertNull(Validadores.confirmacion("Cloro2026", "Cloro2026"))
        assertNotNull(Validadores.confirmacion("Cloro2026", "otra"))
        assertNotNull(Validadores.confirmacion("Cloro2026", ""))
    }

    @Test fun nivelAceptaComaYRechazaInvalidos() {
        assertEquals(3.5, Validadores.nivel("3,5").valor!!, 0.0)
        assertEquals(0.0, Validadores.nivel("0").valor!!, 0.0)
        assertNotNull(Validadores.nivel("").error)
        assertNotNull(Validadores.nivel("abc").error)
        assertNotNull(Validadores.nivel("-1").error)
        assertNotNull(Validadores.nivel("NaN").error)
        assertNotNull(Validadores.nivel("101").error)
    }

    @Test fun granjaPuntoYAccionObligatorios() {
        assertNotNull(Validadores.granja("  "))
        assertNull(Validadores.granja("Los Aromos"))
        assertNotNull(Validadores.punto(""))
        assertNotNull(Validadores.accion(""))
        assertNotNull(Validadores.accion("abc"))
        assertNull(Validadores.accion("Se agregó cloro"))
    }
}
