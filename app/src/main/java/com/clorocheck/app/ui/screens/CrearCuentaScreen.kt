package com.clorocheck.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.clorocheck.app.ui.components.BannerError
import com.clorocheck.app.ui.components.CampoFormulario
import com.clorocheck.app.ui.viewmodel.CuentaFormState

@Composable
fun CrearCuentaScreen(
    form: CuentaFormState,
    onNombre: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onConfirmar: (String) -> Unit,
    onCrear: () -> Unit,
    onVolverALogin: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { it / 6 }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Crear cuenta", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Regístrate para guardar tus mediciones y alertas",
                    style = MaterialTheme.typography.bodyMedium
                )

                BannerError(mensaje = form.errorGeneral, modifier = Modifier.fillMaxWidth())

                CampoFormulario(
                    value = form.nombre,
                    onValueChange = onNombre,
                    label = "Nombre",
                    error = form.errorNombre,
                    icono = Icons.Default.Person,
                    enabled = !form.cargando,
                    modifier = Modifier.fillMaxWidth()
                )
                CampoFormulario(
                    value = form.email,
                    onValueChange = onEmail,
                    label = "Correo",
                    error = form.errorEmail,
                    icono = Icons.Default.Email,
                    keyboardType = KeyboardType.Email,
                    enabled = !form.cargando,
                    modifier = Modifier.fillMaxWidth()
                )
                CampoFormulario(
                    value = form.password,
                    onValueChange = onPassword,
                    label = "Contraseña (mín. 8, letras y números)",
                    error = form.errorPassword,
                    icono = Icons.Default.Lock,
                    esPassword = true,
                    enabled = !form.cargando,
                    modifier = Modifier.fillMaxWidth()
                )
                CampoFormulario(
                    value = form.confirmar,
                    onValueChange = onConfirmar,
                    label = "Repetir contraseña",
                    error = form.errorConfirmar,
                    icono = Icons.Default.Lock,
                    esPassword = true,
                    imeAction = ImeAction.Done,
                    onImeAction = onCrear,
                    enabled = !form.cargando,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = onCrear,
                    enabled = !form.cargando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (form.cargando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text("Crear cuenta")
                    }
                }

                TextButton(onClick = onVolverALogin, enabled = !form.cargando) {
                    Text("¿Ya tienes cuenta? Iniciar sesión")
                }
            }
        }
    }
}
