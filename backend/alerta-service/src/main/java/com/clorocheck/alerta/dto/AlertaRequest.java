package com.clorocheck.alerta.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AlertaRequest(
        @NotNull(message = "medicionId es obligatorio") Long medicionId,
        @NotBlank(message = "Ingresa la granja") String granja,
        @NotBlank(message = "Ingresa el punto") String punto,
        @NotNull(message = "El nivel es obligatorio")
        @DecimalMin(value = "0.0", message = "El nivel no puede ser negativo") Double nivel,
        @NotBlank(message = "El estado es obligatorio")
        @Pattern(regexp = "NORMAL|ADVERTENCIA|CRITICO", message = "Estado inválido") String estado) {
}
