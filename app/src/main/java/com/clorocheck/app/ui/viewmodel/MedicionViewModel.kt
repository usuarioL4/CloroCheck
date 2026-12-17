package com.clorocheck.app.ui.viewmodel

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clorocheck.app.data.remote.*
import com.clorocheck.app.data.repository.AlertaRepository
import com.clorocheck.app.data.repository.FuenteMediciones
import com.clorocheck.app.validation.Validadores
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

data class RegistroFormState(
    val granja: String = "",
    val punto: String = "",
    val nivel: String = "",
    val errorGranja: String? = null,
    val errorPunto: String? = null,
    val errorNivel: String? = null
)

class MedicionViewModel(
    private val repository: FuenteMediciones,
    private val alertaRepository: AlertaRepository
) : ViewModel() {

    private val _mediciones = MutableStateFlow<List<MedicionResponse>>(emptyList())
    val mediciones = _mediciones.asStateFlow()

    private val _alertasAbiertas = MutableStateFlow<List<AlertaResponse>>(emptyList())
    val alertasAbiertas = _alertasAbiertas.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    /** Formulario de registro de medición: el estado y los errores por campo viven aquí. */
    private val _registro = MutableStateFlow(RegistroFormState())
    val registro = _registro.asStateFlow()

    /** Errores de las acciones correctivas, por clave: "alerta-<id>" o "medicion-<id>". */
    private val _erroresAccion = MutableStateFlow<Map<String, String>>(emptyMap())
    val erroresAccion = _erroresAccion.asStateFlow()

    /** Alertas que el servidor creó justo después de registrar una medición (para notificar). */
    private val _nuevasAlertas = MutableSharedFlow<AlertaResponse>(extraBufferCapacity = 8)
    val nuevasAlertas = _nuevasAlertas.asSharedFlow()

    // La carga inicial la dispara la navegación cuando hay sesión iniciada (necesita el JWT).

    private suspend fun actualizarMediciones() {
        _mediciones.value = repository.listar()
    }

    private suspend fun actualizarAlertas() {
        _alertasAbiertas.value = alertaRepository.listarAbiertas()
    }

    private suspend fun refrescarSinConfundirResultado() {
        // Una escritura HTTP exitosa NO deja de ser exitosa si una recarga falla.
        try { actualizarMediciones() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { _error.value = "Guardado realizado, pero no se pudo actualizar el historial: ${mensajeError(e)}" }
        try { actualizarAlertas() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { _error.value = "Operación realizada, pero no se pudieron actualizar las alertas: ${mensajeError(e)}" }
    }

    fun cargarDatos() = ejecutarOperacion {
        actualizarMediciones()
        actualizarAlertas()
    }

    fun refrescarTrasBorrador() = ejecutarOperacion {
        val idsAntes = _alertasAbiertas.value.map { it.id }.toSet()
        refrescarSinConfundirResultado()
        _alertasAbiertas.value.filter { it.id !in idsAntes }.forEach { _nuevasAlertas.tryEmit(it) }
    }

    fun cargarMediciones() = ejecutarOperacion {
        actualizarMediciones()
    }

    /** Al cerrar sesión se borran los datos del usuario anterior. */
    private var operacionActual: kotlinx.coroutines.Job? = null
    fun limpiar() {
        operacionActual?.cancel()
        operacionActual = null
        _cargando.value = false
        _mediciones.value = emptyList()
        _alertasAbiertas.value = emptyList()
        _registro.value = RegistroFormState()
        _erroresAccion.value = emptyMap()
        _error.value = null
    }

    // ---------- Formulario de registro ----------
    fun onGranja(v: String) = _registro.update { it.copy(granja = v, errorGranja = null) }
    fun onPunto(v: String) = _registro.update { it.copy(punto = v, errorPunto = null) }
    fun onNivel(v: String) = _registro.update { it.copy(nivel = v, errorNivel = null) }

    fun prepararEdicion(m: MedicionResponse) {
        _registro.value = RegistroFormState(m.granja, m.punto, m.nivel.toString())
    }

    fun guardarRegistro(onSuccess: () -> Unit) = guardarMedicion(null, onSuccess)
    fun guardarEdicion(id: Long, onSuccess: () -> Unit) = guardarMedicion(id, onSuccess)

    private fun guardarMedicion(id: Long?, onSuccess: () -> Unit) {
        val f = _registro.value
        val eGranja = Validadores.granja(f.granja)
        val ePunto = Validadores.punto(f.punto)
        val nivel = Validadores.nivel(f.nivel)
        if (eGranja != null || ePunto != null || nivel.valor == null) {
            _registro.update { it.copy(errorGranja = eGranja, errorPunto = ePunto, errorNivel = nivel.error) }
            return
        }
        ejecutarOperacion {
            val idsAntes = _alertasAbiertas.value.map { it.id }.toSet()
            try {
                if (id == null) repository.insertar(MedicionRequest(f.granja.trim(), f.punto.trim(), nivel.valor))
                else {
                    val original = _mediciones.value.firstOrNull { it.id == id } ?: repository.buscarPorId(id)
                    repository.actualizar(id, MedicionRequest(f.granja.trim(), f.punto.trim(), nivel.valor,
                        original.accionCorrectiva ?: "Ninguna aplicada"))
                }
            } catch (e: HttpException) {
                // El servidor valida también: sus mensajes se muestran junto a cada campo.
                val detalles = if (e.code() == 400) e.errorApi()?.detalles.orEmpty() else emptyMap()
                if (detalles.isEmpty()) throw e
                _registro.update {
                    it.copy(
                        errorGranja = detalles["granja"],
                        errorPunto = detalles["punto"],
                        errorNivel = detalles["nivel"]
                    )
                }
                return@ejecutarOperacion
            }
            _registro.value = RegistroFormState()
            onSuccess()
            refrescarSinConfundirResultado()
            // El backend decide el estado y crea la alerta; aquí solo avisamos de las nuevas.
            _alertasAbiertas.value.filter { it.id !in idsAntes }.forEach { _nuevasAlertas.tryEmit(it) }
        }
    }

    fun limpiarFormularioRegistro() {
        _registro.value = RegistroFormState()
    }

    // ---------- Acciones correctivas ----------
    fun limpiarErrorAccion(clave: String) = _erroresAccion.update { it - clave }

    fun guardarAccionMedicion(id: Long, texto: String) = guardarAccion(
        clave = "medicion-$id",
        texto = texto,
        enviar = { repository.actualizarAccion(id, ActualizarAccionMedicionRequest(it)) },
        refrescar = { actualizarMediciones() }
    )

    fun guardarAccionAlerta(id: Long, texto: String) = guardarAccion(
        clave = "alerta-$id",
        texto = texto,
        enviar = { alertaRepository.actualizarAccion(id, ActualizarAccionAlertaRequest(it)) },
        refrescar = { actualizarAlertas() }
    )

    private fun guardarAccion(
        clave: String,
        texto: String,
        enviar: suspend (String) -> Unit,
        refrescar: suspend () -> Unit
    ) {
        val error = Validadores.accion(texto)
        if (error != null) {
            _erroresAccion.update { it + (clave to error) }
            return
        }
        ejecutarOperacion {
            try {
                enviar(texto.trim())
            } catch (e: HttpException) {
                val detalle = if (e.code() == 400) e.errorApi()?.detalles?.get("accionCorrectiva") else null
                if (detalle == null) throw e
                _erroresAccion.update { it + (clave to detalle) }
                return@ejecutarOperacion
            }
            _erroresAccion.update { it - clave }
            refrescar()
        }
    }

    /** Fotografía capturada por una app de cámara mediante FileProvider. */
    fun adjuntarFoto(id: Long, uri: Uri, resolver: ContentResolver) = ejecutarOperacion {
        val bytes = withContext(Dispatchers.IO) {
            resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IOException("No se pudo leer la imagen capturada")
        }
        require(bytes.size <= 5_000_000) { "La fotografía no puede superar 5 MB" }
        repository.adjuntarFoto(id, bytes)
        try { actualizarMediciones() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { _error.value = "Foto guardada, pero no se actualizó el historial" }
    }

    fun cerrarAlerta(id: Long) = ejecutarOperacion {
        alertaRepository.cerrarAlerta(id)
        actualizarAlertas()
    }

    fun eliminarMedicion(id: Long, onSuccess: () -> Unit) = ejecutarOperacion {
        // El servidor elimina/coordina las alertas asociadas.
        repository.eliminarPorId(id)
        _mediciones.value = _mediciones.value.filterNot { it.id == id }
        onSuccess()
        refrescarSinConfundirResultado()
    }

    private fun ejecutarOperacion(operacion: suspend () -> Unit) {
        if (operacionActual?.isActive == true) return
        operacionActual = viewModelScope.launch {
            _cargando.value = true
            _error.value = null
            try {
                operacion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = mensajeError(e)
            } finally {
                _cargando.value = false
            }
        }
    }

    private fun mensajeError(e: Exception): String = when (e) {
        is HttpException -> when (e.code()) {
            400 -> "Datos de la solicitud inválidos"
            401 -> "Sesión no válida. Inicia sesión nuevamente"
            403 -> "Acceso denegado"
            404 -> "Recurso no encontrado"
            409 -> "Conflicto al procesar los datos"
            in 500..599 -> "Error del servidor (${e.code()})"
            else -> "Error HTTP: ${e.code()}"
        }
        is IOException -> "No se pudo conectar con el servidor"
        else -> e.message ?: "Error inesperado"
    }
}

class MedicionViewModelFactory(
    private val repository: FuenteMediciones,
    private val alertaRepository: AlertaRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MedicionViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MedicionViewModel(repository, alertaRepository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido")
    }
}
