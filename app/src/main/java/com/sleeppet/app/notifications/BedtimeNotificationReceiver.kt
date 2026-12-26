package com.sleeppet.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.sleeppet.app.MainActivity
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserPreferences

class BedtimeNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        SleepAlarmScheduler.ensureChannels(context)

        val prefs = UserPreferences(context)
        val profile = prefs.loadProfile()
        val goal = prefs.loadGoal()

        val name = intent.getStringExtra("user_name")?.ifBlank { null }
            ?: profile.name.ifBlank { "amigo" }
        val bedtimeLabel = intent.getStringExtra("bedtime_label")
            ?: SleepScoreCalculator.formatTime(goal.targetBedtimeHour, goal.targetBedtimeMinute)
        val minutesBefore = intent.getIntExtra("minutes_before", goal.reminderMinutesBefore)
        val isTest = intent.getBooleanExtra("is_test", false)

        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val text = if (isTest) {
            "¡Hola $name! Así se ve tu aviso para ir a dormir cerca de las $bedtimeLabel."
        } else {
            "Lumi te sugiere desconectar pantallas. Tu hora ideal para dormir hoy es a las $bedtimeLabel (en $minutesBefore min)."
        }

        val notification = NotificationCompat.Builder(context, SleepAlarmScheduler.CHANNEL_BEDTIME)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Hora de preparar el descanso, $name")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, notification)

        // Reprogramar para el día siguiente si no es prueba
        if (!isTest && goal.bedtimeReminderEnabled) {
            val nextBed = SleepScoreCalculator.computeRecommendedBedtime(goal, weeklyDebtMinutes = 0L)
            SleepAlarmScheduler.scheduleBedtimeReminder(context, goal, nextBed, profile.name)
        }
    }

    companion object {
        const val NOTIF_ID = 3001
    }
}
