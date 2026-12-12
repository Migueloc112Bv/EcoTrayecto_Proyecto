package com.android.proyecto.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class NotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("ecotrayecto_perfil_prefs", Context.MODE_PRIVATE)
        val recordatorioActivo = prefs.getBoolean("recordatorio_diario", true)

        if (recordatorioActivo) {
            NotificationHelper.mostrarNotificacion(
                context = context,
                titulo = "🌱 Recordatorio EcoTrayecto",
                mensaje = "¡No olvides registrar tus trayectos de hoy para cuidar tu huella de CO2 y hacer crecer a Planty!",
                notifId = NotificationHelper.NOTIF_RECORDATORIO_ID
            )
        }
    }
}
