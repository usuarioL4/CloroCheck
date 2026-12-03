package com.example.myapplication

import com.example.myapplication.model.EstadoCloro
import org.junit.Assert.assertEquals
import org.junit.Test

class EstadoCloroTest {
    @Test fun limitesDeClasificacion() {
        assertEquals(EstadoCloro.CRITICO, EstadoCloro.desdeNivel(1.99))
        assertEquals(EstadoCloro.ADVERTENCIA, EstadoCloro.desdeNivel(2.0))
        assertEquals(EstadoCloro.ADVERTENCIA, EstadoCloro.desdeNivel(2.99))
        assertEquals(EstadoCloro.NORMAL, EstadoCloro.desdeNivel(3.0))
        assertEquals(EstadoCloro.NORMAL, EstadoCloro.desdeNivel(5.0))
        assertEquals(EstadoCloro.ADVERTENCIA, EstadoCloro.desdeNivel(5.01))
        assertEquals(EstadoCloro.ADVERTENCIA, EstadoCloro.desdeNivel(6.0))
        assertEquals(EstadoCloro.CRITICO, EstadoCloro.desdeNivel(6.01))
    }
}
