package com.clorocheck.medicion;

import com.clorocheck.medicion.client.AlertaClient;
import com.clorocheck.medicion.dto.MedicionRequest;
import com.clorocheck.medicion.error.ApiException;
import com.clorocheck.medicion.model.EstadoCloro;
import com.clorocheck.medicion.model.Medicion;
import com.clorocheck.medicion.repository.MedicionRepository;
import com.clorocheck.medicion.service.MedicionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicionServiceSeguridadTest {
    @Mock MedicionRepository repo;
    @Mock AlertaClient alertas;
    @InjectMocks MedicionService service;

    @BeforeEach void inicio() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(7L, null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }
    @AfterEach void fin() { SecurityContextHolder.clearContext(); }

    @Test void soloListaRegistrosDelUsuario() {
        when(repo.findByUsuarioIdOrderByFechaRegistroDesc(7L)).thenReturn(List.of());
        assertTrue(service.listar().isEmpty());
        verify(repo).findByUsuarioIdOrderByFechaRegistroDesc(7L);
        verify(repo, never()).findAll();
    }

    @Test void noPermiteBuscarMedicionAjena() {
        when(repo.findByIdAndUsuarioId(17L, 7L)).thenReturn(Optional.empty());
        assertThrows(ApiException.class, () -> service.buscar(17L));
        verify(repo).findByIdAndUsuarioId(17L, 7L);
    }

    @Test void crearAsignandoPropietarioYSincronizando() {
        when(repo.saveAndFlush(any(Medicion.class))).thenAnswer(i -> i.getArgument(0));
        var respuesta = service.crear(new MedicionRequest("G", "P", 1.5, null), "Bearer jwt");
        assertEquals(EstadoCloro.CRITICO, respuesta.estado());
        verify(repo).saveAndFlush(argThat(m -> m.getUsuarioId().equals(7L)));
        verify(alertas).sincronizar(any(Medicion.class), eq("Bearer jwt"));
    }

    @Test void actualizarReclasificaYSincronizaInclusoCuandoVuelveNormal() {
        Medicion m = new Medicion(7L, "G", "P", 1.0, null);
        when(repo.findByIdAndUsuarioId(25L, 7L)).thenReturn(Optional.of(m));
        var respuesta = service.actualizar(25L, new MedicionRequest("G", "P", 4.0, null), "Bearer jwt");
        assertEquals(EstadoCloro.NORMAL, respuesta.estado());
        verify(alertas).sincronizar(m, "Bearer jwt");
    }

    @Test void noEliminaMedicionSiAlertaNoResponde() {
        Medicion m = new Medicion(7L, "G", "P", 2.5, null);
        when(repo.findByIdAndUsuarioId(5L, 7L)).thenReturn(Optional.of(m));
        doThrow(new ApiException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "Falló"))
                .when(alertas).eliminarDeMedicion(5L, "Bearer jwt");
        assertThrows(ApiException.class, () -> service.eliminar(5L, "Bearer jwt"));
        verify(repo, never()).delete(any());
    }
}
