package openhouse.mod.cmds.fuzz;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class Who {
    private Who() { }

    static final double MAX = 1.9;
    static final double GAP = 0.5;

    public static final class Pick {
        public final String name;
        public final List<String> close;
        Pick(String name, List<String> close) { this.name = name; this.close = close; }
        public boolean unclear() { return name == null && close.size() > 1; }

        public String which() {
            if (close.size() < 2) return close.isEmpty() ? "" : close.get(0);
            return String.join(", ", close.subList(0, close.size() - 1)) + " or " + close.get(close.size() - 1);
        }
    }

    public static String name(Collection<String> names, String typed) { return pick(names, typed).name; }

    public static final ThreadLocal<int[]> IN_CMD = ThreadLocal.withInitial(() -> new int[1]);
    public static boolean in_cmd() { return IN_CMD.get()[0] > 0; }

    public static Pick pick(Collection<String> names, String typed) {
        List<String> none = new ArrayList<>();
        if (names == null || typed == null || typed.trim().isEmpty() || typed.startsWith("@")) return new Pick(null, none);
        String t = typed.trim();

        String ci = null;
        int ci_n = 0;
        for (String n : names) {
            if (n == null) continue;
            if (n.equals(t)) return new Pick(n, none);
            if (n.equalsIgnoreCase(t)) { ci = n; ci_n++; }
        }
        if (ci_n == 1) return new Pick(ci, none);
        List<String> sorted = new ArrayList<>();
        List<Double> cost = new ArrayList<>();
        for (String n : names) {
            if (n == null || sorted.contains(n)) continue;
            double c = Fz.cost(n, t);
            if (c < 0 || c > MAX) continue;
            int at = 0;
            while (at < cost.size() && cost.get(at) <= c) at++;
            sorted.add(at, n);
            cost.add(at, c);
        }
        if (sorted.isEmpty()) return new Pick(null, none);

        if (Fz.squish(t).length() <= 2) {
            String only = null;
            for (String n : sorted) if (Fz.squish(n).startsWith(Fz.squish(t))) { if (only != null) return new Pick(null, starts(sorted, t)); only = n; }
            return new Pick(only, none);
        }
        if (sorted.size() == 1 || cost.get(1) - cost.get(0) >= GAP) return new Pick(sorted.get(0), none);
        List<String> close = new ArrayList<>();
        for (int i = 0; i < sorted.size() && close.size() < 4; i++) if (cost.get(i) - cost.get(0) < GAP) close.add(sorted.get(i));
        return new Pick(null, close);
    }

    static List<String> starts(List<String> sorted, String t) {
        List<String> l = new ArrayList<>();
        for (String n : sorted) if (Fz.squish(n).startsWith(Fz.squish(t)) && l.size() < 4) l.add(n);
        return l;
    }
}
