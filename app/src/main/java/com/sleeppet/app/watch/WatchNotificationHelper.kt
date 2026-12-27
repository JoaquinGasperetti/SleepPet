package com.sleeppet.app.watch

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.sleeppet.app.MainActivity
import com.sleeppet.app.data.PetMood
import com.sleeppet.app.notifications.SleepAlarmScheduler

/**
 * Envía notificaciones optimizadas para relojes y bandas cerradas:
 * - Título y texto cortos (legibles incluso en pantallas angostas).
 * - Imagen dinámica de Lumi con BigPictureStyle + largeIcon (para relojes/bandas que las muestran).
 */
object WatchNotificationHelper {

    const val PREVIEW_NOTIF_ID = 3099
    private const val CACHE_PREFS = "sleeppet_watch_cache"

    fun cacheLatestState(
        context: Context,
        mood: PetMood,
        score: Int,
        sleepLabel: String,
        streakDays: Int
    ) {
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE).edit()
            .putString("mood_name", mood.name)
            .putInt("score", score)
            .putString("sleep_label", sleepLabel)
            .putInt("streak_days", streakDays)
            .apply()
    }

    fun loadCachedMood(context: Context): PetMood {
        val raw = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .getString("mood_name", PetMood.WAITING.name)
        return PetMood.entries.firstOrNull { it.name == raw } ?: PetMood.WAITING
    }

    fun loadCachedScore(context: Context): Int =
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE).getInt("score", 0)

    fun loadCachedSleepLabel(context: Context): String =
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE)
            .getString("sleep_label", "—") ?: "—"

    fun loadCachedStreak(context: Context): Int =
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE).getInt("streak_days", 0)

    fun compactSummary(mood: PetMood, score: Int, sleepLabel: String, streakDays: Int): String {
        val emoji = LumiBitmapRenderer.moodEmoji(mood)
        val scorePart = if (score > 0) "$score pts" else "sin puntaje"
        return "$emoji $scorePart · $sleepLabel · Racha ${streakDays}d"
    }

    fun sendWatchPreview(
        context: Context,
        mood: PetMood,
        score: Int,
        sleepLabel: String,
        streakDays: Int
    ) {
        SleepAlarmScheduler.ensureChannels(context)
        val openApp = PendingIntent.getActivity(
            context, 200,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val banner = LumiBitmapRenderer.renderNotificationBanner(mood, score, sleepLabel, streakDays)
        val avatar = LumiBitmapRenderer.renderWatchAvatar(mood, 192)
        val summary = compactSummary(mood, score, sleepLabel, streakDays)

        val notification = NotificationCompat.Builder(context, SleepAlarmScheduler.CHANNEL_BEDTIME)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setLargeIcon(avatar)
            .setContentTitle("Lumi: ${mood.displayName}")
            .setContentText(summary)
            .setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(banner)
                    .bigLargeIcon(null as android.graphics.Bitmap?)
                    .setSummaryText(summary)
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(PREVIEW_NOTIF_ID, notification)
    }
}
