package com.clorocheck.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.clorocheck.app.MainActivity
import com.clorocheck.app.data.remote.AlertaResponse

/** Notificación local cuando el servidor genera una alerta nueva. */
object NotificacionesAlerta {

    private const val CANAL = "alertas_cloro"

    fun crearCanal(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val canal = NotificationChannel(CANAL, "Alertas de cloro", NotificationManager.IMPORTANCE_HIGH)
            canal.description = "Avisos cuando una medición queda fuera del rango normal"
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
        }
    }

    @SuppressLint("MissingPermission")
    fun mostrar(context: Context, alerta: AlertaResponse) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val abrir = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val titulo = if (alerta.estado == "CRITICO") "Alerta crítica de cloro" else "Advertencia de cloro"
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(titulo)
            .setContentText("${alerta.granja} · ${alerta.punto}: ${alerta.nivel} mg/L")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(alerta.id.toInt(), notificacion)
    }
}
