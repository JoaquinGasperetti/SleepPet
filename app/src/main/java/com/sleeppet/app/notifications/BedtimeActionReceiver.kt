package com.sleeppet.app.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sleeppet.app.data.GamificationPreferences

class BedtimeActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(BedtimeNotificationReceiver.NOTIF_ID)

        when (intent.action) {
            ACTION_GOING_TO_SLEEP -> {
                GamificationPreferences(context).markBedtimeConfirmed()
            }
            ACTION_SNOOZE_20 -> {
                val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                val retryIntent = Intent(context, BedtimeNotificationReceiver::class.java).apply {
                    action = SleepAlarmScheduler.ACTION_BEDTIME_REMINDER
                    putExtra("is_test", false)
                }
                val pi = PendingIntent.getBroadcast(
                    context, 2055, retryIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val trigger = System.currentTimeMillis() + 20L * 60L * 1000L
                if (SleepAlarmScheduler.canScheduleExactAlarms(context)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
                }
            }
        }
    }

    companion object {
        const val ACTION_GOING_TO_SLEEP = "com.sleeppet.app.ACTION_GOING_TO_SLEEP"
        const val ACTION_SNOOZE_20 = "com.sleeppet.app.ACTION_SNOOZE_20"
    }
}
