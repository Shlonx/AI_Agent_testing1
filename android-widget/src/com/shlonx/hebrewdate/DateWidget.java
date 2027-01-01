package com.shlonx.hebrewdate;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.util.Calendar;

public class DateWidget extends AppWidgetProvider {
    private static final String REFRESH = "com.shlonx.hebrewdate.REFRESH";
    static final String MONTH = "com.shlonx.hebrewdate.MONTH";
    static final String SELECT = "com.shlonx.hebrewdate.SELECT";
    static final String TODAY = "com.shlonx.hebrewdate.TODAY";
    private static final String VALUE = "value";

    // From this size, in dp, the widget shows the month.
    private static final int MONTH_MIN_WIDTH = 250;
    private static final int MONTH_MIN_HEIGHT = 280;

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(action)
                || AppWidgetManager.ACTION_APPWIDGET_DISABLED.equals(action)
                || AppWidgetManager.ACTION_APPWIDGET_DELETED.equals(action)
                || AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED.equals(action)) {
            return;
        }
        int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0);
        int value = intent.getIntExtra(VALUE, 0);
        if (MONTH.equals(action)) {
            prefs(context).edit().putInt("month" + id, value).remove("day" + id).apply();
        } else if (SELECT.equals(action)) {
            prefs(context).edit().putInt("day" + id, value).apply();
        } else if (TODAY.equals(action)) {
            forget(context, id);
        }
        refresh(context);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        refresh(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id,
            Bundle options) {
        refresh(context);
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        for (int id : ids) forget(context, id);
    }

    @Override
    public void onDisabled(Context context) {
        alarms(context).cancel(refreshIntent(context));
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("widget", Context.MODE_PRIVATE);
    }

    private static void forget(Context context, int id) {
        prefs(context).edit().remove("month" + id).remove("day" + id).apply();
    }

    static PendingIntent action(Context context, String action, int widgetId, int value) {
        Intent intent = new Intent(context, DateWidget.class)
                .setAction(action)
                // Makes each button a distinct PendingIntent.
                .setData(Uri.parse("hebrewdate://" + widgetId + "/" + value))
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                .putExtra(VALUE, value);
        // 0x04000000 is FLAG_IMMUTABLE.
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | 0x04000000);
    }

    private static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, DateWidget.class));
        if (ids.length == 0) return;

        Today today = new Today();
        for (int id : ids) {
            manager.updateAppWidget(id, isLarge(context, manager.getAppWidgetOptions(id))
                    ? MonthView.build(context, id, today) : dateOnly(context, today));
        }

        // Inexact and non-waking: needs no permission and runs when the phone is next awake.
        alarms(context).set(AlarmManager.RTC, today.nextChange + 1000, refreshIntent(context));
    }

    private static boolean isLarge(Context context, Bundle options) {
        boolean landscape = context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        int width = options.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        int height = options.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        return width >= MONTH_MIN_WIDTH && height >= MONTH_MIN_HEIGHT;
    }

    private static RemoteViews dateOnly(Context context, Today today) {
        Calendar day = (Calendar) today.civil.clone();
        if (today.afterSunset) day.add(Calendar.DAY_OF_MONTH, 1);
        String[] weekdays = {"יום ראשון", "יום שני", "יום שלישי", "יום רביעי",
                "יום חמישי", "יום שישי", "שבת"};
        String weekday = weekdays[day.get(Calendar.DAY_OF_WEEK) - 1];

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
        views.setTextViewText(R.id.weekday, today.afterSunset ? "אור ל" + weekday : weekday);
        views.setTextViewText(R.id.date, Today.hebrew(day).format());
        return views;
    }

    private static AlarmManager alarms(Context context) {
        return (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    private static PendingIntent refreshIntent(Context context) {
        Intent intent = new Intent(context, DateWidget.class).setAction(REFRESH);
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | 0x04000000);
    }
}
