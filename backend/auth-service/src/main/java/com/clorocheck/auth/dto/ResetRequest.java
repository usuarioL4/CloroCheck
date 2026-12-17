package com.clorocheck.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetRequest(
        @NotBlank(message = "Ingresa tu correo")
        @Email(message = "Correo no válido")
        @Size(max = 120, message = "Correo demasiado largo")
        String email,

        @NotBlank(message = "Ingresa el código")
        @Size(max = 64, message = "Código no válido")
        String codigo,

        @NotBlank(message = "Ingresa una contraseña")
        @Size(min = 8, max = 64, message = "La contraseña debe tener entre 8 y 64 caracteres")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "La contraseña debe incluir letras y números")
        String password) {
}
