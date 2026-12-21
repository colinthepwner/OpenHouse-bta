package openhouse.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Screen;

public final class HookFeed {
    private HookFeed() { }

    static final class Mod {
        final String name;
        int bad, iffy, all;
        boolean failed;
        Mod(String name) { this.name = name; }
    }
    static final class Hook {
        final Mod mod;
        final String text, why, iffy;
        Hook(Mod mod, String text, String why, String iffy) { this.mod = mod; this.text = text; this.why = why; this.iffy = iffy; }
        int kind() { return why != null ? 2 : iffy != null ? 1 : 0; }
    }

    static final List<Mod> mods = new ArrayList<>();
    static final List<Hook> hooks = new ArrayList<>();
    static int at = -1;
    static long at_since;
    static boolean all_in;

    public static synchronized void clear() { mods.clear(); hooks.clear(); at = -1; all_in = false; }
    public static synchronized void all_in() { all_in = true; }

    public static synchronized void mod(String name, List<String[]> hs) {
        Mod m = new Mod(name);
        m.failed = hs == null;
        mods.add(m);
        if (hs == null) return;
        for (String[] h : hs) {
            String iffy = h.length > 2 ? h[2] : null;
            hooks.add(new Hook(m, h[0], h[1], iffy));
            m.all++;
            if (h[1] != null) m.bad++;
            else if (iffy != null) m.iffy++;
        }
        OpenHouseMod.LOG.info("{}: {} hook(s), {} off, {} may not work", name, m.all, m.bad, m.iffy);
        for (String[] h : hs) if (h[1] != null) OpenHouseMod.LOG.info("  hook off: {} ({})", h[0], h[1]);
        for (String[] h : hs) if (h[1] == null && h.length > 2 && h[2] != null) OpenHouseMod.LOG.info("  hook maybe: {} ({})", h[0], h[2]);
    }

    static final int FILL = 220, HOLD = 160, SHOW = 7;
    static int behind() { return hooks.size() - 1 - at; }
    static int fill() { int b = behind(); return b > 60 ? 12 : b > 20 ? 45 : FILL; }
    static int hold() { int b = behind(); return b > 60 ? 6 : b > 20 ? 30 : HOLD; }
    static void step(long now) {
        if (at >= 0 && now - at_since < fill() + hold()) return;
        if (at + 1 < hooks.size()) { at++; at_since = now; }
    }

    static boolean over(long now) { return all_in && at == hooks.size() - 1 && (at < 0 || now - at_since >= FILL + HOLD + 500); }

    static List<Mod> summary(int room) {
        List<Mod> out = new ArrayList<>(mods);
        out.sort((a, b) -> Integer.compare(trouble(b), trouble(a)));
        int n = Math.min(SHOW, room / 11);
        return out.size() > n ? new ArrayList<>(out.subList(0, Math.max(0, n))) : out;
    }
    static int trouble(Mod m) { return m.failed ? 1_000_000 : m.bad * 1000 + m.iffy * 10 + (m.all > 0 ? m.bad * 9 / m.all : 0); }

    public static synchronized int height(int room) {
        long now = System.currentTimeMillis();
        step(now);
        if (room < 11 || mods.isEmpty()) return 0;
        if (over(now)) { int n = summary(room).size(); return n == 0 ? 0 : n * 11 + 4; }
        return at < 0 ? 0 : 15;
    }

    public static synchronized int draw(Screen s, int cx, int y, int h) {
        long now = System.currentTimeMillis();
        step(now);
        if (h < 11 || mods.isEmpty()) return 0;
        int w = Math.min(300, s.width - 20), x0 = cx - w / 2, icon_x = x0 + w - 9;
        if (over(now)) {
            List<Mod> l = summary(h);
            if (l.isEmpty()) return 0;
            s.drawRect(x0 - 4, y - 3, x0 + w + 4, y + l.size() * 11 + 1, 0x90000000);
            for (int i = 0; i < l.size(); i++) {
                Mod m = l.get(i);
                int ry = y + i * 11;
                String st = m.failed ? "couldn't translate" : m.all == 0 ? "no hooks" : m.bad + m.iffy == 0 ? m.all + " hooks, all good"
                        : m.iffy == 0 ? m.bad + " of " + m.all + " off" : m.bad == 0 ? m.iffy + " of " + m.all + " maybe" : m.bad + " off + " + m.iffy + " maybe of " + m.all;
                int kind = m.failed || m.all > 0 && m.bad * 2 >= m.all ? 2 : m.bad + m.iffy > 0 ? 1 : 0;
                Txt.draw(ScreenRoomCode.fit(m.name, Math.max(20, icon_x - x0 - Txt.width(st) - 14)), x0, ry, 0xFFFFFFFF, true);
                Txt.draw(st, icon_x - 6 - Txt.width(st), ry, COL[kind], true);
                icon(s, icon_x, ry, kind);
            }
            return l.size() * 11 + 4;
        }
        if (at < 0) return 0;
        Hook k = hooks.get(at);
        long t = now - at_since;
        int fl = fill();
        boolean done = t >= fl;
        float f = Math.min(1f, t / (float) Math.max(1, fl));
        int bar_w = 80, bar_x = icon_x - 6 - bar_w;
        s.drawRect(x0 - 4, y - 3, x0 + w + 4, y + 12, 0x90000000);
        String who = k.mod.name + ": ";
        String text = ScreenRoomCode.fit(who + k.text, bar_x - x0 - 6);
        int split = Math.min(text.length(), who.length());
        Txt.draw(text.substring(0, split), x0, y, 0xFFFFFFFF, true);
        if (split < text.length()) Txt.draw(text.substring(split), x0 + Txt.width(text.substring(0, split)), y, !done ? 0xFFB0B0B0 : TXT[k.kind()], true);
        s.drawRect(bar_x, y + 2, bar_x + bar_w, y + 7, 0xFF303030);
        int fw = (int) (bar_w * f);
        if (fw > 0) s.drawRect(bar_x, y + 2, bar_x + fw, y + 7, !done ? 0xFF7090D0 : BAR[k.kind()]);
        icon(s, icon_x, y, !done ? 3 : k.kind());
        return 15;
    }

    static String[] tip_lines(Screen s) {

        String k = "gui.openhouse.rube.tip", t = net.minecraft.core.lang.I18n.getInstance().translateKeyAndFormat(k, Rube.NAME);
        if (t == null || t.startsWith("gui.")) t = "Tip: if a mod doesn't work right away, try again in a few hours. RUBE is in beta and is being fleshed out all the time.";
        return ScreenRoomCode.wrap(t, Math.min(360, s.width - 30));
    }
    public static int tip_h(Screen s) { return tip_lines(s).length * 10 + 8; }
    public static void tip(Screen s, int cx, int from) {
        String[] ls = tip_lines(s);
        int y = s.height - 6 - ls.length * 10;
        if (y < from + 6) return;
        for (int i = 0; i < ls.length; i++) Txt.draw(ls[i], cx - Txt.width(ls[i]) / 2, y + i * 10, 0xFF8C8C8C, true);
    }

    static final int[] COL = { 0xFF80FF80, 0xFFFFD050, 0xFFFF6060 };
    static final int[] BAR = { 0xFF50C050, 0xFFD8B030, 0xFFD04040 }, TXT = { 0xFFB0B0B0, 0xFFFFE090, 0xFFFFA0A0 };

    static void icon(Screen s, int x, int y, int kind) {
        int c = kind == 0 ? 0xFF60E060 : kind == 1 ? 0xFFFFD050 : kind == 2 ? 0xFFFF5050 : 0xFF9A9A9A;
        if (kind == 2) for (int i = 0; i < 7; i++) { s.drawRect(x + i, y + i, x + i + 1, y + i + 1, c); s.drawRect(x + 6 - i, y + i, x + 7 - i, y + i + 1, c); }
        else if (kind == 1) { s.drawRect(x + 3, y, x + 4, y + 5, c); s.drawRect(x + 3, y + 6, x + 4, y + 7, c); }
        else if (kind == 3) {
            s.drawRect(x + 1, y, x + 6, y + 1, c); s.drawRect(x, y + 1, x + 1, y + 2, c); s.drawRect(x + 6, y + 1, x + 7, y + 3, c);
            s.drawRect(x + 4, y + 3, x + 6, y + 4, c); s.drawRect(x + 3, y + 4, x + 4, y + 5, c); s.drawRect(x + 3, y + 6, x + 4, y + 7, c);
        }
        else { for (int i = 0; i < 3; i++) s.drawRect(x + i, y + 3 + i, x + i + 1, y + 4 + i, c); for (int i = 0; i < 5; i++) s.drawRect(x + 2 + i, y + 5 - i, x + 3 + i, y + 6 - i, c); }
    }
}
