package com.clorocheck.auth.dto;

import com.clorocheck.auth.model.Rol;

public record UsuarioResponse(Long id, String nombre, String email, Rol rol) {
}
