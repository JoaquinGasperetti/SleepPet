package com.sleeppet.wear

import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService

class LumiComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        val sample = WearLumiState("Radiante", "✨", "Descanso ideal", 88, "7h 50m", 5)
        return buildData(type, sample)
    }

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val state = WearLumiStore.load(this)
        return buildData(request.complicationType, state)
    }

    private fun buildData(type: ComplicationType, s: WearLumiState): ComplicationData? = when (type) {
        ComplicationType.SHORT_TEXT -> {
            val value = if (s.score > 0) "${s.moodEmoji}${s.score}" else s.moodEmoji
            ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(value).build(),
                contentDescription = PlainComplicationText.Builder("Lumi: ${s.moodDisplay}").build()
            )
                .setTitle(PlainComplicationText.Builder("${s.streakDays}d").build())
                .build()
        }
        ComplicationType.LONG_TEXT -> {
            LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder("${s.moodEmoji} Lumi: ${s.moodDisplay}").build(),
                contentDescription = PlainComplicationText.Builder("Estado de Lumi").build()
            )
                .setTitle(PlainComplicationText.Builder("${s.sleepLabel} · ${s.score} pts").build())
                .build()
        }
        else -> null
    }
}
