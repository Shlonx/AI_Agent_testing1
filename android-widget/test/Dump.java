import com.shlonx.hebrewdate.Events;
import com.shlonx.hebrewdate.HebrewDate;
import java.time.LocalDate;

/** Prints "gregorian year month day|Israel events|diaspora events" for every day from 1900 to 2199. */
public class Dump {
    public static void main(String[] args) throws Exception {
        Events[] calendars = {new Events(true), new Events(false)};
        StringBuilder out = new StringBuilder();
        for (LocalDate d = LocalDate.of(1900, 1, 1); d.getYear() < 2200; d = d.plusDays(1)) {
            HebrewDate h = HebrewDate.fromGregorian(d.getYear(), d.getMonthValue(), d.getDayOfMonth());
            out.append(d).append(' ').append(h.year).append(' ').append(h.month).append(' ').append(h.day);
            for (Events calendar : calendars) {
                out.append('|');
                String separator = "";
                for (Events.Event e : calendar.on(h)) {
                    out.append(separator).append(e.name);
                    separator = ";";
                }
            }
            out.append('\n');
        }
        System.out.write(out.toString().getBytes("UTF-8"));
        System.out.flush();
    }
}
