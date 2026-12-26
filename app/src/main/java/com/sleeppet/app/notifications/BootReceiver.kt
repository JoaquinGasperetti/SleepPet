package com.sleeppet.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sleeppet.app.data.SleepScoreCalculator
import com.sleeppet.app.data.UserPreferences

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = UserPreferences(context)
        val profile = prefs.loadProfile()
        val goal = prefs.loadGoal()
        if (goal.bedtimeReminderEnabled) {
            val recBed = SleepScoreCalculator.computeRecommendedBedtime(goal, 0L)
            SleepAlarmScheduler.scheduleBedtimeReminder(context, goal, recBed, profile.name)
        }
        if (goal.wakeAlarmEnabled) {
            SleepAlarmScheduler.scheduleWakeAlarm(context, goal, profile.name)
        }
    }
}
