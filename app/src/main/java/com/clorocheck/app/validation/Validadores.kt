package com.clorocheck.app.validation

data class ResultadoNivel(val valor: Double?, val error: String?)

/**
 * Validación de formularios, sin dependencias de Android (se prueba con JUnit).
 * Solo revisa lo básico para avisar rápido en pantalla (vacío, formato, largo).
 * La validación oficial y la clasificación del estado de cloro las hace el backend;
 * si el servidor rechaza algo, el ViewModel muestra su mensaje en el campo correspondiente.
 * Devuelven null cuando el valor es correcto.
 */
object Validadores {

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun nombre(v: String): String? {
        val t = v.trim()
        return when {
            t.isEmpty() -> "Ingresa tu nombre"
            t.length < 2 -> "El nombre es demasiado corto"
            t.length > 60 -> "Máximo 60 caracteres"
            else -> null
        }
    }

    fun email(v: String): String? {
        val t = v.trim()
        return when {
            t.isEmpty() -> "Ingresa tu correo"
            !EMAIL.matches(t) -> "Correo no válido (ej: nombre@granja.cl)"
            else -> null
        }
    }

    fun password(v: String): String? = when {
        v.isEmpty() -> "Ingresa una contraseña"
        v.length < 8 -> "Mínimo 8 caracteres"
        v.length > 64 -> "Máximo 64 caracteres"
        v.none { it.isLetter() } || v.none { it.isDigit() } -> "Debe incluir letras y números"
        else -> null
    }

    fun passwordLogin(v: String): String? = if (v.isEmpty()) "Ingresa tu contraseña" else null

    fun confirmacion(password: String, confirmacion: String): String? = when {
        confirmacion.isEmpty() -> "Repite la contraseña"
        confirmacion != password -> "Las contraseñas no coinciden"
        else -> null
    }

    fun granja(v: String): String? = textoObligatorio(v, "Ingresa el nombre de la granja")

    fun punto(v: String): String? = textoObligatorio(v, "Ingresa el punto de medición")

    fun nivel(texto: String): ResultadoNivel {
        val t = texto.trim().replace(',', '.')
        if (t.isEmpty()) return ResultadoNivel(null, "Ingresa el nivel de cloro")
        val n = t.toDoubleOrNull()
            ?: return ResultadoNivel(null, "Ingresa un número válido (ej: 3.5)")
        return when {
            !n.isFinite() -> ResultadoNivel(null, "Ingresa un número válido (ej: 3.5)")
            n < 0.0 -> ResultadoNivel(null, "El nivel no puede ser negativo")
            n > 100.0 -> ResultadoNivel(null, "El nivel no es realista (máximo 100 mg/L)")
            else -> ResultadoNivel(n, null)
        }
    }

    fun accion(v: String): String? {
        val t = v.trim()
        return when {
            t.isEmpty() -> "Describe la acción realizada"
            t.length < 5 -> "Escribe al menos 5 caracteres"
            t.length > 255 -> "Máximo 255 caracteres"
            else -> null
        }
    }

    private fun textoObligatorio(v: String, mensaje: String): String? {
        val t = v.trim()
        return when {
            t.isEmpty() -> mensaje
            t.length > 80 -> "Máximo 80 caracteres"
            else -> null
        }
    }
}
