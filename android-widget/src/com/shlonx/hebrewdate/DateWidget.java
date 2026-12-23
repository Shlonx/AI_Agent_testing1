package com.shlonx.hebrewdate;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.TimeZone;

public class DateWidget extends AppWidgetProvider {
    private static final String REFRESH = "com.shlonx.hebrewdate.REFRESH";
    // Centre of Israel; used only when the phone is on Israel time.
    private static final double LATITUDE = 32.0;
    private static final double LONGITUDE = 34.9;

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (!AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(action)
                && !AppWidgetManager.ACTION_APPWIDGET_DISABLED.equals(action)) {
            refresh(context);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        refresh(context);
    }

    @Override
    public void onDisabled(Context context) {
        alarms(context).cancel(refreshIntent(context));
    }

    private static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, DateWidget.class));
        if (ids.length == 0) return;

        Calendar now = Calendar.getInstance();
        Calendar midnight = (Calendar) now.clone();
        midnight.add(Calendar.DAY_OF_MONTH, 1);
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        midnight.set(Calendar.MINUTE, 0);
        midnight.set(Calendar.SECOND, 0);
        midnight.set(Calendar.MILLISECOND, 0);

        long next = midnight.getTimeInMillis();
        boolean afterSunset = false;
        if (isIsrael(TimeZone.getDefault())) {
            long sunset = sunsetMillis(now);
            if (now.getTimeInMillis() >= sunset) afterSunset = true;
            else next = sunset;
        }

        Calendar day = (Calendar) now.clone();
        if (afterSunset) day.add(Calendar.DAY_OF_MONTH, 1);
        HebrewDate date = HebrewDate.fromGregorian(day.get(Calendar.YEAR),
                day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH));
        String[] weekdays = {"יום ראשון", "יום שני", "יום שלישי", "יום רביעי",
                "יום חמישי", "יום שישי", "שבת"};
        String weekday = weekdays[day.get(Calendar.DAY_OF_WEEK) - 1];

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
        views.setTextViewText(R.id.weekday, afterSunset ? "אור ל" + weekday : weekday);
        views.setTextViewText(R.id.date, date.format());
        manager.updateAppWidget(ids, views);

        // Inexact and non-waking: needs no permission and runs when the phone is next awake.
        alarms(context).set(AlarmManager.RTC, next + 1000, refreshIntent(context));
    }

    private static boolean isIsrael(TimeZone zone) {
        String id = zone.getID();
        return id.equals("Asia/Jerusalem") || id.equals("Asia/Tel_Aviv") || id.equals("Israel");
    }

    private static long sunsetMillis(Calendar local) {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));
        double minutes = Sunset.utcMinutes(utc.get(Calendar.DAY_OF_YEAR), LATITUDE, LONGITUDE);
        return utc.getTimeInMillis() + Math.round(minutes * 60000);
    }

    private static AlarmManager alarms(Context context) {
        return (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    private static PendingIntent refreshIntent(Context context) {
        Intent intent = new Intent(context, DateWidget.class).setAction(REFRESH);
        // 0x04000000 is FLAG_IMMUTABLE.
        return PendingIntent.getBroadcast(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | 0x04000000);
    }
}
