package com.android.proyecto.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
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

        return Result.success()
    }
}
