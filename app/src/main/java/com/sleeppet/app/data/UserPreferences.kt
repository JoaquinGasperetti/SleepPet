package com.sleeppet.app.data

import android.content.Context

class UserPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("sleeppet_prefs", Context.MODE_PRIVATE)

    fun loadProfile(): UserProfile = UserProfile(
        name = prefs.getString(KEY_NAME, "") ?: "",
        age = prefs.getInt(KEY_AGE, 25),
        onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
    )

    fun saveProfile(profile: UserProfile) {
        prefs.edit()
            .putString(KEY_NAME, profile.name.trim())
            .putInt(KEY_AGE, profile.age.coerceIn(5, 110))
            .putBoolean(KEY_ONBOARDING_DONE, profile.onboardingCompleted)
            .apply()
    }

    fun loadGoal(): UserSleepGoal = UserSleepGoal(
        targetHours = prefs.getFloat(KEY_TARGET_HOURS, 8.0f),
        targetBedtimeHour = prefs.getInt(KEY_BEDTIME_HOUR, 23),
        targetBedtimeMinute = prefs.getInt(KEY_BEDTIME_MIN, 0),
        targetWakeHour = prefs.getInt(KEY_WAKE_HOUR, 7),
        targetWakeMinute = prefs.getInt(KEY_WAKE_MIN, 0),
        bedtimeReminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false),
        reminderMinutesBefore = prefs.getInt(KEY_REMINDER_BEFORE, 45),
        wakeAlarmEnabled = prefs.getBoolean(KEY_ALARM_ENABLED, false)
    )

    fun saveGoal(goal: UserSleepGoal) {
        prefs.edit()
            .putFloat(KEY_TARGET_HOURS, goal.targetHours)
            .putInt(KEY_BEDTIME_HOUR, goal.targetBedtimeHour)
            .putInt(KEY_BEDTIME_MIN, goal.targetBedtimeMinute)
            .putInt(KEY_WAKE_HOUR, goal.targetWakeHour)
            .putInt(KEY_WAKE_MIN, goal.targetWakeMinute)
            .putBoolean(KEY_REMINDER_ENABLED, goal.bedtimeReminderEnabled)
            .putInt(KEY_REMINDER_BEFORE, goal.reminderMinutesBefore)
            .putBoolean(KEY_ALARM_ENABLED, goal.wakeAlarmEnabled)
            .apply()
    }

    companion object {
        private const val KEY_NAME = "user_name"
        private const val KEY_AGE = "user_age"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_TARGET_HOURS = "target_hours"
        private const val KEY_BEDTIME_HOUR = "bedtime_hour"
        private const val KEY_BEDTIME_MIN = "bedtime_min"
        private const val KEY_WAKE_HOUR = "wake_hour"
        private const val KEY_WAKE_MIN = "wake_min"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_BEFORE = "reminder_before_min"
        private const val KEY_ALARM_ENABLED = "alarm_enabled"
    }
}
