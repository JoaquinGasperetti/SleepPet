package com.sleeppet.app.watch

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.sleeppet.app.data.PetMood
import kotlinx.coroutines.tasks.await

/**
 * Envía el estado actual de Lumi a cualquier smartwatch Wear OS emparejado
 * (Galaxy Watch 4/5/6/7, Pixel Watch, TicWatch, OnePlus Watch, etc.)
 * usando Wearable Data Layer API.
 *
 * Si el teléfono no tiene reloj Wear OS vinculado, falla silenciosamente.
 */
object WearDataSyncManager {

    const val PATH_LUMI_STATE = "/sleeppet/lumi_state"

    suspend fun pushLumiState(
        context: Context,
        mood: PetMood,
        score: Int,
        sleepLabel: String,
        streakDays: Int
    ): Boolean = runCatching {
        val request = PutDataMapRequest.create(PATH_LUMI_STATE).apply {
            dataMap.putString("mood_name", mood.name)
            dataMap.putString("mood_display", mood.displayName)
            dataMap.putString("mood_emoji", LumiBitmapRenderer.moodEmoji(mood))
            dataMap.putString("mood_badge", mood.badgeText)
            dataMap.putInt("score", score)
            dataMap.putString("sleep_label", sleepLabel)
            dataMap.putInt("streak_days", streakDays)
            dataMap.putLong("updated_at", System.currentTimeMillis())
        }.asPutDataRequest().setUrgent()

        Wearable.getDataClient(context).putDataItem(request).await()
        true
    }.getOrDefault(false)
}
