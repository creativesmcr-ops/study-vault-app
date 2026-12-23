package com.karamveer.studyvault

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class StudyVaultWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_START = "com.karamveer.studyvault.ACTION_START"
        const val ACTION_STOP = "com.karamveer.studyvault.ACTION_STOP"
        const val PREFS_NAME = "study_vault_widget_prefs"
        const val KEY_START_MS = "widget_start_ms"
        const val KEY_LAST_MINS = "widget_last_mins"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        when (intent.action) {
            ACTION_START -> {
                if (prefs.getLong(KEY_START_MS, 0L) == 0L) {
                    prefs.edit().putLong(KEY_START_MS, System.currentTimeMillis()).apply()
                }
                refreshAll(context)
            }
            ACTION_STOP -> {
                val startMs = prefs.getLong(KEY_START_MS, 0L)
                if (startMs > 0L) {
                    val mins = Math.max(1L, Math.round((System.currentTimeMillis() - startMs) / 60000.0))
                    prefs.edit()
                        .putLong(KEY_START_MS, 0L)
                        .putLong(KEY_LAST_MINS, mins)
                        .apply()
                }
                refreshAll(context)
            }
        }
    }

    private fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val cn = android.content.ComponentName(context, StudyVaultWidgetProvider::class.java)
        val ids = mgr.getAppWidgetIds(cn)
        for (id in ids) {
            updateAppWidget(context, mgr, id)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val startMs = prefs.getLong(KEY_START_MS, 0L)
        val lastMins = prefs.getLong(KEY_LAST_MINS, 0L)

        val statusText = if (startMs > 0L) {
            "Running (started)"
        } else if (lastMins > 0L) {
            "Saved: ${lastMins}m"
        } else {
            "Ready"
        }

        val views = RemoteViews(context.packageName, R.layout.widget_study_vault)
        views.setTextViewText(R.id.tvWidgetStatus, statusText)

        val startIntent = Intent(context, StudyVaultWidgetProvider::class.java).apply {
            action = ACTION_START
        }
        val startPending = PendingIntent.getBroadcast(
            context, 101, startIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btnWidgetStart, startPending)

        val stopIntent = Intent(context, StudyVaultWidgetProvider::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getBroadcast(
            context, 102, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btnWidgetStop, stopPending)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }
}
