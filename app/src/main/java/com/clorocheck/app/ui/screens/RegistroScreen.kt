package com.clorocheck.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.clorocheck.app.ui.components.CampoFormulario
import com.clorocheck.app.ui.viewmodel.RegistroFormState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistroScreen(
    form: RegistroFormState,
    onGranja: (String) -> Unit,
    onPunto: (String) -> Unit,
    onNivel: (String) -> Unit,
    onGuardar: () -> Unit,
    onVolver: () -> Unit,
    titulo: String = "Registrar medición",
    cargando: Boolean = false
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    TextButton(onClick = onVolver) {
                        Text("Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CampoFormulario(
                value = form.granja,
                onValueChange = onGranja,
                label = "Nombre de la granja",
                error = form.errorGranja,
                icono = Icons.Default.Home,
                modifier = Modifier.fillMaxWidth()
            )

            CampoFormulario(
                value = form.punto,
                onValueChange = onPunto,
                label = "Punto de medición",
                error = form.errorPunto,
                icono = Icons.Default.Place,
                modifier = Modifier.fillMaxWidth()
            )

            CampoFormulario(
                value = form.nivel,
                onValueChange = onNivel,
                label = "Nivel de cloro (mg/L)",
                error = form.errorNivel,
                icono = Icons.Default.WaterDrop,
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done,
                onImeAction = onGuardar,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = onGuardar,
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar medición")
            }
        }
    }
}
