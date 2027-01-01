package com.shlonx.hebrewdate;

/** Gregorian to Hebrew date conversion (Dershowitz and Reingold arithmetic). No Android imports. */
public final class HebrewDate {
    /** Fixed day number (1 = 1 January year 1) of 1 Tishrei of year 1. */
    private static final long EPOCH = -1373427;

    public final int year;
    /** Counted from Nisan = 1; Tishrei = 7; Adar = 12; Adar II = 13. */
    public final int month;
    public final int day;

    /** Fixed day number; fixed % 7 is the weekday, 0 = Sunday, 6 = Saturday. */
    public final long fixed;

    private HebrewDate(long fixed, int year, int month, int day) {
        this.fixed = fixed;
        this.year = year;
        this.month = month;
        this.day = day;
    }

    public static HebrewDate fromGregorian(int y, int m, int d) {
        return fromFixed(fixedFromGregorian(y, m, d));
    }

    static HebrewDate fromFixed(long fixed) {
        int year = (int) ((fixed - EPOCH) / 366) + 1;
        while (newYear(year + 1) <= fixed) year++;
        int month = 7;
        long start = newYear(year);
        while (fixed >= start + monthLength(year, month)) {
            start += monthLength(year, month);
            month = month == lastMonth(year) ? 1 : month + 1;
        }
        return new HebrewDate(fixed, year, month, (int) (fixed - start) + 1);
    }

    /** Fixed day number of a Hebrew date (months as in {@link #month}). */
    static long toFixed(int year, int month, int day) {
        long fixed = newYear(year);
        for (int m = 7; m != month; m = m == lastMonth(year) ? 1 : m + 1) {
            fixed += monthLength(year, m);
        }
        return fixed + day - 1;
    }

    static long fixedFromGregorian(int y, int m, int d) {
        long p = y - 1;
        boolean leap = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0);
        int correction = m <= 2 ? 0 : (leap ? -1 : -2);
        return 365 * p + p / 4 - p / 100 + p / 400 + (367 * m - 362) / 12 + correction + d;
    }

    static boolean isLeap(int year) {
        return (7 * year + 1) % 19 < 7;
    }

    static int lastMonth(int year) {
        return isLeap(year) ? 13 : 12;
    }

    private static long elapsedDays(int year) {
        long months = (235L * year - 234) / 19;
        long parts = 12084 + 13753 * months;
        long days = 29 * months + parts / 25920;
        return (3 * (days + 1)) % 7 < 3 ? days + 1 : days;
    }

    static long newYear(int year) {
        long prev = elapsedDays(year - 1), cur = elapsedDays(year), next = elapsedDays(year + 1);
        int delay = next - cur == 356 ? 2 : (cur - prev == 382 ? 1 : 0);
        return EPOCH + cur + delay;
    }

    private static int monthLength(int year, int month) {
        long yearLength = newYear(year + 1) - newYear(year);
        switch (month) {
            case 2: case 4: case 6: case 10: case 13:
                return 29;
            case 8:
                return yearLength % 10 == 5 ? 30 : 29;
            case 9:
                return yearLength % 10 == 3 ? 29 : 30;
            case 12:
                return isLeap(year) ? 30 : 29;
            default:
                return 30;
        }
    }

    public String monthName() {
        String[] names = {"ניסן", "אייר", "סיוון", "תמוז", "אב", "אלול",
                "תשרי", "חשוון", "כסלו", "טבת", "שבט", "אדר", "אדר ב׳"};
        if (month == 12 && isLeap(year)) return "אדר א׳";
        return names[month - 1];
    }

    /** Hebrew numeral for 1..999, with geresh or gershayim. */
    public static String gematria(int n) {
        String[] hundreds = {"", "ק", "ר", "ש", "ת", "תק", "תר", "תש", "תת", "תתק"};
        String[] tens = {"", "י", "כ", "ל", "מ", "נ", "ס", "ע", "פ", "צ"};
        String[] units = {"", "א", "ב", "ג", "ד", "ה", "ו", "ז", "ח", "ט"};
        int rest = n % 100;
        String s = hundreds[n / 100]
                + (rest == 15 ? "טו" : rest == 16 ? "טז" : tens[rest / 10] + units[rest % 10]);
        if (s.length() == 1) return s + "׳";
        return s.substring(0, s.length() - 1) + "״" + s.substring(s.length() - 1);
    }

    /** For example: כ״ד בטבת תשפ״ז */
    public String format() {
        return gematria(day) + " ב" + monthName() + " " + gematria(year % 1000);
    }
}
