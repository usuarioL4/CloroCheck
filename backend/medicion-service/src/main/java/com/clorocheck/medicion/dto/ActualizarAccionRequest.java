package com.clorocheck.medicion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActualizarAccionRequest(
        @NotBlank(message = "Describe la acción correctiva")
        @Size(min = 5, max = 255, message = "La acción debe tener entre 5 y 255 caracteres")
        String accionCorrectiva) {
}
