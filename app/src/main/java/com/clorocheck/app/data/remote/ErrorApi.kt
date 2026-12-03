package com.clorocheck.app.data.remote

import com.google.gson.Gson
import retrofit2.HttpException

/**
 * Error que devuelve el backend: { status, mensaje, detalles }.
 * En un 400 de validación, "detalles" trae un mensaje por campo (granja, punto, nivel, email...).
 */
data class ErrorApi(
    val status: Int = 0,
    val mensaje: String? = null,
    val detalles: Map<String, String>? = null
)

fun HttpException.errorApi(): ErrorApi? = try {
    response()?.errorBody()?.string()
        ?.takeIf { it.isNotBlank() }
        ?.let { Gson().fromJson(it, ErrorApi::class.java) }
} catch (e: Exception) {
    null
}
