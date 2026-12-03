package com.clorocheck.alerta;

import com.clorocheck.alerta.dto.AlertaRequest;
import com.clorocheck.alerta.error.ApiException;
import com.clorocheck.alerta.model.Alerta;
import com.clorocheck.alerta.repository.AlertaRepository;
import com.clorocheck.alerta.service.AlertaService;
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
class AlertaServiceSeguridadTest {
    @Mock AlertaRepository repo;
    @InjectMocks AlertaService service;

    @BeforeEach void inicio() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(7L, null,
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }
    @AfterEach void fin() { SecurityContextHolder.clearContext(); }

    @Test void filtraAlertasDelUsuario() {
        when(repo.findByUsuarioIdAndAbiertaTrueOrderByFechaCreacionDesc(7L)).thenReturn(List.of());
        assertTrue(service.listarAbiertas().isEmpty());
        verify(repo).findByUsuarioIdAndAbiertaTrueOrderByFechaCreacionDesc(7L);
    }

    @Test void noPermiteEditarAlertasDeOtrosUsuarios() {
        when(repo.findByIdAndUsuarioId(99L, 7L)).thenReturn(Optional.empty());
        assertThrows(ApiException.class, () -> service.cerrar(99L));
    }

    @Test void sincronizarAlertaAbiertaNoCreaDuplicado() {
        Alerta original = new Alerta(7L, 3L, "Granja 1", "Punto 1", 2.5, "ADVERTENCIA");
        when(repo.findFirstByUsuarioIdAndMedicionIdAndAbiertaTrue(7L, 3L))
                .thenReturn(Optional.of(original));
        when(repo.save(original)).thenReturn(original);
        var respuesta = service.sincronizar(new AlertaRequest(3L, "Granja 2", "Punto 2", 1.5, "CRITICO"));
        assertEquals("CRITICO", respuesta.estado());
        assertEquals("Granja 2", respuesta.granja());
        verify(repo).save(original);
    }

    @Test void nivelNormalCierraAlertaAbierta() {
        Alerta original = new Alerta(7L, 3L, "Granja", "Punto", 1.5, "CRITICO");
        when(repo.findFirstByUsuarioIdAndMedicionIdAndAbiertaTrue(7L, 3L))
                .thenReturn(Optional.of(original));
        var respuesta = service.sincronizar(new AlertaRequest(3L, "Granja", "Punto", 4.0, "NORMAL"));
        assertFalse(respuesta.abierta());
        assertNotNull(respuesta.fechaCierre());
        verify(repo, never()).save(any());
    }

    @Test void alertaNuevaPerteneceAlUsuarioDelJwt() {
        when(repo.findFirstByUsuarioIdAndMedicionIdAndAbiertaTrue(7L, 3L))
                .thenReturn(Optional.empty());
        when(repo.save(any(Alerta.class))).thenAnswer(i -> i.getArgument(0));
        var respuesta = service.sincronizar(new AlertaRequest(3L, "Granja", "Punto", 1.5, "CRITICO"));
        assertTrue(respuesta.abierta());
        verify(repo).save(argThat(a -> a.getUsuarioId().equals(7L)));
    }
}
