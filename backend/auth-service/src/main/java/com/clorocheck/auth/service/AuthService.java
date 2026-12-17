package com.clorocheck.auth.service;

import com.clorocheck.auth.dto.*;
import com.clorocheck.auth.error.ApiException;
import com.clorocheck.auth.model.CodigoRecuperacion;
import com.clorocheck.auth.model.Rol;
import com.clorocheck.auth.model.Usuario;
import com.clorocheck.auth.repository.CodigoRecuperacionRepository;
import com.clorocheck.auth.repository.UsuarioRepository;
import com.clorocheck.auth.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {

    private static final Duration DURACION_CODIGO = Duration.ofMinutes(15);
    private static final String ERROR_CODIGO = "Código inválido o expirado";

    private final UsuarioRepository usuarios;
    private final CodigoRecuperacionRepository codigos;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UsuarioRepository usuarios,
                       CodigoRecuperacionRepository codigos,
                       PasswordEncoder encoder,
                       JwtService jwt,
                       Clock clock) {
        this.usuarios = usuarios;
        this.codigos = codigos;
        this.encoder = encoder;
        this.jwt = jwt;
        this.clock = clock;
    }

    @Transactional
    public AuthResponse registrar(RegisterRequest req) {
        String email = normalizarEmail(req.email());
        if (usuarios.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        Usuario usuario = usuarios.save(new Usuario(
                req.nombre().trim(), email, encoder.encode(req.password()), Rol.OPERADOR));
        return respuesta(usuario);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        Usuario usuario = usuarios.findByEmail(normalizarEmail(req.email()))
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        return respuesta(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse perfil(String email) {
        return respuestaUsuario(buscarPorEmail(email));
    }

    @Transactional
    public AuthResponse actualizarPerfil(String emailActual, PerfilRequest request) {
        Usuario usuario = buscarPorEmail(emailActual);
        String nuevoEmail = normalizarEmail(request.email());

        if (!encoder.matches(request.passwordActual(), usuario.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "La contraseña actual es incorrecta");
        }

        Optional<Usuario> otro = usuarios.findByEmail(nuevoEmail);
        if (otro.isPresent() && !otro.get().getId().equals(usuario.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }

        usuario.actualizarPerfil(request.nombre().trim(), nuevoEmail);
        return respuesta(usuario);
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarUsuarios() {
        return usuarios.findAll().stream()
                .sorted(Comparator.comparing(Usuario::getId))
                .map(this::respuestaUsuario)
                .toList();
    }

    @Transactional
    public UsuarioResponse cambiarRol(Long id, Rol rolNuevo, String emailAdministrador) {
        Usuario administrador = buscarPorEmail(emailAdministrador);
        Usuario usuario = usuarios.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        if (administrador.getId().equals(usuario.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No puedes cambiar tu propio rol");
        }
        if (rolNuevo == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selecciona un rol válido");
        }

        usuario.cambiarRol(rolNuevo);
        return respuestaUsuario(usuario);
    }

    /**
     * Admin issues a one-time code after verifying the user's identity outside the app.
     * Only the digest is persisted; the raw value is returned exactly once.
     */
    @Transactional
    public CodigoResponse emitirCodigo(Long usuarioId) {
        Usuario usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        if (usuario.getRol() == Rol.ADMINISTRADOR) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "La recuperación de cuentas administradoras debe gestionarse por un canal seguro");
        }

        byte[] bytes = new byte[24];
        secureRandom.nextBytes(bytes);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiraEn = Instant.now(clock).plus(DURACION_CODIGO);

        String codigoHash = sha256(codigo);
        Optional<CodigoRecuperacion> existente = codigos.findByUsuarioIdForUpdate(usuarioId);
        if (existente.isPresent()) {
            existente.get().renovar(codigoHash, expiraEn);
        } else {
            codigos.save(new CodigoRecuperacion(usuarioId, codigoHash, expiraEn));
        }
        return new CodigoResponse(codigo, expiraEn.toEpochMilli());
    }

    /** Public endpoint: a valid, unexpired, one-time code is required to replace the password. */
    @Transactional
    public void recuperar(ResetRequest request) {
        Optional<Usuario> usuarioOpt = usuarios.findByEmail(normalizarEmail(request.email()));
        if (usuarioOpt.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ERROR_CODIGO);
        }

        Usuario usuario = usuarioOpt.get();
        Optional<CodigoRecuperacion> codigoOpt = codigos.findByUsuarioIdForUpdate(usuario.getId());
        if (codigoOpt.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ERROR_CODIGO);
        }

        CodigoRecuperacion codigoGuardado = codigoOpt.get();
        if (!Instant.now(clock).isBefore(codigoGuardado.getExpiraEn())) {
            // A later issuance replaces this stale row. Keep the generic response to avoid
            // revealing whether the email belongs to an account.
            throw new ApiException(HttpStatus.BAD_REQUEST, ERROR_CODIGO);
        }

        byte[] esperado = codigoGuardado.getCodigoHash().getBytes(StandardCharsets.US_ASCII);
        byte[] recibido = sha256(request.codigo()).getBytes(StandardCharsets.US_ASCII);
        if (!MessageDigest.isEqual(esperado, recibido)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, ERROR_CODIGO);
        }

        usuario.cambiarPassword(encoder.encode(request.password()));
        codigos.deleteByUsuarioId(usuario.getId());
    }

    /**
     * Ensures the fixed academic demo administrator exists. On each startup, the
     * known account is restored to ADMINISTRADOR and its demo password is reset.
     * This behavior is intentionally convenient for local evaluation only.
     */
    @Transactional
    public void crearAdministradorInicial(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("Las credenciales fijas del administrador demo no pueden estar vacías");
        }
        if (password.length() < 12 || !password.matches("^(?=.*[A-Za-z])(?=.*\\d).+$")) {
            throw new IllegalStateException("La contraseña del administrador demo debe tener al menos 12 caracteres e incluir letras y números");
        }

        String emailNormalizado = normalizarEmail(email);
        Optional<Usuario> existente = usuarios.findByEmail(emailNormalizado);
        if (existente.isPresent()) {
            Usuario administrador = existente.get();
            if (administrador.getRol() != Rol.ADMINISTRADOR) {
                administrador.cambiarRol(Rol.ADMINISTRADOR);
            }
            if (!encoder.matches(password, administrador.getPasswordHash())) {
                administrador.cambiarPassword(encoder.encode(password));
            }
            return;
        }

        usuarios.save(new Usuario("Administrador", emailNormalizado,
                encoder.encode(password), Rol.ADMINISTRADOR));
    }

    private Usuario buscarPorEmail(String email) {
        return usuarios.findByEmail(normalizarEmail(email))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private String normalizarEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private UsuarioResponse respuestaUsuario(Usuario usuario) {
        return new UsuarioResponse(usuario.getId(), usuario.getNombre(), usuario.getEmail(), usuario.getRol());
    }

    private AuthResponse respuesta(Usuario usuario) {
        String token = jwt.generar(usuario.getId(), usuario.getEmail(), usuario.getNombre(), usuario.getRol());
        return new AuthResponse(token, "Bearer", jwt.getExpiracionMs(), respuestaUsuario(usuario));
    }

    private String sha256(String valor) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible", e);
        }
    }
}
