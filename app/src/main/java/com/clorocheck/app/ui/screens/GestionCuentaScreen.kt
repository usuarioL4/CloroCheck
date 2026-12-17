package com.clorocheck.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clorocheck.app.model.Rol
import com.clorocheck.app.ui.components.CampoFormulario
import com.clorocheck.app.ui.viewmodel.AuthViewModel

@Composable
fun GestionCuentaScreen(vm: AuthViewModel, perfil: Boolean, volver: () -> Unit, administrar: () -> Unit = {}) {
    val e by vm.gestion.collectAsStateWithLifecycle()
    val sesion by vm.sesion.collectAsStateWithLifecycle()
    LaunchedEffect(perfil) { vm.prepararGestion(perfil) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = volver) { Text("Volver") }
        Text(if (perfil) "Mi perfil" else "Recuperar contraseña", style = MaterialTheme.typography.headlineSmall)
        if (perfil) {
            Text("Rol: ${sesion?.rol?.name.orEmpty()}")
            CampoFormulario(e.nombre, { vm.campoGestion("nombre", it) }, "Nombre", Modifier.fillMaxWidth(), error = e.errores["nombre"], enabled = !e.ocupado)
        } else Text("Solicita un código temporal al administrador, quien debe verificar tu identidad.")
        CampoFormulario(e.email, { vm.campoGestion("email", it) }, "Correo", Modifier.fillMaxWidth(), error = e.errores["email"], keyboardType = KeyboardType.Email, enabled = !e.ocupado)
        if (!perfil) CampoFormulario(e.codigo, { vm.campoGestion("codigo", it) }, "Código temporal", Modifier.fillMaxWidth(), error = e.errores["codigo"], enabled = !e.ocupado)
        CampoFormulario(e.password, { vm.campoGestion("password", it) }, if (perfil) "Contraseña actual" else "Nueva contraseña", Modifier.fillMaxWidth(), error = e.errores["password"] ?: e.errores["passwordActual"], esPassword = true, enabled = !e.ocupado)
        Button(onClick = { if (perfil) vm.actualizarPerfil() else vm.recuperar() }, enabled = !e.ocupado) { Text(if (perfil) "Guardar cambios" else "Restablecer contraseña") }
        if (perfil && sesion?.rol?.administraUsuarios == true) OutlinedButton(onClick = administrar, enabled = !e.ocupado) { Text("Administrar usuarios") }
        e.mensaje?.let { Text(it) }
        if (e.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
fun UsuariosScreen(vm: AuthViewModel, volver: () -> Unit) {
    val e by vm.gestion.collectAsStateWithLifecycle()
    val sesion by vm.sesion.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.prepararGestion(); vm.listarUsuarios() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = volver) { Text("Volver") }
        Text("Administración de usuarios", style = MaterialTheme.typography.headlineSmall)
        e.mensaje?.let { Text(it) }
        e.codigoEmitido?.let { SelectionContainer { Text("Código: $it") } }
        if (e.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
        e.usuarios.forEach { u ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(u.nombre); Text(u.email); Text("Rol: ${u.rol}")
                    var abierto by remember(u.id) { mutableStateOf(false) }
                    if (u.id != sesion?.id) {
                        Box {
                            OutlinedButton(onClick = { abierto = true }, enabled = !e.ocupado) { Text("Cambiar rol") }
                            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                                Rol.entries.forEach { rol -> DropdownMenuItem(text = { Text(rol.name) }, onClick = { abierto = false; vm.cambiarRol(u.id, rol) }) }
                            }
                        }
                        if (u.rol != Rol.ADMINISTRADOR) TextButton(onClick = { vm.emitirCodigo(u.id) }, enabled = !e.ocupado) { Text("Emitir código de recuperación") }
                    }
                }
            }
        }
    }
}
