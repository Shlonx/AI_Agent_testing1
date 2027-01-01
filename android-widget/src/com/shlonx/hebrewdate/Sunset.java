package com.shlonx.hebrewdate;

/** Approximate sunset (NOAA formulas, about two minutes). No Android imports. */
public final class Sunset {
    private Sunset() {}

    /**
     * @return sunset in minutes after 00:00 UTC on the given day of the year.
     *         Valid only for latitudes where the sun sets every day.
     */
    public static double utcMinutes(int dayOfYear, double latitude, double longitude) {
        double g = 2 * Math.PI / 365 * (dayOfYear - 1 + 0.25);
        double eqTime = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g)
                - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g));
        double decl = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g)
                - 0.006758 * Math.cos(2 * g) + 0.000907 * Math.sin(2 * g)
                - 0.002697 * Math.cos(3 * g) + 0.00148 * Math.sin(3 * g);
        double lat = Math.toRadians(latitude);
        double hourAngle = Math.acos(Math.cos(Math.toRadians(90.833)) / (Math.cos(lat) * Math.cos(decl))
                - Math.tan(lat) * Math.tan(decl));
        return 720 - 4 * (longitude - Math.toDegrees(hourAngle)) - eqTime;
    }
}
