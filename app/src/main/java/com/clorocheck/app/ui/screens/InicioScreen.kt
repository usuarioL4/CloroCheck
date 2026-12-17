package com.clorocheck.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.clorocheck.app.data.remote.MedicionResponse
import com.clorocheck.app.model.EstadoCloro
import com.clorocheck.app.ui.viewmodel.ClimaState
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InicioScreen(
    mediciones: List<MedicionResponse>,
    totalAlertasAbiertas: Int,
    onVerMediciones: () -> Unit,
    onRegistrar: () -> Unit,
    puedeRegistrar: Boolean = true,
    onBorradores: () -> Unit = {},
    onPerfil: () -> Unit = {},
    rol: String = "",
    clima: ClimaState = ClimaState(),
    onActualizarClima: () -> Unit = {}
) {
    val normales = mediciones.count {
        it.estado == EstadoCloro.NORMAL
    }

    val advertencias = mediciones.count {
        it.estado == EstadoCloro.ADVERTENCIA
    }

    val criticas = mediciones.count {
        it.estado == EstadoCloro.CRITICO
    }

    val promedio = if (mediciones.isNotEmpty()) {
        mediciones.map { it.nivel }.average()
    } else {
        0.0
    }

    // Los contadores suben animados cuando llegan los datos.
    val totalAnim by animateIntAsState(mediciones.size, tween(700), label = "total")
    val alertasAnim by animateIntAsState(totalAlertasAbiertas, tween(700), label = "alertas")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Control de cloro") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Panel de control",
                style = MaterialTheme.typography.headlineSmall
            )

            Card(Modifier.fillMaxWidth().animateContentSize()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Total de mediciones")
                    Text(
                        "$totalAnim",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Card(Modifier.fillMaxWidth().animateContentSize()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Alertas abiertas")
                    Text(
                        "$alertasAnim",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Card(Modifier.fillMaxWidth().animateContentSize()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Promedio de cloro")
                    Text(
                        if (mediciones.isEmpty()) "Sin datos"
                        else String.format(
                            Locale.getDefault(),
                            "%.2f",
                            promedio
                        ),
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Estado de las mediciones",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text("Normales: $normales")
                    Text("Advertencias: $advertencias")
                    Text("Críticas: $criticas")
                }
            }

            Card(Modifier.fillMaxWidth().animateContentSize()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Clima en la faena (Open-Meteo)", style = MaterialTheme.typography.titleMedium)
                    when {
                        clima.cargando -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        clima.clima != null -> {
                            Text(String.format(Locale.getDefault(), "Temperatura: %.1f °C", clima.clima.temperaturaC))
                            Text("Humedad: ${clima.clima.humedadPct} %")
                            Text(String.format(Locale.getDefault(), "Viento: %.1f km/h", clima.clima.vientoKmh))
                            Text(clima.clima.recomendacion(), style = MaterialTheme.typography.bodySmall)
                        }
                        else -> Text(clima.error ?: "Sin datos de clima", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = onActualizarClima, enabled = !clima.cargando) { Text("Actualizar clima") }
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onVerMediciones,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ver historial")
            }

            if (rol.isNotBlank()) Text("Rol: $rol")
            OutlinedButton(onClick = onPerfil, modifier = Modifier.fillMaxWidth()) { Text("Mi perfil") }
            if (puedeRegistrar) OutlinedButton(onClick = onBorradores, modifier = Modifier.fillMaxWidth()) { Text("Borradores locales") }
            if (puedeRegistrar) OutlinedButton(
                onClick = onRegistrar,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Registrar medición")
            }

        }
    }
}
