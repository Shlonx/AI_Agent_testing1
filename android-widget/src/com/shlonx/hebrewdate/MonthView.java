package com.shlonx.hebrewdate;

import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.RemoteViews;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

/** The large widget: a Gregorian month with Hebrew dates and events. */
final class MonthView {
    private static final String[] MONTHS = {"ינואר", "פברואר", "מרץ", "אפריל", "מאי", "יוני",
            "יולי", "אוגוסט", "ספטמבר", "אוקטובר", "נובמבר", "דצמבר"};
    private static final int[] WEEKS = {R.id.week0, R.id.week1, R.id.week2, R.id.week3,
            R.id.week4, R.id.week5};

    private MonthView() {}

    static RemoteViews build(Context context, int widgetId, Today today) {
        SharedPreferences prefs = DateWidget.prefs(context);
        int thisMonth = monthIndex(today.civil);
        int shown = prefs.getInt("month" + widgetId, thisMonth);
        int selected = prefs.getInt("day" + widgetId, 0);
        int todayKey = dayKey(today.civil);

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.calendar);
        Events events = new Events(today.israel);

        // Noon, so that adding days is not disturbed by daylight saving changes.
        Calendar day = new GregorianCalendar(shown / 12, shown % 12, 1, 12, 0);
        int lead = day.get(Calendar.DAY_OF_WEEK) - 1;
        int length = day.getActualMaximum(Calendar.DAY_OF_MONTH);
        int weeks = (lead + length + 6) / 7;

        HebrewDate first = Today.hebrew(day);
        Calendar end = (Calendar) day.clone();
        end.add(Calendar.DAY_OF_MONTH, length - 1);
        views.setTextViewText(R.id.title, MONTHS[shown % 12] + " " + shown / 12 + "\n"
                + hebrewRange(first, Today.hebrew(end)));

        day.add(Calendar.DAY_OF_MONTH, -lead);
        for (int week = 0; week < WEEKS.length; week++) {
            views.removeAllViews(WEEKS[week]);
            views.setViewVisibility(WEEKS[week], week < weeks ? View.VISIBLE : View.GONE);
            if (week >= weeks) continue;
            for (int column = 0; column < 7; column++) {
                int key = dayKey(day);
                HebrewDate date = Today.hebrew(day);
                boolean inMonth = monthIndex(day) == shown;

                StringBuilder names = new StringBuilder();
                boolean yomTov = false;
                for (Events.Event event : events.on(date)) {
                    if (names.length() > 0) names.append('\n');
                    names.append(event.name.replace("פרשת ", ""));
                    yomTov |= event.yomTov;
                }

                RemoteViews cell = new RemoteViews(context.getPackageName(), R.layout.cell);
                cell.setTextViewText(R.id.cell,
                        text(day.get(Calendar.DAY_OF_MONTH), date, names, inMonth));
                int background = key == todayKey ? R.drawable.cell_today
                        : key == selected ? R.drawable.cell_selected
                        : yomTov ? R.drawable.cell_yomtov
                        : column == 6 ? R.drawable.cell_shabbat : R.drawable.cell_day;
                cell.setInt(R.id.cell, "setBackgroundResource", background);
                cell.setOnClickPendingIntent(R.id.cell,
                        DateWidget.action(context, DateWidget.SELECT, widgetId, key));
                views.addView(WEEKS[week], cell);
                day.add(Calendar.DAY_OF_MONTH, 1);
            }
        }

        views.setTextViewText(R.id.details, details(today, selected, events));
        views.setOnClickPendingIntent(R.id.previous, month(context, widgetId, shown - 1));
        views.setOnClickPendingIntent(R.id.next, month(context, widgetId, shown + 1));
        views.setOnClickPendingIntent(R.id.today,
                DateWidget.action(context, DateWidget.TODAY, widgetId, 0));
        return views;
    }

    /** The Gregorian day in bold and the Hebrew day on the first line, then the events. */
    private static CharSequence text(int gregorian, HebrewDate date, CharSequence events,
            boolean inMonth) {
        SpannableStringBuilder text = new SpannableStringBuilder();
        int dim = inMonth ? 0xFF000000 : 0x66000000;
        append(text, String.valueOf(gregorian), dim | 0xFFFFFF, 1f);
        text.setSpan(new StyleSpan(Typeface.BOLD), 0, text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        append(text, " " + HebrewDate.gematria(date.day), dim | 0xAEB8D6, 0.75f);
        if (events.length() > 0) append(text, "\n" + events, dim | 0xF4D58D, 0.72f);
        return text;
    }

    private static void append(SpannableStringBuilder text, String part, int color, float size) {
        int start = text.length();
        text.append(part);
        text.setSpan(new ForegroundColorSpan(color), start, text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new RelativeSizeSpan(size), start, text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static PendingIntent month(Context context, int widgetId, int index) {
        return DateWidget.action(context, DateWidget.MONTH, widgetId, index);
    }

    /** Full text for the tapped day, or for today when no day was tapped. */
    private static String details(Today today, int selected, Events events) {
        Calendar day = (Calendar) today.civil.clone();
        boolean evening = false;
        if (selected != 0 && selected != dayKey(today.civil)) {
            day = new GregorianCalendar(selected / 10000, selected / 100 % 100 - 1, selected % 100, 12, 0);
        } else if (today.afterSunset) {
            day.add(Calendar.DAY_OF_MONTH, 1);
            evening = true;
        }
        HebrewDate date = Today.hebrew(day);
        StringBuilder text = new StringBuilder();
        if (evening) text.append("הערב: ");
        text.append(day.get(Calendar.DAY_OF_MONTH)).append('.').append(day.get(Calendar.MONTH) + 1)
                .append(" · ").append(date.format());
        List<Events.Event> list = events.on(date);
        for (int i = 0; i < list.size(); i++) {
            text.append(i == 0 ? "\n" : " · ").append(list.get(i).name);
        }
        return text.toString();
    }

    private static String hebrewRange(HebrewDate from, HebrewDate to) {
        String start = from.monthName(), end = to.monthName();
        String toYear = HebrewDate.gematria(to.year % 1000);
        if (from.year != to.year) {
            return start + " " + HebrewDate.gematria(from.year % 1000) + " – " + end + " " + toYear;
        }
        return (start.equals(end) ? start : start + "–" + end) + " " + toYear;
    }

    private static int monthIndex(Calendar day) {
        return day.get(Calendar.YEAR) * 12 + day.get(Calendar.MONTH);
    }

    private static int dayKey(Calendar day) {
        return day.get(Calendar.YEAR) * 10000 + (day.get(Calendar.MONTH) + 1) * 100
                + day.get(Calendar.DAY_OF_MONTH);
    }
}
