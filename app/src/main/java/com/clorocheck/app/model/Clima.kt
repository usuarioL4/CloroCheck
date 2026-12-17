package com.clorocheck.app.model

/** Condiciones ambientales del lugar de medición (vienen de la API externa). */
data class Clima(
    val temperaturaC: Double,
    val humedadPct: Int,
    val vientoKmh: Double,
    val hora: String
) {
    /** Regla simple de apoyo: con calor el cloro se disipa más rápido. */
    fun recomendacion(): String = when {
        temperaturaC >= UMBRAL_CALOR ->
            "Hace calor: el cloro se disipa más rápido, conviene medir con mayor frecuencia."
        temperaturaC <= UMBRAL_FRIO ->
            "Temperatura baja: el cloro se mantiene más estable, mide con la frecuencia habitual."
        else -> "Condiciones normales para realizar las mediciones."
    }

    companion object {
        const val UMBRAL_CALOR = 28.0
        const val UMBRAL_FRIO = 10.0
    }
}
