import com.shlonx.hebrewdate.HebrewDate;
import java.time.LocalDate;

/** Prints "gregorian year month day" for every day from 1900 to 2199. */
public class Dump {
    public static void main(String[] args) {
        StringBuilder out = new StringBuilder();
        for (LocalDate d = LocalDate.of(1900, 1, 1); d.getYear() < 2200; d = d.plusDays(1)) {
            HebrewDate h = HebrewDate.fromGregorian(d.getYear(), d.getMonthValue(), d.getDayOfMonth());
            out.append(d).append(' ').append(h.year).append(' ').append(h.month).append(' ').append(h.day).append('\n');
        }
        System.out.print(out);
    }
}
