package com.clorocheck.app
import com.clorocheck.app.model.Rol
import org.junit.Assert.*
import org.junit.Test
class RolTest {
    @Test fun matrizDePermisos() {
        assertTrue(Rol.ADMINISTRADOR.puedeEliminar)
        assertTrue(Rol.ADMINISTRADOR.administraUsuarios)
        assertTrue(Rol.SUPERVISOR.puedeCerrar)
        assertFalse(Rol.SUPERVISOR.puedeEliminar)
        assertTrue(Rol.OPERADOR.puedeEscribir)
        assertFalse(Rol.OPERADOR.puedeCerrar)
        assertFalse(Rol.CONSULTOR.puedeEscribir)
        assertFalse(Rol.CONSULTOR.administraUsuarios)
    }
}
