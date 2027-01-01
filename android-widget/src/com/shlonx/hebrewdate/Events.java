package com.shlonx.hebrewdate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Holidays, fasts, Rosh Chodesh and the Shabbat readings. No Android imports. */
public final class Events {
    private static final String[] PARASHOT = {
            "בראשית", "נח", "לך לך", "וירא", "חיי שרה", "תולדות", "ויצא", "וישלח", "וישב", "מקץ",
            "ויגש", "ויחי", "שמות", "וארא", "בא", "בשלח", "יתרו", "משפטים", "תרומה", "תצוה",
            "כי תשא", "ויקהל", "פקודי", "ויקרא", "צו", "שמיני", "תזריע", "מצורע", "אחרי מות",
            "קדושים", "אמור", "בהר", "בחוקותי", "במדבר", "נשא", "בהעלותך", "שלח", "קרח", "חוקת",
            "בלק", "פינחס", "מטות", "מסעי", "דברים", "ואתחנן", "עקב", "ראה", "שופטים", "כי תצא",
            "כי תבוא", "ניצבים", "וילך", "האזינו"};
    private static final int SATURDAY = 6;

    public static final class Event {
        public final String name;
        /** True for a day on which work is forbidden. */
        public final boolean yomTov;

        Event(String name, boolean yomTov) {
            this.name = name;
            this.yomTov = yomTov;
        }
    }

    private final boolean israel;
    private final Map<Integer, Map<Long, String>> readings = new HashMap<>();

    /** @param israel true for the customs of the Land of Israel, false for the diaspora. */
    public Events(boolean israel) {
        this.israel = israel;
    }

    public List<Event> on(HebrewDate date) {
        List<Event> out = new ArrayList<>();
        int year = date.year, month = date.month, day = date.day;
        long fixed = date.fixed;
        int weekday = (int) (fixed % 7);
        int adar = HebrewDate.isLeap(year) ? 13 : 12;

        if (weekday == SATURDAY) {
            String parasha = parasha(date);
            if (parasha != null) add(out, "פרשת " + parasha);
            String special = specialShabbat(date, adar);
            if (special != null) add(out, special);
        }

        switch (month) {
            case 7: // Tishrei
                if (day == 1) yomTov(out, "ראש השנה א׳");
                if (day == 2) yomTov(out, "ראש השנה ב׳");
                if (fast(fixed, year, 7, 3)) add(out, "צום גדליה");
                if (day == 9) add(out, "ערב יום כיפור");
                if (day == 10) yomTov(out, "יום כיפור");
                if (day == 14) add(out, "ערב סוכות");
                if (day == 15) yomTov(out, "סוכות");
                if (day == 16 && !israel) yomTov(out, "סוכות ב׳");
                if (day >= (israel ? 16 : 17) && day <= 20) add(out, "חוה״מ סוכות");
                if (day == 21) add(out, "הושענא רבה");
                if (day == 22) yomTov(out, israel ? "שמחת תורה" : "שמיני עצרת");
                if (day == 23 && !israel) yomTov(out, "שמחת תורה");
                break;
            case 10:
                if (day == 10) add(out, "צום י׳ בטבת");
                break;
            case 11:
                if (day == 15) add(out, "ט״ו בשבט");
                break;
            case 1: // Nisan
                if (day == 14) add(out, "ערב פסח");
                if (day == 15) yomTov(out, "פסח");
                if (day == 16 && !israel) yomTov(out, "פסח ב׳");
                if (day >= (israel ? 16 : 17) && day <= 20) add(out, "חוה״מ פסח");
                if (day == 21) yomTov(out, "שביעי של פסח");
                if (day == 22 && !israel) yomTov(out, "אחרון של פסח");
                break;
            case 2: // Iyar
                if (day == 14) add(out, "פסח שני");
                if (day == 18) add(out, "ל״ג בעומר");
                if (day == 28) add(out, "יום ירושלים");
                break;
            case 3:
                if (day == 5) add(out, "ערב שבועות");
                if (day == 6) yomTov(out, "שבועות");
                if (day == 7 && !israel) yomTov(out, "שבועות ב׳");
                break;
            case 4:
                if (fast(fixed, year, 4, 17)) add(out, "צום י״ז בתמוז");
                break;
            case 5:
                if (fast(fixed, year, 5, 9)) add(out, "תשעה באב");
                if (day == 15) add(out, "ט״ו באב");
                break;
            case 6:
                if (day == 29) add(out, "ערב ראש השנה");
                break;
            default:
                break;
        }

        // Chanukah: eight days from 25 Kislev.
        if (month == 9 || month == 10) {
            long candle = fixed - HebrewDate.toFixed(year, 9, 25);
            if (candle >= 0 && candle < 8) add(out, "חנוכה נר " + HebrewDate.gematria((int) candle + 1));
        }

        if (month == adar) {
            // The fast of Esther moves back to Thursday when 13 Adar is Shabbat.
            if ((day == 13 && weekday != SATURDAY) || (day == 11 && weekday == 4)) add(out, "תענית אסתר");
            if (day == 14) add(out, "פורים");
            if (day == 15) add(out, "שושן פורים");
        } else if (month == 12) { // Adar I
            if (day == 14) add(out, "פורים קטן");
            if (day == 15) add(out, "שושן פורים קטן");
        }

        nationalDays(out, date);

        if (day == 30 || (day == 1 && month != 7)) {
            HebrewDate named = day == 30 ? HebrewDate.fromFixed(fixed + 1) : date;
            add(out, "ראש חודש " + named.monthName());
        }
        return out;
    }

    /** Yom HaShoah, Yom HaZikaron and Yom HaAtzmaut, moved so that they do not touch Shabbat. */
    private static void nationalDays(List<Event> out, HebrewDate date) {
        int year = date.year;
        if (year < 5708 || (date.month != 1 && date.month != 2)) return;

        if (year >= 5711) {
            long shoah = HebrewDate.toFixed(year, 1, 27);
            if (shoah % 7 == 5) shoah--;
            else if (shoah % 7 == 0 && year >= 5757) shoah++;
            if (date.fixed == shoah) add(out, "יום השואה");
        }

        long independence = HebrewDate.toFixed(year, 2, 5);
        if (independence % 7 == 5) independence--;
        else if (independence % 7 == SATURDAY) independence -= 2;
        else if (independence % 7 == 1 && year >= 5764) independence++;
        if (date.fixed == independence - 1 && year >= 5711) add(out, "יום הזיכרון");
        if (date.fixed == independence) add(out, "יום העצמאות");
    }

    /** A fast that falls on Shabbat is kept on Sunday. */
    private static boolean fast(long fixed, int year, int month, int day) {
        long due = HebrewDate.toFixed(year, month, day);
        if (due % 7 == SATURDAY) due++;
        return fixed == due;
    }

    private String specialShabbat(HebrewDate date, int adar) {
        int month = date.month, day = date.day;
        long fixed = date.fixed;
        long hachodesh = shabbatOnOrBefore(HebrewDate.toFixed(date.year, 1, 1));
        if (fixed == shabbatOnOrBefore(HebrewDate.toFixed(date.year, adar, 1))) return "שבת שקלים";
        if (fixed == shabbatOnOrBefore(HebrewDate.toFixed(date.year, adar, 13))) return "שבת זכור";
        if (fixed == hachodesh - 7) return "שבת פרה";
        if (fixed == hachodesh) return "שבת החודש";
        if (month == 1 && day >= 8 && day <= 14) return "שבת הגדול";
        if (month == 7 && day >= 3 && day <= 9) return "שבת שובה";
        if (month == 5 && day >= 3 && day <= 9) return "שבת חזון";
        if (month == 5 && day >= 10 && day <= 16) return "שבת נחמו";
        if ((PARASHOT[15]).equals(parasha(date))) return "שבת שירה";
        return null;
    }

    private static long shabbatOnOrBefore(long fixed) {
        return fixed - (fixed + 1) % 7;
    }

    /** The weekly reading for a Shabbat, or null when a festival reading replaces it. */
    public String parasha(HebrewDate shabbat) {
        Map<Long, String> year = readings.get(shabbat.year);
        if (year == null) {
            year = readingsOf(shabbat.year);
            readings.put(shabbat.year, year);
        }
        return year.get(shabbat.fixed);
    }

    private Map<Long, String> readingsOf(int year) {
        boolean leap = HebrewDate.isLeap(year);
        long roshHashana = HebrewDate.newYear(year);
        long nextRoshHashana = HebrewDate.newYear(year + 1);
        long pesach = HebrewDate.toFixed(year, 1, 15);
        long tishaBeav = HebrewDate.toFixed(year, 5, 9);
        int pesachDay = (int) (pesach % 7);
        long shabbat = shabbatOnOrBefore(roshHashana + 6);

        // Vayelech is read after Rosh Hashana only if there was no room for it before.
        int next = roshHashana % 7 == 4 || roshHashana % 7 == SATURDAY ? 52 : 51;
        Map<Long, String> out = new HashMap<>();
        for (; shabbat < nextRoshHashana; shabbat += 7) {
            if (isFestival(shabbat, roshHashana, pesach)) continue;
            int first = next % PARASHOT.length;
            next = first + 1;
            String name = PARASHOT[first];
            boolean doubled =
                    (first == 21 && (HebrewDate.toFixed(year, 1, 14) - shabbat) / 7 < 3)
                    || ((first == 26 || first == 28) && !leap)
                    || (first == 31 && !leap && (!israel || pesachDay != SATURDAY))
                    || (first == 38 && !israel && pesachDay == 4)
                    || (first == 41 && (tishaBeav - shabbat) / 7 < 2)
                    || (first == 50 && (nextRoshHashana % 7 == 4 || nextRoshHashana % 7 == SATURDAY));
            if (doubled) name += "־" + PARASHOT[next++];
            out.put(shabbat, name);
        }
        return out;
    }

    private boolean isFestival(long fixed, long roshHashana, long pesach) {
        long tishrei = fixed - roshHashana + 1;
        long nisan = fixed - pesach + 15;
        long shavuot = pesach + 50;
        return tishrei <= 2 || tishrei == 10
                || (tishrei >= 15 && tishrei <= (israel ? 22 : 23))
                || (nisan >= 15 && nisan <= (israel ? 21 : 22))
                || fixed == shavuot || (!israel && fixed == shavuot + 1);
    }

    private static void add(List<Event> out, String name) {
        out.add(new Event(name, false));
    }

    private static void yomTov(List<Event> out, String name) {
        out.add(new Event(name, true));
    }
}
