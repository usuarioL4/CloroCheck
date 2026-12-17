package com.clorocheck.medicion.security;

import java.util.Set;

/** Validates the role claim from a JWT signed by auth-service. */
public final class RolToken {
    private static final Set<String> ROLES = Set.of("ADMINISTRADOR", "SUPERVISOR", "OPERADOR", "CONSULTOR");
    private RolToken() {}
    public static String validar(String rol) {
        if (!ROLES.contains(rol)) throw new IllegalArgumentException("Rol JWT desconocido");
        return rol;
    }
}
