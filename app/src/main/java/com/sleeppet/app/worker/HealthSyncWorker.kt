package com.sleeppet.app.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sleeppet.app.data.GamificationPreferences
import com.sleeppet.app.data.HealthConnectManager
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserPreferences
import com.sleeppet.app.watch.WatchNotificationHelper
import com.sleeppet.app.watch.WearDataSyncManager
import com.sleeppet.app.widget.SleepPetWidgetProvider
import java.util.concurrent.TimeUnit

/**
 * Sincroniza sueño y métricas en segundo plano cada 6 horas para mantener
 * actualizados el widget, el caché de notificaciones y el módulo Wear OS.
 */
class HealthSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val manager = HealthConnectManager(applicationContext)
        if (!manager.hasReadPermission()) {
            return Result.success()
        }

        val prefs = UserPreferences(applicationContext)
        val gPrefs = GamificationPreferences(applicationContext)
        val profile = prefs.loadProfile()
        val goal = prefs.loadGoal()
        val gState = gPrefs.load()

        return runCatching {
            val (sessions, wellness, _) = manager.readAllWithDiagnostics(daysBack = 30)
            val latest = sessions.firstOrNull()
            val eval = SleepScoreCalculator.evaluate(latest, sessions, goal, profile.name, wellness)

            val sleepStr = latest?.formattedDuration() ?: "—"
            val stepsStr = wellness.stepsToday?.let {
                if (it >= 1000L) "${"%.1f".format(it / 1000f)}k" else "$it"
            } ?: "—"

            SleepPetWidgetProvider.saveAndRefresh(
                applicationContext, eval.mood.displayName, sleepStr, stepsStr, wellness.stressLevel.label
            )
            WatchNotificationHelper.cacheLatestState(
                applicationContext, eval.mood, eval.score, sleepStr, gState.streakDays
            )
            WearDataSyncManager.pushLumiState(
                applicationContext, eval.mood, eval.score, sleepStr, gState.streakDays
            )
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "sleeppet_periodic_health_sync"
        private const val PREFS = "sleeppet_bg_sync"

        fun isEnabled(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", true)

        fun setEnabled(context: Context, enabled: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean("enabled", enabled)
                .apply()
            if (enabled) schedulePeriodicSync(context) else cancelPeriodicSync(context)
        }

        fun schedulePeriodicSync(context: Context) {
            val req = PeriodicWorkRequestBuilder<HealthSyncWorker>(6, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }

        fun cancelPeriodicSync(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
