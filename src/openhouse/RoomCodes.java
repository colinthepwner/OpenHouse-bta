package openhouse;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RoomCodes {
    private RoomCodes() { }

    private static final SecureRandom RND = new SecureRandom();
    public static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVXYZ";
    static final String DIGITS = "123456789";

    static final String[] RHYMES = { "BCDEGPTVZ", "AHJK", "FLMNSX", "QU" };
    static final int RHYME_PERCENT = 15;

    static final int JOKE_ONE_IN = 64, HOLIDAY_ONE_IN = 16;
    static final String[] JOKES = {
        "SYFBAU", "DAMWTF", "JESUSC", "OMGWTF", "BRUHHH", "LMAOOO", "WHYYYY", "NOWAYY", "HELPME", "OOPSIE",
        "SHEESH", "BROWTF", "LOLWUT", "RIPBRO", "GGEZPZ", "IMDEAD", "AMOGUS", "YEETED", "WTFBRO", "DAMNIT",
        "IDKBRO", "SUSBRO", "GOTEEM", "YOLOOO", "SKRRRT", "BONKED", "CHONKY", "HISSSS", "OOFOOF", "NOPEEE",
        "FMLLOL", "UHHHHH", "BIGOOF", "WHOMST", "ZOINKS", "JEEZUS", "SNEEDS", "CRINGE", "DIEDED", "WHOOPS",
        "BASEDD", "NOCAPP", "FRFRFR", "ONGGGG", "BUSSIN", "GYATTT", "RIZZZZ", "SIGMAA", "SKIBDI", "OHIOOO",
        "DEADAF", "LOWKEY", "HIGHKY", "SLAYYY", "SALTYY", "TOXICC", "SWEATY", "TRYHRD", "NOOBBB", "GITGUD",
        "LAGGGG", "AFKBRB", "BRBLOL", "GGWPGG", "EZCLAP", "POGGRS", "KEKWWW", "MONKAS", "COPIUM", "HOPIUM",
        "STONKS", "BIGBRN", "SMOLPP", "THICCC", "UWUUWU", "OWOOWO", "NYAAAA", "BORKBK", "DOGGOO", "CATTOO",
        "BOIIII", "SKSKSK", "OKBOOM", "KARENN", "CHADDD", "BOZOOO", "CLOWNN", "HONKHK", "NERDDD", "TOUCHG",
        "GRASSS", "SHOWER", "YIKESS", "WEIRDD", "CURSED", "BLESSD", "UNHOLY", "CHAOSS", "GOBLIN", "GREMLN",
        "FERALL", "FREAKY", "SPICYY", "CRUNCH", "BEANSS", "POTATO", "NUGGET", "WAFFLE", "PICKLE", "BURRIT",
        "NACHOS", "CHEESE", "TOASTY", "MOISTT", "SOGGYY", "CRISPY", "SNACCC", "BOBAAA", "COFFEE", "SLEEPY",
        "TIREDD", "SADGEE", "HAPPYY", "VIBING", "CHILLL", "BRUHMM", "OKAYYY", "SUREEE", "WHATTT", "HUHHHH",
        "PARDON", "EXCUSE", "MAYBEE", "NAHHHH", "YESSIR", "NOSIRR", "SIRRRR", "BUDDYY", "DUDEEE", "BROOOO",
        "SISSSS", "FAMMMM", "HOMIEE", "BESTIE", "TWINNN", "LEGEND", "GOATED" };

    static final String[] XMAS = { "MERRYC", "HOHOHO", "XMASSS", "JINGLE", "SANTAA", "NOELLL", "SLEIGH", "GRINCH", "BOXING", "TINSEL", "ELFFFF", "EGGNOG" },
            NEWYEAR = { "NEWYRR", "HAPPYN", "CHEERS", "COUNTD", "NYEEEE", "AULDLS", "HOGMNY", "RESOLV", "FIREWK" },
            EASTER = { "EASTER", "BUNNYY", "EGGHNT", "HOPPYE", "CHOCCO", "PEEPSS" },
            HALLOWEEN = { "SPOOKY", "BOOOOO", "TRICKT", "PUMPKN", "SKELLY", "GHOULS", "SPOOPY", "CANDYY", "WITCHY" },
            VALENTINE = { "BEMINE", "LUVYAA", "XOXOXO", "CUPIDD", "SMOOCH", "ROSESS" },
            PATRICK = { "LUCKYY", "SHAMRK", "KISSME", "GOLDPT", "CLOVER", "SLAINT" },
            FOOLS = { "GOTCHA", "FOOLED", "PRANKD", "JKJKJK", "TRICKD" },
            TURKEY = { "GOBBLE", "TURKEY", "STUFFD", "PIEEEE", "GRAVYY", "THANKS" },
            BURNS = { "HAGGIS", "BAGPIP", "NEEPSS", "WEEDRM" },
            STRAYA = { "STRAYA", "GDAYMT", "SNAGGS", "THONGS" },
            GROUNDHOG = { "SHADOW", "PHILLL", "GRNDHG", "AGAINN" },
            LEAP = { "LEAPPP", "LEAPDY", "FROGGY", "BONUSD" },
            PI = { "PIDAYY", "PIEPIE", "CIRCLE", "RADIUS", "IRRATL" },
            EARTH = { "EARTHH", "PLANET", "GOGRNN", "RECYCL" },
            KINGSDAY = { "ORANJE", "KONING", "HUPHUP" },
            MAYFOURTH = { "JEDIII", "YODAAA", "MAYTHE", "FORCEE", "SITHHH", "WOOKIE" },
            CINCO = { "CINCOO", "TACOSS", "FIESTA", "MARIAC" },
            MCBDAY = { "MCBDAY", "STEVEE", "CREEPR", "SSSSSS", "BLOCKY", "DIAMND" },
            TOWEL = { "TOWELL", "DNTPNC", "HITCHH", "FORTYT" },
            MIDSUMMER = { "MIDSOM", "LONGDY", "SUNNNN", "SOLSTC" },
            CANADA = { "EHHHHH", "SORRYY", "MAPLEE", "POUTIN", "MOOSEE" },
            MURICA = { "MURICA", "FREEDM", "EAGLEE", "USAUSA", "BBQBBQ" },
            TANABATA = { "TANABA", "STARRY", "WISHES" },
            BASTILLE = { "VIVELA", "BASTIL", "BAGUET", "CROISS" },
            PIRATE = { "ARRRRR", "AHOYYY", "MATEYY", "PLANKK", "YARRRR", "SCURVY" },
            OKTOBER = { "PROSIT", "BRATWR", "LEDERH", "BIERRR", "PRETZL" },
            MUERTOS = { "CALACA", "MUERTO", "OFRNDA", "CATRNA" },
            BONFIRE = { "REMEMB", "GUYFWK", "BONFIR", "SPARKL" },
            SINGLES = { "SINGLE", "LONELY", "SOLOOO" },
            SONGKRAN = { "SPLASH", "SOAKED", "WATERR" },
            SINTER = { "SINTER", "STNICK", "PIETEN" },
            MARDI = { "MARDIG", "BEADSS", "PANCAK", "KINGCK", "CARNIV" },
            MOM = { "MOMMMM", "THXMOM", "LUVMOM", "MAMAAA" },
            DAD = { "DADDYY", "DADJOK", "THXDAD", "PAPAAA" },
            FRI13 = { "UNLUCK", "UHOHHH", "JASONN", "SPOOKD", "CURSEE" },
            CODER = { "CODERS", "BINARY", "SEGFLT", "NULLPT", "BUGFIX" },
            LUNAR = { "GONGXI", "HONGBA", "DRAGON", "LUNARR", "DUMPLN", "LANTRN" },
            DIWALI = { "DIWALI", "DIYAAA", "RANGOL", "LIGHTS", "SWEETZ" },
            EID = { "EIDMBK", "EIDEID", "SWEETS", "FEASTT" },
            REYES = { "REYESS", "ROSCAA", "MAGIII" },
            WAITANGI = { "KIAORA", "AOTEAR" },
            SETSUBUN = { "ONIWAS", "MAMEMK", "FUKUWA" },
            STDAVID = { "DAFFOD", "LEEKSS", "CYMRUU" },
            HINA = { "HINAMA", "DOLLSS" },
            NOWRUZ = { "NOWRUZ", "NORUZZ", "HAFTSN" },
            KODOMO = { "KOINOB", "CARPPP" },
            SYTTENDE = { "SYTTEN", "HURRAA", "NORGEE" },
            MUSIQUE = { "MUSIQU", "FETEMU" },
            OBON = { "OBONNN", "BONODR", "TOROOO" },
            GRITO = { "GRITOO", "VIVAMX" },
            HANGUL = { "HANGUL", "SEJONG" },
            CANTHX = { "CANTHX", "EHTURK" },
            STMARTIN = { "MARTIN", "LATERN" },
            STANDREW = { "SALTIR", "ANDREW" },
            LUCIA = { "LUCIAA", "SAFFRN", "LUSSEB" },
            CHUSEOK = { "CHUSOK", "MOONCK", "HANGAW", "SONGPY" },
            HOLI = { "HOLIII", "COLORS", "GULALL" },
            HANUKKAH = { "LATKES", "DREIDL", "MENORA", "GELTTT" },
            THREEAM = { "WAKEUP", "SEEYOU", "HROBRN" };
    static final Set<String> JOKE_SET = new HashSet<>(java.util.Arrays.asList(JOKES));
    static {
        for (String[] h : new String[][] { XMAS, NEWYEAR, EASTER, HALLOWEEN, VALENTINE, PATRICK, FOOLS, TURKEY, BURNS, STRAYA,
                GROUNDHOG, LEAP, PI, EARTH, KINGSDAY, MAYFOURTH, CINCO, MCBDAY, TOWEL, MIDSUMMER, CANADA, MURICA, TANABATA,
                BASTILLE, PIRATE, OKTOBER, MUERTOS, BONFIRE, SINGLES, SONGKRAN, SINTER, MARDI, MOM, DAD, FRI13, CODER,
                LUNAR, DIWALI, EID, REYES, WAITANGI, SETSUBUN, STDAVID, HINA, NOWRUZ, KODOMO, SYTTENDE, MUSIQUE, OBON, GRITO,
                HANGUL, CANTHX, STMARTIN, STANDREW, LUCIA, CHUSEOK, HOLI, HANUKKAH, THREEAM })
            JOKE_SET.addAll(java.util.Arrays.asList(h));
    }

    static final String[] LUNAR_DAYS = { "2026-02-17", "2027-02-06", "2028-01-26", "2029-02-13", "2030-02-03", "2031-01-23", "2032-02-11", "2033-01-31", "2034-02-19", "2035-02-08" },
            DIWALI_DAYS = { "2026-11-08", "2027-10-29", "2028-10-17", "2029-11-05", "2030-10-26", "2031-11-14", "2032-11-02", "2033-10-22", "2034-11-10", "2035-10-30" },
            EID_DAYS = { "2026-03-20", "2027-03-10", "2028-02-27", "2029-02-14", "2030-02-05", "2031-01-25", "2032-01-14", "2033-01-03", "2033-12-23", "2034-12-12", "2035-12-01" },
            CHUSEOK_DAYS = { "2026-09-25", "2027-09-15", "2028-10-03", "2029-09-22", "2030-09-12", "2031-10-01", "2032-09-19", "2033-09-08", "2034-09-27", "2035-09-16" },
            HOLI_DAYS = { "2026-03-04", "2027-03-22", "2028-03-11", "2029-03-01", "2030-03-20", "2031-03-09", "2032-03-27", "2033-03-16", "2034-03-05", "2035-03-24" },
            HANUKKAH_DAYS = { "2026-12-05", "2027-12-25", "2028-12-13", "2029-12-02", "2030-12-21", "2031-12-10", "2032-11-28", "2033-12-17", "2034-12-07", "2035-12-26" };

    static boolean near(java.time.LocalDate d, String[] days, int before, int after) {
        for (String s : days) {
            java.time.LocalDate x = java.time.LocalDate.parse(s);
            if (!d.isBefore(x.minusDays(before)) && !d.isAfter(x.plusDays(after))) return true;
        }
        return false;
    }
    static boolean in(java.time.LocalDate d, java.time.LocalDate from, java.time.LocalDate to) { return !d.isBefore(from) && !d.isAfter(to); }
    static java.time.LocalDate nth(java.time.LocalDate d, int n, java.time.DayOfWeek w) {
        return d.withDayOfMonth(1).with(java.time.temporal.TemporalAdjusters.dayOfWeekInMonth(n, w));
    }

    static String[] holiday(java.time.LocalDate d) {
        int m = d.getMonthValue(), day = d.getDayOfMonth();
        List<String> out = new ArrayList<>();
        java.util.function.BiConsumer<Boolean, String[]> on = (yes, h) -> { if (yes) out.addAll(java.util.Arrays.asList(h)); };
        on.accept(m == 12 && day >= 20 && day <= 26, XMAS);
        on.accept(m == 12 && day == 31 || m == 1 && day == 1, NEWYEAR);
        on.accept(m == 1 && day == 25, BURNS);
        on.accept(m == 1 && day == 26, STRAYA);
        on.accept(m == 2 && day == 2, GROUNDHOG);
        on.accept(m == 2 && day >= 13 && day <= 14, VALENTINE);
        on.accept(m == 2 && day == 29, LEAP);
        on.accept(m == 3 && day == 14, PI);
        on.accept(m == 3 && day == 17, PATRICK);
        on.accept(m == 4 && day == 1, FOOLS);
        on.accept(m == 4 && day >= 13 && day <= 15, SONGKRAN);
        on.accept(m == 4 && day == 22, EARTH);
        on.accept(m == 4 && day == 27, KINGSDAY);
        on.accept(m == 5 && day == 4, MAYFOURTH);
        on.accept(m == 5 && day == 5, CINCO);
        on.accept(m == 5 && day == 17, MCBDAY);
        on.accept(m == 5 && day == 25, TOWEL);
        on.accept(m == 6 && day >= 20 && day <= 24, MIDSUMMER);
        on.accept(m == 7 && day == 1, CANADA);
        on.accept(m == 7 && day == 4, MURICA);
        on.accept(m == 7 && day == 7, TANABATA);
        on.accept(m == 7 && day == 14, BASTILLE);
        on.accept(m == 9 && day == 19, PIRATE);
        on.accept(m == 9 && day >= 20 || m == 10 && day <= 3, OKTOBER);
        on.accept(m == 10 && day >= 25 || m == 11 && day == 1, HALLOWEEN);
        on.accept(m == 11 && day >= 1 && day <= 2, MUERTOS);
        on.accept(m == 11 && day == 5, BONFIRE);
        on.accept(m == 11 && day == 11, SINGLES);
        on.accept(m == 12 && day >= 5 && day <= 6, SINTER);
        on.accept(m == 1 && day == 6, REYES);
        on.accept(m == 2 && day == 6, WAITANGI);
        on.accept(m == 2 && day == 3, SETSUBUN);
        on.accept(m == 3 && day == 1, STDAVID);
        on.accept(m == 3 && day == 3, HINA);
        on.accept(m == 3 && day >= 20 && day <= 21, NOWRUZ);
        on.accept(m == 5 && day == 5, KODOMO);
        on.accept(m == 5 && day == 17, SYTTENDE);
        on.accept(m == 6 && day == 21, MUSIQUE);
        on.accept(m == 8 && day >= 13 && day <= 15, OBON);
        on.accept(m == 9 && day >= 15 && day <= 16, GRITO);
        on.accept(m == 10 && day == 9, HANGUL);
        on.accept(m == 11 && day == 11, STMARTIN);
        on.accept(m == 11 && day == 30, STANDREW);
        on.accept(m == 12 && day == 13, LUCIA);
        if (m == 10) on.accept(d.equals(nth(d, 2, java.time.DayOfWeek.MONDAY)), CANTHX);

        if (m == 11) { java.time.LocalDate t = nth(d, 4, java.time.DayOfWeek.THURSDAY); on.accept(in(d, t, t.plusDays(1)), TURKEY); }
        if (m == 5) on.accept(d.equals(nth(d, 2, java.time.DayOfWeek.SUNDAY)), MOM);
        if (m == 6) on.accept(d.equals(nth(d, 3, java.time.DayOfWeek.SUNDAY)), DAD);
        on.accept(day == 13 && d.getDayOfWeek() == java.time.DayOfWeek.FRIDAY, FRI13);
        on.accept(d.getDayOfYear() == 256, CODER);
        java.time.LocalDate e = easter(d.getYear());
        on.accept(in(d, e.minusDays(2), e.plusDays(1)), EASTER);
        on.accept(in(d, e.minusDays(48), e.minusDays(47)), MARDI);
        on.accept(near(d, LUNAR_DAYS, 0, 2), LUNAR);
        on.accept(near(d, DIWALI_DAYS, 1, 1), DIWALI);
        on.accept(near(d, EID_DAYS, 1, 1), EID);
        on.accept(near(d, CHUSEOK_DAYS, 1, 1), CHUSEOK);
        on.accept(near(d, HOLI_DAYS, 1, 0), HOLI);
        on.accept(near(d, HANUKKAH_DAYS, 0, 7), HANUKKAH);
        return out.isEmpty() ? null : out.toArray(new String[0]);
    }

    static java.time.LocalDate easter(int y) {
        int a = y % 19, b = y / 100, c = y % 100, d = b / 4, e = b % 4, f = (b + 8) / 25, g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30, i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451, mon = (h + l - 7 * m + 114) / 31, day = (h + l - 7 * m + 114) % 31 + 1;
        return java.time.LocalDate.of(y, mon, day);
    }

    static String[] special_now() { return special_at(java.time.LocalDateTime.now()); }
    static String[] special_at(java.time.LocalDateTime now) {
        String[] h = holiday(now.toLocalDate());
        if (now.getHour() != 3) return h;
        if (h == null) return THREEAM;
        String[] both = java.util.Arrays.copyOf(h, h.length + THREEAM.length);
        System.arraycopy(THREEAM, 0, both, h.length, THREEAM.length);
        return both;
    }

    public static String reroll(String taken) {
        if (taken == null || !JOKE_SET.contains(taken)) return next();
        String[] h = special_now();
        for (int k = 0; k < 50; k++) { String c = joke(h); if (!c.equals(taken)) return c; }
        return next();
    }

    static String joke(String[] h) {
        if (h != null && RND.nextInt(3) != 0) return h[RND.nextInt(h.length)];
        return JOKES[RND.nextInt(JOKES.length)];
    }
    private static final List<String> TRIPLES = new ArrayList<>();
    private static final List<String[]> PAIRS = new ArrayList<>();
    private static final Set<String> PAIR_SET = new HashSet<>();

    static {
        for (String g : RHYMES)
            for (char a : g.toCharArray()) for (char b : g.toCharArray()) for (char c : g.toCharArray())
                TRIPLES.add("" + a + b + c);
        for (char d : DIGITS.toCharArray()) {
            for (char t = '2'; t <= '9'; t++) PAIRS.add(new String[] { "" + d, "" + t + d });
            if (d == '7') PAIRS.add(new String[] { "7", "11" });
        }
        for (String[] p : PAIRS) PAIR_SET.add(p[0] + "/" + p[1]);
    }

    public static String next() {
        String[] h = special_now();
        if (RND.nextInt(h != null ? HOLIDAY_ONE_IN : JOKE_ONE_IN) == 0) return joke(h);
        StringBuilder b = new StringBuilder(6);
        if (RND.nextInt(100) >= RHYME_PERCENT) {
            for (int k = 0; k < 3; k++) b.append(LETTERS.charAt(RND.nextInt(LETTERS.length())));
            for (int k = 0; k < 3; k++) b.append(DIGITS.charAt(RND.nextInt(DIGITS.length())));
            return b.toString();
        }
        String l = TRIPLES.get(RND.nextInt(TRIPLES.size()));
        String[] p = PAIRS.get(RND.nextInt(PAIRS.size()));
        boolean loneFirst = RND.nextBoolean();
        return b.append(l.charAt(0)).append(loneFirst ? p[0] : p[1]).append(l.charAt(1))
                .append(loneFirst ? p[1] : p[0]).append(l.charAt(2)).toString();
    }

    public static boolean isRandom(String c) {
        return isPlate(c) || isRhyme(c) || JOKE_SET.contains(c);
    }

    static boolean isPlate(String c) {
        if (c == null || c.length() != 6) return false;
        for (int k = 0; k < 3; k++) if (LETTERS.indexOf(c.charAt(k)) < 0) return false;
        for (int k = 3; k < 6; k++) if (DIGITS.indexOf(c.charAt(k)) < 0) return false;
        return true;
    }

    static boolean isRhyme(String c) {
        if (c == null || c.length() != 6) return false;
        String lone, num, l;
        if (Character.isDigit(c.charAt(1)) && !Character.isDigit(c.charAt(2))) {
            lone = c.substring(1, 2); num = c.substring(3, 5);
            l = "" + c.charAt(0) + c.charAt(2) + c.charAt(5);
        } else {
            lone = c.substring(4, 5); num = c.substring(1, 3);
            l = "" + c.charAt(0) + c.charAt(3) + c.charAt(5);
        }
        return PAIR_SET.contains(lone + "/" + num) && TRIPLES.contains(l);
    }

    static long plateCount() { return (long) LETTERS.length() * LETTERS.length() * LETTERS.length() * 729; }
    static long rhymeCount() { return 2L * TRIPLES.size() * PAIRS.size(); }

    public static void main(String[] args) {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : 20;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(i == 0 ? "" : " ").append(next());
        System.out.println(b);
    }
}
