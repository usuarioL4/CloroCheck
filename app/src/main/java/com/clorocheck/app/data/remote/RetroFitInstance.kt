package com.clorocheck.app.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Un servicio por puerto (docker compose los publica en el PC):
 *  - auth-service     8081  (login / registro, entrega el JWT)
 *  - medicion-service 8082
 *  - alerta-service   8083
 * 10.0.2.2 es el PC anfitrión visto desde el emulador. Con teléfono físico usa la IP del PC.
 */
object RetroFitInstance {

    private const val HOST = "http://10.0.2.2"

    /** MainActivity lo conecta con la sesión guardada. */
    @Volatile
    var tokenProvider: () -> String? = { null }

    /** Se invoca cuando el servidor responde 401 a una petición con token (sesión vencida). */
    @Volatile
    var onSesionExpirada: () -> Unit = {}

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val ruta = chain.request().url.encodedPath
            val endpointPublico = ruta.endsWith("/auth/login") || ruta.endsWith("/auth/register") || ruta.endsWith("/auth/reset-password")
            val token = if (endpointPublico) null else tokenProvider()
            val request = if (token != null) {
                chain.request().newBuilder().header("Authorization", "Bearer $token").build()
            } else {
                chain.request()
            }
            val response = chain.proceed(request)
            if (response.code == 401 && token != null && tokenProvider() == token) onSesionExpirada()
            response
        }
        .build()

    private fun retrofit(puerto: Int) = Retrofit.Builder()
        .baseUrl("$HOST:$puerto/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    /** Cliente aparte para la API externa: NUNCA envía el JWT propio a un tercero. */
    private val clienteExterno = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val climaApi: ClimaApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(clienteExterno)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApiService::class.java)
    }

    val authApi: AuthApiService by lazy { retrofit(8081).create(AuthApiService::class.java) }
    val medicionApi: MedicionApiService by lazy { retrofit(8082).create(MedicionApiService::class.java) }
    val alertaApi: AlertaApiService by lazy { retrofit(8083).create(AlertaApiService::class.java) }
}
