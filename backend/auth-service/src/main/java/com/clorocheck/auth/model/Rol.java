package com.clorocheck.auth.model;

/** Roles persisted by auth-service and propagated in signed JWTs. */
public enum Rol {
    ADMINISTRADOR,
    SUPERVISOR,
    OPERADOR,
    CONSULTOR
}
