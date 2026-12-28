package com.sleeppet.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

enum class PetAccessory(
    val id: String,
    val label: String,
    val costStars: Int
) {
    NONE("none", "Sin accesorio", 0),
    HEART_PIN("heart", "Corazón brillante", 20),
    GOLDEN_CAP("gold_cap", "Gorro dorado", 50),
    SKY_SCARF("sky_scarf", "Bufanda celeste", 80),
    STAR_CROWN("crown", "Corona estelar", 130),
    CHILL_SHADES("shades", "Lentes relax", 180)
}

enum class LumiScene(
    val id: String,
    val label: String,
    val requiredLevel: Int,
    val topHex: Long,
    val bottomHex: Long
) {
    NIGHT_SKY("night", "Cielo nocturno", 1, 0xFF141B40, 0xFF0A0E1F),
    CALM_FOREST("forest", "Bosque calmo", 2, 0xFF0F2922, 0xFF081412),
    AURORA("aurora", "Aurora boreal", 3, 0xFF102A43, 0xFF1A103D),
    ZEN_CLOUD("cloud", "Nube zen", 4, 0xFF281B4A, 0xFF0E1328)
}

enum class MorningFeeling(val label: String) {
    FRESH("Fresco"),
    NORMAL("Normal"),
    TIRED("Cansado")
}

data class MorningCheckIn(
    val date: String,
    val feeling: MorningFeeling,
    val tags: Set<String>
)

data class DailyMission(
    val id: String,
    val title: String,
    val rewardStars: Int,
    val completed: Boolean
)

data class GamificationState(
    val stars: Int = 25,
    val streakDays: Int = 0,
    val unlockedAccessories: Set<String> = setOf(PetAccessory.NONE.id),
    val equippedAccessory: PetAccessory = PetAccessory.NONE,
    val equippedScene: LumiScene = LumiScene.NIGHT_SKY,
    val breathingDoneToday: Boolean = false,
    val tuckedInToday: Boolean = false,
    val bedtimeConfirmedToday: Boolean = false,
    val todayCheckIn: MorningCheckIn? = null,
    val checkInHistory: List<MorningCheckIn> = emptyList(),
    val isTuckedInVisual: Boolean = false
) {
    val level: Int get() = (stars / 50) + 1
}

class GamificationPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("sleeppet_gamification", Context.MODE_PRIVATE)
    private fun todayStr(): String = LocalDate.now().toString()

    fun load(): GamificationState {
        val today = todayStr()
        val lastActionDate = prefs.getString("last_action_date", "")
        val isSameDay = lastActionDate == today

        val unlocked = prefs.getStringSet("unlocked_accessories", setOf(PetAccessory.NONE.id))
            ?.toMutableSet() ?: mutableSetOf(PetAccessory.NONE.id)
        unlocked.add(PetAccessory.NONE.id)

        val equippedId = prefs.getString("equipped_accessory", PetAccessory.NONE.id)
        val equipped = PetAccessory.entries.firstOrNull { it.id == equippedId } ?: PetAccessory.NONE

        val sceneId = prefs.getString("equipped_scene", LumiScene.NIGHT_SKY.id)
        val scene = LumiScene.entries.firstOrNull { it.id == sceneId } ?: LumiScene.NIGHT_SKY

        val history = loadCheckInHistory()
        val checkIn = history.firstOrNull { it.date == today } ?: run {
            val checkInDate = prefs.getString("checkin_date", "")
            if (checkInDate == today) {
                val feelingName = prefs.getString("checkin_feeling", MorningFeeling.NORMAL.name)
                val feeling = runCatching { MorningFeeling.valueOf(feelingName ?: "") }
                    .getOrDefault(MorningFeeling.NORMAL)
                val tags = prefs.getStringSet("checkin_tags", emptySet()) ?: emptySet()
                MorningCheckIn(today, feeling, tags)
            } else null
        }

        return GamificationState(
            stars = prefs.getInt("stars", 25),
            streakDays = prefs.getInt("streak_days", 0),
            unlockedAccessories = unlocked,
            equippedAccessory = equipped,
            equippedScene = scene,
            breathingDoneToday = isSameDay && prefs.getBoolean("breathing_done", false),
            tuckedInToday = isSameDay && prefs.getBoolean("tucked_done", false),
            bedtimeConfirmedToday = isSameDay && prefs.getBoolean("bedtime_confirmed", false),
            todayCheckIn = checkIn,
            checkInHistory = history,
            isTuckedInVisual = isSameDay && prefs.getBoolean("tucked_visual", false)
        )
    }

    private fun loadCheckInHistory(): List<MorningCheckIn> {
        val raw = prefs.getString("checkin_history_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val date = obj.optString("date", "")
                    if (date.isBlank()) continue
                    val feeling = runCatching {
                        MorningFeeling.valueOf(obj.optString("feeling", MorningFeeling.NORMAL.name))
                    }.getOrDefault(MorningFeeling.NORMAL)
                    val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
                    val tags = mutableSetOf<String>()
                    for (j in 0 until tagsArr.length()) {
                        tags.add(tagsArr.getString(j))
                    }
                    add(MorningCheckIn(date, feeling, tags))
                }
            }.sortedByDescending { it.date }
        }.getOrDefault(emptyList())
    }

    private fun saveCheckInHistory(list: List<MorningCheckIn>) {
        val arr = JSONArray()
        list.take(90).forEach { entry ->
            val obj = JSONObject().apply {
                put("date", entry.date)
                put("feeling", entry.feeling.name)
                put("tags", JSONArray(entry.tags.toList()))
            }
            arr.put(obj)
        }
        prefs.edit().putString("checkin_history_json", arr.toString()).apply()
    }

    fun selectScene(scene: LumiScene): Pair<GamificationState, String> {
        val cur = load()
        if (cur.level < scene.requiredLevel) {
            return cur to "Se desbloquea en Nivel ${scene.requiredLevel} (${scene.requiredLevel * 50 - 50}★)."
        }
        prefs.edit().putString("equipped_scene", scene.id).apply()
        return load() to "Escenario activo: ${scene.label}"
    }

    fun addStars(amount: Int): GamificationState {
        val cur = load()
        val next = (cur.stars + amount).coerceAtLeast(0)
        prefs.edit().putInt("stars", next).apply()
        return cur.copy(stars = next)
    }

    fun markBreathingDone(): GamificationState {
        val cur = load()
        val today = todayStr()
        val bonus = if (!cur.breathingDoneToday) 15 else 3
        prefs.edit()
            .putString("last_action_date", today)
            .putBoolean("breathing_done", true)
            .putInt("stars", cur.stars + bonus)
            .apply()
        return load()
    }

    fun toggleTuckedIn(): GamificationState {
        val cur = load()
        val today = todayStr()
        val nextVisual = !cur.isTuckedInVisual
        val bonus = if (nextVisual && !cur.tuckedInToday) 10 else 0
        prefs.edit()
            .putString("last_action_date", today)
            .putBoolean("tucked_visual", nextVisual)
            .putBoolean("tucked_done", cur.tuckedInToday || nextVisual)
            .putInt("stars", cur.stars + bonus)
            .apply()
        return load()
    }

    fun markBedtimeConfirmed(): GamificationState {
        val cur = load()
        val today = todayStr()
        val bonus = if (!cur.bedtimeConfirmedToday) 5 else 0
        prefs.edit()
            .putString("last_action_date", today)
            .putBoolean("bedtime_confirmed", true)
            .putInt("stars", cur.stars + bonus)
            .apply()
        return load()
    }

    fun saveCheckIn(feeling: MorningFeeling, tags: Set<String>): GamificationState {
        val cur = load()
        val today = todayStr()
        val bonus = if (cur.todayCheckIn == null) 10 else 0
        val updatedHistory = (listOf(MorningCheckIn(today, feeling, tags)) + cur.checkInHistory.filterNot { it.date == today })
            .sortedByDescending { it.date }
        saveCheckInHistory(updatedHistory)
        prefs.edit()
            .putString("checkin_date", today)
            .putString("checkin_feeling", feeling.name)
            .putStringSet("checkin_tags", tags)
            .putInt("stars", cur.stars + bonus)
            .apply()
        return load()
    }

    fun unlockOrEquip(accessory: PetAccessory): Pair<GamificationState, String> {
        val cur = load()
        if (cur.unlockedAccessories.contains(accessory.id)) {
            prefs.edit().putString("equipped_accessory", accessory.id).apply()
            return load() to "Accesorio equipado: ${accessory.label}"
        }
        if (cur.stars < accessory.costStars) {
            return cur to "Te faltan ${accessory.costStars - cur.stars} estrellas para ${accessory.label}."
        }
        val nextUnlocked = cur.unlockedAccessories.toMutableSet().apply { add(accessory.id) }
        prefs.edit()
            .putInt("stars", cur.stars - accessory.costStars)
            .putStringSet("unlocked_accessories", nextUnlocked)
            .putString("equipped_accessory", accessory.id)
            .apply()
        return load() to "¡Desbloqueaste ${accessory.label}!"
    }

    fun updateStreak(streakDays: Int) {
        prefs.edit().putInt("streak_days", streakDays).apply()
    }

    fun restoreFromBackup(
        stars: Int,
        streakDays: Int,
        unlockedIds: Set<String>,
        equippedAccessoryId: String,
        equippedSceneId: String,
        history: List<MorningCheckIn>
    ) {
        val cleanUnlocked = unlockedIds.toMutableSet().apply { add(PetAccessory.NONE.id) }
        prefs.edit()
            .putInt("stars", stars.coerceAtLeast(0))
            .putInt("streak_days", streakDays.coerceAtLeast(0))
            .putStringSet("unlocked_accessories", cleanUnlocked)
            .putString("equipped_accessory", equippedAccessoryId)
            .putString("equipped_scene", equippedSceneId)
            .apply()
        saveCheckInHistory(history)
    }
}
