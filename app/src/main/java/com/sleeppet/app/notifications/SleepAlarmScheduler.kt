package com.sleeppet.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import android.net.Uri
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserSleepGoal
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object SleepAlarmScheduler {

    const val CHANNEL_BEDTIME = "sleeppet_bedtime_channel"
    const val CHANNEL_ALARM = "sleeppet_alarm_channel"

    const val ACTION_BEDTIME_REMINDER = "com.sleeppet.app.ACTION_BEDTIME_REMINDER"
    const val ACTION_WAKE_ALARM = "com.sleeppet.app.ACTION_WAKE_ALARM"
    const val ACTION_STOP_ALARM = "com.sleeppet.app.ACTION_STOP_ALARM"

    private const val REQ_BEDTIME = 2001
    private const val REQ_ALARM = 2002

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val bedtimeChannel = NotificationChannel(
            CHANNEL_BEDTIME,
            "Recordatorios para dormir",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos de Lumi sobre cuándo conviene ir a descansar."
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            "Alarma de despertar",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alarma sonora diaria configurada en SleepPet."
            enableVibration(true)
            setSound(alarmSound, audioAttrs)
        }

        nm.createNotificationChannel(bedtimeChannel)
        nm.createNotificationChannel(alarmChannel)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun scheduleBedtimeReminder(
        context: Context,
        goal: UserSleepGoal,
        recommendedBedtime: LocalTime,
        userName: String
    ) {
        ensureChannels(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!goal.bedtimeReminderEnabled) {
            cancelBedtimeReminder(context)
            return
        }

        val notifyTime = recommendedBedtime.minusMinutes(goal.reminderMinutesBefore.toLong())
        val triggerMillis = nextTriggerMillis(notifyTime)

        val intent = Intent(context, BedtimeNotificationReceiver::class.java).apply {
            action = ACTION_BEDTIME_REMINDER
            putExtra("user_name", userName)
            putExtra("bedtime_label", SleepScoreCalculator.formatTime(recommendedBedtime.hour, recommendedBedtime.minute))
            putExtra("minutes_before", goal.reminderMinutesBefore)
        }
        val pi = PendingIntent.getBroadcast(
            context, REQ_BEDTIME, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        scheduleExactOrFallback(am, triggerMillis, pi, context)
    }

    fun cancelBedtimeReminder(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BedtimeNotificationReceiver::class.java).apply {
            action = ACTION_BEDTIME_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context, REQ_BEDTIME, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    fun scheduleWakeAlarm(context: Context, goal: UserSleepGoal, userName: String) {
        ensureChannels(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!goal.wakeAlarmEnabled) {
            cancelWakeAlarm(context)
            return
        }

        val triggerMillis = nextTriggerMillis(goal.wakeTime())
        val intent = Intent(context, WakeAlarmReceiver::class.java).apply {
            action = ACTION_WAKE_ALARM
            putExtra("user_name", userName)
            putExtra("wake_label", SleepScoreCalculator.formatTime(goal.targetWakeHour, goal.targetWakeMinute))
        }
        val pi = PendingIntent.getBroadcast(
            context, REQ_ALARM, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExactAlarms(context)) {
            val showIntent = PendingIntent.getActivity(
                context, 0,
                context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent(),
                PendingIntent.FLAG_IMMUTABLE
            )
            val info = AlarmManager.AlarmClockInfo(triggerMillis, showIntent)
            am.setAlarmClock(info, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        }
    }

    fun scheduleTestAlarmInSeconds(context: Context, seconds: Int, userName: String) {
        ensureChannels(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerMillis = System.currentTimeMillis() + seconds * 1000L
        val intent = Intent(context, WakeAlarmReceiver::class.java).apply {
            action = ACTION_WAKE_ALARM
            putExtra("user_name", userName)
            putExtra("wake_label", "Prueba")
            putExtra("is_test", true)
        }
        val pi = PendingIntent.getBroadcast(
            context, 2099, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactOrFallback(am, triggerMillis, pi, context)
    }

    fun cancelWakeAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WakeAlarmReceiver::class.java).apply {
            action = ACTION_WAKE_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context, REQ_ALARM, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }

    private fun scheduleExactOrFallback(
        am: AlarmManager,
        triggerMillis: Long,
        pi: PendingIntent,
        context: Context
    ) {
        if (canScheduleExactAlarms(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
        }
    }

    private fun nextTriggerMillis(time: LocalTime): Long {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        var target = now.toLocalDate().atTime(time)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return target.atZone(zone).toInstant().toEpochMilli()
    }
}
