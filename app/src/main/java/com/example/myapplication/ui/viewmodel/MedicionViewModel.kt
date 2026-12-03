package com.example.myapplication.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.remote.*
import com.example.myapplication.data.repository.AlertaRepository
import com.example.myapplication.data.repository.MedicionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

class MedicionViewModel(
    private val repository: MedicionRepository,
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

    init { cargarDatos() }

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

    fun cargarMediciones() = ejecutarOperacion {
        actualizarMediciones()
    }

    fun agregarMedicion(
        granja: String,
        punto: String,
        nivel: Double,
        onSuccess: () -> Unit
    ) = ejecutarOperacion {
        repository.insertar(MedicionRequest(granja.trim(), punto.trim(), nivel))
        onSuccess()
        refrescarSinConfundirResultado()
    }

    fun guardarAccion(id: Long, accion: ActualizarAccionMedicionRequest) = ejecutarOperacion {
        repository.actualizarAccion(id, accion)
        actualizarMediciones()
    }

    fun guardarAccionAlerta(id: Long, accion: ActualizarAccionAlertaRequest) = ejecutarOperacion {
        alertaRepository.actualizarAccion(id, accion)
        actualizarAlertas()
    }

    fun cerrarAlerta(id: Long) = ejecutarOperacion {
        alertaRepository.cerrarAlerta(id)
        actualizarAlertas()
    }

    fun eliminarMedicion(id: Long, onSuccess: () -> Unit) = ejecutarOperacion {
        // El servidor debe eliminar/coordinar las alertas asociadas.
        repository.eliminarPorId(id)
        _mediciones.value = _mediciones.value.filterNot { it.id == id }
        onSuccess()
        refrescarSinConfundirResultado()
    }

    private fun ejecutarOperacion(operacion: suspend () -> Unit) {
        viewModelScope.launch {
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
            401 -> "No autorizado"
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
    private val repository: MedicionRepository,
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
