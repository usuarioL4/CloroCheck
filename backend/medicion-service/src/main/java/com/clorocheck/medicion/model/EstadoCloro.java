package com.clorocheck.medicion.model;

/** Clasificación oficial del nivel de cloro (mg/L). La decide el servidor, no la app. */
public enum EstadoCloro {
    NORMAL, ADVERTENCIA, CRITICO;

    public static EstadoCloro desdeNivel(double nivel) {
        if (nivel < 2.0) return CRITICO;
        if (nivel < 3.0) return ADVERTENCIA;
        if (nivel <= 5.0) return NORMAL;
        if (nivel <= 6.0) return ADVERTENCIA;
        return CRITICO;
    }
}
