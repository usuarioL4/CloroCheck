package com.clorocheck.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.clorocheck.app.data.local.Sesion
import com.clorocheck.app.data.remote.errorApi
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

    fun cerrarSesion() {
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
