package com.clorocheck.auth.dto;

import com.clorocheck.auth.model.Rol;
import jakarta.validation.constraints.NotNull;

public record RolRequest(@NotNull(message = "Selecciona un rol") Rol rol) {
}
