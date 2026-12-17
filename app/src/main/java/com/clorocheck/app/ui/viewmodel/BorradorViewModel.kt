package com.clorocheck.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clorocheck.app.data.local.Borrador
import com.clorocheck.app.data.repository.FuenteBorradores
import com.clorocheck.app.data.repository.FuenteMediciones
import com.clorocheck.app.data.remote.MedicionRequest
import com.clorocheck.app.validation.Validadores
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BorradorState(val lista: List<Borrador> = emptyList(), val form: RegistroFormState = RegistroFormState(),
    val editando: Long? = null, val ocupado: Boolean = false, val mensaje: String? = null)

class BorradorViewModel(private val local: FuenteBorradores, private val remoto: FuenteMediciones) : ViewModel() {
    private val _estado = MutableStateFlow(BorradorState())
    val estado = _estado.asStateFlow()
    private var usuario: Long? = null
    private var job: Job? = null
    fun abrir(id: Long?) {
        if (usuario != id) { job?.cancel(); job = null; usuario = id; _estado.value = BorradorState() }
        if (id != null && id > 0) ejecutar { _estado.value = _estado.value.copy(lista = local.listar(id)) }
    }
    fun editar(b: Borrador?) { if (!_estado.value.ocupado) _estado.value = _estado.value.copy(editando = b?.id,
        form = if (b == null) RegistroFormState() else RegistroFormState(b.granja, b.punto, b.nivel.toString()), mensaje = null) }
    fun campo(nombre: String, valor: String) {
        val f = _estado.value.form
        _estado.value = _estado.value.copy(form = when (nombre) {
            "granja" -> f.copy(granja = valor, errorGranja = null)
            "punto" -> f.copy(punto = valor, errorPunto = null)
            else -> f.copy(nivel = valor, errorNivel = null)
        })
    }
    fun guardar() {
        val e = _estado.value; val f = e.form
        val g = Validadores.granja(f.granja); val p = Validadores.punto(f.punto); val n = Validadores.nivel(f.nivel)
        if (g != null || p != null || n.valor == null) {
            _estado.value = e.copy(form = f.copy(errorGranja = g, errorPunto = p, errorNivel = n.error)); return
        }
        ejecutar { id ->
            local.guardar(id, e.editando, MedicionRequest(f.granja.trim(), f.punto.trim(), n.valor))
            _estado.value = BorradorState(lista = local.listar(id), ocupado = true, mensaje = "Borrador guardado en el dispositivo")
        }
    }
    fun eliminar(b: Borrador) = ejecutar { id ->
        local.eliminar(id, b.id)
        _estado.value = BorradorState(lista = local.listar(id), ocupado = true, mensaje = "Borrador eliminado")
    }
    fun enviar(b: Borrador, onSuccess: () -> Unit) = ejecutar { id ->
        remoto.insertar(MedicionRequest(b.granja, b.punto, b.nivel))
        // Si falla el POST no se borra el borrador. Si el POST funciona, no reenviar por un fallo local.
        try { local.eliminar(id, b.id); _estado.value = BorradorState(lista = local.listar(id), ocupado = true, mensaje = "Medición enviada") }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { _estado.value = _estado.value.copy(mensaje = "El servidor recibió la medición, pero falló la limpieza local. No reenviar; elimina el borrador manualmente.") }
        onSuccess()
    }
    private fun ejecutar(accion: suspend (Long) -> Unit) {
        val id = usuario?.takeIf { it > 0 } ?: return
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            _estado.value = _estado.value.copy(ocupado = true, mensaje = null)
            try { accion(id) } catch (e: CancellationException) { throw e }
            catch (e: Exception) { _estado.value = _estado.value.copy(mensaje = e.message ?: "No se pudo completar la operación") }
            finally { if (usuario == id) _estado.value = _estado.value.copy(ocupado = false) }
        }
    }
}
