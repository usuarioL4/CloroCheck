package com.clorocheck.auth.dto;

public record AuthResponse(String token, String tipo, long expiraEn, UsuarioResponse usuario) {
}
