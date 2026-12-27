package com.sleeppet.wear

import android.content.Context

data class WearLumiState(
    val moodDisplay: String = "Esperando",
    val moodEmoji: String = "🌙",
    val moodBadge: String = "Abrí SleepPet en el teléfono",
    val score: Int = 0,
    val sleepLabel: String = "—",
    val streakDays: Int = 0
)

object WearLumiStore {
    private const val PREFS = "sleeppet_wear_lumi"

    fun save(context: Context, state: WearLumiState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("mood_display", state.moodDisplay)
            .putString("mood_emoji", state.moodEmoji)
            .putString("mood_badge", state.moodBadge)
            .putInt("score", state.score)
            .putString("sleep_label", state.sleepLabel)
            .putInt("streak_days", state.streakDays)
            .apply()
    }

    fun load(context: Context): WearLumiState {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return WearLumiState(
            moodDisplay = sp.getString("mood_display", "Esperando") ?: "Esperando",
            moodEmoji = sp.getString("mood_emoji", "🌙") ?: "🌙",
            moodBadge = sp.getString("mood_badge", "Abrí SleepPet en el teléfono") ?: "",
            score = sp.getInt("score", 0),
            sleepLabel = sp.getString("sleep_label", "—") ?: "—",
            streakDays = sp.getInt("streak_days", 0)
        )
    }
}
