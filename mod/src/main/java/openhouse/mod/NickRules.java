package openhouse.mod;

public final class NickRules {
    private NickRules() { }

    public static final int MAX = 16;

    public static String clean(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) if (c > ' ' && c != '§' && c != 127 && !Character.isISOControl(c) && b.length() < MAX) b.append(c);
        return b.toString();
    }
}
