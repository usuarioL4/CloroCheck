package com.clorocheck.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.clorocheck.app.data.remote.MedicionResponse
import com.clorocheck.app.model.EstadoCloro

@Composable
fun MedicionCard(
    medicion: MedicionResponse,
    onVerDetalle: () -> Unit,
    modifier: Modifier = Modifier
) {
    // El estado lo calcula el backend; la tarjeta solo lo muestra (el color cambia con animación).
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

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = medicion.granja,
                style = MaterialTheme.typography.titleMedium
            )
            Text("Punto: ${medicion.punto}")
            Text("Nivel: ${medicion.nivel} mg/L")

            Text(
                text = "Estado: ${estado?.name ?: "Sin clasificar"}",
                color = colorEstado,
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedButton(onClick = onVerDetalle) {
                Text("Ver detalle")
            }
        }
    }
}
