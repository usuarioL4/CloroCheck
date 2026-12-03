package com.clorocheck.auth.service;

import com.clorocheck.auth.dto.*;
import com.clorocheck.auth.error.ApiException;
import com.clorocheck.auth.model.Usuario;
import com.clorocheck.auth.repository.UsuarioRepository;
import com.clorocheck.auth.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthResponse registrar(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (usuarios.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo");
        }
        Usuario u = usuarios.save(new Usuario(req.nombre().trim(), email, encoder.encode(req.password())));
        return respuesta(u);
    }

    public AuthResponse login(LoginRequest req) {
        Usuario u = usuarios.findByEmail(req.email().trim().toLowerCase())
                .filter(x -> encoder.matches(req.password(), x.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos"));
        return respuesta(u);
    }

    public UsuarioResponse perfil(String email) {
        Usuario u = usuarios.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail());
    }

    private AuthResponse respuesta(Usuario u) {
        String token = jwt.generar(u.getId(), u.getEmail(), u.getNombre());
        return new AuthResponse(token, "Bearer", jwt.getExpiracionMs(),
                new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail()));
    }
}
