package com.sleeppet.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.app.NotificationCompat
import com.sleeppet.app.MainActivity
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserPreferences
import com.sleeppet.app.watch.LumiBitmapRenderer
import com.sleeppet.app.watch.WatchNotificationHelper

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

        val mood = WatchNotificationHelper.loadCachedMood(context)
        val score = WatchNotificationHelper.loadCachedScore(context)
        val sleepLabel = WatchNotificationHelper.loadCachedSleepLabel(context)
        val streakDays = WatchNotificationHelper.loadCachedStreak(context)
        val emoji = LumiBitmapRenderer.moodEmoji(mood)

        val openApp = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val goingToSleep = PendingIntent.getBroadcast(
            context, 10,
            Intent(context, BedtimeActionReceiver::class.java).apply {
                action = BedtimeActionReceiver.ACTION_GOING_TO_SLEEP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snooze20 = PendingIntent.getBroadcast(
            context, 11,
            Intent(context, BedtimeActionReceiver::class.java).apply {
                action = BedtimeActionReceiver.ACTION_SNOOZE_20
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val compactText = if (isTest) {
            "$emoji Lumi (${mood.displayName}) · Ideal hoy: $bedtimeLabel"
        } else {
            "$emoji Dormir $bedtimeLabel (en $minutesBefore min) · ${mood.displayName}"
        }

        val banner = LumiBitmapRenderer.renderNotificationBanner(mood, score, sleepLabel, streakDays)
        val avatar = LumiBitmapRenderer.renderWatchAvatar(mood, 192)

        val notification = NotificationCompat.Builder(context, SleepAlarmScheduler.CHANNEL_BEDTIME)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setLargeIcon(avatar)
            .setContentTitle("Descanso, $name")
            .setContentText(compactText)
            .setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(banner)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(compactText)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .addAction(android.R.drawable.ic_menu_save, "Ya me voy (+5★)", goingToSleep)
            .addAction(android.R.drawable.ic_popup_reminder, "En 20 min", snooze20)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, notification)

        if (!isTest && goal.bedtimeReminderEnabled) {
            val nextBed = SleepScoreCalculator.computeRecommendedBedtime(goal, weeklyDebtMinutes = 0L)
            SleepAlarmScheduler.scheduleBedtimeReminder(context, goal, nextBed, profile.name)
        }
    }

    companion object {
        const val NOTIF_ID = 3001
    }
}
