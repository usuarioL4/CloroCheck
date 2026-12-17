package com.clorocheck.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import com.clorocheck.app.ui.components.CampoFormulario
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.clorocheck.app.data.remote.AlertaResponse
import com.clorocheck.app.model.EstadoCloro
import com.clorocheck.app.ui.viewmodel.MedicionViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlertasScreen(viewModel: MedicionViewModel, puedeEscribir: Boolean = true, puedeCerrar: Boolean = true) {

    val alertas by viewModel.alertasAbiertas.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Alertas abiertas",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (alertas.isEmpty()) {
            Text("No hay alertas abiertas.")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(alertas, key = { it.id }) { alerta ->
                    AlertaCard(
                        alerta = alerta,
                        viewModel = viewModel,
                        puedeEscribir = puedeEscribir, puedeCerrar = puedeCerrar,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertaCard(
    alerta: AlertaResponse,
    viewModel: MedicionViewModel,
    modifier: Modifier = Modifier,
    puedeEscribir: Boolean,
    puedeCerrar: Boolean
) {
    val clave = "alerta-${alerta.id}"
    val errores by viewModel.erroresAccion.collectAsStateWithLifecycle()

    val fecha = SimpleDateFormat(
        "dd/MM/yyyy HH:mm",
        Locale.getDefault()
    ).format(Date(alerta.fechaCreacion))

    var accion by remember(alerta.id) {
        mutableStateOf(alerta.accionCorrectiva.orEmpty())
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = EstadoCloro.mensajeDesdeNivel(alerta.nivel),
                style = MaterialTheme.typography.titleMedium
            )

            Text("Granja: ${alerta.granja}")
            Text("Punto: ${alerta.punto}")
            Text("Nivel de cloro: ${alerta.nivel}")
            Text("Fecha: $fecha")

            CampoFormulario(
                value = accion,
                enabled = puedeEscribir,
                onValueChange = {
                    accion = it
                    viewModel.limpiarErrorAccion(clave)
                },
                label = "Acción correctiva",
                placeholder = "Describe qué se hizo",
                error = errores[clave],
                icono = Icons.Default.Edit,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { viewModel.guardarAccionAlerta(alerta.id, accion) },
                enabled = puedeEscribir,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar acción")
            }
            if (puedeCerrar) OutlinedButton(
                onClick = {
                    viewModel.cerrarAlerta(alerta.id)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cerrar alerta")
            }

            if (!alerta.accionCorrectiva.isNullOrBlank()) {
                Text("Acción guardada: ${alerta.accionCorrectiva}")
            }
        }
    }
}
