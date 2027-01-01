package com.shlonx.hebrewdate;

import java.util.Calendar;
import java.util.TimeZone;

/** The current day, and whether its Hebrew date has already moved on at sunset. */
final class Today {
    // Centre of Israel; used only when the phone is on Israel time.
    private static final double LATITUDE = 32.0;
    private static final double LONGITUDE = 34.9;

    final Calendar civil;
    final boolean israel;
    final boolean afterSunset;
    /** When the widget next needs to change: sunset or midnight. */
    final long nextChange;

    Today() {
        civil = Calendar.getInstance();
        String zone = TimeZone.getDefault().getID();
        israel = zone.equals("Asia/Jerusalem") || zone.equals("Asia/Tel_Aviv") || zone.equals("Israel");

        Calendar midnight = (Calendar) civil.clone();
        midnight.add(Calendar.DAY_OF_MONTH, 1);
        midnight.set(Calendar.HOUR_OF_DAY, 0);
        midnight.set(Calendar.MINUTE, 0);
        midnight.set(Calendar.SECOND, 0);
        midnight.set(Calendar.MILLISECOND, 0);

        long next = midnight.getTimeInMillis();
        boolean after = false;
        if (israel) {
            long sunset = sunsetMillis(civil);
            if (civil.getTimeInMillis() >= sunset) after = true;
            else next = sunset;
        }
        afterSunset = after;
        nextChange = next;
    }

    static HebrewDate hebrew(Calendar day) {
        return HebrewDate.fromGregorian(day.get(Calendar.YEAR),
                day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH));
    }

    private static long sunsetMillis(Calendar local) {
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));
        double minutes = Sunset.utcMinutes(utc.get(Calendar.DAY_OF_YEAR), LATITUDE, LONGITUDE);
        return utc.getTimeInMillis() + Math.round(minutes * 60000);
    }
}
