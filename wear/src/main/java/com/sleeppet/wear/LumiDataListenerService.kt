package com.sleeppet.wear

import android.content.ComponentName
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class LumiDataListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == "/sleeppet/lumi_state"
            ) {
                val map = DataMapItem.fromDataItem(event.dataItem).dataMap
                WearLumiStore.save(
                    this,
                    WearLumiState(
                        moodDisplay = map.getString("mood_display", "Esperando"),
                        moodEmoji = map.getString("mood_emoji", "🌙"),
                        moodBadge = map.getString("mood_badge", ""),
                        score = map.getInt("score", 0),
                        sleepLabel = map.getString("sleep_label", "—"),
                        streakDays = map.getInt("streak_days", 0)
                    )
                )

                // Refrescar Tile y Complication automáticamente
                TileService.getUpdater(this).requestUpdate(LumiTileService::class.java)
                ComplicationDataSourceUpdateRequester.create(
                    this,
                    ComponentName(this, LumiComplicationService::class.java)
                ).requestUpdateAll()
            }
        }
    }
}
