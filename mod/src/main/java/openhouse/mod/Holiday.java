package openhouse.mod;

import java.time.LocalDate;
import java.time.Month;

public final class Holiday {
    private Holiday() { }

    public static final String[] KEYS = { "christmas", "halloween", "newyear", "valentine", "stpatricks", "easter", "thanksgiving" };

    private static LocalDate checked;
    private static String now;

    public static synchronized String today() {
        String f = System.getProperty("openhouse.holiday");
        if (f != null) return f.equals("off") || f.isEmpty() ? null : f;
        LocalDate d = LocalDate.now();
        if (!d.equals(checked)) { checked = d; now = on(d); }
        return now;
    }

    static String on(LocalDate d) {
        Month m = d.getMonth();
        int day = d.getDayOfMonth();
        if (m == Month.DECEMBER && (day == 24 || day == 25)) return "christmas";
        if (m == Month.DECEMBER && day == 31 || m == Month.JANUARY && day == 1) return "newyear";
        if (m == Month.OCTOBER && (day == 30 || day == 31)) return "halloween";
        if (m == Month.FEBRUARY && (day == 13 || day == 14)) return "valentine";
        if (m == Month.MARCH && (day == 16 || day == 17)) return "stpatricks";

        LocalDate tg = LocalDate.of(d.getYear(), 11, 1).with(java.time.temporal.TemporalAdjusters.dayOfWeekInMonth(4, java.time.DayOfWeek.THURSDAY));
        if (d.equals(tg) || d.equals(tg.minusDays(1))) return "thanksgiving";
        LocalDate e = easter(d.getYear());
        if (d.equals(e) || d.equals(e.minusDays(1))) return "easter";
        return null;
    }

    static LocalDate easter(int y) {
        int a = y % 19, b = y / 100, c = y % 100, d = b / 4, e = b % 4, f = (b + 8) / 25, g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30, i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451, mon = (h + l - 7 * m + 114) / 31, day = (h + l - 7 * m + 114) % 31 + 1;
        return LocalDate.of(y, mon, day);
    }

    public static String roomcode() {
        if (openhouse.gate.Face.rube()) return openhouse.gate.Face.HEAD33;
        String k = today();
        return k == null ? "/assets/openhouse/gui/roomcode.png" : "/assets/openhouse/gui/roomcode_" + k + ".png";
    }

    public static final int SMALL = 16;
    public static String small() { return openhouse.gate.Face.rube() ? openhouse.gate.Face.HEAD16 : today() == null ? "/assets/openhouse/gui/roomcode16.png" : null; }

    public static String icon512() {
        if (openhouse.gate.Face.rube()) return openhouse.gate.Face.ICON;
        String k = today();
        return k == null ? null : "/assets/openhouse/icon_" + k + ".png";
    }
}
