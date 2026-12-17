package com.clorocheck.auth.controller;

import com.clorocheck.auth.dto.*;
import com.clorocheck.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Registro, inicio de sesión, perfiles y recuperación de contraseña.")
public class AuthController {

    private final AuthService service;

    public AuthController(AuthService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(summary = "Crear cuenta", description = "Registra un usuario con rol OPERADOR y devuelve su JWT.")
    @ApiResponse(responseCode = "201", description = "Cuenta creada")
    @ApiResponse(responseCode = "409", description = "El correo ya está registrado")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.registrar(request);
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Iniciar sesión", description = "Valida credenciales y devuelve un JWT con el rol del usuario.")
    @ApiResponse(responseCode = "200", description = "Sesión iniciada")
    @ApiResponse(responseCode = "401", description = "Credenciales incorrectas")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return service.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Perfil del usuario autenticado")
    public UsuarioResponse me(Authentication authentication) {
        return service.perfil(authentication.getName());
    }

    @PutMapping("/perfil")
    @Operation(summary = "Actualizar perfil", description = "Exige la contraseña actual y devuelve un JWT actualizado.")
    public AuthResponse actualizarPerfil(Authentication authentication,
                                         @Valid @RequestBody PerfilRequest request) {
        return service.actualizarPerfil(authentication.getName(), request);
    }

    @GetMapping("/usuarios")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Listar usuarios (solo administrador)")
    public List<UsuarioResponse> usuarios() {
        return service.listarUsuarios();
    }

    @PatchMapping("/usuarios/{id}/rol")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Cambiar rol de usuario (solo administrador)")
    public UsuarioResponse cambiarRol(@PathVariable Long id,
                                      @Valid @RequestBody RolRequest request,
                                      Authentication authentication) {
        return service.cambiarRol(id, request.rol(), authentication.getName());
    }

    @PostMapping("/usuarios/{id}/codigo")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Emitir código de recuperación de un solo uso (solo administrador)")
    public CodigoResponse emitirCodigo(@PathVariable Long id) {
        return service.emitirCodigo(id);
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirements
    @Operation(summary = "Restablecer contraseña", description = "Requiere código vigente emitido por un administrador.")
    @ApiResponse(responseCode = "204", description = "Contraseña actualizada")
    @ApiResponse(responseCode = "400", description = "Código inválido o expirado")
    public void recuperar(@Valid @RequestBody ResetRequest request) {
        service.recuperar(request);
    }
}
