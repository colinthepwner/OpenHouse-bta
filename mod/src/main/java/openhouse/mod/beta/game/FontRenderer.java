package openhouse.mod.beta.game;

import openhouse.mod.beta.Pen;

public class FontRenderer {
    public FontRenderer() { }
    public FontRenderer(GameSettings gs, String sheet, RenderEngine re) { }
    public void drawStringWithShadow(String s, int x, int y, int c) { if (s != null) Pen.P.text(openhouse.mod.beta.Beta.hues(s), x, y, c, true); }
    public void drawString(String s, int x, int y, int c) { if (s != null) Pen.P.text(openhouse.mod.beta.Beta.hues(s), x, y, c, false); }
    public void renderString(String s, int x, int y, int c, boolean shade) { if (s != null) Pen.P.text(openhouse.mod.beta.Beta.hues(s), x, y, shade ? (c & 0xFCFCFC) >> 2 : c, false); }
    public int getStringWidth(String s) { return s == null ? 0 : Pen.P.width(openhouse.mod.beta.Beta.hues(s)); }

    public void method_1904(String s, int x, int y, int w, int c) { for (String l : lines(s, w)) { drawString(l, x, y, c); y += 8; } }

    public int method_1902(String s, int w) { return Math.max(1, lines(s, w).size()) * 8; }

    private java.util.List<String> lines(String s, int w) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String p : s.split("\n")) {
            String l = "";
            for (String t : p.split(" ")) {
                if (!l.isEmpty() && getStringWidth(l + t) >= w) { out.add(l); l = ""; }
                while (getStringWidth(t) > w && t.length() > 1) {
                    int n = 1;
                    while (n < t.length() && getStringWidth(t.substring(0, n + 1)) <= w) n++;
                    out.add(t.substring(0, n));
                    t = t.substring(n);
                }
                l += t + " ";
            }
            if (!l.trim().isEmpty()) out.add(l);
        }
        return out;
    }
}
