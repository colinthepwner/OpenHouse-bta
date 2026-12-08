package openhouse.mod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.core.lang.I18n;
import openhouse.Rtc;

public final class BetaHooks {
    private BetaHooks() { }

    public static boolean is_code(String typed) {
        if (typed == null) return false;
        String t = typed.trim();
        if (t.isEmpty() || t.contains(".") || t.contains(":") || t.equalsIgnoreCase("localhost")) return false;
        return Rtc.normalizeCode(t) != null;
    }

    private static String clip_was;
    private static long clip_at;
    public static String clip_code() {
        long now = System.currentTimeMillis();
        if (now - clip_at < 1000) return clip_was;
        clip_at = now;
        return clip_was = clip_now();
    }
    static String clip_now() {
        String raw = clip_text();
        if (raw == null || (raw = raw.trim()).isEmpty() || raw.length() > 400) return null;
        String got = sure_code(raw);

        if (got == null) for (String w : raw.split("[^A-Za-z0-9-]+")) {
            String c = sure_code(w);
            if (c == null) continue;
            if (got != null && !got.equals(c)) return null;
            got = c;
        }
        return got;
    }

    public static String clip_text() {
        try {
            java.awt.datatransfer.Transferable tr = java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().getContents(null);
            if (tr != null && tr.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.stringFlavor)) return (String) tr.getTransferData(java.awt.datatransfer.DataFlavor.stringFlavor);
        } catch (Throwable ignored) { }
        try { return (String) Class.forName("org.lwjgl.Sys").getMethod("getClipboard").invoke(null); } catch (Throwable e) { return null; }
    }

    public static String paste_text() {
        String raw = clip_text();
        if (raw == null) return "";
        String t = raw.trim();
        String c = t.length() <= 400 ? sure_code(t) : null;
        if (c == null && t.length() <= 400) for (String w : t.split("[^A-Za-z0-9-]+")) { String k = sure_code(w); if (k != null) { if (c != null && !c.equals(k)) { c = null; break; } c = k; } }
        if (c != null) return c;
        int nl = t.indexOf('\n');
        return (nl < 0 ? t : t.substring(0, nl)).trim();
    }

    static String sure_code(String s) {
        if (s.isEmpty() || s.contains(".") || s.contains(":")) return null;
        String c = Rtc.normalizeCode(s);
        if (c == null) return null;
        if (openhouse.RoomCodes.isRandom(c)) return c;
        return c.length() == 5 && c.matches(".*[0-9].*") && c.matches(".*[A-Z].*") ? c : null;
    }

    public static void join(Object parent, String typed) {
        String code = Rtc.normalizeCode(typed);
        if (code == null) return;
        OpenHouseMod.typed = code;
        LanRooms.stop();
        Minecraft.getMinecraft().displayScreen(new ScreenRoomJoin((Screen) parent, code));
    }

    public static void nearby(boolean on) { if (on) { LanRooms.start(); PublicRooms.look(20000); } else LanRooms.stop(); }

    public static List<String[]> nearby_list() {
        List<String[]> out = new ArrayList<>();
        I18n t = I18n.getInstance();
        String clip = clip_code();
        boolean clip_listed = false;
        for (LanRooms.Room r : LanRooms.now()) if (clip != null && clip.equals(r.code)) clip_listed = true;
        if (clip != null && !clip_listed) {
            String w = t.translateKey("gui.openhouse.nearby.clip");
            out.add(new String[] { t.translateKeyAndFormat("gui.openhouse.nearby.entry", w, clip), clip, w, "0" });
        }
        for (LanRooms.Room r : LanRooms.now()) {
            if (r.code == null) continue;
            out.add(new String[] { t.translateKeyAndFormat(r.pw ? "gui.openhouse.nearby.entry.password" : "gui.openhouse.nearby.entry", r.world, r.code), r.code, r.world == null ? r.code : r.world, r.pw ? "1" : "0" });
        }

        for (openhouse.Lobby.Room p : PublicRooms.now()) {
            boolean have = false;
            for (String[] o : out) if (p.code.equals(o[1])) have = true;
            if (have) continue;
            String ms = PublicRooms.ping(p), w = t.translateKeyAndFormat("gui.openhouse.public.row", PublicRooms.what(p)) + (ms.isEmpty() ? "" : ", " + ms);
            out.add(new String[] { t.translateKeyAndFormat(p.pw ? "gui.openhouse.nearby.entry.password" : "gui.openhouse.nearby.entry", w, p.code), p.code, w, p.pw ? "1" : "0" });
        }
        return out;
    }

    private static final java.util.Map<String, String> SKINS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.ExecutorService SKIN_ASK = java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "openhouse skins"); t.setDaemon(true); return t; });
    public static String skin_url(String name) {
        if (name == null || name.isEmpty()) return null;
        String have = SKINS.get(name);
        if (have != null) return have.isEmpty() ? null : have;
        if (SKINS.putIfAbsent(name, "") == null) SKIN_ASK.execute(() -> { String u = skin_lookup(name); if (u != null) SKINS.put(name, u); });
        return null;
    }
    static String skin_lookup(String name) {
        try {
            String prof = http("https://api.mojang.com/users/profiles/minecraft/" + java.net.URLEncoder.encode(name, "UTF-8"));
            java.util.regex.Matcher id = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"").matcher(prof == null ? "" : prof);
            if (!id.find()) return null;
            String ses = http("https://sessionserver.mojang.com/session/minecraft/profile/" + id.group(1));
            java.util.regex.Matcher v = java.util.regex.Pattern.compile("\"value\"\\s*:\\s*\"([A-Za-z0-9+/=]+)\"").matcher(ses == null ? "" : ses);
            if (!v.find()) return null;
            String tex = new String(java.util.Base64.getDecoder().decode(v.group(1)), java.nio.charset.StandardCharsets.UTF_8);
            java.util.regex.Matcher u = java.util.regex.Pattern.compile("\"SKIN\"\\s*:\\s*\\{\\s*\"url\"\\s*:\\s*\"([^\"]+)\"").matcher(tex);

            return u.find() ? u.group(1).replace("https://", "http://") : null;
        } catch (Throwable t) { return null; }
    }
    static String http(String url) throws java.io.IOException {
        java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        c.setConnectTimeout(5000); c.setReadTimeout(5000);
        if (c.getResponseCode() != 200) return null;
        try (java.io.InputStream in = c.getInputStream()) { return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8); }
    }

    public static String icon() { return Holiday.roomcode(); }

    public static String icon_small() { return Holiday.small(); }

    public static boolean hold_hurt(int id, Runnable vanilla) { return openhouse.mod.voice.HurtClip.hold_vanilla(id, vanilla); }

    public static void locator(float pt) { try { Locator.draw(net.minecraft.client.Minecraft.getMinecraft(), pt); } catch (Throwable ignored) { } }
    public static void before_clouds() { try { Locator.cam_before_clouds(); } catch (Throwable ignored) { } }
    public static void cracks(float pt) { try { Dig.render(net.minecraft.client.Minecraft.getMinecraft(), pt); } catch (Throwable ignored) { } }

    public static boolean locator_active() { try { return Locator.active(net.minecraft.client.Minecraft.getMinecraft()); } catch (Throwable t) { return false; } }

    public static String cape(String user) { return user != null && Capes.hasOpenHouseCape(user) ? Capes.OH_CAPE_TEXTURE : null; }

    public static void connecting(String host, int port) { OpenHouseMod.connectingTo(host, port); }
    public static String handshake(String host, int port, String name) {
        String t = LocalServer.hostToken(host, port);
        return t != null ? t : OpenHouseMod.handshakeName(OpenHouseMod.targetFor(host, port), name);
    }

    public static boolean bridged() { return ModWrap.bridged_now; }
}
