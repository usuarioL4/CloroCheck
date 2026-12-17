package com.clorocheck.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PerfilRequest(
        @NotBlank(message = "Ingresa tu nombre")
        @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres")
        String nombre,

        @NotBlank(message = "Ingresa tu correo")
        @Email(message = "Correo no válido")
        @Size(max = 120, message = "Correo demasiado largo")
        String email,

        @NotBlank(message = "Ingresa tu contraseña actual")
        String passwordActual) {
}
