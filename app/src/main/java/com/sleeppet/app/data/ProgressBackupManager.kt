package com.sleeppet.app.data

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject

/**
 * Exporta e importa el progreso de SleepPet (perfil, metas, estrellas, racha,
 * accesorios, escenario y check-ins) en formato JSON legible.
 */
object ProgressBackupManager {

    fun exportJson(context: Context): String {
        val prefs = UserPreferences(context)
        val gPrefs = GamificationPreferences(context)
        val profile = prefs.loadProfile()
        val goal = prefs.loadGoal()
        val g = gPrefs.load()

        val root = JSONObject().apply {
            put("app", "SleepPet")
            put("version", 8)
            put("profile", JSONObject().apply {
                put("name", profile.name)
                put("age", profile.age)
            })
            put("goal", JSONObject().apply {
                put("targetHours", goal.targetHours.toDouble())
                put("targetWakeHour", goal.targetWakeHour)
                put("targetWakeMinute", goal.targetWakeMinute)
                put("bedtimeReminderEnabled", goal.bedtimeReminderEnabled)
                put("wakeAlarmEnabled", goal.wakeAlarmEnabled)
                put("reminderMinutesBefore", goal.reminderMinutesBefore)
            })
            put("gamification", JSONObject().apply {
                put("stars", g.stars)
                put("streakDays", g.streakDays)
                put("equippedAccessory", g.equippedAccessory.id)
                put("equippedScene", g.equippedScene.id)
                put("unlockedAccessories", JSONArray(g.unlockedAccessories.toList()))
                val historyArr = JSONArray()
                g.checkInHistory.forEach { c ->
                    historyArr.put(JSONObject().apply {
                        put("date", c.date)
                        put("feeling", c.feeling.name)
                        put("tags", JSONArray(c.tags.toList()))
                    })
                }
                put("checkInHistory", historyArr)
            })
        }
        return root.toString(2)
    }

    fun shareBackup(context: Context) {
        val json = exportJson(context)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Respaldo de progreso SleepPet")
            putExtra(Intent.EXTRA_TEXT, json)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Guardar o compartir respaldo SleepPet").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun importJson(context: Context, rawJson: String): Result<String> = runCatching {
        val root = JSONObject(rawJson.trim())
        require(root.optString("app") == "SleepPet") { "El JSON no corresponde a un respaldo de SleepPet." }

        val prefs = UserPreferences(context)
        val gPrefs = GamificationPreferences(context)

        root.optJSONObject("profile")?.let { p ->
            val current = prefs.loadProfile()
            prefs.saveProfile(
                current.copy(
                    name = p.optString("name", current.name),
                    age = p.optInt("age", current.age).coerceIn(5, 110)
                )
            )
        }
        root.optJSONObject("goal")?.let { goalObj ->
            val current = prefs.loadGoal()
            prefs.saveGoal(
                current.copy(
                    targetHours = goalObj.optDouble("targetHours", current.targetHours.toDouble()).toFloat().coerceIn(5f, 11f),
                    targetWakeHour = goalObj.optInt("targetWakeHour", current.targetWakeHour).coerceIn(0, 23),
                    targetWakeMinute = goalObj.optInt("targetWakeMinute", current.targetWakeMinute).coerceIn(0, 59),
                    bedtimeReminderEnabled = goalObj.optBoolean("bedtimeReminderEnabled", current.bedtimeReminderEnabled),
                    wakeAlarmEnabled = goalObj.optBoolean("wakeAlarmEnabled", current.wakeAlarmEnabled),
                    reminderMinutesBefore = goalObj.optInt("reminderMinutesBefore", current.reminderMinutesBefore).coerceIn(10, 120)
                )
            )
        }
        root.optJSONObject("gamification")?.let { gObj ->
            val unlockedSet = mutableSetOf<String>()
            val arr = gObj.optJSONArray("unlockedAccessories") ?: JSONArray()
            for (i in 0 until arr.length()) unlockedSet.add(arr.getString(i))

            val hist = mutableListOf<MorningCheckIn>()
            val hArr = gObj.optJSONArray("checkInHistory") ?: JSONArray()
            for (i in 0 until hArr.length()) {
                val item = hArr.getJSONObject(i)
                val date = item.optString("date", "")
                if (date.isBlank()) continue
                val feeling = runCatching { MorningFeeling.valueOf(item.optString("feeling", "NORMAL")) }
                    .getOrDefault(MorningFeeling.NORMAL)
                val tags = mutableSetOf<String>()
                val tArr = item.optJSONArray("tags") ?: JSONArray()
                for (j in 0 until tArr.length()) tags.add(tArr.getString(j))
                hist.add(MorningCheckIn(date, feeling, tags))
            }

            gPrefs.restoreFromBackup(
                stars = gObj.optInt("stars", 25),
                streakDays = gObj.optInt("streakDays", 0),
                unlockedIds = unlockedSet,
                equippedAccessoryId = gObj.optString("equippedAccessory", PetAccessory.NONE.id),
                equippedSceneId = gObj.optString("equippedScene", LumiScene.NIGHT_SKY.id),
                history = hist
            )
        }
        "Progreso restaurado correctamente."
    }
}
