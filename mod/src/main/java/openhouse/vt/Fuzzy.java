package openhouse.vt;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

final class Fuzzy {
    private Fuzzy() { }

    static final double ACCEPT = 0.80;
    static final double MARGIN = 0.15;

    static final Map<String, String> GUESSES = new ConcurrentSkipListMap<>();
    static void guessed(String kind, String from, String to, double score) {
        GUESSES.put(kind + " " + from, to + String.format(Locale.ROOT, " %.2f", score));
    }

    static final String[][] SAME = {
        { "steel", "iron" }, { "gui", "screen" }, { "place", "generate" }, { "level", "world" }, { "colour", "color" },
        { "grey", "gray" }, { "tile", "block" }, { "mob", "living" }, { "entity", "ent" }, { "pos", "position" },
        { "remove", "delete" }, { "init", "initialize" }, { "render", "draw" }, { "dimension", "dim" },
        { "player", "human" }, { "texture", "tex" }, { "inventory", "inv" }, { "amount", "count" }, { "size", "count" },
        { "meta", "metadata" }, { "data", "metadata" }, { "id", "identifier" }, { "dir", "direction" }, { "max", "maximum" },
    };

    static final String[][] OPPOSITE = {
        { "x", "y", "z" }, { "min", "max" }, { "read", "write" }, { "load", "save" }, { "start", "end", "stop" },
        { "top", "bottom" }, { "left", "right" }, { "up", "down" }, { "add", "remove" }, { "open", "close" },
        { "client", "server" }, { "width", "height" }, { "first", "last" }, { "inc", "dec" }, { "increase", "decrease" },
        { "enable", "disable" }, { "show", "hide" }, { "before", "after" }, { "pre", "post" }, { "head", "body", "leg", "legs" },
        { "north", "south", "east", "west" }, { "in", "out" }, { "input", "output" }, { "next", "prev", "previous" },
        { "on", "off" }, { "old", "new" }, { "lower", "upper" }, { "horizontal", "vertical" }, { "day", "night" },
    };
    static boolean opposites(List<String> a, List<String> b) {
        for (String[] g : OPPOSITE) {
            String wa = null, wb = null;
            for (String w : a) for (String o : g) if (o.equals(w)) wa = o;
            for (String w : b) for (String o : g) if (o.equals(w)) wb = o;
            if (wa != null && wb != null && !wa.equals(wb) && !(a.contains(wb) && b.contains(wa))) return true;
        }
        return false;
    }
    static boolean opposites(String want, String have) { return opposites(words(want), words(have)); }
    static boolean synonym(String a, String b) {
        for (String[] p : SAME) if (p[0].equals(a) && p[1].equals(b) || p[1].equals(a) && p[0].equals(b)) return true;
        return false;
    }
    static boolean same_word(String a, String b) {
        if (a.equals(b)) return true;
        if (stem(a).equals(stem(b))) return true;
        for (String[] p : SAME) if (p[0].equals(a) && p[1].equals(b) || p[1].equals(a) && p[0].equals(b)) return true;
        return false;
    }

    static String stem(String w) {
        if (w.length() > 4 && w.endsWith("ies")) return w.substring(0, w.length() - 3) + "y";
        if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss")) return w.substring(0, w.length() - 1);
        if (w.length() > 5 && w.endsWith("ing")) return w.substring(0, w.length() - 3);
        if (w.length() > 4 && w.endsWith("ed")) return w.substring(0, w.length() - 2);
        return w;
    }

    static List<String> words(String n) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        char prev = 0;
        for (int i = 0; i < n.length(); i++) {
            char c = n.charAt(i);
            boolean split = c == '_' || c == '$' || c == '-'
                    || Character.isUpperCase(c) && (Character.isLowerCase(prev) || Character.isDigit(prev)
                        || i + 1 < n.length() && Character.isUpperCase(prev) && Character.isLowerCase(n.charAt(i + 1)))
                    || Character.isDigit(c) != Character.isDigit(prev) && prev != 0 && prev != '_';
            if (split && cur.length() > 0) { out.add(cur.toString().toLowerCase(Locale.ROOT)); cur.setLength(0); }
            if (c != '_' && c != '$' && c != '-') cur.append(c);
            prev = c;
        }
        if (cur.length() > 0) out.add(cur.toString().toLowerCase(Locale.ROOT));
        if (out.size() > 1 && (out.get(0).equals("get") || out.get(0).equals("set") || out.get(0).equals("is") || out.get(0).equals("has"))) out.remove(0);
        return out;
    }

    static double name(String want, String have) {
        if (want.equals(have)) return 1;
        if (want.equalsIgnoreCase(have)) return 0.98;
        List<String> a = words(want), b = words(have);
        if (a.isEmpty() || b.isEmpty()) return 0;

        if ((prefix(want) == 2) != (prefix(have) == 2)) return 0;
        if (opposites(a, b)) return 0;
        int hit = 0;
        boolean stemmed = false;
        boolean[] used = new boolean[b.size()];
        for (String w : a) for (int j = 0; j < b.size(); j++) if (!used[j] && same_word(w, b.get(j))) {
            used[j] = true; hit++;
            if (!w.equals(b.get(j)) && stem(w).equals(stem(b.get(j))) && !synonym(w, b.get(j))) stemmed = true;
            break;
        }

        double words = (double) hit / Math.max(a.size(), b.size());

        if (hit == a.size() && hit == b.size()) words = Math.max(words, 0.95);
        String ja = String.join("", a), jb = String.join("", b);
        double edits = 1 - (double) lev(ja, jb) / Math.max(ja.length(), jb.length());

        double e = ja.length() >= 8 && edits >= 0.85 ? edits * 0.95 : edits * 0.7;

        if (stemmed || !ja.equals(jb) && stem(ja).equals(stem(jb))) return Math.min(Math.max(words, e), ACCEPT - 0.02);
        return Math.max(words, e);
    }

    static int prefix(String n) {
        String l = n.toLowerCase(Locale.ROOT);
        if (l.startsWith("set") && n.length() > 3 && Character.isUpperCase(n.charAt(3))) return 2;
        if (l.startsWith("get") && n.length() > 3 && Character.isUpperCase(n.charAt(3))) return 1;
        if ((l.startsWith("is") && n.length() > 2 && Character.isUpperCase(n.charAt(2))) || (l.startsWith("has") && n.length() > 3 && Character.isUpperCase(n.charAt(3)))) return 1;
        return 0;
    }
    static int lev(String a, String b) {
        int[] p = new int[b.length() + 1], c = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) p[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            c[0] = i;
            for (int j = 1; j <= b.length(); j++) c[j] = Math.min(Math.min(c[j - 1] + 1, p[j] + 1), p[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            int[] t = p; p = c; c = t;
        }
        return p[b.length()];
    }

    static <T> T pick(List<T> cands, List<Double> scores) {
        int best = -1;
        double b1 = 0, b2 = 0;
        for (int i = 0; i < cands.size(); i++) {
            double s = scores.get(i);
            if (s > b1) { b2 = b1; b1 = s; best = i; }
            else if (s > b2) b2 = s;
        }
        if (best < 0 || b1 < ACCEPT || b1 - b2 < MARGIN) return null;
        return cands.get(best);
    }
}
