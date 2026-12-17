package com.clorocheck.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clorocheck.app.data.local.Sesion
import com.clorocheck.app.data.remote.*
import com.clorocheck.app.model.Rol
import com.clorocheck.app.data.repository.AuthRepository
import com.clorocheck.app.validation.Validadores
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class LoginFormState(
    val email: String = "",
    val password: String = "",
    val errorEmail: String? = null,
    val errorPassword: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false
)

data class CuentaFormState(
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val confirmar: String = "",
    val errorNombre: String? = null,
    val errorEmail: String? = null,
    val errorPassword: String? = null,
    val errorConfirmar: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false
)

data class GestionState(val nombre: String = "", val email: String = "", val password: String = "", val codigo: String = "",
    val errores: Map<String, String> = emptyMap(), val mensaje: String? = null, val ocupado: Boolean = false,
    val usuarios: List<UsuarioResponse> = emptyList(), val codigoEmitido: String? = null)

/** Sesión + formularios de login y registro. Las reglas viven en [Validadores], no en la pantalla. */
class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _sesion = MutableStateFlow(repository.sesionGuardada())
    val sesion = _sesion.asStateFlow()

    private val _login = MutableStateFlow(LoginFormState())
    val login = _login.asStateFlow()

    private val _cuenta = MutableStateFlow(CuentaFormState())
    val cuenta = _cuenta.asStateFlow()

    // ---------- Login ----------
    fun onLoginEmail(v: String) = _login.update { it.copy(email = v, errorEmail = null, errorGeneral = null) }
    fun onLoginPassword(v: String) = _login.update { it.copy(password = v, errorPassword = null, errorGeneral = null) }

    fun iniciarSesion() {
        val f = _login.value
        if (f.cargando) return
        val eEmail = Validadores.email(f.email)
        val ePass = Validadores.passwordLogin(f.password)
        if (eEmail != null || ePass != null) {
            _login.update { it.copy(errorEmail = eEmail, errorPassword = ePass) }
            return
        }
        viewModelScope.launch {
            _login.update { it.copy(cargando = true, errorGeneral = null) }
            try {
                val s: Sesion = repository.login(f.email.trim(), f.password)
                _login.value = LoginFormState()
                _sesion.value = s
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _login.update { errorLogin(it, e) }
            }
        }
    }

    private fun errorLogin(f: LoginFormState, e: Exception): LoginFormState {
        val api = (e as? HttpException)?.errorApi()
        val detalles = api?.detalles.orEmpty()
        return when {
            e is HttpException && e.code() == 400 && detalles.isNotEmpty() ->
                f.copy(cargando = false, errorEmail = detalles["email"], errorPassword = detalles["password"])
            e is HttpException && e.code() == 401 ->
                f.copy(cargando = false, errorGeneral = api?.mensaje ?: "Correo o contraseña incorrectos")
            e is HttpException ->
                f.copy(cargando = false, errorGeneral = api?.mensaje ?: "Error del servidor (${e.code()})")
            e is IOException ->
                f.copy(cargando = false, errorGeneral = "No se pudo conectar con el servidor")
            else -> f.copy(cargando = false, errorGeneral = e.message ?: "Error inesperado")
        }
    }

    // ---------- Crear cuenta ----------
    fun onCuentaNombre(v: String) = _cuenta.update { it.copy(nombre = v, errorNombre = null, errorGeneral = null) }
    fun onCuentaEmail(v: String) = _cuenta.update { it.copy(email = v, errorEmail = null, errorGeneral = null) }
    fun onCuentaPassword(v: String) = _cuenta.update { it.copy(password = v, errorPassword = null, errorGeneral = null) }
    fun onCuentaConfirmar(v: String) = _cuenta.update { it.copy(confirmar = v, errorConfirmar = null, errorGeneral = null) }

    fun crearCuenta() {
        val f = _cuenta.value
        if (f.cargando) return
        val eNombre = Validadores.nombre(f.nombre)
        val eEmail = Validadores.email(f.email)
        val ePass = Validadores.password(f.password)
        val eConf = Validadores.confirmacion(f.password, f.confirmar)
        if (eNombre != null || eEmail != null || ePass != null || eConf != null) {
            _cuenta.update {
                it.copy(errorNombre = eNombre, errorEmail = eEmail, errorPassword = ePass, errorConfirmar = eConf)
            }
            return
        }
        viewModelScope.launch {
            _cuenta.update { it.copy(cargando = true, errorGeneral = null) }
            try {
                val s = repository.registrar(f.nombre.trim(), f.email.trim(), f.password)
                _cuenta.value = CuentaFormState()
                _sesion.value = s
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _cuenta.update { errorCuenta(it, e) }
            }
        }
    }

    private fun errorCuenta(f: CuentaFormState, e: Exception): CuentaFormState {
        val api = (e as? HttpException)?.errorApi()
        val detalles = api?.detalles.orEmpty()
        return when {
            e is HttpException && e.code() == 400 && detalles.isNotEmpty() -> f.copy(
                cargando = false,
                errorNombre = detalles["nombre"],
                errorEmail = detalles["email"],
                errorPassword = detalles["password"]
            )
            e is HttpException && e.code() == 409 ->
                f.copy(cargando = false, errorEmail = api?.mensaje ?: "Ya existe una cuenta con ese correo")
            e is HttpException ->
                f.copy(cargando = false, errorGeneral = api?.mensaje ?: "Error del servidor (${e.code()})")
            e is IOException ->
                f.copy(cargando = false, errorGeneral = "No se pudo conectar con el servidor")
            else -> f.copy(cargando = false, errorGeneral = e.message ?: "Error inesperado")
        }
    }

    private val _gestion = MutableStateFlow(GestionState())
    val gestion = _gestion.asStateFlow()
    private var gestionJob: kotlinx.coroutines.Job? = null
    fun prepararGestion(perfil: Boolean = false) {
        gestionJob?.cancel(); gestionJob = null
        val s = _sesion.value
        _gestion.value = if (perfil && s != null) GestionState(nombre = s.nombre, email = s.email) else GestionState()
    }
    fun campoGestion(campo: String, valor: String) = _gestion.update { e ->
        val actual = when (campo) {
            "nombre" -> e.copy(nombre = valor)
            "email" -> e.copy(email = valor)
            "password" -> e.copy(password = valor)
            else -> e.copy(codigo = valor)
        }
        actual.copy(errores = actual.errores - campo, mensaje = null)
    }
    fun actualizarPerfil() {
        val f = _gestion.value
        val errores = listOf("nombre" to Validadores.nombre(f.nombre), "email" to Validadores.email(f.email),
            "password" to Validadores.passwordLogin(f.password)).mapNotNull { (k,v) -> v?.let { k to it } }.toMap()
        if (errores.isNotEmpty()) { _gestion.update { it.copy(errores = errores) }; return }
        gestionar {
            _sesion.value = repository.actualizarPerfil(f.nombre.trim(), f.email.trim(), f.password)
            _gestion.update { it.copy(password = "", mensaje = "Perfil actualizado") }
        }
    }
    fun recuperar() {
        val f = _gestion.value
        val errores = listOf("email" to Validadores.email(f.email), "password" to Validadores.password(f.password),
            "codigo" to (if (f.codigo.isBlank()) "Ingresa el código" else null)).mapNotNull { (k,v) -> v?.let { k to it } }.toMap()
        if (errores.isNotEmpty()) { _gestion.update { it.copy(errores = errores) }; return }
        gestionar {
            repository.recuperar(f.email.trim(), f.codigo.trim(), f.password)
            _gestion.value = GestionState(mensaje = "Contraseña actualizada. Vuelve al inicio de sesión.", ocupado = true)
        }
    }
    fun listarUsuarios() = gestionar { val lista = repository.usuarios(); _gestion.update { it.copy(usuarios = lista) } }
    fun cambiarRol(id: Long, rol: Rol) = gestionar {
        val actualizado = repository.cambiarRol(id, rol)
        _gestion.update { e -> e.copy(usuarios = e.usuarios.map { if (it.id == id) actualizado else it }, mensaje = "Rol actualizado; el usuario debe volver a iniciar sesión") }
    }
    fun emitirCodigo(id: Long) = gestionar {
        val codigo = repository.emitirCodigo(id)
        _gestion.update { it.copy(codigoEmitido = codigo.codigo, mensaje = "Código válido durante 15 minutos. Entrega solo tras verificar identidad.") }
    }
    private fun gestionar(operacion: suspend () -> Unit) {
        if (gestionJob?.isActive == true) return
        gestionJob = viewModelScope.launch {
            _gestion.update { it.copy(ocupado = true, mensaje = null, codigoEmitido = null) }
            try { operacion() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val api = (e as? HttpException)?.errorApi()
                _gestion.update { it.copy(mensaje = api?.mensaje ?: if (e is IOException) "No se pudo conectar" else e.message ?: "Error", errores = api?.detalles.orEmpty()) }
            } finally { _gestion.update { it.copy(ocupado = false) } }
        }
    }
    fun cerrarSesion() {
        prepararGestion()
        repository.cerrarSesion()
        _sesion.value = null
    }
}

class AuthViewModelFactory(private val repository: AuthRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AuthViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido")
    }
}
