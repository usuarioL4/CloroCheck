package com.clorocheck.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(example = "ana@granja.cl")
        @NotBlank(message = "Ingresa tu correo")
        @Email(message = "Correo no válido")
        String email,

        @Schema(example = "Cloro2026")
        @NotBlank(message = "Ingresa tu contraseña")
        String password) {
}
