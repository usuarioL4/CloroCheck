package com.clorocheck.app.model

enum class Rol {
    ADMINISTRADOR, SUPERVISOR, OPERADOR, CONSULTOR;
    val puedeEscribir get() = this != CONSULTOR
    val puedeCerrar get() = this == ADMINISTRADOR || this == SUPERVISOR
    val puedeEliminar get() = this == ADMINISTRADOR
    val administraUsuarios get() = this == ADMINISTRADOR
}
