package com.clorocheck.medicion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MedicionRequest(
        @Schema(example = "Granja Los Aromos")
        @NotBlank(message = "Ingresa el nombre de la granja")
        @Size(max = 80, message = "Máximo 80 caracteres")
        String granja,

        @Schema(example = "Bebedero galpón 3")
        @NotBlank(message = "Ingresa el punto de medición")
        @Size(max = 80, message = "Máximo 80 caracteres")
        String punto,

        @Schema(example = "3.5", description = "Cloro libre en mg/L")
        @NotNull(message = "Ingresa el nivel de cloro")
        @DecimalMin(value = "0.0", message = "El nivel no puede ser negativo")
        @DecimalMax(value = "100.0", message = "El nivel no es realista (máximo 100 mg/L)")
        Double nivel,

        @Schema(example = "Ninguna aplicada")
        @Size(max = 255, message = "Máximo 255 caracteres")
        String accionCorrectiva) {
}
