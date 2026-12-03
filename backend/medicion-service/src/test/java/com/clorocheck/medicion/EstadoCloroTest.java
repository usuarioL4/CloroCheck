package com.clorocheck.medicion;

import com.clorocheck.medicion.model.EstadoCloro;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EstadoCloroTest {

    @Test
    void limitesDeClasificacion() {
        assertEquals(EstadoCloro.CRITICO, EstadoCloro.desdeNivel(1.99));
        assertEquals(EstadoCloro.ADVERTENCIA, EstadoCloro.desdeNivel(2.0));
        assertEquals(EstadoCloro.ADVERTENCIA, EstadoCloro.desdeNivel(2.99));
        assertEquals(EstadoCloro.NORMAL, EstadoCloro.desdeNivel(3.0));
        assertEquals(EstadoCloro.NORMAL, EstadoCloro.desdeNivel(5.0));
        assertEquals(EstadoCloro.ADVERTENCIA, EstadoCloro.desdeNivel(5.01));
        assertEquals(EstadoCloro.ADVERTENCIA, EstadoCloro.desdeNivel(6.0));
        assertEquals(EstadoCloro.CRITICO, EstadoCloro.desdeNivel(6.01));
    }
}
