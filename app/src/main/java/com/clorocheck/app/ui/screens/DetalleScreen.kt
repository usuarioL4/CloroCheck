package com.clorocheck.app.ui.screens

import android.net.Uri
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.clorocheck.app.data.remote.MedicionResponse
import com.clorocheck.app.model.EstadoCloro
import com.clorocheck.app.ui.components.CampoFormulario
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(
    medicion: MedicionResponse,
    errorAccion: String?,
    onAccionChange: () -> Unit,
    onGuardarAccion: (String) -> Unit,
    onAdjuntarFoto: (Uri) -> Unit,
    onVolver: () -> Unit,
    onEliminar: () -> Unit,
    puedeEscribir: Boolean = true,
    puedeEliminar: Boolean = true,
    onEditar: () -> Unit = {}
) {
    val context = LocalContext.current
    var fotoPendiente by rememberSaveable { mutableStateOf<Uri?>(null) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) fotoPendiente?.let(onAdjuntarFoto)
        fotoPendiente = null
    }
    fun abrirCamara() {
        val directorio = File(context.cacheDir, "capturas").apply { mkdirs() }
        val archivo = File.createTempFile("clorocheck_", ".jpg", directorio)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        fotoPendiente = uri
        camara.launch(uri)
    }

    var accion by remember(medicion.id) {
        mutableStateOf(medicion.accionCorrectiva.orEmpty())
    }

    val fecha = remember(medicion.fechaRegistro) {
        SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale.getDefault()
        ).format(Date(medicion.fechaRegistro))
    }

    val estado = medicion.estado
    val colorEstado by animateColorAsState(
        targetValue = when (estado) {
            EstadoCloro.NORMAL -> MaterialTheme.colorScheme.primary
            EstadoCloro.ADVERTENCIA -> MaterialTheme.colorScheme.tertiary
            EstadoCloro.CRITICO -> MaterialTheme.colorScheme.error
            null -> MaterialTheme.colorScheme.secondary
        },
        animationSpec = tween(500),
        label = "colorEstado"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de medición") },
                navigationIcon = {
                    TextButton(onClick = onVolver) {
                        Text("Volver")
                    }
                },
                actions = {
                    if (puedeEliminar) IconButton(onClick = onEliminar) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar medición",
                            tint = MaterialTheme.colorScheme.error
                        )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Granja: ${medicion.granja}")
            Text("Punto: ${medicion.punto}")
            Text("Nivel: ${medicion.nivel} mg/L")
            Text("Fecha: $fecha")

            Text(
                text = "Estado: ${estado?.name ?: "Sin clasificar"}",
                color = colorEstado,
                style = MaterialTheme.typography.titleMedium
            )
            if (!medicion.accionCorrectiva.isNullOrBlank()) {
                Text("Acción guardada: ${medicion.accionCorrectiva}")
            }

            CampoFormulario(
                value = accion,
                enabled = puedeEscribir,
                onValueChange = {
                    accion = it
                    onAccionChange()
                },
                label = "Acción correctiva / observaciones",
                error = errorAccion,
                icono = Icons.Default.Edit,
                singleLine = false,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = { abrirCamara() },
                enabled = puedeEscribir,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (medicion.fotoDisponible) "Cambiar fotografía" else "Tomar fotografía de la acción")
            }
            if (medicion.fotoDisponible) {
                Text("Fotografía adjuntada al servidor", color = MaterialTheme.colorScheme.primary)
            }

            if (puedeEscribir) OutlinedButton(onClick = onEditar, modifier = Modifier.fillMaxWidth()) { Text("Editar medición") }
            Button(
                onClick = { onGuardarAccion(accion) },
                enabled = puedeEscribir,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar observación")
            }
        }
    }
}
