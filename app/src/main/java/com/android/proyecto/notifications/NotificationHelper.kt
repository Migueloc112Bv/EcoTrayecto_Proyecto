package com.android.proyecto.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.android.proyecto.R
import java.util.Calendar
import java.util.concurrent.TimeUnit

object NotificationHelper {

    const val CHANNEL_ID = "ecotrayecto_channel"
    const val CHANNEL_NAME = "EcoTrayecto Notificaciones"
    const val NOTIF_RECORDATORIO_ID = 2001
    const val NOTIF_ALERTA_META_ID = 2002
    const val WORK_RECORDATORIO_TAG = "work_recordatorio_diario"

    /**
     * Crea el canal de notificaciones requerido para Android 8.0+ (API 26)
     */
    fun crearCanalNotificaciones(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones de recordatorios de registro y alertas de meta CO2"
                enableVibration(true)
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Verifica si se cuenta con el permiso POST_NOTIFICATIONS en Android 13+ (API 33)
     */
    fun tienePermisoNotificaciones(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Muestra una notificación local inmediata
     */
    fun mostrarNotificacion(
        context: Context,
        titulo: String,
        mensaje: String,
        notifId: Int = NOTIF_RECORDATORIO_ID
    ) {
        crearCanalNotificaciones(context)

        if (!tienePermisoNotificaciones(context)) return

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(notifId, builder.build())
    }

    /**
     * Programación diaria mediante WorkManager para avisar al usuario de forma respetuosa con Doze Mode
     */
    fun programarRecordatorioDiario(context: Context) {
        crearCanalNotificaciones(context)

        val workRequest = PeriodicWorkRequestBuilder<NotificationWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(calcularRetrasoInicial(), TimeUnit.MILLISECONDS)
            .addTag(WORK_RECORDATORIO_TAG)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_RECORDATORIO_TAG,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )
    }

    /**
     * Cancela la tarea periódica del recordatorio diario en WorkManager
     */
    fun cancelarRecordatorioDiario(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_RECORDATORIO_TAG)
    }

    private fun calcularRetrasoInicial(): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, 20) // 8 PM
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)

            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return calendar.timeInMillis - System.currentTimeMillis()
    }
}
