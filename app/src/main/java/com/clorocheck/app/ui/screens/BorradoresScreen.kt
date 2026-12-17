package com.clorocheck.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clorocheck.app.ui.components.CampoFormulario
import com.clorocheck.app.ui.viewmodel.BorradorViewModel

@Composable
fun BorradoresScreen(vm: BorradorViewModel, volver: () -> Unit, enviado: () -> Unit) {
    val e by vm.estado.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = volver) { Text("Volver") }
        Text("Borradores locales", style = MaterialTheme.typography.headlineSmall)
        Text("Guarda datos sin conexión. Enviar crea una medición oficial en el servidor.")
        e.mensaje?.let { Text(it) }
        if (e.ocupado) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(if (e.editando == null) "Nuevo borrador" else "Editar borrador")
        CampoFormulario(e.form.granja, { vm.campo("granja", it) }, "Granja", Modifier.fillMaxWidth(), error = e.form.errorGranja, enabled = !e.ocupado)
        CampoFormulario(e.form.punto, { vm.campo("punto", it) }, "Punto", Modifier.fillMaxWidth(), error = e.form.errorPunto, enabled = !e.ocupado)
        CampoFormulario(e.form.nivel, { vm.campo("nivel", it) }, "Nivel (mg/L)", Modifier.fillMaxWidth(), error = e.form.errorNivel, keyboardType = KeyboardType.Decimal, enabled = !e.ocupado)
        Button(onClick = vm::guardar, enabled = !e.ocupado) { Text("Guardar localmente") }
        if (e.editando != null) TextButton(onClick = { vm.editar(null) }, enabled = !e.ocupado) { Text("Cancelar edición") }
        e.lista.forEach { b ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("${b.granja} — ${b.punto}: ${b.nivel} mg/L")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { vm.editar(b) }, enabled = !e.ocupado) { Text("Editar") }
                        TextButton(onClick = { vm.eliminar(b) }, enabled = !e.ocupado) { Text("Eliminar") }
                        TextButton(onClick = { vm.enviar(b, enviado) }, enabled = !e.ocupado) { Text("Enviar") }
                    }
                }
            }
        }
    }
}
