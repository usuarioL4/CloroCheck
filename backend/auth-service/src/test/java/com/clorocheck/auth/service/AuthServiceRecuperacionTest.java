package com.clorocheck.auth.service;

import com.clorocheck.auth.dto.ResetRequest;
import com.clorocheck.auth.error.ApiException;
import com.clorocheck.auth.model.CodigoRecuperacion;
import com.clorocheck.auth.model.Rol;
import com.clorocheck.auth.model.Usuario;
import com.clorocheck.auth.repository.CodigoRecuperacionRepository;
import com.clorocheck.auth.repository.UsuarioRepository;
import com.clorocheck.auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceRecuperacionTest {

    @Mock UsuarioRepository usuarios;
    @Mock CodigoRecuperacionRepository codigos;
    @Mock PasswordEncoder encoder;
    @Mock JwtService jwt;

    private Clock clock;
    private AuthService service;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-12-17T12:00:00Z"), ZoneOffset.UTC);
        service = new AuthService(usuarios, codigos, encoder, jwt, clock);
    }

    @Test
    void emiteCodigoAleatorioGuardaSoloHashYExpiraEnQuinceMinutos() {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(42L);
        when(usuario.getRol()).thenReturn(Rol.OPERADOR);
        when(usuarios.findById(42L)).thenReturn(Optional.of(usuario));
        when(codigos.findByUsuarioIdForUpdate(42L)).thenReturn(Optional.empty());
        when(codigos.save(any(CodigoRecuperacion.class))).thenAnswer(i -> i.getArgument(0));

        var respuesta = service.emitirCodigo(42L);

        assertNotNull(respuesta.codigo());
        assertEquals(32, respuesta.codigo().length()); // 24 bytes en Base64 URL sin padding.
        assertEquals(clock.instant().plusSeconds(900).toEpochMilli(), respuesta.expiraEn());
        ArgumentCaptor<CodigoRecuperacion> captor = ArgumentCaptor.forClass(CodigoRecuperacion.class);
        verify(codigos).save(captor.capture());
        assertNotEquals(respuesta.codigo(), captor.getValue().getCodigoHash());
        assertEquals(sha256(respuesta.codigo()), captor.getValue().getCodigoHash());
    }

    @Test
    void recuperaConCodigoCorrectoActualizaHashYConsumeCodigo() {
        String codigo = "codigo-temporal-privado";
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(7L);
        when(usuarios.findByEmail("ana@granja.cl")).thenReturn(Optional.of(usuario));
        when(codigos.findByUsuarioIdForUpdate(7L)).thenReturn(Optional.of(new CodigoRecuperacion(
                7L, sha256(codigo), clock.instant().plusSeconds(300))));
        when(encoder.encode("NuevaClave123")).thenReturn("bcrypt-nueva-clave");

        assertDoesNotThrow(() -> service.recuperar(
                new ResetRequest("ana@granja.cl", codigo, "NuevaClave123")));

        verify(usuario).cambiarPassword("bcrypt-nueva-clave");
        verify(codigos).deleteByUsuarioId(7L);
    }

    @Test
    void rechazaCodigoIncorrectoSinCambiarPassword() {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(7L);
        when(usuarios.findByEmail("ana@granja.cl")).thenReturn(Optional.of(usuario));
        when(codigos.findByUsuarioIdForUpdate(7L)).thenReturn(Optional.of(new CodigoRecuperacion(
                7L, sha256("codigo-correcto"), clock.instant().plusSeconds(300))));

        assertThrows(ApiException.class, () -> service.recuperar(
                new ResetRequest("ana@granja.cl", "codigo-incorrecto", "NuevaClave123")));

        verify(usuario, never()).cambiarPassword(anyString());
        verify(encoder, never()).encode(anyString());
        verify(codigos, never()).deleteByUsuarioId(7L);
    }

    @Test
    void rechazaCodigoExpirado() {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(7L);
        when(usuarios.findByEmail("ana@granja.cl")).thenReturn(Optional.of(usuario));
        when(codigos.findByUsuarioIdForUpdate(7L)).thenReturn(Optional.of(new CodigoRecuperacion(
                7L, sha256("codigo-vencido"), clock.instant().minusSeconds(1))));

        assertThrows(ApiException.class, () -> service.recuperar(
                new ResetRequest("ana@granja.cl", "codigo-vencido", "NuevaClave123")));
        verify(usuario, never()).cambiarPassword(anyString());
    }


    @Test
    void creaAdministradorDemoCuandoTodaviaNoExiste() {
        when(usuarios.findByEmail("admin@clorocheck.cl")).thenReturn(Optional.empty());
        when(encoder.encode("CloroCheckAdmin2026!")).thenReturn("bcrypt-admin-demo");
        when(usuarios.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        service.crearAdministradorInicial("admin@clorocheck.cl", "CloroCheckAdmin2026!");

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(captor.capture());
        assertEquals("admin@clorocheck.cl", captor.getValue().getEmail());
        assertEquals(Rol.ADMINISTRADOR, captor.getValue().getRol());
        assertEquals("bcrypt-admin-demo", captor.getValue().getPasswordHash());
    }

    @Test
    void restauraRolYContrasenaFijaDelAdminDemoSiLaCuentaYaExiste() {
        Usuario existente = mock(Usuario.class);
        when(usuarios.findByEmail("admin@clorocheck.cl")).thenReturn(Optional.of(existente));
        when(existente.getRol()).thenReturn(Rol.OPERADOR);
        when(existente.getPasswordHash()).thenReturn("hash-antiguo");
        when(encoder.matches("CloroCheckAdmin2026!", "hash-antiguo")).thenReturn(false);
        when(encoder.encode("CloroCheckAdmin2026!")).thenReturn("bcrypt-admin-demo");

        service.crearAdministradorInicial("admin@clorocheck.cl", "CloroCheckAdmin2026!");

        verify(existente).cambiarRol(Rol.ADMINISTRADOR);
        verify(existente).cambiarPassword("bcrypt-admin-demo");
        verify(usuarios, never()).save(any(Usuario.class));
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
