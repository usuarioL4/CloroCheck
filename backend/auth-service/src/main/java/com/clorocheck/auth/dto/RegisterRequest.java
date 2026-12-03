package com.clorocheck.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @Schema(example = "Ana Pérez")
        @NotBlank(message = "Ingresa tu nombre")
        @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres")
        String nombre,

        @Schema(example = "ana@granja.cl")
        @NotBlank(message = "Ingresa tu correo")
        @Email(message = "Correo no válido")
        @Size(max = 120, message = "Correo demasiado largo")
        String email,

        @Schema(example = "Cloro2026")
        @NotBlank(message = "Ingresa una contraseña")
        @Size(min = 8, max = 64, message = "La contraseña debe tener entre 8 y 64 caracteres")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "La contraseña debe incluir letras y números")
        String password) {
}
