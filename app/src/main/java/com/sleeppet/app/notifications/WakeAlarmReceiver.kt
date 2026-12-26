package com.sleeppet.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.sleeppet.app.MainActivity
import com.sleeppet.app.data.UserPreferences

class WakeAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (intent.action == SleepAlarmScheduler.ACTION_STOP_ALARM) {
            activeRingtone?.stop()
            activeRingtone = null
            nm.cancel(ALARM_NOTIF_ID)
            return
        }

        SleepAlarmScheduler.ensureChannels(context)
        val prefs = UserPreferences(context)
        val profile = prefs.loadProfile()
        val goal = prefs.loadGoal()

        val name = intent.getStringExtra("user_name")?.ifBlank { null }
            ?: profile.name.ifBlank { "amigo" }
        val wakeLabel = intent.getStringExtra("wake_label") ?: "ahora"
        val isTest = intent.getBooleanExtra("is_test", false)

        // Intentar reproducir tono de alarma
        runCatching {
            activeRingtone?.stop()
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            ringtone.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ringtone.play()
            activeRingtone = ringtone
        }

        val openApp = PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, WakeAlarmReceiver::class.java).apply {
            action = SleepAlarmScheduler.ACTION_STOP_ALARM
        }
        val stopPending = PendingIntent.getBroadcast(
            context, 2, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (isTest) {
            "Prueba de alarma exitosa. Tocá Apagar para silenciarla."
        } else {
            "¡Buen día, $name! Abrí SleepPet para ver cómo amaneció Lumi con tus datos de sueño."
        }

        val notification = NotificationCompat.Builder(context, SleepAlarmScheduler.CHANNEL_ALARM)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("¡Hora de despertar! ($wakeLabel)")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(openApp)
            .addAction(android.R.drawable.ic_media_pause, "Apagar alarma", stopPending)
            .setDeleteIntent(stopPending)
            .build()

        nm.notify(ALARM_NOTIF_ID, notification)

        // Reprogramar alarma para el día siguiente si no es prueba
        if (!isTest && goal.wakeAlarmEnabled) {
            SleepAlarmScheduler.scheduleWakeAlarm(context, goal, profile.name)
        }
    }

    companion object {
        const val ALARM_NOTIF_ID = 3002
        @Volatile
        private var activeRingtone: Ringtone? = null
    }
}
