package com.clorocheck.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clorocheck.app.data.repository.FuenteClima
import com.clorocheck.app.model.Clima
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

data class ClimaState(
    val cargando: Boolean = false,
    val clima: Clima? = null,
    val error: String? = null
)

/** Consume la API externa de clima. No toca los datos locales ni los de los microservicios. */
class ClimaViewModel(private val repository: FuenteClima) : ViewModel() {

    private val _estado = MutableStateFlow(ClimaState())
    val estado: StateFlow<ClimaState> = _estado.asStateFlow()

    fun cargar(latitud: Double = LATITUD_PREDETERMINADA, longitud: Double = LONGITUD_PREDETERMINADA) {
        if (_estado.value.cargando) return
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                val clima = repository.obtener(latitud, longitud)
                _estado.update { ClimaState(clima = clima) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _estado.update { it.copy(cargando = false, error = "Sin conexión con el servicio de clima") }
            } catch (e: Exception) {
                _estado.update { it.copy(cargando = false, error = "No se pudo obtener el clima") }
            }
        }
    }

    companion object {
        // Ubicación de referencia de la faena (Región Metropolitana). Cambiar según el caso.
        const val LATITUD_PREDETERMINADA = -33.45
        const val LONGITUD_PREDETERMINADA = -70.66
    }
}

class ClimaViewModelFactory(private val repository: FuenteClima) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ClimaViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ClimaViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido")
    }
}
