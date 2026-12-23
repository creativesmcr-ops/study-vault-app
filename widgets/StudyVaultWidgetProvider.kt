package com.karamveer.studyvault

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StudyVaultWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_START = "com.karamveer.studyvault.ACTION_START"
        const val ACTION_STOP = "com.karamveer.studyvault.ACTION_STOP"
        const val PREFS = "study_vault_widget_prefs"
        const val KEY_RUNNING = "is_running"
        const val KEY_ELAPSED_BASE = "elapsed_base"
        const val KEY_START_WALL = "start_wall"
        const val KEY_LAST_MINS = "last_mins"
        const val KEY_PENDING_JSON = "pending_widget_sessions"
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            render(context, manager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        when (intent.action) {
            ACTION_START -> {
                if (!prefs.getBoolean(KEY_RUNNING, false)) {
                    val nowWall = System.currentTimeMillis()
                    prefs.edit()
                        .putBoolean(KEY_RUNNING, true)
                        .putLong(KEY_ELAPSED_BASE, SystemClock.elapsedRealtime())
                        .putLong(KEY_START_WALL, nowWall)
                        .apply()
                }
                refreshAll(context)
            }
            ACTION_STOP -> {
                if (prefs.getBoolean(KEY_RUNNING, false)) {
                    val startWall = prefs.getLong(KEY_START_WALL, System.currentTimeMillis())
                    val nowWall = System.currentTimeMillis()
                    val mins = Math.max(1L, Math.round((nowWall - startWall) / 60000.0))

                    val existingJson = prefs.getString(KEY_PENDING_JSON, "[]") ?: "[]"
                    val student = escapeJson(prefs.getString("active_student", "Student") ?: "Student")
                    val subject = escapeJson(prefs.getString("active_subject", "Mathematics") ?: "Mathematics")
                    val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowWall))
                    val entry = """{"id":"w_${startWall}","student":"$student","subject":"$subject","date":"$dateStr","minutes":$mins}"""
                    val updatedJson = if (existingJson.trim() == "[]" || existingJson.isBlank()) {
                        "[$entry]"
                    } else {
                        existingJson.trim().dropLast(1) + ",$entry]"
                    }

                    prefs.edit()
                        .putBoolean(KEY_RUNNING, false)
                        .putLong(KEY_ELAPSED_BASE, 0L)
                        .putLong(KEY_START_WALL, 0L)
                        .putLong(KEY_LAST_MINS, mins)
                        .putString(KEY_PENDING_JSON, updatedJson)
                        .apply()
                }
                refreshAll(context)
            }
        }
    }

    private fun escapeJson(s: String): String {
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
    }

    private fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, StudyVaultWidgetProvider::class.java))
        for (id in ids) {
            render(context, mgr, id)
        }
    }

    private fun render(context: Context, mgr: AppWidgetManager, id: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val running = prefs.getBoolean(KEY_RUNNING, false)
        val base = prefs.getLong(KEY_ELAPSED_BASE, 0L)
        val lastMins = prefs.getLong(KEY_LAST_MINS, 0L)

        val views = RemoteViews(context.packageName, R.layout.widget_study_vault)

        if (running && base > 0L) {
            views.setTextViewText(R.id.tvWidgetStatus, "LIVE")
            views.setChronometer(R.id.widgetChronometer, base, null, true)
        } else {
            views.setTextViewText(
                R.id.tvWidgetStatus,
                if (lastMins > 0L) "SAVED ${lastMins}M" else "READY"
            )
            views.setChronometer(R.id.widgetChronometer, SystemClock.elapsedRealtime(), null, false)
        }

        val startIntent = Intent(context, StudyVaultWidgetProvider::class.java).apply {
            action = ACTION_START
        }
        val stopIntent = Intent(context, StudyVaultWidgetProvider::class.java).apply {
            action = ACTION_STOP
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        views.setOnClickPendingIntent(R.id.btnWidgetStart, PendingIntent.getBroadcast(context, 1001, startIntent, flags))
        views.setOnClickPendingIntent(R.id.btnWidgetStop, PendingIntent.getBroadcast(context, 1002, stopIntent, flags))

        mgr.updateAppWidget(id, views)
    }
}
