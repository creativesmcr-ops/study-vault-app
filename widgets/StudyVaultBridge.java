package com.karamveer.studyvault;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.webkit.JavascriptInterface;

public class StudyVaultBridge {
    private final Context ctx;
    private final Runnable onNativeChange;

    public StudyVaultBridge(Context ctx, Runnable onNativeChange) {
        this.ctx = ctx;
        this.onNativeChange = onNativeChange;
    }

    @JavascriptInterface
    public void setWidgetRunning(boolean running, long startWallMs, String subject, String student) {
        SharedPreferences p = ctx.getSharedPreferences(StudyVaultWidgetProvider.PREFS, Context.MODE_PRIVATE);
        long base = 0L;
        if (running) {
            long elapsedMs = Math.max(0L, System.currentTimeMillis() - startWallMs);
            base = SystemClock.elapsedRealtime() - elapsedMs;
        }
        p.edit()
            .putBoolean(StudyVaultWidgetProvider.KEY_RUNNING, running)
            .putLong(StudyVaultWidgetProvider.KEY_START_WALL, running ? startWallMs : 0L)
            .putLong(StudyVaultWidgetProvider.KEY_ELAPSED_BASE, base)
            .putString("active_subject", subject == null ? "Mathematics" : subject)
            .putString("active_student", student == null ? "Student" : student)
            .apply();
        notifyWidgets();
    }

    @JavascriptInterface
    public String consumeWidgetState() {
        SharedPreferences p = ctx.getSharedPreferences(StudyVaultWidgetProvider.PREFS, Context.MODE_PRIVATE);
        boolean running = p.getBoolean(StudyVaultWidgetProvider.KEY_RUNNING, false);
        long startWall = p.getLong(StudyVaultWidgetProvider.KEY_START_WALL, 0L);
        long lastMins = p.getLong(StudyVaultWidgetProvider.KEY_LAST_MINS, 0L);
        String pending = p.getString(StudyVaultWidgetProvider.KEY_PENDING_JSON, "[]");
        String subject = p.getString("active_subject", "Mathematics");
        String student = p.getString("active_student", "Student");
        p.edit()
            .putLong(StudyVaultWidgetProvider.KEY_LAST_MINS, 0L)
            .putString(StudyVaultWidgetProvider.KEY_PENDING_JSON, "[]")
            .apply();
        return "{\"running\":" + running +
               ",\"startWall\":" + startWall +
               ",\"lastMins\":" + lastMins +
               ",\"subject\":\"" + esc(subject) + "\"" +
               ",\"student\":\"" + esc(student) + "\"" +
               ",\"pending\":" + pending + "}";
    }

    private void notifyWidgets() {
        Intent i = new Intent(ctx, StudyVaultWidgetProvider.class);
        i.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE);
        int[] ids = AppWidgetManager.getInstance(ctx)
            .getAppWidgetIds(new ComponentName(ctx, StudyVaultWidgetProvider.class));
        i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
        ctx.sendBroadcast(i);
        if (onNativeChange != null) onNativeChange.run();
    }

    private String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
