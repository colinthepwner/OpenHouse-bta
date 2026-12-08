package openhouse.mod;

import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.core.lang.I18n;
import openhouse.Lobby;

public final class PublicRooms {
    private PublicRooms() { }

    private static volatile List<Lobby.Room> rooms = Collections.emptyList();
    private static volatile long at;
    private static volatile boolean busy, down, ever;

    public static List<Lobby.Room> now() { return rooms; }

    private static final java.util.Set<String> seen = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());
    public static boolean listed(String code) {
        String c = code == null ? null : openhouse.Rtc.normalizeCode(code);
        return c != null && seen.contains(c);
    }
    static void got(List<Lobby.Room> l) {
        rooms = l;
        if (seen.size() < 4096) for (Lobby.Room r : l) seen.add(r.code);
    }
    public static boolean busy() { return busy; }

    public static boolean down() { return down; }
    public static boolean ever() { return ever; }

    public static void look(long older_ms) {
        synchronized (PublicRooms.class) {
            if (busy || System.currentTimeMillis() - at < older_ms) return;
            busy = true;
        }
        Thread t = new Thread(() -> {
            boolean ok = false;
            try { ok = Lobby.ask((l, done) -> got(l)); }
            catch (Throwable e) { OpenHouseMod.LOG.info("public rooms: {}", e.toString()); }
            if (!ok) rooms = Collections.emptyList();
            down = !ok;
            ever = true;
            at = System.currentTimeMillis();
            busy = false;
        }, "OpenHouse public rooms");
        t.setDaemon(true);
        t.start();
    }

    public static String count(Lobby.Room r) {
        I18n t = I18n.getInstance();
        return r.max > 0 ? t.translateKeyAndFormat("gui.openhouse.public.count", r.n, r.max) : t.translateKeyAndFormat("gui.openhouse.public.count.open", r.n);
    }

    public static String mods(Lobby.Room r) {
        I18n t = I18n.getInstance();
        return r.mods <= 0 ? "" : r.mods == 1 ? t.translateKey("gui.openhouse.public.mods.one") : t.translateKeyAndFormat("gui.openhouse.public.mods", r.mods);
    }

    public static String what(Lobby.Room r) {
        String m = mods(r);
        return count(r) + (m.isEmpty() ? "" : ", " + m);
    }
    public static String ping(Lobby.Room r) {
        return r.rtt < 0 ? "" : I18n.getInstance().translateKeyAndFormat("gui.openhouse.public.ms", r.rtt);
    }

    public static void bars(Screen s, int x, int y, int n) {
        int col = n >= 3 ? 0xFF55FF55 : n == 2 ? 0xFFFFFF55 : 0xFFFF5555;
        for (int i = 0; i < 4; i++) {
            int h = 2 + i * 2;
            s.drawRect(x + i * 3, y + 8 - h, x + i * 3 + 2, y + 8, i < n ? col : 0xFF404040);
        }
    }

    public static void lock(Screen s, int x, int y, boolean shut) {
        int c = shut ? 0xFFFFAA00 : 0xFF909090, dark = shut ? 0xFF5A3A00 : 0xFF404040;
        s.drawRect(x + 2, y, x + 5, y + 1, c);
        s.drawRect(x + 1, y + 1, x + 2, y + 4, c);
        if (shut) s.drawRect(x + 5, y + 1, x + 6, y + 4, c);
        else s.drawRect(x + 5, y + 1, x + 6, y + 2, c);
        s.drawRect(x, y + 4, x + 7, y + 9, c);
        s.drawRect(x + 3, y + 5, x + 4, y + 8, dark);
    }

    public static void host_set(Minecraft mc, boolean on) {
        if (mc == null || mc.thePlayer == null || !mc.isMultiplayerWorld()) return;
        try { openhouse.mod.cmds.client.Fix.say_in(); } catch (Throwable ignored) { }
        try { mc.thePlayer.sendChatMessage("/oh public " + (on ? "on" : "off") + " quiet"); }
        catch (Throwable t) { OpenHouseMod.LOG.info("public rooms: couldn't tell the server: {}", t.toString()); }
        finally { try { openhouse.mod.cmds.client.Fix.say_out(); } catch (Throwable ignored) { } }
    }
}
