package com.sleeppet.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.sleeppet.app.MainActivity
import com.sleeppet.app.R

class SleepPetWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    companion object {
        private const val PREFS = "sleeppet_widget_cache"

        fun saveAndRefresh(
            context: Context,
            moodLabel: String,
            sleepLabel: String,
            stepsLabel: String,
            stressLabel: String
        ) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("mood", moodLabel)
                .putString("metrics", "Sueño: $sleepLabel  •  Pasos: $stepsLabel  •  Estrés: $stressLabel")
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SleepPetWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val mood = prefs.getString("mood", "Esperando datos") ?: "Esperando datos"
            val metrics = prefs.getString("metrics", "Abrí SleepPet para sincronizar") ?: ""

            val views = RemoteViews(context.packageName, R.layout.widget_sleeppet)
            views.setTextViewText(R.id.widget_mood, "Lumi: $mood")
            views.setTextViewText(R.id.widget_metrics, metrics)

            val openIntent = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openIntent)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
